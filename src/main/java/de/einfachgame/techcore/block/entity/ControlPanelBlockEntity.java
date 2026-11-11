package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyNetwork;
import de.einfachgame.techcore.energy.EnergyProducer;
import de.einfachgame.techcore.registry.ModBlockEntities;
import de.einfachgame.techcore.screen.ControlPanelScreenHandler;
import net.minecraft.core.BlockPos;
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

/**
 * Das Kontrollpult schaut regelmäßig ins Energienetz und zeigt die wichtigsten
 * Zahlen an. Es speichert selbst nichts und verändert nichts im Netz.
 */
public class ControlPanelBlockEntity extends BlockEntity implements MenuProvider {

    public static final int STATUS_NOTHING = 0;
    public static final int STATUS_OK = 1;
    public static final int STATUS_NO_POWER = 2;
    public static final int STATUS_NO_GENERATOR = 3;

    /** Anzahl der Zahlen, die zum Bildschirm übertragen werden. */
    public static final int PROPERTY_COUNT = 7;

    /** Zahlen werden zum Bildschirm als 16-Bit-Wert übertragen, deshalb dieser Höchstwert. */
    private static final int MAX_SYNC_VALUE = 32767;

    private int scanCooldown = 0;
    private int produced = 0;
    private int used = 0;
    private int generators = 0;
    private int machines = 0;
    private int status = STATUS_NOTHING;
    private int stored = 0;
    private int capacity = 0;

    /** Zahlen für die Anzeige: 0 erzeugt, 1 verbraucht, 2 Generatoren, 3 Maschinen, 4 Status, 5 gespeichert, 6 Kapazität. */
    private final ContainerData properties = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> produced;
                case 1 -> used;
                case 2 -> generators;
                case 3 -> machines;
                case 4 -> status;
                case 5 -> stored;
                case 6 -> capacity;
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

    public ControlPanelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CONTROL_PANEL, pos, state);
    }

    /** Wird jeden Tick auf dem Server aufgerufen, untersucht das Netz aber nur alle paar Ticks. */
    public static void tick(Level world, BlockPos pos, BlockState state, ControlPanelBlockEntity be) {
        be.scanCooldown--;
        if (be.scanCooldown > 0) {
            return;
        }
        be.scanCooldown = TechCoreConfig.PANEL_SCAN_INTERVAL_TICKS;
        be.refresh(world, pos);
    }

    private void refresh(Level world, BlockPos pos) {
        EnergyNetwork.Scan scan = EnergyNetwork.scan(world, pos);

        long producedSum = 0;
        long usedSum = 0;
        long storedSum = 0;
        long capacitySum = 0;
        int starved = 0;

        for (EnergyProducer producer : scan.producers()) {
            producedSum += producer.getProducedPerSecond();
            storedSum += producer.getEnergyBuffer().getAmount();
            capacitySum += producer.getEnergyBuffer().getCapacity();
        }
        for (EnergyConsumer consumer : scan.consumers()) {
            usedSum += consumer.getUsedPerSecond();
            storedSum += consumer.getEnergyBuffer().getAmount();
            capacitySum += consumer.getEnergyBuffer().getCapacity();
            if (consumer.isStarved()) {
                starved++;
            }
        }

        generators = scan.producers().size();
        machines = scan.consumers().size();
        produced = clamp(producedSum);
        used = clamp(usedSum);
        stored = clamp(storedSum);
        capacity = clamp(capacitySum);

        if (generators + machines == 0) {
            status = STATUS_NOTHING;
        } else if (starved > 0) {
            status = STATUS_NO_POWER;
        } else if (generators == 0) {
            status = STATUS_NO_GENERATOR;
        } else {
            status = STATUS_OK;
        }
    }

    private static int clamp(long value) {
        return (int) Math.min(value, MAX_SYNC_VALUE);
    }

    // ---------- Oberfläche ----------

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.techcore.control_panel");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        ContainerLevelAccess context = level == null
                ? ContainerLevelAccess.NULL
                : ContainerLevelAccess.create(level, getBlockPos());
        return new ControlPanelScreenHandler(syncId, playerInventory, properties, context);
    }
}
