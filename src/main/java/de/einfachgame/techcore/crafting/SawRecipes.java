package de.einfachgame.techcore.crafting;

/**
 * Alle Rezepte der Mechanischen Säge: Baumstämme werden zu Brettern, Bretter zu Stöcken.
 * Die Zahlen sind genau die der Werkbank: 1 Stamm gibt 4 Bretter, 1 Brett gibt 2 Stöcke.
 * Bambusblöcke geben 2 Bambusbretter. Es gibt keine Verdopplung und kein Extra.
 */
public final class SawRecipes {

    private SawRecipes() {
    }

    /** Holzarten mit Stamm: Eiche, Fichte, Birke, Tropenholz, Akazie, Schwarzeiche, Mangrove, Kirsche, Blasseiche. */
    private static final String[] LOG_WOODS = {
            "oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "pale_oak"
    };

    /** Nether-Hölzer mit "Stiel" statt Stamm. */
    private static final String[] STEM_WOODS = {"crimson", "warped"};

    public static final RecipeTable TABLE = build();

    private static RecipeTable build() {
        RecipeTable t = new RecipeTable("Säge");

        for (String wood : LOG_WOODS) {
            String planks = wood + "_planks";
            t.add(wood + "_log", 1, planks, 4);
            t.add("stripped_" + wood + "_log", 1, planks, 4);
            t.add(wood + "_wood", 1, planks, 4);
            t.add("stripped_" + wood + "_wood", 1, planks, 4);
            t.add(planks, 1, "stick", 2);
        }

        for (String wood : STEM_WOODS) {
            String planks = wood + "_planks";
            t.add(wood + "_stem", 1, planks, 4);
            t.add("stripped_" + wood + "_stem", 1, planks, 4);
            t.add(wood + "_hyphae", 1, planks, 4);
            t.add("stripped_" + wood + "_hyphae", 1, planks, 4);
            t.add(planks, 1, "stick", 2);
        }

        t.add("bamboo_block", 1, "bamboo_planks", 2);
        t.add("stripped_bamboo_block", 1, "bamboo_planks", 2);
        t.add("bamboo_planks", 1, "stick", 2);

        return t;
    }
}
