package de.einfachgame.techcore.lift;

import de.einfachgame.techcore.TechCoreConfig;

/** Die Rechenregeln für Leistung, Energie und Arbeit der Seilzüge. Alle Zahlen stehen in TechCoreConfig. */
public final class LiftMath {

    private LiftMath() {
    }

    /** Leistungsbedarf der mechanischen Winde: ein Grundwert plus 1 je angefangene 8 Blöcke Last. */
    public static int demand(int blocks) {
        int load = Math.max(0, blocks);
        int perPower = Math.max(1, TechCoreConfig.WINCH_BLOCKS_PER_POWER);
        return TechCoreConfig.WINCH_DEMAND_BASE + (load + perPower - 1) / perPower;
    }

    /** Arbeit, die die mechanische Winde pro Tick bei dieser Drehzahl leistet. */
    public static int progressPerTick(double speed) {
        if (speed <= 0.0) {
            return 0;
        }
        return (int) (speed * 10 / TechCoreConfig.WINCH_REF_SPEED);
    }

    /** Energie für einen Schritt mit "blocks" bewegten Blöcken (mindestens 1). */
    public static int energyCost(int blocks, int perBlock) {
        return Math.max(1, Math.max(0, blocks) * perBlock);
    }

    /**
     * Beginn des Kranarms: Von "coord" aus geht es so lange zu kleineren Koordinaten, wie dort noch ein
     * Armstück liegt (höchstens "max" Schritte). Gibt die kleinste Koordinate des Arms zurück.
     */
    public static int armStart(java.util.function.IntPredicate hasArm, int coord, int max) {
        int start = coord;
        for (int i = 0; i < max && hasArm.test(start - 1); i++) {
            start--;
        }
        return start;
    }

    /** Ende des Kranarms: die größte Koordinate, bis zu der durchgehend Armstücke liegen. */
    public static int armEnd(java.util.function.IntPredicate hasArm, int coord, int max) {
        int end = coord;
        for (int i = 0; i < max && hasArm.test(end + 1); i++) {
            end++;
        }
        return end;
    }
}
