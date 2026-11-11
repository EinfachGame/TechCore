package de.einfachgame.techcore.crafting;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Ein Maschinen-Rezept: "inputCount" Gegenstände rein, "outputCount" Gegenstände raus. */
public record MachineRecipe(int inputCount, Item output, int outputCount) {

    public ItemStack createOutput() {
        return new ItemStack(output, outputCount);
    }
}
