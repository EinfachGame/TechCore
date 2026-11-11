package de.einfachgame.techcore.lift;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/**
 * Untersucht die Zellenreihe, die von der Winde aus in Seilrichtung liegt: Seilstücke, vielleicht Lücken
 * und am Ende der Haken. Die Klasse kennt nur Zahlen und kann deshalb getrennt getestet werden.
 */
public final class RopeScan {

    private RopeScan() {
    }

    /** Was in einer Zelle der Reihe steht. */
    public enum Cell {
        ROPE, HOOK, AIR, OTHER, UNLOADED
    }

    public enum Status {
        OK, NO_HOOK, UNLOADED
    }

    /**
     * Ergebnis der Suche.
     *
     * @param hookDistance Abstand des Hakens von der Winde in Blöcken (1 = direkt daneben)
     * @param gaps         Abstände der leeren Zellen vor dem Haken (sie werden mit Seil gefüllt)
     */
    public record Result(Status status, int hookDistance, List<Integer> gaps) {

        /** Anzahl der Seilstücke zwischen Winde und Haken (Lücken zählen mit, sie werden gefüllt). */
        public int length() {
            return Math.max(0, hookDistance - 1);
        }
    }

    /**
     * Läuft die Reihe von Abstand 1 bis "maxDistance" ab. Seil und Lücken sind erlaubt, der erste Haken beendet
     * die Suche. Alles andere (ein fester Block, eine Maschine ...) bedeutet: kein Haken am Seil.
     */
    public static Result scan(IntFunction<Cell> cellAt, int maxDistance) {
        List<Integer> gaps = new ArrayList<>();
        for (int distance = 1; distance <= maxDistance; distance++) {
            Cell cell = cellAt.apply(distance);
            switch (cell) {
                case ROPE -> {
                    // weiter
                }
                case AIR -> gaps.add(distance);
                case HOOK -> {
                    return new Result(Status.OK, distance, gaps);
                }
                case UNLOADED -> {
                    return new Result(Status.UNLOADED, 0, List.of());
                }
                default -> {
                    return new Result(Status.NO_HOOK, 0, List.of());
                }
            }
        }
        return new Result(Status.NO_HOOK, 0, List.of());
    }
}
