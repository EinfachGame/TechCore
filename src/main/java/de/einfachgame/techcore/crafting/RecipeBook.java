package de.einfachgame.techcore.crafting;

import net.minecraft.world.item.ItemStack;

/** Ein Rezeptbuch: Für einen Gegenstand gibt es ein Rezept oder null. */
@FunctionalInterface
public interface RecipeBook {

    MachineRecipe find(ItemStack stack);
}
