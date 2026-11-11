package de.einfachgame.techcore.crafting;

/**
 * Alle Rezepte der Mechanischen Mühle: Knochen, Pflanzen und Stein werden gemahlen.
 * Die Mengen sind die der Werkbank. Wo die Mühle einen Block zerlegt, den die Presse zusammensetzt, ist das
 * Verhältnis genau das Gegenstück (zum Beispiel 1 Sandstein gibt 4 Sand, die Presse macht aus 4 Sand wieder
 * 1 Sandstein). Es gibt keine Verdopplung und kein Extra.
 */
public final class MillRecipes {

    private MillRecipes() {
    }

    public static final RecipeTable TABLE = build();

    private static RecipeTable build() {
        RecipeTable t = new RecipeTable("Mühle");

        // Knochen und Brennstäbe
        t.add("bone", 1, "bone_meal", 3);
        t.add("bone_block", 1, "bone_meal", 9);
        t.add("blaze_rod", 1, "blaze_powder", 2);

        // Pflanzen
        t.add("sugar_cane", 1, "sugar", 1);
        t.add("beetroot", 1, "red_dye", 1);
        t.add("hay_block", 1, "wheat", 9);
        t.add("melon", 1, "melon_slice", 9);

        // Blumen zu Farbstoff (je 1 Farbstoff)
        t.add("dandelion", 1, "yellow_dye", 1);
        t.add("poppy", 1, "red_dye", 1);
        t.add("blue_orchid", 1, "light_blue_dye", 1);
        t.add("allium", 1, "magenta_dye", 1);
        t.add("azure_bluet", 1, "light_gray_dye", 1);
        t.add("red_tulip", 1, "red_dye", 1);
        t.add("orange_tulip", 1, "orange_dye", 1);
        t.add("white_tulip", 1, "light_gray_dye", 1);
        t.add("pink_tulip", 1, "pink_dye", 1);
        t.add("oxeye_daisy", 1, "light_gray_dye", 1);
        t.add("cornflower", 1, "blue_dye", 1);
        t.add("lily_of_the_valley", 1, "white_dye", 1);
        t.add("torchflower", 1, "orange_dye", 1);
        t.add("wither_rose", 1, "black_dye", 1);

        // Große Blumen (je 2 Farbstoff)
        t.add("sunflower", 1, "yellow_dye", 2);
        t.add("lilac", 1, "magenta_dye", 2);
        t.add("rose_bush", 1, "red_dye", 2);
        t.add("peony", 1, "pink_dye", 2);
        t.add("pitcher_plant", 1, "cyan_dye", 2);

        // Stein und Sand
        t.add("cobblestone", 1, "gravel", 1);
        t.add("gravel", 1, "sand", 1);
        t.add("sandstone", 1, "sand", 4);
        t.add("red_sandstone", 1, "red_sand", 4);

        // Blöcke zerlegen (Gegenstück der Presse)
        t.add("clay", 1, "clay_ball", 4);
        t.add("snow_block", 1, "snowball", 4);
        t.add("glowstone", 1, "glowstone_dust", 4);
        t.add("quartz_block", 1, "quartz", 4);
        t.add("honeycomb_block", 1, "honeycomb", 4);

        return t;
    }
}
