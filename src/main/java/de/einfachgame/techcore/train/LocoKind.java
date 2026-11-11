package de.einfachgame.techcore.train;

/**
 * Die Lokomotiven. maxSpeed in Blöcken pro Tick (0,5 = 10 Blöcke/s = 36 km/h), accel = Beschleunigung je Tick.
 * electric = fährt mit Akku (Laden an Stromschiene oder Ladesäule), sonst mit Brennstoff (Kohle, Holzkohle,
 * Kohleblock, Lohenrute, Lavaeimer).
 */
public enum LocoKind {
    STEAM("steam", 0.45, 0.006, false),
    DIESEL("diesel", 0.55, 0.010, false),
    ELECTRIC("electric", 0.70, 0.012, true),
    SHUNTER("shunter", 0.28, 0.016, true);

    public final String id;
    public final double maxSpeed;
    public final double accel;
    public final boolean electric;

    LocoKind(String id, double maxSpeed, double accel, boolean electric) {
        this.id = id;
        this.maxSpeed = maxSpeed;
        this.accel = accel;
        this.electric = electric;
    }
}
