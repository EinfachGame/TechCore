package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.crafting.MachineRecipe;
import de.einfachgame.techcore.crafting.RecipeBook;
import de.einfachgame.techcore.mechanical.MechanicalConsumer;
import de.einfachgame.techcore.screen.RecipeMachineScreenHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Gemeinsame Grundlage der mechanischen Rezeptmaschinen (Presse, Säge, Mühle). Jede Maschine hat einen Eingabe-
 * und einen Ausgabeplatz und arbeitet nur, solange das Antriebsnetz genug Drehzahl liefert. Die Arbeit geht
 * schneller, je höher die Drehzahl ist. Trichter und Förderbänder dürfen nur in den Eingabeplatz legen und nur
 * aus dem Ausgabeplatz nehmen, damit nichts verloren geht oder doppelt entsteht.
 *
 * <p>Die Zahlen für die Oberfläche (PropertyDelegate) und die Zustände sind dieselben wie beim Mechanischen
 * Zerkleinerer. So passt die gleiche Oberfläche für alle vier Maschinen.
 */
public abstract class MechanicalRecipeMachineBlockEntity extends BlockEntity
        implements WorldlyContainer, MenuProvider, MechanicalConsumer {

    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_DRIVE = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_DONE = 4;
    public static final int STATUS_OVERLOADED = 5;
    public static final int STATUS_JAMMED = 6;
    public static final int STATUS_TOO_SLOW = 7;
    /** Im Eingabeplatz liegt das richtige Material, aber noch zu wenig davon. */
    public static final int STATUS_NEED_MORE = 8;

    /** Zahlen für die Anzeige: 0 Drehzahl, 1 Mindestdrehzahl, 2 Fortschritt, 3 Fortschritt Ziel, 4 Status, 5 Leistungsbedarf. */
    public static final int PROPERTY_COUNT = 6;

    private static final int[] ALL_SLOTS = {INPUT_SLOT, OUTPUT_SLOT};

    /** Die festen Eigenschaften einer Maschinenart. */
    public record Spec(String nameKey, RecipeBook recipes, int demand, int minSpeed, int work) {
    }

    private final Spec spec;
    private final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    private int progress = 0;
    private int status = STATUS_IDLE;
    private int demand = 0;
    private double speed = 0.0;
    private boolean jammed = false;
    private boolean overloaded = false;
    private long lastUpdate = Long.MIN_VALUE / 2;

    private final ContainerData properties = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> (int) Math.round(speed);
                case 1 -> spec.minSpeed();
                case 2 -> progress;
                case 3 -> spec.work();
                case 4 -> status;
                case 5 -> demand;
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

    protected MechanicalRecipeMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, Spec spec) {
        super(type, pos, state);
        this.spec = spec;
    }

    /** Der Menütyp der Maschine (jede Maschine hat ihren eigenen, damit die Oberfläche richtig zugeordnet wird). */
    protected abstract MenuType<RecipeMachineScreenHandler> menuType();

    // ---------- Meldung des Antriebsnetzes ----------

    @Override
    public int getDemand() {
        return demand;
    }

    @Override
    public void onNetworkUpdate(long time, double newSpeed, int direction, boolean isJammed, boolean isOverloaded) {
        this.speed = newSpeed;
        this.jammed = isJammed;
        this.overloaded = isOverloaded;
        this.lastUpdate = time;
    }

    /** Wird jeden Tick auf dem Server aufgerufen. */
    public static void tick(Level world, BlockPos pos, BlockState state, MechanicalRecipeMachineBlockEntity be) {
        if (be.work(world)) {
            be.setChanged();
        }
    }

    private boolean work(Level world) {
        boolean changed = false;
        ItemStack input = items.get(INPUT_SLOT);
        MachineRecipe recipe = spec.recipes().find(input);

        if (recipe == null) {
            demand = 0;
            if (progress != 0) {
                progress = 0;
                changed = true;
            }
            status = items.get(OUTPUT_SLOT).isEmpty() ? STATUS_IDLE : STATUS_DONE;
        } else if (input.getCount() < recipe.inputCount()) {
            demand = 0; // zu wenig Material: die Maschine wartet auf mehr
            if (progress != 0) {
                progress = 0;
                changed = true;
            }
            status = STATUS_NEED_MORE;
        } else if (!canOutput(recipe)) {
            demand = 0; // Ausgabe voll: die Maschine will gerade nichts arbeiten
            status = STATUS_OUTPUT_FULL;
        } else {
            demand = spec.demand();
            boolean alive = world.getGameTime() - lastUpdate <= 3L * TechCoreConfig.MECH_UPDATE_INTERVAL_TICKS;
            if (!alive) {
                status = STATUS_NO_DRIVE;
            } else if (jammed) {
                status = STATUS_JAMMED;
            } else if (overloaded) {
                status = STATUS_OVERLOADED;
            } else if (speed <= 0.01) {
                status = STATUS_NO_DRIVE;
            } else if (speed < spec.minSpeed()) {
                status = STATUS_TOO_SLOW;
            } else {
                status = STATUS_RUNNING;
                progress += (int) (speed * 10 / TechCoreConfig.MACHINE_REF_SPEED);
                changed = true;
                if (progress >= spec.work()) {
                    craft(recipe);
                    progress = 0;
                }
            }
        }
        return changed;
    }

    /** Prüft, ob das Ergebnis in den Ausgabeplatz passt. */
    private boolean canOutput(MachineRecipe recipe) {
        ItemStack out = items.get(OUTPUT_SLOT);
        if (out.isEmpty()) {
            return true;
        }
        ItemStack result = recipe.createOutput();
        return ItemStack.isSameItemSameComponents(out, result)
                && out.getCount() + result.getCount() <= out.getMaxStackSize();
    }

    /** Nimmt genau die Eingabemenge des Rezepts und legt genau das Ergebnis ab. */
    private void craft(MachineRecipe recipe) {
        ItemStack result = recipe.createOutput();
        ItemStack out = items.get(OUTPUT_SLOT);
        if (out.isEmpty()) {
            items.set(OUTPUT_SLOT, result);
        } else {
            out.grow(result.getCount());
        }
        ItemStack input = items.get(INPUT_SLOT);
        input.shrink(recipe.inputCount());
        if (input.isEmpty()) {
            items.set(INPUT_SLOT, ItemStack.EMPTY);
        }
    }

    // ---------- Speichern und Laden ----------

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        ContainerHelper.saveAllItems(view, items);
        view.putInt("Fortschritt", progress);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        for (int i = 0; i < items.size(); i++) {
            items.set(i, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(view, items);
        progress = Math.max(0, view.getIntOr("Fortschritt", 0));
    }

    /** Beim Abbauen fallen die Gegenstände heraus. */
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

    /** In den Eingabeplatz darf nur Material mit Rezept, in den Ausgabeplatz darf nichts von außen. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == INPUT_SLOT && spec.recipes().find(stack) != null;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    // ---------- Trichter und Förderbänder ----------

    @Override
    public int[] getSlotsForFace(Direction side) {
        return ALL_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return slot == OUTPUT_SLOT;
    }

    // ---------- Oberfläche ----------

    @Override
    public Component getDisplayName() {
        return Component.translatable(spec.nameKey());
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new RecipeMachineScreenHandler(menuType(), syncId, playerInventory, this, properties, spec.recipes());
    }
}
