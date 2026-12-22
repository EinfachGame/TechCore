package de.einfachgame.kiezstory.verkehr;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Baut ein Auto aus mehreren Block-Anzeigen (Block Displays) zusammen.
 * Vorne ist +Z, die Mitte des Autos liegt bei x = 0 / z = 0, die Räder stehen auf y = 0.
 */
public final class AutoModell {

    /** Ein Bauteil: Block, Ecke (x,y,z), Größe (b,h,l), leuchtet = immer hell (Scheinwerfer). */
    public record Teil(Material block, float x, float y, float z, float b, float h, float l, boolean leuchtet) {}

    private AutoModell() {}

    public static List<Teil> bauen(String modell, String farbe) {
        Material lack = beton(farbe);
        List<Teil> t = new ArrayList<>();
        switch (modell.toLowerCase(Locale.ROOT)) {
            case "taxi" -> {
                kleinwagen(t, Material.YELLOW_CONCRETE);
                // Taxi-Schild auf dem Dach
                t.add(new Teil(Material.WHITE_CONCRETE, -0.3f, 1.45f, -0.15f, 0.6f, 0.2f, 0.3f, true));
                t.add(new Teil(Material.BLACK_CONCRETE, -0.31f, 1.5f, -0.16f, 0.62f, 0.06f, 0.32f, false));
            }
            case "lieferwagen" -> {
                raeder(t, 1.15f, -1.6f);
                // Kasten hinten
                t.add(new Teil(Material.WHITE_CONCRETE, -0.9f, 0.3f, -2.0f, 1.8f, 1.7f, 2.6f, false));
                t.add(new Teil(Material.ORANGE_CONCRETE, -0.91f, 1.1f, -1.9f, 1.82f, 0.25f, 2.4f, false));
                // Fahrerhaus vorne
                t.add(new Teil(Material.BLUE_CONCRETE, -0.85f, 0.3f, 0.6f, 1.7f, 0.7f, 1.2f, false));
                t.add(new Teil(Material.BLACK_STAINED_GLASS, -0.8f, 1.0f, 0.6f, 1.6f, 0.6f, 0.9f, false));
                t.add(new Teil(Material.BLUE_CONCRETE, -0.85f, 1.6f, 0.6f, 1.7f, 0.1f, 0.95f, false));
                lichter(t, 1.8f, -2.05f, 0.85f);
            }
            case "sportwagen" -> {
                Material sport = farbe == null ? Material.RED_CONCRETE : lack;
                raeder(t, 1.05f, -1.5f);
                t.add(new Teil(sport, -0.9f, 0.2f, -1.8f, 1.8f, 0.45f, 3.6f, false));
                t.add(new Teil(Material.BLACK_STAINED_GLASS, -0.7f, 0.65f, -0.8f, 1.4f, 0.4f, 1.4f, false));
                t.add(new Teil(sport, -0.72f, 1.05f, -0.75f, 1.44f, 0.08f, 1.3f, false));
                // Heckspoiler
                t.add(new Teil(Material.BLACK_CONCRETE, -0.85f, 0.85f, -1.8f, 1.7f, 0.08f, 0.3f, false));
                t.add(new Teil(Material.BLACK_CONCRETE, -0.6f, 0.65f, -1.7f, 0.08f, 0.2f, 0.1f, false));
                t.add(new Teil(Material.BLACK_CONCRETE, 0.52f, 0.65f, -1.7f, 0.08f, 0.2f, 0.1f, false));
                lichter(t, 1.8f, -1.85f, 0.4f);
            }
            default -> kleinwagen(t, lack);
        }
        return t;
    }

    private static void kleinwagen(List<Teil> t, Material lack) {
        raeder(t, 1.0f, -1.5f);
        t.add(new Teil(lack, -0.85f, 0.25f, -1.7f, 1.7f, 0.6f, 3.4f, false));
        t.add(new Teil(Material.BLACK_STAINED_GLASS, -0.75f, 0.85f, -0.9f, 1.5f, 0.5f, 1.7f, false));
        t.add(new Teil(lack, -0.78f, 1.35f, -0.95f, 1.56f, 0.1f, 1.8f, false));
        lichter(t, 1.7f, -1.75f, 0.5f);
    }

    /** Vier Räder; vorne/hinten = z-Position der Radachsen */
    private static void raeder(List<Teil> t, float vorne, float hinten) {
        for (float z : new float[]{vorne, hinten}) {
            t.add(new Teil(Material.BLACK_CONCRETE, -0.95f, 0f, z, 0.3f, 0.5f, 0.5f, false));
            t.add(new Teil(Material.BLACK_CONCRETE, 0.65f, 0f, z, 0.3f, 0.5f, 0.5f, false));
        }
    }

    /** Scheinwerfer vorne (hell) und Rücklichter hinten (rot) */
    private static void lichter(List<Teil> t, float vorne, float hinten, float hoehe) {
        t.add(new Teil(Material.PEARLESCENT_FROGLIGHT, -0.7f, hoehe, vorne, 0.35f, 0.18f, 0.06f, true));
        t.add(new Teil(Material.PEARLESCENT_FROGLIGHT, 0.35f, hoehe, vorne, 0.35f, 0.18f, 0.06f, true));
        t.add(new Teil(Material.REDSTONE_BLOCK, -0.7f, hoehe, hinten, 0.35f, 0.15f, 0.06f, true));
        t.add(new Teil(Material.REDSTONE_BLOCK, 0.35f, hoehe, hinten, 0.35f, 0.15f, 0.06f, true));
    }

    static Material beton(String farbe) {
        if (farbe == null) return Material.RED_CONCRETE;
        Material m = Material.matchMaterial(farbe.toUpperCase(Locale.ROOT) + "_CONCRETE");
        return m != null ? m : Material.RED_CONCRETE;
    }
}
