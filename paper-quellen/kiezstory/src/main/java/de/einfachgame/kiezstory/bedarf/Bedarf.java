package de.einfachgame.kiezstory.bedarf;

/**
 * Die Bedürfnisse der Bewohner in der Kiez-Story.
 *
 * STROM  = kommt über Kabel (macht KiezStory schon selbst, Feld House.powered)
 * WASSER = kommt über Wasserrohre aus einem Tank / einer Wasserpumpe
 * GAS    = kommt über Gasrohre aus einem Gastank / einer Gasmaschine (später in der Story)
 */
public enum Bedarf {

    STROM("Strom", "⚡", "<yellow>"),
    WASSER("Wasser", "💧", "<aqua>"),
    GAS("Gas", "🔥", "<gold>");

    /** Name, so wie ihn der Spieler sieht. */
    public final String anzeige;
    /** Kleines Symbol für Seitenleiste / Dashboard. */
    public final String symbol;
    /** MiniMessage-Farbe für Chat-Nachrichten. */
    public final String farbe;

    Bedarf(String anzeige, String symbol, String farbe) {
        this.anzeige = anzeige;
        this.symbol = symbol;
        this.farbe = farbe;
    }

    /** Schlüssel in der config.yml (strom, wasser, gas). */
    public String schluessel() {
        return name().toLowerCase();
    }
}
