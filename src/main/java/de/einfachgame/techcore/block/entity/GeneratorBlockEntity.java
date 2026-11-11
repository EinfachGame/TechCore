package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.mover.MovableData;
import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.energy.EnergyNetwork;
import de.einfachgame.techcore.energy.EnergyProducer;
import de.einfachgame.techcore.registry.ModBlockEntities;
import de.einfachgame.techcore.screen.GeneratorScreenHandler;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class GeneratorBlockEntity extends BlockEntity
        implements Container, MenuProvider, EnergyProducer, MovableData {

    public static final int FUEL_SLOT = 0;

    public static final int STATUS_NO_FUEL = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_PAUSED = 2;

    /** Anzahl der Zahlen, die zum Bildschirm übertragen werden. */
    public static final int PROPERTY_COUNT = 5;

    private final NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
    private final EnergyBuffer energy = new EnergyBuffer(TechCoreConfig.GENERATOR_CAPACITY);
    private final EnergyMeter producedMeter = new EnergyMeter();
    private int burnTime = 0;
    private int burnTotal = 0;
    private int status = STATUS_NO_FUEL;

    /** Zahlen für die Anzeige: 0 Energie, 1 Kapazität, 2 Brennzeit, 3 Brennzeit gesamt, 4 Status. */
    private final ContainerData properties = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> energy.getAmount();
                case 1 -> energy.getCapacity();
                case 2 -> burnTime;
                case 3 -> burnTotal;
                case 4 -> status;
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

    public GeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GENERATOR, pos, state);
    }

    public static boolean isFuel(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(Items.COAL) || stack.is(Items.CHARCOAL));
    }

    /** Wird jeden Tick auf dem Server aufgerufen. */
    public static void tick(Level world, BlockPos pos, BlockState state, GeneratorBlockEntity be) {
        boolean changed = false;
        int perTick = TechCoreConfig.GENERATOR_ENERGY_PER_TICK;

        // 1) Energie über Kabel an Maschinen abgeben (schafft wieder Platz im Speicher).
        int before = be.energy.getAmount();
        EnergyNetwork.pushFrom(world, pos, be.energy, TechCoreConfig.CABLE_TRANSFER_PER_TICK);
        if (be.energy.getAmount() != before) {
            changed = true;
        }

        // 2) Neuen Brennstoff nur verbrauchen, wenn der Speicher Platz für die Energie hat.
        if (be.burnTime <= 0 && be.energy.getFreeSpace() >= perTick) {
            ItemStack fuel = be.items.get(FUEL_SLOT);
            if (isFuel(fuel)) {
                fuel.shrink(1);
                if (fuel.isEmpty()) {
                    be.items.set(FUEL_SLOT, ItemStack.EMPTY);
                }
                be.burnTime = TechCoreConfig.BURN_TICKS_PER_FUEL;
                be.burnTotal = TechCoreConfig.BURN_TICKS_PER_FUEL;
                changed = true;
            }
        }

        // 3) Energie entsteht nur, solange wirklich Brennstoff brennt.
        int produced = 0;
        if (be.burnTime > 0 && be.energy.getFreeSpace() >= perTick) {
            be.energy.insert(perTick);
            produced = perTick;
            be.burnTime--;
            changed = true;
        }
        be.producedMeter.record(produced);

        // 4) Status für die Anzeige. "Pausiert" nur, wenn eine Sekunde lang nichts erzeugt wurde.
        int newStatus;
        if (be.burnTime > 0) {
            newStatus = be.producedMeter.getPerSecond() > 0 ? STATUS_RUNNING : STATUS_PAUSED;
        } else if (isFuel(be.items.get(FUEL_SLOT))) {
            newStatus = STATUS_PAUSED;
        } else {
            newStatus = STATUS_NO_FUEL;
        }
        be.status = newStatus;

        if (changed) {
            be.setChanged();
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
        ContainerHelper.saveAllItems(view, items);
        view.putInt("Energie", energy.getAmount());
        view.putInt("Brennzeit", burnTime);
        view.putInt("BrennzeitGesamt", burnTotal);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        for (int i = 0; i < items.size(); i++) {
            items.set(i, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(view, items);
        energy.setAmount(view.getIntOr("Energie", 0));
        burnTime = Math.max(0, view.getIntOr("Brennzeit", 0));
        burnTotal = Math.max(0, view.getIntOr("BrennzeitGesamt", 0));
    }

    /** Beim Abbauen fallen die Gegenstände im Generator heraus. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        if (level != null && !level.isClientSide()) {
            Containers.dropContents(level, pos, this);
        }
    }

    // ---------- Inventar (ein Platz für Brennstoff) ----------

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.get(FUEL_SLOT).isEmpty();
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
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == FUEL_SLOT && isFuel(stack);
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
        return Component.translatable("block.techcore.generator");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new GeneratorScreenHandler(syncId, playerInventory, this, properties);
    }

    /** Fährt mit (Bohrvortrieb): Brennstoff, Brennzeit und Energie wandern mit, das alte Lager ist danach leer. */
    @Override
    public void takeOver(MovableData from) {
        if (from instanceof GeneratorBlockEntity other) {
            for (int i = 0; i < items.size(); i++) {
                items.set(i, other.items.get(i));
                other.items.set(i, ItemStack.EMPTY);
            }
            this.burnTime = other.burnTime;
            this.burnTotal = other.burnTotal;
            other.burnTime = 0;
            this.energy.setAmount(other.energy.getAmount());
            other.energy.setAmount(0);
            setChanged();
        }
    }
}
