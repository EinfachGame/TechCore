package de.einfachgame.techcore.lift;

/**
 * Das Gedächtnis eines Endanschlags. Kommt der Haken (oder der Laufwagen) an einem Endanschlag an, darf er
 * in dieser Richtung nicht weiter. In die Gegenrichtung darf er fahren, sobald er den Anschlag verlassen hat,
 * ist die Sperre wieder weg. "limit" ist 0 (keine Sperre) oder die gesperrte Richtung (+1 oder -1).
 */
public final class LimitGate {

    private LimitGate() {
    }

    /** Darf in Richtung "moveSign" gefahren werden? */
    public static boolean allows(int limit, int moveSign) {
        return limit == 0 || limit != moveSign;
    }

    /** Vor jedem Schritt: Steht der Haken nicht mehr am Anschlag, gibt es keine Sperre mehr. */
    public static int refresh(int limit, boolean atStopNow) {
        return atStopNow ? limit : 0;
    }

    /** Nach einem Schritt: Ist der Haken am Anschlag angekommen, ist diese Richtung gesperrt. */
    public static int afterMove(boolean atStopAfterMove, int moveSign) {
        return atStopAfterMove ? moveSign : 0;
    }
}
