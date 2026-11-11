package de.einfachgame.techcore.lift;

import de.einfachgame.techcore.mover.StructurePlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Der Kern jedes Seilzugs: Suche den Haken am Seil, plane einen Schritt, führe ihn aus und halte das Seil in
 * Ordnung. Die Klasse arbeitet nicht direkt mit der Minecraft-Welt, sondern mit einem "Field" (einer Sicht auf die
 * Welt). So lässt sich die ganze Abfolge ohne Minecraft testen. Das echte Field steht in RopeLift.
 *
 * <p>Ein Schritt in Zahlen: "sign" = +1 gibt Seil aus (Haken und Last wandern von der Winde weg, es kommt ein
 * Seilstück dazu), "sign" = -1 holt Seil ein (Haken und Last wandern zur Winde, ein Seilstück verschwindet).
 */
public final class LiftCore {

    private LiftCore() {
    }

    /** Was in einer Zelle steht, soweit es für den Seilzug zählt. */
    public enum Kind {
        /** Leer. */
        AIR,
        /** Ein Seilstück. */
        ROPE,
        /** Der Haken (Ende des Seils, Anker der Last). */
        HOOK,
        /** Ein anderer beweglicher Block (Rahmen, Plattform, Frachtrahmen ...). */
        LOAD,
        /** Eine Winde oder ein Laufwagen: gehört nie zur Last. */
        DRIVE,
        /** Alles andere (Stein, Maschinen, Wasser ...). */
        OTHER
    }

    /** Die Welt, wie der Seilzug sie sieht. */
    public interface Field {

        Kind kindAt(BlockPos pos);

        boolean isLoaded(BlockPos pos);

        /** Darf hier ein Block hinwandern (leer, innerhalb der Höhengrenzen und der Weltgrenze)? */
        boolean isFree(BlockPos pos);

        /** Nimmt das Seilstück weg und gibt eine Beschreibung zurück, mit der es wieder hingesetzt werden kann. */
        Object takeRope(BlockPos pos);

        /** Setzt ein weggenommenes Seilstück genau wie vorher wieder hin (kein Gegenstand fällt). */
        void putBackRope(BlockPos pos, Object token);

        /** Das Seilstück ist endgültig weg. Ein von Hand gesetztes Seil fällt als Gegenstand heraus. */
        void releaseRope(BlockPos pos, Object token);

        /** Legt ein neues, von der Winde gelegtes Seilstück (fällt beim Abbauen nicht heraus). */
        void layRope(BlockPos pos);

        /** Bewegt das ganze Bauwerk einen Schritt. False = nichts wurde bewegt (alles zurückgesetzt). */
        boolean move(StructurePlan.Plan plan, Direction dir);
    }

    public enum Outcome {
        PLANNED, NO_HOOK, END, BLOCKED, TOO_BIG, UNLOADED, CONFLICT
    }

    /** Ergebnis der Seilsuche. "hook" ist null, wenn kein Haken gefunden wurde. */
    public record Probe(RopeScan.Status status, BlockPos hook, int length) {
    }

    /** Ein geplanter (oder gescheiterter) Schritt. Geplant heißt: Es wurde noch nichts verändert. */
    public static final class Move {
        public final Outcome outcome;
        /** Position des Hakens vor dem Schritt (null, wenn keiner da ist). */
        public final BlockPos hook;
        /** Seillänge vor dem Schritt in Blöcken. */
        public final int length;
        /** Anzahl der Blöcke der Last (mit Haken). */
        public final int blocks;
        final StructurePlan.Plan plan;
        final Direction direction;
        final BlockPos consumedRope;
        final BlockPos laidRope;

        private Move(Outcome outcome, BlockPos hook, int length, int blocks, StructurePlan.Plan plan,
                     Direction direction, BlockPos consumedRope, BlockPos laidRope) {
            this.outcome = outcome;
            this.hook = hook;
            this.length = length;
            this.blocks = blocks;
            this.plan = plan;
            this.direction = direction;
            this.consumedRope = consumedRope;
            this.laidRope = laidRope;
        }

        public boolean planned() {
            return outcome == Outcome.PLANNED;
        }

        /** Wo der Haken nach dem Schritt steht (nur bei einem geplanten Schritt sinnvoll). */
        public BlockPos newHook() {
            return direction == null ? hook : hook.relative(direction);
        }
    }

    private static Move failed(Outcome outcome, BlockPos hook, int length, int blocks) {
        return new Move(outcome, hook, length, blocks, null, null, null, null);
    }

    /** Die Zahl für die Oberfläche (siehe LiftStatus) zu einem gescheiterten Schritt. */
    public static int statusOf(Outcome outcome) {
        return switch (outcome) {
            case NO_HOOK -> LiftStatus.NO_HOOK;
            case END -> LiftStatus.END;
            case BLOCKED -> LiftStatus.BLOCKED;
            case TOO_BIG -> LiftStatus.TOO_BIG;
            case UNLOADED -> LiftStatus.UNLOADED;
            case CONFLICT -> LiftStatus.CONFLICT;
            case PLANNED -> LiftStatus.IDLE;
        };
    }

    private static RopeScan.Cell cellAt(Field field, BlockPos pos) {
        if (!field.isLoaded(pos)) {
            return RopeScan.Cell.UNLOADED;
        }
        return switch (field.kindAt(pos)) {
            case ROPE -> RopeScan.Cell.ROPE;
            case HOOK -> RopeScan.Cell.HOOK;
            case AIR -> RopeScan.Cell.AIR;
            default -> RopeScan.Cell.OTHER;
        };
    }

    private static boolean isLoad(Kind kind) {
        return kind == Kind.LOAD || kind == Kind.HOOK;
    }

    /**
     * Sucht von der Winde aus in Richtung "facing" den Haken. Seil und Lücken dazwischen sind erlaubt;
     * mit "fillGaps" werden Lücken sofort mit Seil gefüllt, damit die Verbindung sichtbar durchgehend ist.
     */
    public static Probe probe(Field field, BlockPos winch, Direction facing, int maxLength, boolean fillGaps) {
        RopeScan.Result scan = RopeScan.scan(distance -> cellAt(field, winch.relative(facing, distance)),
                maxLength + 1);
        if (scan.status() != RopeScan.Status.OK) {
            return new Probe(scan.status(), null, 0);
        }
        if (fillGaps) {
            for (int gap : scan.gaps()) {
                field.layRope(winch.relative(facing, gap));
            }
        }
        return new Probe(RopeScan.Status.OK, winch.relative(facing, scan.hookDistance()), scan.length());
    }

    /** Die Last unter dem Haken (nur zum Zählen und Anzeigen, es wird nichts verändert). */
    public static StructurePlan.Plan loadPlan(Field field, BlockPos hook, Direction direction, int maxBlocks) {
        return StructurePlan.plan(hook, direction, maxBlocks,
                p -> isLoad(field.kindAt(p)),
                field::isFree,
                field::isLoaded,
                p -> field.kindAt(p) == Kind.HOOK);
    }

    /**
     * Plant einen Schritt, ohne etwas zu verändern (außer Lücken im Seil zu füllen).
     *
     * @param sign      +1 = Seil ausgeben, -1 = Seil einholen
     * @param maxLength längstes erlaubtes Seil
     * @param maxBlocks größte erlaubte Last in Blöcken
     */
    public static Move plan(Field field, BlockPos winch, Direction facing, int sign, int maxLength, int maxBlocks) {
        Probe probe = probe(field, winch, facing, maxLength, true);
        if (probe.status() == RopeScan.Status.UNLOADED) {
            return failed(Outcome.UNLOADED, null, 0, 0);
        }
        if (probe.status() != RopeScan.Status.OK) {
            return failed(Outcome.NO_HOOK, null, 0, 0);
        }

        BlockPos hook = probe.hook();
        int length = probe.length();
        boolean payOut = sign > 0;
        int newLength = length + (payOut ? 1 : -1);
        if (newLength < 0 || newLength > maxLength) {
            return failed(Outcome.END, hook, length, 0);
        }

        Direction dir = payOut ? facing : facing.getOpposite();
        // Beim Einholen wandert der Haken in die Zelle des letzten Seilstücks. Das Stück wird vorher entfernt.
        BlockPos consumed = payOut ? null : hook.relative(dir);

        StructurePlan.Plan plan = StructurePlan.plan(hook, dir, maxBlocks,
                p -> isLoad(field.kindAt(p)),
                p -> p.equals(consumed) || field.isFree(p),
                field::isLoaded,
                p -> field.kindAt(p) == Kind.HOOK);
        int blocks = plan.positions().size();
        switch (plan.status()) {
            case TOO_BIG -> {
                return failed(Outcome.TOO_BIG, hook, length, blocks);
            }
            case UNLOADED -> {
                return failed(Outcome.UNLOADED, hook, length, blocks);
            }
            case CONFLICT -> {
                return failed(Outcome.CONFLICT, hook, length, blocks);
            }
            case BLOCKED -> {
                return failed(Outcome.BLOCKED, hook, length, blocks);
            }
            case OK -> {
                // weiter
            }
        }

        // Die Last darf nur über den Haken am Seil hängen. Berührt ein anderer Block der Last jetzt schon eine
        // Winde oder einen Laufwagen, ist sie fest damit verbunden: Das wird nicht bewegt (Konflikt). Würde der
        // Schritt einen Block der Last erst an eine Winde heranführen, ist der Weg versperrt. So kann sich der
        // Zug nie selbst festfahren: Aus einer erlaubten Stellung gibt es immer den Weg zurück.
        for (BlockPos pos : plan.positions()) {
            if (pos.equals(hook)) {
                continue;
            }
            int now = touchesDrive(field, pos);
            int next = touchesDrive(field, pos.relative(dir));
            if (now == TOUCH_UNLOADED || next == TOUCH_UNLOADED) {
                return failed(Outcome.UNLOADED, hook, length, blocks);
            }
            if (now == TOUCH_YES) {
                return failed(Outcome.CONFLICT, hook, length, blocks);
            }
            if (next == TOUCH_YES) {
                return failed(Outcome.BLOCKED, hook, length, blocks);
            }
        }

        return new Move(Outcome.PLANNED, hook, length, blocks, plan, dir, consumed, payOut ? hook : null);
    }

    private static final int TOUCH_NO = 0;
    private static final int TOUCH_YES = 1;
    private static final int TOUCH_UNLOADED = 2;

    /** Grenzt die Zelle an eine Winde oder einen Laufwagen? */
    private static int touchesDrive(Field field, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockPos neighbour = pos.relative(side);
            if (!field.isLoaded(neighbour)) {
                return TOUCH_UNLOADED;
            }
            if (field.kindAt(neighbour) == Kind.DRIVE) {
                return TOUCH_YES;
            }
        }
        return TOUCH_NO;
    }

    /**
     * Führt einen geplanten Schritt aus. Reihenfolge: Beim Einholen zuerst das Seilstück vor dem Haken
     * wegnehmen, dann das Bauwerk bewegen; beim Ausgeben zuerst bewegen, dann ins frei gewordene Feld ein Seilstück
     * legen. Scheitert die Bewegung, wird alles wie vorher hingestellt. Gibt true zurück, wenn bewegt wurde.
     */
    public static boolean execute(Field field, Move move) {
        if (move == null || !move.planned()) {
            return false;
        }
        Object token = null;
        if (move.consumedRope != null) {
            token = field.takeRope(move.consumedRope);
        }
        if (!field.move(move.plan, move.direction)) {
            if (move.consumedRope != null) {
                field.putBackRope(move.consumedRope, token);
            }
            return false;
        }
        if (move.consumedRope != null) {
            field.releaseRope(move.consumedRope, token);
        }
        if (move.laidRope != null) {
            field.layRope(move.laidRope);
        }
        return true;
    }
}
