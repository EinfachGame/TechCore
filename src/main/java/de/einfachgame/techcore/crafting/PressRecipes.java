package de.einfachgame.techcore.crafting;

/**
 * Alle Rezepte der Mechanischen Presse: viele kleine Teile werden zu einem größeren Gegenstand gepresst.
 * Die Zahlen sind genau die der Werkbank (4 oder 9 Teile). Es gibt keine Verdopplung und kein Extra.
 * Die Presse ist die mechanische Schwester des Kompressors: Dieselben Block-Rezepte plus viele Kleinteile.
 */
public final class PressRecipes {

    private PressRecipes() {
    }

    public static final RecipeTable TABLE = build();

    private static RecipeTable build() {
        RecipeTable t = new RecipeTable("Presse");

        // Metalle und Edelsteine (wie der Kompressor)
        t.add("iron_ingot", 9, "iron_block", 1);
        t.add("copper_ingot", 9, "copper_block", 1);
        t.add("gold_ingot", 9, "gold_block", 1);
        t.add("coal", 9, "coal_block", 1);
        t.add("redstone", 9, "redstone_block", 1);
        t.add("lapis_lazuli", 9, "lapis_block", 1);
        t.add("diamond", 9, "diamond_block", 1);
        t.add("emerald", 9, "emerald_block", 1);
        t.add("netherite_ingot", 9, "netherite_block", 1);

        // Stahl (Produktionskette: Mischer -> Ofen -> Presse -> Montage)
        t.add("techcore:steel_ingot", 1, "techcore:steel_sheet", 1);

        // Nuggets zu Barren
        t.add("iron_nugget", 9, "iron_ingot", 1);
        t.add("gold_nugget", 9, "gold_ingot", 1);
        t.add("copper_nugget", 9, "copper_ingot", 1);

        // Erde, Sand, Stein
        t.add("clay_ball", 4, "clay", 1);
        t.add("sand", 4, "sandstone", 1);
        t.add("red_sand", 4, "red_sandstone", 1);
        t.add("pointed_dripstone", 4, "dripstone_block", 1);
        t.add("snowball", 4, "snow_block", 1);
        t.add("quartz", 4, "quartz_block", 1);
        t.add("glowstone_dust", 4, "glowstone", 1);
        t.add("amethyst_shard", 4, "amethyst_block", 1);

        // Eis
        t.add("ice", 9, "packed_ice", 1);
        t.add("packed_ice", 9, "blue_ice", 1);

        // Pflanzen und Tierprodukte
        t.add("wheat", 9, "hay_block", 1);
        t.add("melon_slice", 9, "melon", 1);
        t.add("dried_kelp", 9, "dried_kelp_block", 1);
        t.add("nether_wart", 9, "nether_wart_block", 1);
        t.add("bamboo", 9, "bamboo_block", 1);
        t.add("bone_meal", 9, "bone_block", 1);
        t.add("slime_ball", 9, "slime_block", 1);
        t.add("honeycomb", 4, "honeycomb_block", 1);
        t.add("resin_clump", 9, "resin_block", 1);
        t.add("string", 4, "white_wool", 1);
        t.add("rabbit_hide", 4, "leather", 1);

        return t;
    }
}
