package de.einfachgame.techcore.lift;

import java.util.Arrays;

/**
 * Die Haltepunkte einer Motorwinde oder eines Laufwagens (höchstens vier). Es sind einfache Zahlen
 * (Seillänge oder Stelle am Kranarm). Die Liste hält sie aufsteigend sortiert. Für den Aufzug gibt es eine
 * "Hin-und-her-Fahrt": immer zum nächsten Haltepunkt in Fahrtrichtung, am Ende kehrt sie um.
 */
public final class StopList {

    public static final int MAX = 4;

    /** Platzhalter für "kein Haltepunkt". */
    public static final int NONE = Integer.MIN_VALUE;

    private final int[] values = new int[MAX];

    public StopList() {
        clear();
    }

    /** Das Ziel der nächsten Fahrt und die Richtung, in der danach weitergefahren wird. */
    public record Next(int target, int direction) {
    }

    public void clear() {
        Arrays.fill(values, NONE);
    }

    public int count() {
        int n = 0;
        for (int value : values) {
            if (value != NONE) {
                n++;
            }
        }
        return n;
    }

    /** Der Haltepunkt mit dieser Nummer (0 = kleinster Wert) oder NONE. */
    public int get(int index) {
        return index >= 0 && index < MAX ? values[index] : NONE;
    }

    public boolean contains(int value) {
        for (int v : values) {
            if (v == value && v != NONE) {
                return true;
            }
        }
        return false;
    }

    /** Fügt einen Haltepunkt ein. False, wenn er schon vorhanden ist oder alle vier Plätze belegt sind. */
    public boolean add(int value) {
        if (value == NONE || contains(value) || count() >= MAX) {
            return false;
        }
        for (int i = 0; i < MAX; i++) {
            if (values[i] == NONE) {
                values[i] = value;
                break;
            }
        }
        sort();
        return true;
    }

    /** Setzt einen Wert beim Laden aus der Welt. Danach sort() aufrufen. */
    public void setRaw(int index, int value) {
        if (index >= 0 && index < MAX) {
            values[index] = value;
        }
    }

    /** Sortiert aufsteigend, leere Plätze ans Ende, doppelte Werte werden entfernt. */
    public void sort() {
        int[] kept = Arrays.stream(values).filter(v -> v != NONE).distinct().sorted().toArray();
        Arrays.fill(values, NONE);
        System.arraycopy(kept, 0, values, 0, Math.min(kept.length, MAX));
    }

    public void copyFrom(StopList other) {
        System.arraycopy(other.values, 0, values, 0, MAX);
    }

    /**
     * Welcher Haltepunkt kommt nach "current"? "direction" ist die bisherige Fahrtrichtung (+1 zu größeren
     * Werten, -1 zu kleineren). Gibt es in dieser Richtung keinen, kehrt die Fahrt um. Null, wenn es gar keinen
     * anderen Haltepunkt gibt.
     */
    public Next next(int current, int direction) {
        int dir = direction >= 0 ? 1 : -1;
        for (int attempt = 0; attempt < 2; attempt++) {
            int best = NONE;
            for (int v : values) {
                if (v == NONE) {
                    continue;
                }
                if (dir > 0 && v > current && (best == NONE || v < best)) {
                    best = v;
                }
                if (dir < 0 && v < current && (best == NONE || v > best)) {
                    best = v;
                }
            }
            if (best != NONE) {
                return new Next(best, dir);
            }
            dir = -dir;
        }
        return null;
    }
}
