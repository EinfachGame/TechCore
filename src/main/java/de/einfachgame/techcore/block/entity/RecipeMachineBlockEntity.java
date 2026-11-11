package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.crafting.MachineRecipe;
import de.einfachgame.techcore.crafting.RecipeBook;
import de.einfachgame.techcore.screen.RecipeMachineScreenHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Eine Maschine mit Eingabe und Ausgabe, die nach einem Rezeptbuch arbeitet
 * (Elektroofen, Kompressor). Regeln wie beim Crusher: ohne Strom stoppt sie,
 * bei vollem Ausgabeplatz wartet sie, nichts geht verloren.
 */
public abstract class RecipeMachineBlockEntity extends PoweredMachineBlockEntity {

    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;

    private final RecipeBook recipes;
    private final int energyPerTick;
    private MachineRecipe lastRecipe = null;

    protected RecipeMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
                                       int capacity, int processTicks, int energyPerTick, RecipeBook recipes) {
        super(type, pos, state, 2, capacity, processTicks);
        this.recipes = recipes;
        this.energyPerTick = energyPerTick;
    }

    /** Der Oberflächen-Typ dieser Maschine. */
    protected abstract MenuType<RecipeMachineScreenHandler> getMenuType();

    @Override
    protected boolean work() {
        boolean changed = false;

        ItemStack input = items.get(INPUT_SLOT);
        MachineRecipe recipe = recipes.find(input);
        if (recipe != null && input.getCount() < recipe.inputCount()) {
            recipe = null; // noch nicht genug Material
        }

        // Material entfernt oder anderes Material eingelegt: Fortschritt beginnt von vorn.
        if (recipe == null) {
            changed = resetProgress();
        } else if (lastRecipe != null && lastRecipe != recipe) {
            progress = 0;
            changed = true;
        }
        lastRecipe = recipe;

        if (recipe == null) {
            status = items.get(OUTPUT_SLOT).isEmpty() ? STATUS_IDLE : STATUS_DONE;
        } else if (!canOutput(recipe)) {
            status = STATUS_OUTPUT_FULL;
        } else if (useEnergy(energyPerTick)) {
            progress++;
            changed = true;
            status = STATUS_RUNNING;
            if (progress >= progressMax) {
                craft(recipe);
                progress = 0;
            }
        } else {
            status = STATUS_NO_POWER;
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

    /** Nimmt genau die Rezept-Menge Material und legt genau das Ergebnis ab. */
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

    /** In den Eingabeplatz darf nur, wofür es ein Rezept gibt. In den Ausgabeplatz darf nichts von außen. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == INPUT_SLOT && recipes.find(stack) != null;
    }

    @Override
    protected AbstractContainerMenu createHandler(int syncId, Inventory playerInventory) {
        return new RecipeMachineScreenHandler(getMenuType(), syncId, playerInventory, this, properties, recipes);
    }
}
