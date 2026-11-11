package de.einfachgame.techcore.ropeway;

/**
 * Die Fahrzeuge einer Seilbahn. Jede Seilbahn fährt mit genau einer Art (an der Antriebsstation einstellbar).
 *
 * <p>seats = Plätze für Spieler, cargo = hat 9 Frachtplätze, chair = offener Sessel (Fahrgäste steigen an den
 * Endstationen automatisch aus), ground = Schlepplift (das Gehänge folgt dem Boden, die Spieler bleiben auf dem
 * Schnee), doors = Kabine mit Schiebetüren, hood = Sessel mit Haube, scale = Größe beim Zeichnen.
 */
public enum CabinKind {
    GONDOLA_4("gondola_4", 4, false, false, false, true, false, 1.0f),
    GONDOLA_8("gondola_8", 8, false, false, false, true, false, 1.0f),
    PANORAMA("panorama", 10, false, false, false, true, false, 1.0f),
    TRAM("tram", 16, false, false, false, true, false, 1.45f),
    CHAIR_2("chair_2", 2, false, true, false, false, false, 1.0f),
    CHAIR_4("chair_4", 4, false, true, false, false, false, 1.0f),
    CHAIR_6("chair_6", 6, false, true, false, false, false, 1.0f),
    BUBBLE_6("bubble_6", 6, false, true, false, false, true, 1.0f),
    T_BAR("t_bar", 2, false, true, true, false, false, 1.0f),
    CARGO("cargo", 0, true, false, false, false, false, 1.0f);

    public final String id;
    public final int seats;
    public final boolean cargo;
    public final boolean chair;
    public final boolean ground;
    public final boolean doors;
    public final boolean hood;
    public final float scale;

    CabinKind(String id, int seats, boolean cargo, boolean chair, boolean ground, boolean doors, boolean hood,
              float scale) {
        this.id = id;
        this.seats = seats;
        this.cargo = cargo;
        this.chair = chair;
        this.ground = ground;
        this.doors = doors;
        this.hood = hood;
        this.scale = scale;
    }

    public static CabinKind byIndex(int index) {
        CabinKind[] all = values();
        return all[Math.floorMod(index, all.length)];
    }

    /** Sitzplätze in der Kabine (x seitlich, z längs; Blöcke, Mitte = 0). */
    public double[] seat(int index) {
        int n = Math.max(1, seats);
        switch (this) {
            case CHAIR_2, CHAIR_4, CHAIR_6, BUBBLE_6, T_BAR -> {
                double width = this == CHAIR_2 || this == T_BAR ? 1.1 : this == CHAIR_4 ? 2.0 : 2.5;
                double x = n == 1 ? 0 : -width / 2 + width * index / (n - 1);
                return new double[]{x, this == T_BAR ? 0.25 : 0.55, this == T_BAR ? 0.3 : -0.35};
            }
            default -> {
                // zwei Bänke gegenüber
                int half = (n + 1) / 2;
                int row = index < half ? 0 : 1;
                int col = row == 0 ? index : index - half;
                double width = this == TRAM ? 1.9 : this == GONDOLA_4 ? 0.7 : 1.3;
                double x = half == 1 ? 0 : -width / 2 + width * col / (half - 1);
                double z = (row == 0 ? -1 : 1) * (this == TRAM ? 0.9 : this == GONDOLA_4 ? 0.35 : 0.6);
                return new double[]{x, 0.35, z};
            }
        }
    }
}
