package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.block.AnchorBlock;
import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.mover.MovableBlock;
import de.einfachgame.techcore.mover.MovableData;
import de.einfachgame.techcore.mover.StructureMover;
import de.einfachgame.techcore.mover.StructurePlan;
import de.einfachgame.techcore.registry.ModMovers;
import de.einfachgame.techcore.screen.AnchorScreenHandler;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Die Steuerung des Bauwerksankers. Alle paar Ticks plant er einen Schritt (siehe StructurePlan),
 * prüft Energie und Weg und lässt das ganze Bauwerk einen Block weiterwandern (StructureMover).
 * Der Anker bewegt sich dabei selbst mit: Seine Einstellungen werden an den neuen Block übergeben.
 */
public class AnchorBlockEntity extends BlockEntity implements MenuProvider, EnergyConsumer, MovableData {

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_BLOCKED = 2;
    public static final int STATUS_TOO_BIG = 3;
    public static final int STATUS_UNLOADED = 4;
    public static final int STATUS_END = 5;
    public static final int STATUS_CONFLICT = 6;
    public static final int STATUS_NO_POWER = 7;

    public static final int MODE_ONCE = 0;
    public static final int MODE_PENDULUM = 1;

    /** Zahlen für die Anzeige: 0 Status, 1 Blöcke, 2 Strecke, 3 Schritt, 4 Richtung, 5 Modus, 6 läuft, 7 Energie, 8 Kapazität. */
    public static final int PROPERTY_COUNT = 9;

    private final EnergyBuffer energy = new EnergyBuffer(TechCoreConfig.MOVER_CAPACITY);
    private final EnergyMeter usedMeter = new EnergyMeter();
    private boolean running = false;
    private boolean lastPowered = false;
    private int distanceIndex = 1;
    private int mode = MODE_ONCE;
    private int progress = 0;
    private int cooldown = 0;
    private int status = STATUS_IDLE;
    private int blocks = 0;

    private final ContainerData properties = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> status;
                case 1 -> blocks;
                case 2 -> TechCoreConfig.MOVER_DISTANCES[distanceIndex];
                case 3 -> progress;
                case 4 -> getBlockState().getValue(BlockStateProperties.FACING).ordinal();
                case 5 -> mode;
                case 6 -> running ? 1 : 0;
                case 7 -> energy.getAmount();
                case 8 -> energy.getCapacity();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // Wird nur auf dem Client benutzt. Der Server bestimmt alle Werte selbst.
        }

        @Override
        public int getCount() {
            return PROPERTY_COUNT;
        }
    };

    public AnchorBlockEntity(BlockPos pos, BlockState state) {
        super(ModMovers.ANCHOR_ENTITY, pos, state);
    }

    // ---------- Bedienung (Tasten der Oberfläche) ----------

    /** 0 = Start oder Stopp, 1 = Richtung umkehren, 2 = Strecke wechseln, 3 = Modus wechseln. */
    public void handleButton(Player player, int id) {
        if (level == null || level.isClientSide()) {
            return;
        }
        switch (id) {
            case 0 -> {
                running = !running;
                if (running) {
                    status = STATUS_IDLE;
                    cooldown = 0;
                }
            }
            case 1 -> {
                if (!running) {
                    Direction facing = getBlockState().getValue(BlockStateProperties.FACING);
                    level.setBlockAndUpdate(worldPosition, getBlockState().setValue(BlockStateProperties.FACING, facing.getOpposite()));
                    progress = 0;
                }
            }
            case 2 -> distanceIndex = (distanceIndex + 1) % TechCoreConfig.MOVER_DISTANCES.length;
            case 3 -> mode = mode == MODE_ONCE ? MODE_PENDULUM : MODE_ONCE;
            default -> {
            }
        }
        setChanged();
    }

    // ---------- Bewegung ----------

    /** Wird jeden Tick auf dem Server aufgerufen. */
    public static void tick(Level world, BlockPos pos, BlockState state, AnchorBlockEntity be) {
        be.run(world, pos, state);
    }

    private void run(Level world, BlockPos pos, BlockState state) {
        // Redstone: Signal startet, Ende des Signals stoppt.
        boolean powered = world.hasNeighborSignal(pos);
        if (powered != lastPowered) {
            lastPowered = powered;
            running = powered;
            cooldown = 0;
            setChanged();
        }

        if (!running) {
            if (world.getGameTime() % 20 == 0) {
                StructurePlan.Plan plan = plan(world, pos, state.getValue(BlockStateProperties.FACING));
                blocks = plan.positions().size();
                status = plan.status() == StructurePlan.Status.OK ? STATUS_IDLE : statusOf(plan.status());
            }
            usedMeter.record(0);
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            usedMeter.record(0);
            return;
        }
        cooldown = TechCoreConfig.MOVER_STEP_TICKS;
        usedMeter.record(0);
        step(world, pos, state);
    }

    private void step(Level world, BlockPos pos, BlockState state) {
        Direction dir = state.getValue(BlockStateProperties.FACING);
        int distance = TechCoreConfig.MOVER_DISTANCES[distanceIndex];

        // Ende der Strecke: stehen bleiben oder umkehren.
        if (progress >= distance) {
            if (mode == MODE_PENDULUM) {
                dir = dir.getOpposite();
                progress = 0;
                world.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.FACING, dir));
            } else {
                running = false;
                status = STATUS_END;
                setChanged();
                return;
            }
        }

        StructurePlan.Plan plan = plan(world, pos, dir);
        blocks = plan.positions().size();
        if (plan.status() != StructurePlan.Status.OK) {
            status = statusOf(plan.status());
            if (plan.status() == StructurePlan.Status.TOO_BIG || plan.status() == StructurePlan.Status.CONFLICT) {
                running = false; // diese Fehler muss der Spieler beheben
            }
            return; // Weg versperrt oder Bereich nicht geladen: wartet und versucht es später erneut
        }

        int cost = Math.max(1, blocks * TechCoreConfig.MOVER_ENERGY_PER_BLOCK);
        if (energy.getAmount() < cost) {
            status = STATUS_NO_POWER;
            return;
        }
        List<Entity> riders = StructureMover.collectRiders(world, plan.order());
        if (StructureMover.blockedByLiving(world, plan, dir, riders)
                || !StructureMover.apply(world, plan.order(), dir, riders)) {
            status = STATUS_BLOCKED;
            return;
        }

        // Der Anker steht jetzt an der neuen Stelle und hat seine Einstellungen übernommen.
        if (world.getBlockEntity(pos.relative(dir)) instanceof AnchorBlockEntity moved) {
            moved.energy.extract(cost);
            moved.usedMeter.record(cost);
            moved.progress += 1;
            moved.status = STATUS_RUNNING;
            moved.blocks = blocks;
            moved.cooldown = TechCoreConfig.MOVER_STEP_TICKS;
            moved.setChanged();
        }
    }

    private StructurePlan.Plan plan(Level world, BlockPos pos, Direction dir) {
        return StructurePlan.plan(pos, dir, TechCoreConfig.MOVER_MAX_BLOCKS,
                p -> world.getBlockState(p).getBlock() instanceof MovableBlock,
                p -> world.getBlockState(p).isAir() && !world.isOutsideBuildHeight(p)
                        && world.getWorldBorder().isWithinBounds(p),
                p -> world.getChunkSource().hasChunk(p.getX() >> 4, p.getZ() >> 4),
                p -> world.getBlockState(p).getBlock() instanceof AnchorBlock);
    }

    private static int statusOf(StructurePlan.Status plan) {
        return switch (plan) {
            case OK -> STATUS_RUNNING;
            case TOO_BIG -> STATUS_TOO_BIG;
            case BLOCKED -> STATUS_BLOCKED;
            case UNLOADED -> STATUS_UNLOADED;
            case CONFLICT -> STATUS_CONFLICT;
        };
    }

    /** Der neue Anker übernimmt alle Einstellungen und den Energiespeicher des alten. */
    @Override
    public void takeOver(MovableData from) {
        if (from instanceof AnchorBlockEntity other) {
            this.running = other.running;
            this.lastPowered = other.lastPowered;
            this.distanceIndex = other.distanceIndex;
            this.mode = other.mode;
            this.progress = other.progress;
            this.cooldown = other.cooldown;
            this.status = other.status;
            this.blocks = other.blocks;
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
        return running && status == STATUS_NO_POWER;
    }

    // ---------- Speichern und Laden ----------

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Energie", energy.getAmount());
        view.putInt("Laeuft", running ? 1 : 0);
        view.putInt("Strecke", distanceIndex);
        view.putInt("Modus", mode);
        view.putInt("Schritt", progress);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        energy.setAmount(view.getIntOr("Energie", 0));
        running = view.getIntOr("Laeuft", 0) == 1;
        distanceIndex = Math.max(0, Math.min(TechCoreConfig.MOVER_DISTANCES.length - 1, view.getIntOr("Strecke", 1)));
        mode = view.getIntOr("Modus", MODE_ONCE) == MODE_PENDULUM ? MODE_PENDULUM : MODE_ONCE;
        progress = Math.max(0, view.getIntOr("Schritt", 0));
    }

    // ---------- Oberfläche ----------

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.techcore.anchor");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new AnchorScreenHandler(syncId, playerInventory, properties,
                net.minecraft.world.inventory.ContainerLevelAccess.create(level, worldPosition), this);
    }
}
