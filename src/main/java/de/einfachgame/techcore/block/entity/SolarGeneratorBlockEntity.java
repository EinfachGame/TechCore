package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.group.BlockGroup;
import de.einfachgame.techcore.mover.MovableData;
import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.energy.EnergyNetwork;
import de.einfachgame.techcore.energy.EnergyProducer;
import de.einfachgame.techcore.registry.ModExtras;
import de.einfachgame.techcore.screen.InfoScreenHandler;

/** Der Solargenerator erzeugt nur bei Tag, freiem Himmel und ohne Regen Energie. */
/*
 * Solarfeld: Solargeneratoren, die sich berühren, gehören zusammen. Der Anführer verteilt die Energie gleichmäßig
 * auf alle, so fließt der Strom des ganzen Feldes über die Platten ab, die ein Kabel haben (nur eine braucht eins).
 * Jedes Menü zeigt die Leistung des ganzen Feldes.
 */
public class SolarGeneratorBlockEntity extends BlockEntity
        implements MenuProvider, EnergyProducer, MovableData {

    public static final int STATUS_NIGHT = 0;
    public static final int STATUS_SUN = 1;
    public static final int STATUS_RAIN = 2;
    public static final int STATUS_BLOCKED = 3;
    public static final int STATUS_FULL = 4;

    /** Zahlen für die Anzeige: 0 Energie, 1 Kapazität, 2 Status, 3 erzeugt pro Sekunde. */
    /** 0 Energie, 1 Kapazität, 2 Status, 3 erzeugt pro Sekunde, 4 Platten im Feld, 5 Feld erzeugt pro Sekunde. */
    public static final int PROPERTY_COUNT = 6;

    private final EnergyBuffer energy = new EnergyBuffer(TechCoreConfig.SOLAR_CAPACITY);
    private final EnergyMeter producedMeter = new EnergyMeter();
    private int status = STATUS_NIGHT;
    private int groupCount = 1;
    private int groupProduced = 0;

    private final ContainerData properties = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> energy.getAmount();
                case 1 -> energy.getCapacity();
                case 2 -> status;
                case 3 -> producedMeter.getPerSecond();
                case 4 -> groupCount;
                case 5 -> groupProduced;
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

    public SolarGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModExtras.SOLAR_GENERATOR_ENTITY, pos, state);
    }

    /** Wird jeden Tick auf dem Server aufgerufen. */
    public static void tick(Level world, BlockPos pos, BlockState state, SolarGeneratorBlockEntity be) {
        int before = be.energy.getAmount();
        EnergyNetwork.pushFrom(world, pos, be.energy, TechCoreConfig.CABLE_TRANSFER_PER_TICK);

        int perTick = TechCoreConfig.SOLAR_ENERGY_PER_TICK;
        int produced = 0;
        int newStatus;
        if (!world.isBrightOutside()) {
            newStatus = STATUS_NIGHT;
        } else if (world.isRaining()) {
            newStatus = STATUS_RAIN;
        } else if (!world.canSeeSky(pos.above())) {
            newStatus = STATUS_BLOCKED;
        } else if (be.energy.getFreeSpace() < perTick) {
            // Speicher voll. Nur "pausiert" anzeigen, wenn wirklich eine Sekunde lang nichts erzeugt wurde.
            newStatus = be.producedMeter.getPerSecond() > 0 ? STATUS_SUN : STATUS_FULL;
        } else {
            be.energy.insert(perTick);
            produced = perTick;
            newStatus = STATUS_SUN;
        }
        be.producedMeter.record(produced);
        be.status = newStatus;

        if (be.energy.getAmount() != before) {
            be.setChanged();
        }

        if ((world.getGameTime() + pos.asLong()) % 10 == 0) {
            be.refreshGroup(world, pos);
        }
    }

    /** Feld neu bestimmen, Summen merken, als Anführer die Energie gleichmäßig verteilen. */
    private void refreshGroup(Level world, BlockPos pos) {
        List<BlockPos> group = BlockGroup.collect(world, pos,
                (p, s) -> world.getBlockEntity(p) instanceof SolarGeneratorBlockEntity);
        List<SolarGeneratorBlockEntity> members = new ArrayList<>();
        int total = 0;
        int produced = 0;
        for (BlockPos p : group) {
            if (world.getBlockEntity(p) instanceof SolarGeneratorBlockEntity member) {
                members.add(member);
                total += member.energy.getAmount();
                produced += member.producedMeter.getPerSecond();
            }
        }
        groupCount = members.size();
        groupProduced = produced;
        if (members.size() > 1 && BlockGroup.isLeader(pos, group)) {
            int share = total / members.size();
            int rest = total - share * members.size();
            for (SolarGeneratorBlockEntity member : members) {
                int wanted = share + (rest > 0 ? 1 : 0);
                if (rest > 0) {
                    rest--;
                }
                if (member.energy.getAmount() != wanted) {
                    member.energy.setAmount(wanted);
                    member.setChanged();
                }
            }
        }
    }

    /** Fährt mit (zum Beispiel auf einem Bohrvortrieb): Die Energie wandert mit, sie wird nicht verdoppelt. */
    @Override
    public void takeOver(MovableData from) {
        if (from instanceof SolarGeneratorBlockEntity other) {
            this.energy.setAmount(other.energy.getAmount());
            other.energy.setAmount(0);
            setChanged();
        }
    }

    // ---------- Energie ----------

    @Override
    public EnergyBuffer getEnergyBuffer() {
        return energy;
    }

    @Override
    public int getProducedPerSecond() {
        return producedMeter.getPerSecond();
    }

    // ---------- Speichern und Laden ----------

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Energie", energy.getAmount());
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        energy.setAmount(view.getIntOr("Energie", 0));
    }

    // ---------- Oberfläche ----------

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.techcore.solar_generator");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new InfoScreenHandler(ModExtras.SOLAR_MENU, syncId, playerInventory, properties,
                InfoScreenHandler.contextFor(this), ModExtras.SOLAR_GENERATOR);
    }
}
