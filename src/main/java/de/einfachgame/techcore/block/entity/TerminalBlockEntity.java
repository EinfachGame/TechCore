package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyNetwork;
import de.einfachgame.techcore.energy.EnergyProducer;
import de.einfachgame.techcore.registry.ModExtras;
import de.einfachgame.techcore.screen.InfoScreenHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Das Kontrollterminal zeigt jede angeschlossene Maschine einzeln mit ihrem Zustand.
 * Es speichert nichts und verändert nichts im Netz.
 */
public class TerminalBlockEntity extends BlockEntity implements MenuProvider {

    /** Wie viele Maschinen in der Liste angezeigt werden. */
    public static final int ROWS = 5;

    /** Zahlen für die Anzeige: 0 Status, 1 Generatoren, 2 Maschinen, danach je Zeile: Art und Zustand. */
    public static final int PROPERTY_COUNT = 3 + ROWS * 2;

    public static final int STATUS_NOTHING = 0;
    public static final int STATUS_OK = 1;
    public static final int STATUS_NO_POWER = 2;
    public static final int STATUS_NO_GENERATOR = 3;

    public static final int KIND_UNKNOWN = 0;
    public static final int KIND_GENERATOR = 1;
    public static final int KIND_SOLAR = 2;
    public static final int KIND_BATTERY = 3;
    public static final int KIND_CRUSHER = 4;
    public static final int KIND_SORTER = 5;
    public static final int KIND_FURNACE = 6;
    public static final int KIND_COMPRESSOR = 7;
    public static final int KIND_MOTOR = 8;
    public static final int KIND_DRIVE_RAIL = 9;
    public static final int KIND_ANCHOR = 10;
    public static final int KIND_MOTOR_WINCH = 11;
    public static final int KIND_TROLLEY = 12;

    public static final int STATE_READY = 0;
    public static final int STATE_ACTIVE = 1;
    public static final int STATE_NO_POWER = 2;

    private final int[] values = new int[PROPERTY_COUNT];
    private int scanCooldown = 0;

    private final ContainerData properties = new ContainerData() {
        @Override
        public int get(int index) {
            return values[index];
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

    public TerminalBlockEntity(BlockPos pos, BlockState state) {
        super(ModExtras.TERMINAL_ENTITY, pos, state);
    }

    /** Wird jeden Tick auf dem Server aufgerufen, untersucht das Netz aber nur alle paar Ticks. */
    public static void tick(Level world, BlockPos pos, BlockState state, TerminalBlockEntity be) {
        be.scanCooldown--;
        if (be.scanCooldown > 0) {
            return;
        }
        be.scanCooldown = TechCoreConfig.TERMINAL_SCAN_INTERVAL_TICKS;
        be.refresh(world, pos);
    }

    private void refresh(Level world, BlockPos pos) {
        EnergyNetwork.Scan scan = EnergyNetwork.scan(world, pos);
        int[] fresh = new int[PROPERTY_COUNT];
        int row = 0;
        int starved = 0;

        for (EnergyProducer producer : scan.producers()) {
            if (row < ROWS) {
                fresh[3 + row * 2] = kindOf(producer);
                fresh[4 + row * 2] = producer.getProducedPerSecond() > 0 ? STATE_ACTIVE : STATE_READY;
                row++;
            }
        }
        for (EnergyConsumer consumer : scan.consumers()) {
            if (consumer.isStarved()) {
                starved++;
            }
            if (row < ROWS) {
                fresh[3 + row * 2] = kindOf(consumer);
                fresh[4 + row * 2] = consumer.isStarved() ? STATE_NO_POWER
                        : (isActive(consumer) ? STATE_ACTIVE : STATE_READY);
                row++;
            }
        }

        int generators = scan.producers().size();
        int machines = scan.consumers().size();
        fresh[1] = generators;
        fresh[2] = machines;
        if (generators + machines == 0) {
            fresh[0] = STATUS_NOTHING;
        } else if (starved > 0) {
            fresh[0] = STATUS_NO_POWER;
        } else if (generators == 0) {
            fresh[0] = STATUS_NO_GENERATOR;
        } else {
            fresh[0] = STATUS_OK;
        }
        System.arraycopy(fresh, 0, values, 0, PROPERTY_COUNT);
    }

    private static boolean isActive(EnergyConsumer consumer) {
        if (consumer instanceof BatteryBlockEntity battery) {
            return battery.getFlowPerSecond() > 0;
        }
        return consumer.getUsedPerSecond() > 0;
    }

    private static int kindOf(Object machine) {
        if (machine instanceof GeneratorBlockEntity) {
            return KIND_GENERATOR;
        }
        if (machine instanceof SolarGeneratorBlockEntity) {
            return KIND_SOLAR;
        }
        if (machine instanceof BatteryBlockEntity) {
            return KIND_BATTERY;
        }
        if (machine instanceof CrusherBlockEntity) {
            return KIND_CRUSHER;
        }
        if (machine instanceof SorterBlockEntity) {
            return KIND_SORTER;
        }
        if (machine instanceof ElectricFurnaceBlockEntity) {
            return KIND_FURNACE;
        }
        if (machine instanceof CompressorBlockEntity) {
            return KIND_COMPRESSOR;
        }
        if (machine instanceof MotorBlockEntity) {
            return KIND_MOTOR;
        }
        if (machine instanceof DriveRailBlockEntity) {
            return KIND_DRIVE_RAIL;
        }
        if (machine instanceof AnchorBlockEntity) {
            return KIND_ANCHOR;
        }
        if (machine instanceof MotorWinchBlockEntity) {
            return KIND_MOTOR_WINCH;
        }
        if (machine instanceof TrolleyBlockEntity) {
            return KIND_TROLLEY;
        }
        return KIND_UNKNOWN;
    }

    // ---------- Oberfläche ----------

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.techcore.terminal");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new InfoScreenHandler(ModExtras.TERMINAL_MENU, syncId, playerInventory, properties,
                InfoScreenHandler.contextFor(this), ModExtras.TERMINAL);
    }
}
