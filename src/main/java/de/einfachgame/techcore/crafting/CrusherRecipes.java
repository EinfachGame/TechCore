package de.einfachgame.techcore.crafting;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Alle Rezepte des Erz-Crushers an einer Stelle.
 * Regel: 1 Erz rein, 1 Barren raus. Es gibt keine Verdopplung.
 * Der Vorteil gegenüber dem Ofen: Der Crusher braucht Strom statt Brennstoff.
 */
public final class CrusherRecipes {

    private CrusherRecipes() {
    }

    /** Ein Rezept: 1 Erz rein, "outputCount" Gegenstände raus. */
    public record Recipe(Item input, Item output, int outputCount) {
        public ItemStack createOutput() {
            return new ItemStack(output, outputCount);
        }
    }

    private static final Map<Item, Recipe> RECIPES = new HashMap<>();

    static {
        // Eisen
        add(Items.IRON_ORE, Items.IRON_INGOT);
        add(Items.DEEPSLATE_IRON_ORE, Items.IRON_INGOT);
        add(Items.RAW_IRON, Items.IRON_INGOT);
        // Kupfer
        add(Items.COPPER_ORE, Items.COPPER_INGOT);
        add(Items.DEEPSLATE_COPPER_ORE, Items.COPPER_INGOT);
        add(Items.RAW_COPPER, Items.COPPER_INGOT);
        // Gold
        add(Items.GOLD_ORE, Items.GOLD_INGOT);
        add(Items.DEEPSLATE_GOLD_ORE, Items.GOLD_INGOT);
        add(Items.RAW_GOLD, Items.GOLD_INGOT);
    }

    private static void add(Item input, Item output) {
        RECIPES.put(input, new Recipe(input, output, 1));
    }

    /** Gibt das Rezept für diesen Gegenstand zurück, oder null, wenn es keins gibt. */
    public static Recipe find(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        return RECIPES.get(stack.getItem());
    }

    public static boolean isInput(ItemStack stack) {
        return find(stack) != null;
    }
}
