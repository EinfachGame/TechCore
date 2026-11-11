package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.crafting.CrusherRecipes;
import de.einfachgame.techcore.crafting.MachineRecipe;
import de.einfachgame.techcore.crafting.RecipeBook;
import de.einfachgame.techcore.mechanical.MechanicalConsumer;
import de.einfachgame.techcore.registry.ModMechanics;
import de.einfachgame.techcore.screen.RecipeMachineScreenHandler;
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

/**
 * Der Mechanische Zerkleinerer. Er braucht Drehzahl und Leistung statt Strom. Die Arbeit geht schneller,
 * je höher die Drehzahl ist (Übersetzung durch Zahnräder). Ist das Antriebsnetz überlastet oder blockiert,
 * steht die Maschine und zeigt den Grund an. Es werden dieselben Rezepte wie beim Erzzerkleinerer benutzt.
 */
public class MechanicalCrusherBlockEntity extends BlockEntity
        implements Container, MenuProvider, MechanicalConsumer {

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

    /** Zahlen für die Anzeige: 0 Drehzahl, 1 Mindestdrehzahl, 2 Fortschritt, 3 Fortschritt Ziel, 4 Status, 5 Leistungsbedarf. */
    public static final int PROPERTY_COUNT = 6;

    /** Prüft nur, ob für einen Gegenstand ein Rezept existiert (für die Plätze der Oberfläche). */
    public static final RecipeBook INPUT_CHECK = stack -> {
        CrusherRecipes.Recipe recipe = CrusherRecipes.find(stack);
        return recipe == null ? null : new MachineRecipe(1, recipe.output(), recipe.outputCount());
    };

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
                case 1 -> TechCoreConfig.MECH_CRUSHER_MIN_SPEED;
                case 2 -> progress;
                case 3 -> TechCoreConfig.MECH_CRUSHER_WORK;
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

    public MechanicalCrusherBlockEntity(BlockPos pos, BlockState state) {
        super(ModMechanics.MECH_CRUSHER_ENTITY, pos, state);
    }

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
    public static void tick(Level world, BlockPos pos, BlockState state, MechanicalCrusherBlockEntity be) {
        if (be.work(world)) {
            be.setChanged();
        }
    }

    private boolean work(Level world) {
        boolean changed = false;
        CrusherRecipes.Recipe recipe = CrusherRecipes.find(items.get(INPUT_SLOT));

        if (recipe == null) {
            demand = 0;
            if (progress != 0) {
                progress = 0;
                changed = true;
            }
            status = items.get(OUTPUT_SLOT).isEmpty() ? STATUS_IDLE : STATUS_DONE;
        } else if (!canOutput(recipe)) {
            demand = 0; // Ausgabe voll: die Maschine will gerade nichts arbeiten
            status = STATUS_OUTPUT_FULL;
        } else {
            demand = TechCoreConfig.MECH_CRUSHER_DEMAND;
            boolean alive = world.getGameTime() - lastUpdate <= 3L * TechCoreConfig.MECH_UPDATE_INTERVAL_TICKS;
            if (!alive) {
                status = STATUS_NO_DRIVE;
            } else if (jammed) {
                status = STATUS_JAMMED;
            } else if (overloaded) {
                status = STATUS_OVERLOADED;
            } else if (speed <= 0.01) {
                status = STATUS_NO_DRIVE;
            } else if (speed < TechCoreConfig.MECH_CRUSHER_MIN_SPEED) {
                status = STATUS_TOO_SLOW;
            } else {
                status = STATUS_RUNNING;
                progress += (int) (speed * 10 / TechCoreConfig.MECH_CRUSHER_REF_SPEED);
                changed = true;
                if (progress >= TechCoreConfig.MECH_CRUSHER_WORK) {
                    craft(recipe);
                    progress = 0;
                }
            }
        }
        return changed;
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
        return Component.translatable("block.techcore.mechanical_crusher");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new RecipeMachineScreenHandler(ModMechanics.CRUSHER_MENU, syncId, playerInventory, this,
                properties, INPUT_CHECK);
    }
}
