package de.einfachgame.techcore.factory;

import de.einfachgame.techcore.TechCore;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Rezepte mit mehreren Zutaten für Mischer und Montagemaschine. Zusammen mit Crusher, Ofen und Presse ergeben sie
 * Produktionsketten, z. B. Stahl: Eisen + Kohle (Mischer) -> Stahlmischung -> Ofen -> Stahlbarren -> Presse ->
 * Stahlblech -> Montage -> Maschinenteil -> Verpackung.
 */
public final class FactoryRecipes {

    private FactoryRecipes() {
    }

    /** Zutaten (Gegenstand -> Anzahl), Ergebnis, Anzahl, Strom je Durchgang. */
    public record Recipe(Map<Item, Integer> inputs, Item output, int count, int energy) {
        public ItemStack result() {
            return new ItemStack(output, count);
        }
    }

    public static final List<Recipe> MIXER = new ArrayList<>();
    public static final List<Recipe> ASSEMBLER = new ArrayList<>();

    private static Item item(String id) {
        Identifier key = id.contains(":") ? Identifier.tryParse(id) : Identifier.fromNamespaceAndPath("minecraft", id);
        Item it = key == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(key);
        if (it == Items.AIR) {
            TechCore.LOGGER.warn("TechCore: unbekannter Gegenstand in Fabrik-Rezept: {}", id);
        }
        return it;
    }

    /** add(liste, "ergebnis", anzahl, strom, "zutat", menge, "zutat", menge, ...) */
    private static void add(List<Recipe> list, String out, int count, int energy, Object... in) {
        Map<Item, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < in.length; i += 2) {
            Item it = item((String) in[i]);
            if (it == Items.AIR) {
                return;
            }
            map.merge(it, (Integer) in[i + 1], Integer::sum);
        }
        Item o = item(out);
        if (o != Items.AIR && !map.isEmpty()) {
            list.add(new Recipe(map, o, count, energy));
        }
    }

    /** Wird beim Start einmal aufgerufen (nachdem alle Gegenstände registriert sind). */
    public static void init() {
        // ---- Mischer
        add(MIXER, "techcore:steel_blend", 2, 120, "iron_ingot", 2, "coal", 1);
        add(MIXER, "techcore:steel_blend", 2, 120, "iron_ingot", 2, "charcoal", 1);
        add(MIXER, "techcore:bronze_blend", 4, 120, "copper_ingot", 3, "gold_nugget", 3);
        add(MIXER, "mud", 2, 40, "dirt", 2, "clay_ball", 1);
        add(MIXER, "packed_mud", 1, 40, "mud", 1, "wheat", 1);
        add(MIXER, "coarse_dirt", 4, 40, "dirt", 2, "gravel", 2);
        add(MIXER, "andesite", 2, 60, "cobblestone", 1, "diorite", 1);
        add(MIXER, "granite", 2, 60, "diorite", 1, "quartz", 1);
        add(MIXER, "slime_ball", 1, 100, "lime_dye", 1, "clay_ball", 2);
        add(MIXER, "magma_cream", 1, 100, "slime_ball", 1, "blaze_powder", 1);
        add(MIXER, "fermented_spider_eye", 1, 60, "spider_eye", 1, "sugar", 1, "brown_mushroom", 1);
        add(MIXER, "fire_charge", 3, 60, "gunpowder", 1, "blaze_powder", 1, "coal", 1);
        add(MIXER, "cake", 1, 80, "wheat", 3, "sugar", 2, "egg", 1, "milk_bucket", 3);
        String[] colors = {"white", "light_gray", "gray", "black", "brown", "red", "orange", "yellow", "lime", "green",
                "cyan", "light_blue", "blue", "purple", "magenta", "pink"};
        for (String c : colors) {
            add(MIXER, c + "_concrete_powder", 8, 40, "sand", 4, "gravel", 4, c + "_dye", 1);
        }
        // ---- Montagemaschine
        add(ASSEMBLER, "techcore:machine_part", 1, 300, "techcore:steel_sheet", 2, "iron_nugget", 4, "redstone", 1);
        add(ASSEMBLER, "techcore:control_board", 1, 300, "techcore:pcb", 1, "techcore:cpu", 1, "redstone", 2);
        add(ASSEMBLER, "techcore:bronze_gear", 2, 200, "techcore:bronze_ingot", 3, "iron_nugget", 1);
        add(ASSEMBLER, "techcore:pcb", 3, 150, "copper_ingot", 2, "redstone", 2, "smooth_stone_slab", 3);
        add(ASSEMBLER, "techcore:cpu", 3, 250, "gold_ingot", 1, "redstone", 4, "iron_nugget", 4);
        add(ASSEMBLER, "techcore:memory_chip", 3, 200, "redstone", 3, "copper_ingot", 1, "gold_nugget", 2);
        add(ASSEMBLER, "techcore:display_panel", 2, 200, "glass_pane", 5, "redstone", 1, "iron_nugget", 3);
        add(ASSEMBLER, "techcore:battery_cell", 2, 200, "copper_ingot", 1, "iron_ingot", 4, "redstone", 2);
        add(ASSEMBLER, "techcore:led", 8, 100, "glass_pane", 1, "redstone", 1, "iron_nugget", 1);
        add(ASSEMBLER, "piston", 2, 150, "techcore:machine_part", 1, "cobblestone", 4, "oak_planks", 3);
        add(ASSEMBLER, "rail", 32, 150, "techcore:steel_sheet", 2, "stick", 2);
        add(ASSEMBLER, "powered_rail", 12, 200, "gold_ingot", 2, "techcore:steel_sheet", 1, "redstone", 1);
        add(ASSEMBLER, "minecart", 2, 150, "techcore:steel_sheet", 3);
        add(ASSEMBLER, "bucket", 2, 100, "techcore:steel_sheet", 2);
        add(ASSEMBLER, "shears", 2, 80, "techcore:steel_sheet", 1);
        add(ASSEMBLER, "compass", 2, 120, "techcore:steel_sheet", 1, "redstone", 1);
        add(ASSEMBLER, "clock", 2, 120, "gold_ingot", 2, "redstone", 1);
        add(ASSEMBLER, "lantern", 4, 80, "iron_nugget", 6, "torch", 2);
        add(ASSEMBLER, "iron_chain", 8, 80, "techcore:steel_sheet", 1, "iron_nugget", 2);
    }
}
