package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyMeter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Gemeinsame Grundlage für Maschinen mit Plätzen und Strombedarf (Sortiermaschine,
 * Elektroofen, Kompressor): Energiespeicher, Plätze, Fortschritt, Status, Speichern und Laden.
 * Die eigentliche Arbeit steht in work() der jeweiligen Maschine.
 */
public abstract class PoweredMachineBlockEntity extends BlockEntity
        implements Container, MenuProvider, EnergyConsumer {

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_POWER = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_DONE = 4;
    public static final int STATUS_NO_FILTER = 5;

    /** Zahlen für die Anzeige: 0 Energie, 1 Kapazität, 2 Fortschritt, 3 Fortschritt Ziel, 4 Status, 5 Verbrauch. */
    public static final int PROPERTY_COUNT = 6;

    protected final NonNullList<ItemStack> items;
    protected final EnergyBuffer energy;
    protected final EnergyMeter usedMeter = new EnergyMeter();
    protected final ContainerData properties;
    protected int progress = 0;
    protected int progressMax;
    protected int status = STATUS_IDLE;
    protected int usedNow = 0;

    protected PoweredMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
                                        int slots, int capacity, int progressMax) {
        super(type, pos, state);
        this.items = NonNullList.withSize(slots, ItemStack.EMPTY);
        this.energy = new EnergyBuffer(capacity);
        this.progressMax = progressMax;
        this.properties = new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> energy.getAmount();
                    case 1 -> energy.getCapacity();
                    case 2 -> progress;
                    case 3 -> PoweredMachineBlockEntity.this.progressMax;
                    case 4 -> status;
                    case 5 -> usedNow;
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
    }

    /** Wird jeden Tick auf dem Server aufgerufen. */
    public static void tickMachine(Level world, BlockPos pos, BlockState state, PoweredMachineBlockEntity be) {
        be.usedNow = 0;
        boolean changed = be.work();
        be.usedMeter.record(be.usedNow);
        if (changed) {
            be.setChanged();
        }
    }

    /** Ein Arbeitsschritt der Maschine. Gibt true zurück, wenn sich etwas geändert hat (zum Speichern). */
    protected abstract boolean work();

    /** Erzeugt die Oberfläche dieser Maschine. */
    protected abstract AbstractContainerMenu createHandler(int syncId, Inventory playerInventory);

    /** Entnimmt Energie für diesen Tick. Gibt false zurück, wenn nicht genug da ist. */
    protected boolean useEnergy(int amount) {
        if (energy.getAmount() < amount) {
            return false;
        }
        energy.extract(amount);
        usedNow = amount;
        return true;
    }

    /** Setzt den Fortschritt auf 0. Gibt true zurück, wenn er vorher nicht 0 war. */
    protected boolean resetProgress() {
        if (progress == 0) {
            return false;
        }
        progress = 0;
        return true;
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
        return status == STATUS_NO_POWER;
    }

    // ---------- Speichern und Laden ----------

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        ContainerHelper.saveAllItems(view, items);
        view.putInt("Energie", energy.getAmount());
        view.putInt("Fortschritt", progress);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        for (int i = 0; i < items.size(); i++) {
            items.set(i, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(view, items);
        energy.setAmount(view.getIntOr("Energie", 0));
        progress = Math.max(0, view.getIntOr("Fortschritt", 0));
    }

    /** Beim Abbauen fallen alle Gegenstände aus der Maschine heraus. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        if (level != null && !level.isClientSide()) {
            Containers.dropContents(level, pos, this);
        }
    }

    // ---------- Inventar ----------

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack result = ContainerHelper.removeItem(items, slot, amount);
        if (!result.isEmpty()) {
            setChanged();
        }
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        stack.limitSize(Math.min(stack.getMaxStackSize(), getMaxStackSize()));
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    // ---------- Oberfläche ----------

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return createHandler(syncId, playerInventory);
    }
}
