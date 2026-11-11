package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.lift.LiftCore;
import de.einfachgame.techcore.lift.LiftMath;
import de.einfachgame.techcore.lift.LiftStatus;
import de.einfachgame.techcore.lift.LimitGate;
import de.einfachgame.techcore.lift.RopeLift;
import de.einfachgame.techcore.mechanical.MechanicalConsumer;
import de.einfachgame.techcore.mover.MovableData;
import de.einfachgame.techcore.registry.ModLifts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Die mechanische Winde. Sie bekommt vom Antriebsnetz Drehzahl und Drehrichtung und meldet ihren Leistungsbedarf
 * (Grundbedarf plus Last). Bei genug Drehzahl leistet sie Arbeit; ist die Arbeit für einen Block voll,
 * holt sie einen Block Seil ein oder gibt einen aus. Die Drehrichtung "rechts" hebt, "links" senkt.
 * Überlastung, Blockade und Gegenlauf des Antriebsnetzes zeigt sie als Zustand an. Das Seil hält die Last immer fest:
 * Bleibt der Antrieb stehen, bleibt auch die Last stehen.
 */
public class WinchBlockEntity extends BlockEntity implements MechanicalConsumer, MovableData {

    private int status = LiftStatus.IDLE;
    private int infoStatus = LiftStatus.IDLE;
    private int length = 0;
    private int blocks = 0;
    private int demand = 0;
    private int progress = 0;
    private int limit = 0;
    private boolean hookFound = false;
    private double speed = 0.0;
    private int direction = 1;
    private boolean jammed = false;
    private boolean overloaded = false;
    private long lastUpdate = Long.MIN_VALUE / 2;

    public WinchBlockEntity(BlockPos pos, BlockState state) {
        super(ModLifts.WINCH_ENTITY, pos, state);
    }

    // ---------- Meldung des Antriebsnetzes ----------

    @Override
    public int getDemand() {
        return demand;
    }

    @Override
    public void onNetworkUpdate(long time, double newSpeed, int newDirection, boolean isJammed, boolean isOverloaded) {
        this.speed = newSpeed;
        this.direction = newDirection;
        this.jammed = isJammed;
        this.overloaded = isOverloaded;
        this.lastUpdate = time;
    }

    /** Der Zustand in Worten für die Anzeige über der Schnellleiste (Rechtsklick). */
    public Component describe() {
        return Component.translatable("message.techcore.winch.info",
                Component.translatable("gui.techcore.lift.status." + LiftStatus.key(status)), length, blocks);
    }

    // ---------- Betrieb ----------

    /** Wird jeden Tick auf dem Server aufgerufen. */
    public static void tick(Level world, BlockPos pos, BlockState state, WinchBlockEntity be) {
        be.run(world, pos, state);
    }

    private void run(Level world, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(BlockStateProperties.FACING);
        long time = world.getGameTime();

        // Einmal pro Sekunde: Seil und Last prüfen (füllt auch Lücken im Seil)
        if ((time + pos.getX() + pos.getZ()) % 20 == 0) {
            RopeLift.Info info = RopeLift.inspect(world, pos, facing);
            hookFound = info.hook();
            length = info.length();
            blocks = info.blocks();
            infoStatus = info.status();
        }

        // Drehrichtung "rechts" (a) holt Seil ein, "links" (b) gibt Seil aus.
        int sign = direction >= 0 ? -1 : 1;
        boolean atEnd = hookFound && ((sign < 0 && length <= 0) || (sign > 0 && length >= TechCoreConfig.ROPE_MAX_LENGTH));
        boolean braked = world.hasNeighborSignal(pos);
        boolean healthy = hookFound && infoStatus == LiftStatus.IDLE;
        demand = healthy && !atEnd && !braked && limit != sign ? LiftMath.demand(blocks) : 0;

        if (!hookFound) {
            status = infoStatus == LiftStatus.UNLOADED ? LiftStatus.UNLOADED : LiftStatus.NO_HOOK;
            progress = 0;
            return;
        }
        if (!healthy) {
            status = infoStatus;
            progress = 0;
            return;
        }
        if (braked) {
            status = LiftStatus.BRAKE;
            return;
        }
        boolean alive = time - lastUpdate <= 3L * TechCoreConfig.MECH_UPDATE_INTERVAL_TICKS;
        if (!alive || speed <= 0.01 && !jammed && !overloaded) {
            status = LiftStatus.NO_DRIVE;
            progress = 0;
            return;
        }
        if (jammed) {
            status = LiftStatus.JAMMED;
            return;
        }
        if (overloaded) {
            status = LiftStatus.OVERLOAD;
            return;
        }
        if (speed < TechCoreConfig.WINCH_MIN_SPEED) {
            status = LiftStatus.TOO_SLOW;
            return;
        }
        if (atEnd) {
            status = LiftStatus.END;
            progress = 0;
            return;
        }

        if (status != LiftStatus.BLOCKED && status != LiftStatus.LIMIT) {
            status = sign < 0 ? LiftStatus.UP : LiftStatus.DOWN;
        }
        progress += LiftMath.progressPerTick(speed);
        if (progress < TechCoreConfig.WINCH_WORK_PER_BLOCK) {
            return;
        }
        progress = 0;
        attempt(world, pos, facing, sign);
    }

    /** Ein Block Seil: planen, prüfen (Endanschlag, Weg) und ausführen. */
    private void attempt(Level world, BlockPos pos, Direction facing, int sign) {
        RopeLift.WorldField field = new RopeLift.WorldField(world, facing);
        LiftCore.Move move = LiftCore.plan(field, pos, facing, sign, TechCoreConfig.ROPE_MAX_LENGTH,
                TechCoreConfig.MOVER_MAX_BLOCKS);
        if (move.hook != null) {
            limit = LimitGate.refresh(limit, RopeLift.stopNear(world, move.hook));
            if (!LimitGate.allows(limit, sign)) {
                status = LiftStatus.LIMIT;
                return;
            }
        }
        if (!move.planned()) {
            status = LiftCore.statusOf(move.outcome);
            return;
        }
        if (!LiftCore.execute(field, move)) {
            status = LiftStatus.BLOCKED;
            return;
        }
        length += sign;
        blocks = move.blocks;
        boolean atStop = RopeLift.stopNear(world, move.newHook());
        limit = LimitGate.afterMove(atStop, sign);
        status = atStop ? LiftStatus.LIMIT : (sign < 0 ? LiftStatus.UP : LiftStatus.DOWN);
        setChanged();
    }

    /** Wenn die Winde mit ihrem Block weiterwandert (Laufwagen), übernimmt der neue alle Werte. */
    @Override
    public void takeOver(MovableData from) {
        if (from instanceof WinchBlockEntity other) {
            this.status = other.status;
            this.infoStatus = other.infoStatus;
            this.length = other.length;
            this.blocks = other.blocks;
            this.demand = other.demand;
            this.progress = other.progress;
            this.limit = other.limit;
            this.hookFound = other.hookFound;
            this.speed = other.speed;
            this.direction = other.direction;
            this.jammed = other.jammed;
            this.overloaded = other.overloaded;
            this.lastUpdate = other.lastUpdate;
            setChanged();
        }
    }

    // ---------- Speichern und Laden ----------

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Fortschritt", progress);
        view.putInt("Sperre", limit);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        progress = Math.max(0, view.getIntOr("Fortschritt", 0));
        limit = Integer.signum(view.getIntOr("Sperre", 0));
    }
}
