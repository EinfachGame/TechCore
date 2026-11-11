package de.einfachgame.techcore.crafting;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Rezepte des Elektroofens. Regel: 1 Gegenstand rein, 1 Gegenstand raus, ohne Verdopplung. */
public final class FurnaceRecipes {

    private FurnaceRecipes() {
    }

    private static final Map<Item, MachineRecipe> RECIPES = new HashMap<>();
    private static final MachineRecipe LOG_TO_CHARCOAL = new MachineRecipe(1, Items.CHARCOAL, 1);

    static {
        add(Items.SAND, Items.GLASS);
        add(Items.RED_SAND, Items.GLASS);
        add(Items.COBBLESTONE, Items.STONE);
        add(Items.STONE, Items.SMOOTH_STONE);
        add(Items.CLAY_BALL, Items.BRICK);
        add(Items.CLAY, Items.TERRACOTTA);
        add(Items.NETHERRACK, Items.NETHER_BRICK);
    }

    /** Weitere Rezepte (z. B. aus anderen Teilen von TechCore) eintragen. */
    public static void register(Item input, Item output) {
        add(input, output);
    }

    private static void add(Item input, Item output) {
        RECIPES.put(input, new MachineRecipe(1, output, 1));
    }

    /** Gibt das Rezept für diesen Gegenstand zurück, oder null, wenn es keins gibt. */
    public static MachineRecipe find(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.is(ItemTags.LOGS_THAT_BURN)) {
            return LOG_TO_CHARCOAL;
        }
        return RECIPES.get(stack.getItem());
    }
}
