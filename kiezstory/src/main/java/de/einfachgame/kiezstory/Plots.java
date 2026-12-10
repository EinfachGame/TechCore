package de.einfachgame.kiezstory;

/**
 * Aufteilung der Kiez-Welt in Grundstücke.
 * Jedes Grundstück ist 256 x 256 Blöcke groß: 16 Blöcke Straße am Rand, 240 x 240 Blöcke Stadt.
 */
public final class Plots {

    public static final int PLOT = 256;     // Größe inklusive Randstraße
    public static final int ROAD = 16;      // Breite der Randstraße
    public static final int SIZE = PLOT - ROAD; // nutzbare Stadtfläche (240)
    public static final int PER_ROW = 32;   // Grundstücke pro Reihe
    public static final int GROUND = 64;    // Höhe der Grasschicht (man steht auf Y 65)

    private Plots() {
    }

    /** Westliche Ecke (kleinstes X) der Stadtfläche von Grundstück n. */
    public static int originX(int n) {
        return (n % PER_ROW) * PLOT + ROAD;
    }

    /** Nördliche Ecke (kleinstes Z) der Stadtfläche von Grundstück n. */
    public static int originZ(int n) {
        return (n / PER_ROW) * PLOT + ROAD;
    }

    public static boolean inPlot(int n, int x, int z) {
        if (n < 0) {
            return false;
        }
        int ox = originX(n);
        int oz = originZ(n);
        return x >= ox && x < ox + SIZE && z >= oz && z < oz + SIZE;
    }

    /** Liefert die Nummer des Grundstücks an dieser Stelle, oder -1 (Straße / außerhalb). */
    public static int plotAt(int x, int z) {
        if (x < 0 || z < 0) {
            return -1;
        }
        int gx = x / PLOT;
        int gz = z / PLOT;
        if (gx >= PER_ROW) {
            return -1;
        }
        int n = gz * PER_ROW + gx;
        return inPlot(n, x, z) ? n : -1;
    }

    /** true, wenn diese Stelle zur Randstraße gehört. */
    public static boolean isRoad(int x, int z) {
        return Math.floorMod(x, PLOT) < ROAD || Math.floorMod(z, PLOT) < ROAD;
    }
}
