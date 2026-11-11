package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.crafting.CrusherRecipes;
import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.registry.ModBlockEntities;
import de.einfachgame.techcore.screen.CrusherScreenHandler;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class CrusherBlockEntity extends BlockEntity
        implements Container, MenuProvider, EnergyConsumer {

    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_POWER = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_DONE = 4;

    /** Anzahl der Zahlen, die zum Bildschirm übertragen werden. */
    public static final int PROPERTY_COUNT = 6;

    private final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    private final EnergyBuffer energy = new EnergyBuffer(TechCoreConfig.CRUSHER_CAPACITY);
    private final EnergyMeter usedMeter = new EnergyMeter();
    private int progress = 0;
    private int status = STATUS_IDLE;
    private int usedNow = 0;
    private CrusherRecipes.Recipe lastRecipe = null;

    /** Zahlen für die Anzeige: 0 Energie, 1 Kapazität, 2 Fortschritt, 3 Fortschritt Ziel, 4 Status, 5 Verbrauch. */
    private final ContainerData properties = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> energy.getAmount();
                case 1 -> energy.getCapacity();
                case 2 -> progress;
                case 3 -> TechCoreConfig.CRUSHER_PROCESS_TICKS;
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

    public CrusherBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CRUSHER, pos, state);
    }

    /** Wird jeden Tick auf dem Server aufgerufen. */
    public static void tick(Level world, BlockPos pos, BlockState state, CrusherBlockEntity be) {
        boolean changed = false;
        int perTick = TechCoreConfig.CRUSHER_ENERGY_PER_TICK;

        ItemStack input = be.items.get(INPUT_SLOT);
        CrusherRecipes.Recipe recipe = CrusherRecipes.find(input);

        // Erz entfernt oder anderes Erz eingelegt: Fortschritt beginnt von vorn.
        if (recipe == null) {
            if (be.progress != 0) {
                be.progress = 0;
                changed = true;
            }
        } else if (be.lastRecipe != null && be.lastRecipe != recipe) {
            be.progress = 0;
            changed = true;
        }
        be.lastRecipe = recipe;

        int used = 0;
        int newStatus;
        if (recipe == null) {
            newStatus = be.items.get(OUTPUT_SLOT).isEmpty() ? STATUS_IDLE : STATUS_DONE;
        } else if (!be.canOutput(recipe)) {
            // Der Ausgabeplatz ist voll: Die Verarbeitung wartet, nichts geht verloren.
            newStatus = STATUS_OUTPUT_FULL;
        } else if (be.energy.getAmount() >= perTick) {
            be.energy.extract(perTick);
            used = perTick;
            be.progress++;
            changed = true;
            newStatus = STATUS_RUNNING;
            if (be.progress >= TechCoreConfig.CRUSHER_PROCESS_TICKS) {
                be.craft(recipe);
                be.progress = 0;
            }
        } else {
            // Ohne Strom stoppt die Verarbeitung, der Fortschritt bleibt erhalten.
            newStatus = STATUS_NO_POWER;
        }

        be.usedNow = used;
        be.usedMeter.record(used);
        be.status = newStatus;

        if (changed) {
            be.setChanged();
        }
    }

    /** Prüft, ob das Ergebnis in den Ausgabeplatz passt. */
    private boolean canOutput(CrusherRecipes.Recipe recipe) {
        ItemStack out = items.get(OUTPUT_SLOT);
        if (out.isEmpty()) {
            return true;
        }
        ItemStack result = recipe.createOutput();
        return ItemStack.isSameItemSameComponents(out, result)
                && out.getCount() + result.getCount() <= out.getMaxStackSize();
    }

    /** Nimmt genau 1 Erz und legt genau das Ergebnis ab. */
    private void craft(CrusherRecipes.Recipe recipe) {
        ItemStack result = recipe.createOutput();
        ItemStack out = items.get(OUTPUT_SLOT);
        if (out.isEmpty()) {
            items.set(OUTPUT_SLOT, result);
        } else {
            out.grow(result.getCount());
        }

        ItemStack input = items.get(INPUT_SLOT);
        input.shrink(1);
        if (input.isEmpty()) {
            items.set(INPUT_SLOT, ItemStack.EMPTY);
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

    /** Beim Abbauen fallen die Gegenstände im Crusher heraus. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        if (level != null && !level.isClientSide()) {
            Containers.dropContents(level, pos, this);
        }
    }

    // ---------- Inventar (Eingabe und Ausgabe) ----------

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.get(INPUT_SLOT).isEmpty() && items.get(OUTPUT_SLOT).isEmpty();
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

    /** In den Eingabeplatz darf nur Erz, in den Ausgabeplatz darf nichts von außen. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == INPUT_SLOT && CrusherRecipes.isInput(stack);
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
        return Component.translatable("block.techcore.crusher");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new CrusherScreenHandler(syncId, playerInventory, this, properties);
    }
}
