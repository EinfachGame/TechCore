package de.einfachgame.techcore.transport;

/** Die Arten von Förder-Bausteinen, die dieselbe Block-Speicher-Klasse nutzen. */
public enum BeltKind {
    /** Steuerband: 3 Geschwindigkeitsstufen, stoppt bei Redstone-Signal. */
    CONTROL,
    /** Verteiler: verteilt abwechselnd nach vorne, links und rechts. */
    SPLITTER,
    /** Filterweiche: passende Gegenstände nach rechts, alle anderen geradeaus. */
    FILTER,
    /** Itemschacht: bringt Gegenstände nach oben oder unten. */
    SHAFT,
    /** Einlass: holt Gegenstände aus einer Kiste oder Maschine aufs Band. */
    INLET,
    /** Auslass: legt Gegenstände vom Band in eine Kiste oder Maschine. */
    OUTLET
}
