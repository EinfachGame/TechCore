package de.einfachgame.kiezstory.map;

/**
 * Die Bezirke der Stadt. Jeder Bezirk hat einen Buchstaben (für die Karte in der config.yml),
 * einen Namen und die Stufe (= Kapitel), ab der er wieder aufgebaut ist.
 * Vorher steht dort eine Ruine. Nach der Freischalt-Stufe wird der Bezirk mit jeder
 * weiteren Stufe noch moderner (mehr Licht, Neon, Hologramme ...).
 */
public enum District {

    ZENTRUM('Z', "Zentrum", 0, "KIEZ"),
    WERKSTATT('H', "Werkstatt des Ingenieurs", 0, "WERKSTATT"),
    TURM('T', "Kiez-Turm", 0, "TECHCORE"),
    BAUPLATZ('B', "Bauplätze", 0, null),
    DOWNTOWN('D', "Downtown", 1, null),
    WOHNEN('W', "Wohnviertel", 1, null),
    INDUSTRIE('I', "Industriegebiet", 2, "INDUSTRIE"),
    PARK('P', "Neon-Park", 2, null),
    OELFELD('O', "Ölfeld", 3, null),
    TANKSTELLE('G', "Tankstelle", 3, "TANKE 24/7"),
    KRAFTWERK('K', "Gaskraftwerk", 4, "GASKRAFTWERK"),
    MARKT('N', "Neon-Markt", 4, "NEON-MARKT"),
    RECHENZENTRUM('C', "Rechenzentrum", 5, "DATENKNOTEN"),
    REAKTOR('R', "Reaktor", 6, "REAKTOR");

    private final char letter;
    private final String displayName;
    private final int unlockStage;
    private final String holoText;

    District(char letter, String displayName, int unlockStage, String holoText) {
        this.letter = letter;
        this.displayName = displayName;
        this.unlockStage = unlockStage;
        this.holoText = holoText;
    }

    public char letter() { return letter; }
    public String displayName() { return displayName; }
    public int unlockStage() { return unlockStage; }
    /** Text für das schwebende Neon-Schild über dem Bezirk (oder null = keins). */
    public String holoText() { return holoText; }

    public boolean restored(int stage) { return stage >= unlockStage; }

    public static District byLetter(char c) {
        char up = Character.toUpperCase(c);
        for (District d : values()) {
            if (d.letter == up) return d;
        }
        return null;
    }
}
