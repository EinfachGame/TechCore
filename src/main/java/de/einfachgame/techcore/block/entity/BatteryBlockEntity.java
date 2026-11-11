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
import de.einfachgame.techcore.energy.EnergyStorageDevice;
import de.einfachgame.techcore.registry.ModExtras;
import de.einfachgame.techcore.screen.InfoScreenHandler;

/**
 * Der Akku nimmt Energie von Generatoren auf und gibt sie an Maschinen ab.
 * Er gibt nie Energie über das Netz an einen anderen Akku weiter.
 *
 * Akku-Gruppe: Akkus, die sich berühren, gehören zusammen. Der Anführer der Gruppe verteilt die Energie
 * gleichmäßig auf alle (nichts geht verloren, nichts kommt dazu), und jedes Menü zeigt die Summe der Gruppe.
 */
public class BatteryBlockEntity extends BlockEntity
        implements MenuProvider, EnergyStorageDevice, MovableData {

    public static final int STATUS_EMPTY = 0;
    public static final int STATUS_CHARGING = 1;
    public static final int STATUS_DISCHARGING = 2;
    public static final int STATUS_READY = 3;
    public static final int STATUS_FULL = 4;

    /**
     * Zahlen für die Anzeige: 0 Energie, 1 Kapazität, 2 Status, 3 lädt pro Sekunde, 4 gibt ab pro Sekunde,
     * 5 Anzahl Akkus in der Gruppe, 6+7 Energie der Gruppe, 8+9 Kapazität der Gruppe (je in zwei Teilen).
     */
    public static final int PROPERTY_COUNT = 10;

    private final EnergyBuffer energy = new EnergyBuffer(TechCoreConfig.BATTERY_CAPACITY);
    private final EnergyMeter inMeter = new EnergyMeter();
    private final EnergyMeter outMeter = new EnergyMeter();
    private int lastAmount = 0;
    private int status = STATUS_EMPTY;
    private int groupCount = 1;
    private int groupEnergy = 0;
    private int groupCapacity = TechCoreConfig.BATTERY_CAPACITY;

    private final ContainerData properties = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> energy.getAmount();
                case 1 -> energy.getCapacity();
                case 2 -> status;
                case 3 -> inMeter.getPerSecond();
                case 4 -> outMeter.getPerSecond();
                case 5 -> groupCount;
                case 6 -> BlockGroup.low(groupEnergy);
                case 7 -> BlockGroup.high(groupEnergy);
                case 8 -> BlockGroup.low(groupCapacity);
                case 9 -> BlockGroup.high(groupCapacity);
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

    public BatteryBlockEntity(BlockPos pos, BlockState state) {
        super(ModExtras.BATTERY_ENTITY, pos, state);
    }

    /** Wird jeden Tick auf dem Server aufgerufen. */
    public static void tick(Level world, BlockPos pos, BlockState state, BatteryBlockEntity be) {
        // Was andere seit dem letzten Tick eingefüllt haben:
        int incoming = Math.max(0, be.energy.getAmount() - be.lastAmount);

        // Energie an Maschinen abgeben (aber nie an andere Akkus):
        int before = be.energy.getAmount();
        EnergyNetwork.pushFrom(world, pos, be.energy, TechCoreConfig.BATTERY_TRANSFER_PER_TICK, false);
        int out = before - be.energy.getAmount();

        be.lastAmount = be.energy.getAmount();
        be.inMeter.record(incoming);
        be.outMeter.record(out);

        int amount = be.energy.getAmount();
        int in = be.inMeter.getPerSecond();
        int outPerSecond = be.outMeter.getPerSecond();
        if (amount <= 0) {
            be.status = STATUS_EMPTY;
        } else if (amount >= be.energy.getCapacity()) {
            be.status = STATUS_FULL;
        } else if (in > outPerSecond) {
            be.status = STATUS_CHARGING;
        } else if (outPerSecond > 0) {
            be.status = STATUS_DISCHARGING;
        } else {
            be.status = STATUS_READY;
        }

        if (incoming > 0 || out > 0) {
            be.setChanged();
        }

        if ((world.getGameTime() + pos.asLong()) % 10 == 0) {
            be.refreshGroup(world, pos);
        }
    }

    /** Gruppe neu bestimmen, Summen für die Anzeige merken, als Anführer die Energie gleichmäßig verteilen. */
    private void refreshGroup(Level world, BlockPos pos) {
        List<BlockPos> group = BlockGroup.collect(world, pos,
                (p, s) -> world.getBlockEntity(p) instanceof BatteryBlockEntity);
        List<BatteryBlockEntity> members = new ArrayList<>();
        int total = 0;
        int capacity = 0;
        for (BlockPos p : group) {
            if (world.getBlockEntity(p) instanceof BatteryBlockEntity member) {
                members.add(member);
                total += member.energy.getAmount();
                capacity += member.energy.getCapacity();
            }
        }
        groupCount = members.size();
        groupEnergy = total;
        groupCapacity = capacity;

        if (members.size() > 1 && BlockGroup.isLeader(pos, group)) {
            int share = total / members.size();
            int rest = total - share * members.size();
            for (BatteryBlockEntity member : members) {
                int wanted = share + (rest > 0 ? 1 : 0);
                if (rest > 0) {
                    rest--;
                }
                int delta = wanted - member.energy.getAmount();
                if (delta != 0) {
                    member.energy.setAmount(wanted);
                    member.lastAmount += delta; // Umverteilen zählt nicht als Laden oder Abgeben
                    member.setChanged();
                }
            }
        }
    }

    /** Der Akku fährt mit (zum Beispiel auf einem Bohrvortrieb): Die Energie wandert mit, sie wird nicht verdoppelt. */
    @Override
    public void takeOver(MovableData from) {
        if (from instanceof BatteryBlockEntity other) {
            this.energy.setAmount(other.energy.getAmount());
            this.lastAmount = this.energy.getAmount();
            other.energy.setAmount(0);
            setChanged();
        }
    }

    /** Wie viel Energie in der letzten Sekunde hinein- und herausgeflossen ist. */
    public int getFlowPerSecond() {
        return inMeter.getPerSecond() + outMeter.getPerSecond();
    }

    @Override
    public EnergyBuffer getEnergyBuffer() {
        return energy;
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
        lastAmount = energy.getAmount();
    }

    // ---------- Oberfläche ----------

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.techcore.battery");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new InfoScreenHandler(ModExtras.BATTERY_MENU, syncId, playerInventory, properties,
                InfoScreenHandler.contextFor(this), ModExtras.BATTERY);
    }
}
