package de.einfachgame.techcore.farm;

import net.minecraft.core.BlockPos;

/**
 * Läuft Schritt für Schritt über ein Feld rund um die Maschine (Quadrat mit Radius r, mehrere Ebenen), damit nicht
 * alles in einem Tick geprüft wird. Die oberste Ebene zuerst (wichtig für Zuckerrohr und Kakteen).
 */
final class AreaCursor {

    private int index;
    private boolean wrapped;

    /** Nächste Position. dyTop..dyBottom: Ebenen relativ zur Maschine (oben zuerst). */
    BlockPos next(BlockPos center, int radius, int dyTop, int dyBottom) {
        int side = radius * 2 + 1;
        int layers = dyTop - dyBottom + 1;
        int total = side * side * layers;
        if (index >= total) {
            index = 0;
            wrapped = true;
        }
        int layer = index / (side * side);
        int rest = index % (side * side);
        index++;
        int dx = rest % side - radius;
        int dz = rest / side - radius;
        return center.offset(dx, dyTop - layer, dz);
    }

    /** true, wenn seit dem letzten Aufruf einmal das ganze Feld durchlaufen wurde. */
    boolean takeWrapped() {
        boolean w = wrapped;
        wrapped = false;
        return w;
    }
}
