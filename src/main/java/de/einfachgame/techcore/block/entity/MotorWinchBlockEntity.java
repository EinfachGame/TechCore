package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.lift.LiftController;
import de.einfachgame.techcore.lift.LiftCore;
import de.einfachgame.techcore.lift.LiftMath;
import de.einfachgame.techcore.lift.LiftMessages;
import de.einfachgame.techcore.lift.LiftStatus;
import de.einfachgame.techcore.lift.RopeLift;
import de.einfachgame.techcore.lift.RopeScan;
import de.einfachgame.techcore.lift.StopList;
import de.einfachgame.techcore.mover.MovableData;
import de.einfachgame.techcore.registry.ModLifts;
import de.einfachgame.techcore.screen.LiftScreenHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Die Steuerung der Motorwinde. Sie arbeitet elektrisch: Jeder bewegte Block kostet Energie
 * (Kabelnetz oder eigener Speicher). Befehle kommen von der Oberfläche: Heben, Senken, Stopp und
 * Fahrt zu einem von vier gespeicherten Haltepunkten. Ein Redstone-Signal oder ein Rechtsklick auf den Haken
 * ruft den Aufzug zum nächsten Haltepunkt (hin und her). Endanschläge, zu große Last, Hindernisse und
 * Strommangel werden erkannt und angezeigt. Alle paar Ticks geht die Last einen Block weiter.
 */
public class MotorWinchBlockEntity extends BlockEntity
        implements MenuProvider, EnergyConsumer, MovableData, LiftScreenHandler.Target {

    private final EnergyBuffer energy = new EnergyBuffer(TechCoreConfig.MOTOR_WINCH_CAPACITY);
    private final EnergyMeter usedMeter = new EnergyMeter();
    private final LiftController controller = new LiftController();

    private int status = LiftStatus.IDLE;
    private int infoStatus = LiftStatus.IDLE;
    private int length = 0;
    private int blocks = 0;
    private boolean hookFound = false;
    private int cooldown = 0;
    private boolean lastPowered = false;

    private final ContainerData properties = new ContainerData() {
        @Override
        public int get(int index) {
            if (index >= LiftScreenHandler.P_STOP0 && index < LiftScreenHandler.P_STOP0 + StopList.MAX) {
                int value = controller.stops().get(index - LiftScreenHandler.P_STOP0);
                return value == StopList.NONE ? -1 : value;
            }
            return switch (index) {
                case LiftScreenHandler.P_KIND -> 0;
                case LiftScreenHandler.P_STATUS -> status;
                case LiftScreenHandler.P_BLOCKS -> blocks;
                case LiftScreenHandler.P_POSITION -> length;
                case LiftScreenHandler.P_RANGE -> TechCoreConfig.ROPE_MAX_LENGTH;
                case LiftScreenHandler.P_ENERGY -> energy.getAmount();
                case LiftScreenHandler.P_CAPACITY -> energy.getCapacity();
                case LiftScreenHandler.P_COMMAND -> controller.command();
                case LiftScreenHandler.P_TARGET -> controller.target() == StopList.NONE ? -1 : controller.target();
                case LiftScreenHandler.P_LOAD_MAX -> TechCoreConfig.MOTOR_WINCH_MAX_BLOCKS;
                case LiftScreenHandler.P_DIRECTION -> getBlockState().getValue(BlockStateProperties.FACING).ordinal();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // Wird nur auf dem Client benutzt. Der Server bestimmt alle Werte selbst.
        }

        @Override
        public int getCount() {
            return LiftScreenHandler.PROPERTY_COUNT;
        }
    };

    public MotorWinchBlockEntity(BlockPos pos, BlockState state) {
        super(ModLifts.MOTOR_WINCH_ENTITY, pos, state);
    }

    // ---------- Bedienung ----------

    /** Eine Taste der Oberfläche (siehe LiftController.BUTTON_*). Läuft nur auf dem Server. */
    @Override
    public void handleButton(Player player, int id) {
        if (level == null || level.isClientSide()) {
            return;
        }
        refreshInfo(level, worldPosition, getBlockState().getValue(BlockStateProperties.FACING));
        boolean needsHook = id != LiftController.BUTTON_STOP && id != LiftController.BUTTON_CLEAR;
        if (needsHook && !hookFound) {
            LiftMessages.say(player, "no_hook");
            status = idleStatus();
            return;
        }
        LiftController.Result result = controller.handleButton(id, length);
        cooldown = 0;
        LiftMessages.report(player, result, length);
        if (!controller.isActive()) {
            status = idleStatus();
        }
        setChanged();
    }

    /** Rechtsklick auf den Haken: Der Aufzug fährt zum nächsten Haltepunkt. */
    public void callFromHook(Player player) {
        if (level == null || level.isClientSide()) {
            return;
        }
        refreshInfo(level, worldPosition, getBlockState().getValue(BlockStateProperties.FACING));
        if (!hookFound) {
            LiftMessages.say(player, "no_hook");
            return;
        }
        LiftController.Result result = controller.callNextStop(length);
        cooldown = 0;
        if (result == LiftController.Result.DONE) {
            LiftMessages.say(player, "calling", stopNumber(controller.target()));
        } else {
            LiftMessages.report(player, result, length);
        }
        setChanged();
    }

    /** Die Nummer (1 bis 4) eines Haltepunkts, 0 wenn er nicht gespeichert ist. */
    private int stopNumber(int value) {
        for (int i = 0; i < StopList.MAX; i++) {
            if (controller.stops().get(i) == value) {
                return i + 1;
            }
        }
        return 0;
    }

    // ---------- Betrieb ----------

    /** Wird jeden Tick auf dem Server aufgerufen. */
    public static void tick(Level world, BlockPos pos, BlockState state, MotorWinchBlockEntity be) {
        be.run(world, pos, state);
    }

    private void run(Level world, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(BlockStateProperties.FACING);

        // Ein Redstone-Signal (Flanke) ruft den Aufzug zum nächsten Haltepunkt.
        boolean powered = world.hasNeighborSignal(pos);
        if (powered && !lastPowered) {
            refreshInfo(world, pos, facing);
            if (hookFound) {
                controller.callNextStop(length);
                cooldown = 0;
            }
        }
        if (powered != lastPowered) {
            lastPowered = powered;
            setChanged();
        }

        if (!controller.isActive()) {
            if ((world.getGameTime() + pos.getX() + pos.getZ()) % 20 == 0) {
                refreshInfo(world, pos, facing);
                status = idleStatus();
            }
            usedMeter.record(0);
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            usedMeter.record(0);
            return;
        }
        cooldown = TechCoreConfig.MOTOR_WINCH_STEP_TICKS;
        usedMeter.record(step(world, pos, facing));
    }

    /** Untersucht Seil und Last, füllt Lücken im Seil und frischt die Sperre am Endanschlag auf. */
    private void refreshInfo(Level world, BlockPos pos, Direction facing) {
        RopeLift.Info info = RopeLift.inspect(world, pos, facing);
        hookFound = info.hook();
        length = info.length();
        blocks = info.blocks();
        infoStatus = info.status();
        if (hookFound) {
            controller.mayMove(1, RopeLift.stopNear(world, info.hookPos()));
        }
    }

    /** Der Zustand, wenn gerade kein Befehl läuft. */
    private int idleStatus() {
        if (!hookFound) {
            return infoStatus == LiftStatus.UNLOADED ? LiftStatus.UNLOADED : LiftStatus.NO_HOOK;
        }
        if (infoStatus != LiftStatus.IDLE) {
            return infoStatus;
        }
        if (controller.arrived()) {
            return LiftStatus.ARRIVED;
        }
        if (controller.limit() != 0) {
            return LiftStatus.LIMIT;
        }
        return LiftStatus.IDLE;
    }

    /** Ein Schritt (ein Block Seil). Gibt die verbrauchte Energie zurück. */
    private int step(Level world, BlockPos pos, Direction facing) {
        RopeLift.WorldField field = new RopeLift.WorldField(world, facing);
        LiftCore.Probe probe = LiftCore.probe(field, pos, facing, TechCoreConfig.ROPE_MAX_LENGTH, true);
        if (probe.status() == RopeScan.Status.UNLOADED) {
            hookFound = false;
            status = LiftStatus.UNLOADED; // wartet, bis der Bereich geladen ist
            return 0;
        }
        if (probe.status() != RopeScan.Status.OK) {
            hookFound = false;
            controller.stop();
            status = LiftStatus.NO_HOOK;
            setChanged();
            return 0;
        }
        hookFound = true;
        length = probe.length();

        int sign = controller.direction(length);
        if (sign == 0) {
            status = idleStatus();
            setChanged();
            return 0;
        }
        if (!controller.mayMove(sign, RopeLift.stopNear(world, probe.hook()))) {
            controller.stop();
            status = LiftStatus.LIMIT;
            setChanged();
            return 0;
        }

        LiftCore.Move move = LiftCore.plan(field, pos, facing, sign, TechCoreConfig.ROPE_MAX_LENGTH,
                TechCoreConfig.MOVER_MAX_BLOCKS);
        if (move.hook != null) {
            blocks = move.blocks;
        }
        if (!move.planned()) {
            status = LiftCore.statusOf(move.outcome);
            switch (move.outcome) {
                case END, TOO_BIG, CONFLICT, NO_HOOK -> controller.stop(); // das muss der Spieler beheben
                default -> {
                    // BLOCKED oder UNLOADED: wartet und versucht es beim nächsten Schritt erneut
                }
            }
            setChanged();
            return 0;
        }
        if (move.blocks > TechCoreConfig.MOTOR_WINCH_MAX_BLOCKS) {
            controller.stop();
            status = LiftStatus.OVERLOAD;
            setChanged();
            return 0;
        }

        int cost = LiftMath.energyCost(move.blocks, TechCoreConfig.MOTOR_WINCH_ENERGY_PER_BLOCK);
        if (energy.getAmount() < cost) {
            status = LiftStatus.NO_POWER;
            return 0;
        }
        if (!LiftCore.execute(field, move)) {
            status = LiftStatus.BLOCKED;
            return 0;
        }

        energy.extract(cost);
        length += sign;
        boolean atStop = RopeLift.stopNear(world, move.newHook());
        boolean hitEnd = controller.afterMove(sign, length, atStop);
        if (hitEnd) {
            status = LiftStatus.LIMIT;
        } else if (controller.arrived()) {
            status = LiftStatus.ARRIVED;
        } else {
            status = sign < 0 ? LiftStatus.UP : LiftStatus.DOWN;
        }
        setChanged();
        return cost;
    }

    /** Wenn die Winde mit ihrem Block weiterwandert (Laufwagen), übernimmt der neue alle Werte samt Energie. */
    @Override
    public void takeOver(MovableData from) {
        if (from instanceof MotorWinchBlockEntity other) {
            this.controller.copyFrom(other.controller);
            this.status = other.status;
            this.infoStatus = other.infoStatus;
            this.length = other.length;
            this.blocks = other.blocks;
            this.hookFound = other.hookFound;
            this.cooldown = other.cooldown;
            this.lastPowered = other.lastPowered;
            this.energy.setAmount(other.energy.getAmount());
            other.energy.setAmount(0); // die Energie wandert mit, sie wird nicht verdoppelt
            setChanged();
        }
    }

    // ---------- Energie ----------

    @Override
    public EnergyBuffer getEnergyBuffer() {
        return energy;
    }

    @Override
    public int getUsedPerSecond() {
        return usedMeter.getPerSecond();
    }

    @Override
    public boolean isStarved() {
        return controller.isActive() && status == LiftStatus.NO_POWER;
    }

    // ---------- Speichern und Laden ----------

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Energie", energy.getAmount());
        view.putInt("Befehl", controller.command());
        view.putInt("Ziel", controller.target());
        view.putInt("Pendel", controller.pingDirection());
        view.putInt("Sperre", controller.limit());
        for (int i = 0; i < StopList.MAX; i++) {
            view.putInt("Halt" + i, controller.stops().get(i));
        }
        view.putInt("Signal", lastPowered ? 1 : 0);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        energy.setAmount(view.getIntOr("Energie", 0));
        controller.restore(view.getIntOr("Befehl", LiftController.CMD_IDLE),
                view.getIntOr("Ziel", StopList.NONE),
                view.getIntOr("Pendel", 1),
                view.getIntOr("Sperre", 0));
        controller.stops().clear();
        for (int i = 0; i < StopList.MAX; i++) {
            controller.stops().setRaw(i, view.getIntOr("Halt" + i, StopList.NONE));
        }
        controller.stops().sort();
        lastPowered = view.getIntOr("Signal", 0) == 1;
    }

    // ---------- Oberfläche ----------

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.techcore.motor_winch");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new LiftScreenHandler(syncId, playerInventory, properties,
                ContainerLevelAccess.create(level, worldPosition), this);
    }
}
