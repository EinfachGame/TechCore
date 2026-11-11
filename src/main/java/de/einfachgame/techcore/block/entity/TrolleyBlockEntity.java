package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.block.CraneArmBlock;
import de.einfachgame.techcore.block.TrolleyBlock;
import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.lift.LiftController;
import de.einfachgame.techcore.lift.LiftMath;
import de.einfachgame.techcore.lift.LiftMessages;
import de.einfachgame.techcore.lift.LiftStatus;
import de.einfachgame.techcore.lift.RopeLift;
import de.einfachgame.techcore.lift.StopList;
import de.einfachgame.techcore.mover.MovableBlock;
import de.einfachgame.techcore.mover.MovableData;
import de.einfachgame.techcore.mover.StructureMover;
import de.einfachgame.techcore.mover.StructurePlan;
import de.einfachgame.techcore.registry.ModLifts;
import de.einfachgame.techcore.screen.LiftScreenHandler;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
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
 * Die Steuerung des Laufwagens. Der Wagen hängt unter einem Kranarm (einer Reihe aus Kranarm-Stücken) und fährt
 * Block für Block an ihm entlang. Alles, was über bewegliche Blöcke mit ihm verbunden ist (Winde, Seil, Haken, Last),
 * fährt mit. Jeder bewegte Block kostet Energie. Die Haltepunkte sind feste Stellen am Arm. Am Ende des Arms oder an
 * einem Endanschlag hält der Wagen an. Zu viele Blöcke, ein Hindernis oder Strommangel werden angezeigt.
 *
 * <p>Die Stelle des Wagens wird als Koordinate entlang der Achse des Arms geführt. Die Oberfläche zeigt sie als
 * Stelle am Arm (0 = erstes Stück).
 */
public class TrolleyBlockEntity extends BlockEntity
        implements MenuProvider, EnergyConsumer, MovableData, LiftScreenHandler.Target {

    private final EnergyBuffer energy = new EnergyBuffer(TechCoreConfig.TROLLEY_CAPACITY);
    private final EnergyMeter usedMeter = new EnergyMeter();
    private final LiftController controller = new LiftController();

    private int status = LiftStatus.IDLE;
    private int infoStatus = LiftStatus.IDLE;
    private int blocks = 0;
    private boolean armFound = false;
    /** Koordinate des Wagens entlang der Achse des Arms. */
    private int coord = 0;
    private int armMin = 0;
    private int armMax = 0;
    /** Ordinal der Richtung "vor" (zu größeren Koordinaten) oder -1, wenn es keinen Arm gibt. */
    private int forwardOrdinal = -1;
    private int cooldown = 0;
    private boolean lastPowered = false;

    private final ContainerData properties = new ContainerData() {
        @Override
        public int get(int index) {
            if (index >= LiftScreenHandler.P_STOP0 && index < LiftScreenHandler.P_STOP0 + StopList.MAX) {
                return relative(controller.stops().get(index - LiftScreenHandler.P_STOP0));
            }
            return switch (index) {
                case LiftScreenHandler.P_KIND -> 1;
                case LiftScreenHandler.P_STATUS -> status;
                case LiftScreenHandler.P_BLOCKS -> blocks;
                case LiftScreenHandler.P_POSITION -> armFound ? coord - armMin : 0;
                case LiftScreenHandler.P_RANGE -> armFound ? armMax - armMin : 0;
                case LiftScreenHandler.P_ENERGY -> energy.getAmount();
                case LiftScreenHandler.P_CAPACITY -> energy.getCapacity();
                case LiftScreenHandler.P_COMMAND -> controller.command();
                case LiftScreenHandler.P_TARGET -> relative(controller.target());
                case LiftScreenHandler.P_LOAD_MAX -> TechCoreConfig.TROLLEY_MAX_BLOCKS;
                case LiftScreenHandler.P_DIRECTION -> forwardOrdinal;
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

    public TrolleyBlockEntity(BlockPos pos, BlockState state) {
        super(ModLifts.TROLLEY_ENTITY, pos, state);
    }

    // ---------- Der Kranarm ----------

    /** Achse des Kranarms direkt über dem Wagen oder null, wenn dort kein Armstück liegt. */
    private static Direction.Axis armAxis(Level world, BlockPos pos) {
        BlockPos above = pos.above();
        if (!RopeLift.isChunkLoaded(world, above)) {
            return null;
        }
        BlockState state = world.getBlockState(above);
        return state.getBlock() instanceof CraneArmBlock ? state.getValue(BlockStateProperties.HORIZONTAL_AXIS) : null;
    }

    /** Liegt "steps" Zellen weiter entlang der Achse ein Armstück mit derselben Achse über dem Wagen? */
    private static boolean armAt(Level world, BlockPos pos, Direction.Axis axis, int steps) {
        BlockPos above = pos.relative(forward(axis), steps).above();
        if (!RopeLift.isChunkLoaded(world, above)) {
            return false;
        }
        BlockState state = world.getBlockState(above);
        return state.getBlock() instanceof CraneArmBlock && state.getValue(BlockStateProperties.HORIZONTAL_AXIS) == axis;
    }

    /** "Vor" ist zu größeren Koordinaten: bei der Achse X nach Osten, bei Z nach Süden. */
    private static Direction forward(Direction.Axis axis) {
        return axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
    }

    private static int coordOf(Direction.Axis axis, BlockPos pos) {
        return axis == Direction.Axis.X ? pos.getX() : pos.getZ();
    }

    /**
     * Sucht den Arm über dem Wagen und merkt sich Achse, Stelle des Wagens sowie erstes und letztes Stück.
     * Gibt die Achse zurück oder null, wenn kein Arm da ist.
     */
    private Direction.Axis scanArm(Level world, BlockPos pos) {
        Direction.Axis axis = armAxis(world, pos);
        if (axis == null) {
            armFound = false;
            forwardOrdinal = -1;
            return null;
        }
        armFound = true;
        final int here = coordOf(axis, pos);
        coord = here;
        armMin = LiftMath.armStart(c -> armAt(world, pos, axis, c - here), here,
                TechCoreConfig.CRANE_ARM_MAX_LENGTH);
        armMax = LiftMath.armEnd(c -> armAt(world, pos, axis, c - here), here,
                TechCoreConfig.CRANE_ARM_MAX_LENGTH);
        forwardOrdinal = forward(axis).ordinal();
        return axis;
    }

    /** Eine Koordinate als Stelle am Arm (0 = erstes Stück) oder -1, wenn es sie nicht gibt oder sie außerhalb liegt. */
    private int relative(int value) {
        if (value == StopList.NONE || !armFound || value < armMin || value > armMax) {
            return -1;
        }
        return value - armMin;
    }

    // ---------- Bedienung ----------

    /** Eine Taste der Oberfläche (siehe LiftController.BUTTON_*). Läuft nur auf dem Server. */
    @Override
    public void handleButton(Player player, int id) {
        if (level == null || level.isClientSide()) {
            return;
        }
        Direction.Axis axis = scanArm(level, worldPosition);
        boolean needsArm = id != LiftController.BUTTON_STOP && id != LiftController.BUTTON_CLEAR;
        if (needsArm && axis == null) {
            LiftMessages.say(player, "no_arm");
            status = LiftStatus.NO_ARM;
            return;
        }
        LiftController.Result result = controller.handleButton(id, coord);
        cooldown = 0;
        LiftMessages.report(player, result, armFound ? coord - armMin + 1 : 0);
        if (!controller.isActive()) {
            status = idleStatus();
        }
        setChanged();
    }

    // ---------- Betrieb ----------

    /** Wird jeden Tick auf dem Server aufgerufen. */
    public static void tick(Level world, BlockPos pos, BlockState state, TrolleyBlockEntity be) {
        be.run(world, pos);
    }

    private void run(Level world, BlockPos pos) {
        // Ein Redstone-Signal (Flanke) schickt den Wagen zum nächsten Haltepunkt.
        boolean powered = world.hasNeighborSignal(pos);
        if (powered && !lastPowered && scanArm(world, pos) != null) {
            controller.callNextStop(coord);
            cooldown = 0;
        }
        if (powered != lastPowered) {
            lastPowered = powered;
            setChanged();
        }

        if (!controller.isActive()) {
            if ((world.getGameTime() + pos.getX() + pos.getZ()) % 20 == 0) {
                refreshInfo(world, pos);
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
        cooldown = TechCoreConfig.TROLLEY_STEP_TICKS;
        usedMeter.record(0);
        step(world, pos);
    }

    /** Untersucht Arm und Last (nur zum Anzeigen) und frischt die Sperre am Endanschlag auf. */
    private void refreshInfo(Level world, BlockPos pos) {
        Direction.Axis axis = scanArm(world, pos);
        if (axis == null) {
            blocks = 0;
            infoStatus = LiftStatus.NO_ARM;
            return;
        }
        StructurePlan.Plan plan = plan(world, pos, forward(axis));
        blocks = plan.positions().size();
        infoStatus = switch (plan.status()) {
            case TOO_BIG -> LiftStatus.TOO_BIG;
            case CONFLICT -> LiftStatus.CONFLICT;
            case UNLOADED -> LiftStatus.UNLOADED;
            default -> LiftStatus.IDLE;
        };
        controller.mayMove(1, RopeLift.stopNear(world, pos));
    }

    /** Der Zustand, wenn gerade kein Befehl läuft. */
    private int idleStatus() {
        if (!armFound) {
            return LiftStatus.NO_ARM;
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

    /** Der Plan für den Wagen samt allem, was an ihm hängt. */
    private StructurePlan.Plan plan(Level world, BlockPos pos, Direction dir) {
        return StructurePlan.plan(pos, dir, TechCoreConfig.MOVER_MAX_BLOCKS,
                p -> world.getBlockState(p).getBlock() instanceof MovableBlock,
                p -> world.getBlockState(p).isAir() && !world.isOutsideBuildHeight(p)
                        && world.getWorldBorder().isWithinBounds(p),
                p -> RopeLift.isChunkLoaded(world, p),
                p -> world.getBlockState(p).getBlock() instanceof TrolleyBlock);
    }

    /** Ein Schritt (ein Block am Arm entlang). */
    private void step(Level world, BlockPos pos) {
        Direction.Axis axis = scanArm(world, pos);
        if (axis == null) {
            controller.stop();
            status = LiftStatus.NO_ARM;
            setChanged();
            return;
        }

        int sign = controller.direction(coord);
        if (sign == 0) {
            status = idleStatus();
            setChanged();
            return;
        }
        Direction dir = sign > 0 ? forward(axis) : forward(axis).getOpposite();

        // Ende des Arms: Das nächste Armstück fehlt.
        if (!armAt(world, pos, axis, sign)) {
            controller.stop();
            status = LiftStatus.END;
            setChanged();
            return;
        }
        // Endanschlag
        if (!controller.mayMove(sign, RopeLift.stopNear(world, pos))) {
            controller.stop();
            status = LiftStatus.LIMIT;
            setChanged();
            return;
        }

        StructurePlan.Plan plan = plan(world, pos, dir);
        blocks = plan.positions().size();
        switch (plan.status()) {
            case OK -> {
                // weiter
            }
            case TOO_BIG -> {
                controller.stop();
                status = LiftStatus.TOO_BIG;
                setChanged();
                return;
            }
            case CONFLICT -> {
                controller.stop();
                status = LiftStatus.CONFLICT;
                setChanged();
                return;
            }
            case BLOCKED -> {
                status = LiftStatus.BLOCKED; // wartet und versucht es beim nächsten Schritt erneut
                return;
            }
            case UNLOADED -> {
                status = LiftStatus.UNLOADED;
                return;
            }
        }
        if (blocks > TechCoreConfig.TROLLEY_MAX_BLOCKS) {
            controller.stop();
            status = LiftStatus.OVERLOAD;
            setChanged();
            return;
        }

        int cost = LiftMath.energyCost(blocks, TechCoreConfig.TROLLEY_ENERGY_PER_BLOCK);
        if (energy.getAmount() < cost) {
            status = LiftStatus.NO_POWER;
            return;
        }
        List<Entity> riders = StructureMover.collectRiders(world, plan.order());
        if (StructureMover.blockedByLiving(world, plan, dir, riders)
                || !StructureMover.apply(world, plan.order(), dir, riders)) {
            status = LiftStatus.BLOCKED;
            return;
        }

        // Der Wagen steht jetzt an der neuen Stelle und hat seine Werte übernommen.
        BlockPos next = pos.relative(dir);
        if (world.getBlockEntity(next) instanceof TrolleyBlockEntity moved) {
            moved.energy.extract(cost);
            moved.usedMeter.record(cost);
            moved.blocks = blocks;
            moved.coord = coord + sign;
            boolean hitEnd = moved.controller.afterMove(sign, moved.coord, RopeLift.stopNear(world, next));
            if (hitEnd) {
                moved.status = LiftStatus.LIMIT;
            } else if (moved.controller.arrived()) {
                moved.status = LiftStatus.ARRIVED;
            } else {
                moved.status = sign > 0 ? LiftStatus.FORWARD : LiftStatus.BACKWARD;
            }
            moved.cooldown = TechCoreConfig.TROLLEY_STEP_TICKS;
            moved.setChanged();
        }
    }

    /** Der neue Wagen übernimmt alle Einstellungen, Haltepunkte und den Energiespeicher des alten. */
    @Override
    public void takeOver(MovableData from) {
        if (from instanceof TrolleyBlockEntity other) {
            this.controller.copyFrom(other.controller);
            this.status = other.status;
            this.infoStatus = other.infoStatus;
            this.blocks = other.blocks;
            this.armFound = other.armFound;
            this.coord = other.coord;
            this.armMin = other.armMin;
            this.armMax = other.armMax;
            this.forwardOrdinal = other.forwardOrdinal;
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
        return Component.translatable("block.techcore.trolley");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new LiftScreenHandler(syncId, playerInventory, properties,
                ContainerLevelAccess.create(level, worldPosition), this);
    }
}
