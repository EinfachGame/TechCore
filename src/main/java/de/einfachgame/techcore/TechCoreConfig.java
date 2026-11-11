package de.einfachgame.techcore;

/**
 * Zentrale Zahlen der Mod. Alle Werte stehen hier an einer einzigen Stelle.
 * Energie wird in "Energie" gemessen, Zeit in Ticks (20 Ticks = 1 Sekunde).
 */
public final class TechCoreConfig {

    private TechCoreConfig() {
    }

    // ---------- Generator (Kohle) ----------

    /** Wie viel Energie der Generator maximal speichern kann. */
    public static final int GENERATOR_CAPACITY = 1000;

    /** Wie viel Energie der Generator pro Tick erzeugt, solange er brennt. */
    public static final int GENERATOR_ENERGY_PER_TICK = 5;

    /** Wie lange ein Stück Kohle oder Holzkohle brennt (400 Ticks = 20 Sekunden). */
    public static final int BURN_TICKS_PER_FUEL = 400;

    // ---------- Kabel und Netz ----------

    /** Durchsatz eines normalen Kabels pro Tick (und Höchstabgabe von Generator und Solargenerator). */
    public static final int CABLE_TRANSFER_PER_TICK = 20;

    /** Durchsatz des verstärkten Kabels pro Tick. Das schwächste Kabel im Netz bestimmt den Durchsatz. */
    public static final int STRONG_CABLE_TRANSFER_PER_TICK = 100;

    /** Wie viele Kabel ein Netz höchstens untersucht (Schutz gegen Ruckeln). */
    public static final int MAX_NETWORK_CABLES = 256;

    // ---------- Erz-Crusher ----------

    /** Wie viel Energie der Crusher speichern kann (reicht für ein Erz). */
    public static final int CRUSHER_CAPACITY = 400;

    /** Energieverbrauch pro Tick, solange der Crusher arbeitet. */
    public static final int CRUSHER_ENERGY_PER_TICK = 4;

    /** Wie lange der Crusher für ein Erz braucht (100 Ticks = 5 Sekunden). */
    public static final int CRUSHER_PROCESS_TICKS = 100;

    // ---------- Kontrollpult und Kontrollterminal ----------

    /** Wie oft das Kontrollpult das Netz neu untersucht (alle 5 Ticks). */
    public static final int PANEL_SCAN_INTERVAL_TICKS = 5;

    /** Wie oft das Kontrollterminal das Netz neu untersucht (alle 5 Ticks). */
    public static final int TERMINAL_SCAN_INTERVAL_TICKS = 5;

    // ---------- Solargenerator ----------

    /** Speicher des Solargenerators. */
    public static final int SOLAR_CAPACITY = 500;

    /** Energie pro Tick bei Tag, freiem Himmel und ohne Regen. */
    public static final int SOLAR_ENERGY_PER_TICK = 1;

    // ---------- Akku ----------

    /** Speicher des Akkus. */
    public static final int BATTERY_CAPACITY = 10000;

    /** Wie viel Energie der Akku pro Tick höchstens ins Netz abgibt. */
    public static final int BATTERY_TRANSFER_PER_TICK = 100;

    // ---------- Elektroofen ----------

    public static final int FURNACE_CAPACITY = 300;
    public static final int FURNACE_ENERGY_PER_TICK = 3;
    /** 80 Ticks = 4 Sekunden pro Gegenstand. */
    public static final int FURNACE_PROCESS_TICKS = 80;

    // ---------- Kompressor ----------

    public static final int COMPRESSOR_CAPACITY = 500;
    public static final int COMPRESSOR_ENERGY_PER_TICK = 5;
    /** 100 Ticks = 5 Sekunden pro Block. */
    public static final int COMPRESSOR_PROCESS_TICKS = 100;

    // ---------- Sortiermaschine ----------

    public static final int SORTER_CAPACITY = 200;
    public static final int SORTER_ENERGY_PER_TICK = 2;
    /** Alle 8 Ticks wird ein Gegenstand sortiert. */
    public static final int SORTER_TICKS_PER_ITEM = 8;

    // ---------- Förderband ----------

    /** Geschwindigkeit der Gegenstände auf dem Förderband (Blöcke pro Tick). */
    public static final double CONVEYOR_SPEED = 0.1;

    // ---------- Fördertechnik (Phase 3) ----------

    /** Wie oft der Einlass einen Gegenstand aufs Band legt (alle 8 Ticks). */
    public static final int INLET_INTERVAL_TICKS = 8;

    /** Geschwindigkeit der Gegenstände im Itemschacht (Blöcke pro Tick). */
    public static final double SHAFT_SPEED = 0.12;

    // ---------- Mechanischer Antrieb (Phase 4) ----------

    /** Wie oft ein Antrieb das Netz neu berechnet (alle 5 Ticks). */
    public static final int MECH_UPDATE_INTERVAL_TICKS = 10;

    /** Höchstzahl mechanischer Teile in einem Netz (Schutz gegen Ruckeln). */
    public static final int MECH_MAX_NODES = 128;

    /** Elektromotor: Energiespeicher, Leistung, Drehzahl und Umwandlung (Energie pro Tick je Leistungseinheit). */
    public static final int MOTOR_CAPACITY = 200;
    public static final int MOTOR_POWER = 32;
    public static final int MOTOR_SPEED = 64;
    public static final int MOTOR_ENERGY_PER_POWER = 1;

    /** Handkurbel: Leistung, Drehzahl und Dauer nach einem Rechtsklick (200 Ticks = 10 Sekunden). */
    public static final int CRANK_POWER = 8;
    public static final int CRANK_SPEED = 32;
    public static final int CRANK_TICKS = 200;

    /** Mechanischer Zerkleinerer: Leistungsbedarf, Mindestdrehzahl, Bezugsdrehzahl und Arbeitsmenge pro Erz. */
    public static final int MECH_CRUSHER_DEMAND = 6;
    public static final int MECH_CRUSHER_MIN_SPEED = 16;
    public static final int MECH_CRUSHER_REF_SPEED = 32;
    public static final int MECH_CRUSHER_WORK = 1000;

    // ---------- Schienen und Transportwagen (Phase 5) ----------

    /** Ticks pro Schritt des Wagens für die Geschwindigkeitsstufen 1, 2 und 3. */
    public static final int[] CART_STEP_TICKS = {8, 5, 3};

    /** Wie viele Schritte ein Wagen nach einem Antrieb noch von allein rollt. */
    public static final int CART_COAST_STEPS = 16;

    /** Energiespeicher der Antriebsschiene und Energie pro Antrieb eines Wagens. */
    public static final int DRIVE_RAIL_CAPACITY = 200;
    public static final int DRIVE_RAIL_ENERGY_PER_BOOST = 20;

    /** Wartezeit des Wagens an einer Station (200 Ticks = 10 Sekunden) und Takt des Ein- und Ausladens. */
    public static final int STATION_WAIT_TICKS = 200;
    public static final int STATION_TRANSFER_INTERVAL_TICKS = 4;

    // ---------- Bewegliche Bauwerke (Phase 6) ----------

    /** Höchstzahl der Blöcke eines beweglichen Bauwerks (Schutz gegen Ruckeln und Unfälle). */
    public static final int MOVER_MAX_BLOCKS = 256;

    /** Wie oft das Bauwerk einen Schritt macht (alle 10 Ticks = 2 Schritte pro Sekunde). */
    public static final int MOVER_STEP_TICKS = 10;

    /** Wählbare Streckenlängen in Blöcken (Taste "Strecke" im Anker). */
    public static final int[] MOVER_DISTANCES = {4, 8, 16, 32};

    /** Energiespeicher des Ankers und Energie pro bewegtem Block und Schritt. */
    public static final int MOVER_CAPACITY = 2000;
    public static final int MOVER_ENERGY_PER_BLOCK = 1;

    // ---------- Seilzüge, Kräne und Aufzüge (Phase 7) ----------

    /** Längstes Seil in Blöcken (so weit kann ein Haken von der Winde entfernt sein). */
    public static final int ROPE_MAX_LENGTH = 48;

    /**
     * Mechanische Winde: Grundbedarf an Leistung plus 1 je angefangene 8 Blöcke Last, Mindestdrehzahl,
     * Bezugsdrehzahl und Arbeit je Block. Bei 32 U/min (Handkurbel) dauert ein Block 15 Ticks.
     * Die Handkurbel (Leistung 8) schafft damit bis zu 48 Blöcke Last, der Elektromotor (32) bis zu 240.
     */
    public static final int WINCH_DEMAND_BASE = 2;
    public static final int WINCH_BLOCKS_PER_POWER = 8;
    public static final int WINCH_MIN_SPEED = 8;
    public static final int WINCH_REF_SPEED = 32;
    public static final int WINCH_WORK_PER_BLOCK = 150;

    /** Motorwinde: Energiespeicher, Energie je bewegtem Block und Schritt, Ticks je Schritt und größte Last. */
    public static final int MOTOR_WINCH_CAPACITY = 2000;
    public static final int MOTOR_WINCH_ENERGY_PER_BLOCK = 1;
    public static final int MOTOR_WINCH_STEP_TICKS = 8;
    public static final int MOTOR_WINCH_MAX_BLOCKS = 128;

    /** Laufwagen am Kranarm: Energiespeicher, Energie je bewegtem Block und Schritt, Ticks je Schritt, größte Last. */
    public static final int TROLLEY_CAPACITY = 2000;
    public static final int TROLLEY_ENERGY_PER_BLOCK = 1;
    public static final int TROLLEY_STEP_TICKS = 8;
    public static final int TROLLEY_MAX_BLOCKS = 128;

    /** So weit untersucht der Laufwagen den Kranarm in beide Richtungen. */
    public static final int CRANE_ARM_MAX_LENGTH = 64;

    // ---------- Weitere Maschinen (Phase 8) ----------

    /**
     * Bezugsdrehzahl der mechanischen Maschinen von Phase 8. Bei dieser Drehzahl wächst die Arbeit um 10 pro Tick.
     * Doppelte Drehzahl heißt doppelt so schnell. Die Handkurbel (32 U/min, Leistung 8) schafft eine Presse,
     * der Elektromotor (64 U/min, Leistung 32) mehrere Maschinen gleichzeitig.
     */
    public static final int MACHINE_REF_SPEED = 32;

    /** Mechanische Presse: Leistungsbedarf, Mindestdrehzahl und Arbeit je Pressvorgang (bei 32 U/min: 6 Sekunden). */
    public static final int PRESS_DEMAND = 5;
    public static final int PRESS_MIN_SPEED = 16;
    public static final int PRESS_WORK = 1200;

    /** Mechanische Säge (bei 32 U/min: 4 Sekunden je Vorgang). */
    public static final int SAW_DEMAND = 4;
    public static final int SAW_MIN_SPEED = 16;
    public static final int SAW_WORK = 800;

    /** Mechanische Mühle (bei 32 U/min: 3 Sekunden je Vorgang). */
    public static final int MILL_DEMAND = 4;
    public static final int MILL_MIN_SPEED = 16;
    public static final int MILL_WORK = 600;

    /**
     * Mechanischer Arm: Leistungsbedarf (nur solange es etwas zu bewegen gibt), Mindestdrehzahl, Arbeit je Schwung
     * (bei 32 U/min: 1,5 Sekunden), höchstens so viele Gegenstände je Schwung und wie oft er nach Arbeit sucht.
     */
    public static final int ARM_DEMAND = 3;
    public static final int ARM_MIN_SPEED = 16;
    public static final int ARM_WORK = 300;
    public static final int ARM_ITEMS_PER_SWING = 4;
    public static final int ARM_CHECK_INTERVAL_TICKS = 5;

    /**
     * Bohrmaschine: Leistungsbedarf (die Handkurbel mit Leistung 8 reicht nicht, ein Elektromotor schon),
     * Mindestdrehzahl, Reichweite in Blöcken, Zahl der Lagerplätze, Arbeit je Block = Grundwert + Härte mal Faktor
     * (bei 32 U/min: Stein knapp 2 Sekunden, Obsidian gut 40 Sekunden; bei 64 U/min jeweils halb so lang) und der
     * Höchstwert dafür.
     */
    public static final int DRILL_DEMAND = 12;
    public static final int DRILL_MIN_SPEED = 24;
    public static final int DRILL_REACH = 24;
    public static final int DRILL_SLOTS = 9;
    public static final int DRILL_WORK_BASE = 150;
    public static final int DRILL_WORK_PER_HARDNESS = 160;
    public static final int DRILL_WORK_MAX = 12000;
    public static final int DRILL_SCAN_INTERVAL_TICKS = 10;
    /** Bohrvortrieb: so viele Ticks zwischen zwei Versuchen, einen Block weiterzufahren (20 = 1 Sekunde). */
    public static final int ADVANCER_STEP_TICKS = 20;

    // ---------- Hängende Kabel (Kabelanschluss und Kabeltrommel) ----------
    /** Höchstens so viele hängende Kabel je Anschluss. */
    public static final int CABLE_MAX_LINKS = 4;
    /** Längstes Kabel, das man verlegen kann (in Blöcken). */
    public static final int CABLE_MAX_LENGTH = 24;
    /** Bis zu dieser Länge dehnt sich ein Kabel, wenn die Anschlüsse auseinanderfahren; darüber reißt es. */
    public static final int CABLE_MAX_STRETCH = 32;
    /** So viele Blöcke Kabel sind auf einer neuen Trommel. */
    public static final int CABLE_DRUM_LENGTH = 32;
    /** Eine Trommel entsteht aus 8 Kabeln: 4 Blöcke Länge je Kabel. Beim Abreißen fällt 1 Kabel je 4 Blöcke heraus. */
    public static final int CABLE_DRUM_LENGTH_PER_CABLE = 4;
}
