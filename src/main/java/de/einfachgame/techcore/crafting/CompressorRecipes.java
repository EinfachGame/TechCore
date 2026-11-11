package de.einfachgame.techcore.crafting;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Rezepte des Kompressors. Regel: 9 Barren (oder Stücke) werden zu 1 Block, genau wie beim Craften. */
public final class CompressorRecipes {

    private CompressorRecipes() {
    }

    private static final Map<Item, MachineRecipe> RECIPES = new HashMap<>();

    static {
        add(Items.IRON_INGOT, Items.IRON_BLOCK);
        add(Items.COPPER_INGOT, Items.COPPER_BLOCK.weathering().pick(net.minecraft.world.level.block.WeatheringCopper.WeatherState.UNAFFECTED));
        add(Items.GOLD_INGOT, Items.GOLD_BLOCK);
        add(Items.COAL, Items.COAL_BLOCK);
        add(Items.REDSTONE, Items.REDSTONE_BLOCK);
        add(Items.LAPIS_LAZULI, Items.LAPIS_BLOCK);
        add(Items.DIAMOND, Items.DIAMOND_BLOCK);
        add(Items.EMERALD, Items.EMERALD_BLOCK);
    }

    private static void add(Item input, Item output) {
        RECIPES.put(input, new MachineRecipe(9, output, 1));
    }

    /** Gibt das Rezept für diesen Gegenstand zurück, oder null, wenn es keins gibt. */
    public static MachineRecipe find(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        return RECIPES.get(stack.getItem());
    }
}
