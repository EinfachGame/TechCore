package de.einfachgame.techcore.industry;

/** Die Upgrade-Arten. Jede Maschine nimmt höchstens 4 Stück je Art. */
public enum UpgradeType {
    SPEED("speed"),
    EFFICIENCY("efficiency"),
    CAPACITY("capacity"),
    RANGE("range"),
    /** Produktion: je Stück 15 % Chance auf ein zusätzliches Ergebnis (bei Mischer und Montagemaschine). */
    PRODUCTION("production"),
    /** Automatisierung: gibt fertige Ergebnisse selbst an Kisten/Maschinen daneben weiter. */
    AUTOMATION("automation"),
    /** Steuerung: dreht die Redstone-Regel um (Maschine läuft nur MIT Signal). */
    CONTROL("control");

    public static final int MAX = 4;
    private final String key;

    UpgradeType(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }
}
