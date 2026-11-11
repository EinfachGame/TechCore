package de.einfachgame.techcore.mover;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Die Planung eines Bewegungsschritts, ohne etwas zu verändern: Welche Blöcke gehören zum Bauwerk, ist der Weg
 * frei, und in welcher Reihenfolge müssen sie bewegt werden? Die Planung arbeitet nur mit Positionen und kann
 * deshalb getrennt getestet werden.
 */
public final class StructurePlan {

    private StructurePlan() {
    }

    public enum Status {
        OK, TOO_BIG, BLOCKED, UNLOADED, CONFLICT
    }

    /** Ergebnis: Status, alle Positionen des Bauwerks und die Bewegungs-Reihenfolge (vorderste zuerst). */
    public record Plan(Status status, Set<BlockPos> positions, List<BlockPos> order) {
    }

    /**
     * Plant einen Schritt von "anchor" aus in Richtung "dir".
     *
     * @param movable  ist an dieser Position ein beweglicher Block?
     * @param free     darf hier ein Block hinwandern (leer, in der Welt, innerhalb der Grenzen)?
     * @param loaded   ist der Bereich geladen?
     * @param isAnchor ist an dieser Position ein Bauwerksanker?
     */
    public static Plan plan(BlockPos anchor, Direction dir, int maxBlocks, Predicate<BlockPos> movable,
                            Predicate<BlockPos> free, Predicate<BlockPos> loaded, Predicate<BlockPos> isAnchor) {
        Set<BlockPos> found = new LinkedHashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        found.add(anchor);
        queue.add(anchor);

        // Verbundene bewegliche Blöcke sammeln. Jede Position wird nur einmal besucht (keine Endlosschleifen).
        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            for (Direction side : Direction.values()) {
                BlockPos next = current.relative(side);
                if (found.contains(next)) {
                    continue;
                }
                if (!loaded.test(next)) {
                    return new Plan(Status.UNLOADED, found, List.of());
                }
                if (!movable.test(next)) {
                    continue;
                }
                found.add(next);
                if (found.size() > maxBlocks) {
                    return new Plan(Status.TOO_BIG, found, List.of());
                }
                queue.add(next);
            }
        }

        int anchors = 0;
        for (BlockPos pos : found) {
            if (isAnchor.test(pos)) {
                anchors++;
            }
        }
        if (anchors != 1) {
            return new Plan(Status.CONFLICT, found, List.of());
        }

        // Jede Zielzelle, die nicht selbst zum Bauwerk gehört, muss frei und geladen sein.
        for (BlockPos pos : found) {
            BlockPos target = pos.relative(dir);
            if (found.contains(target)) {
                continue;
            }
            if (!loaded.test(target)) {
                return new Plan(Status.UNLOADED, found, List.of());
            }
            if (!free.test(target)) {
                return new Plan(Status.BLOCKED, found, List.of());
            }
        }

        // Vorderste Blöcke zuerst: So ist die Zielzelle jedes Blocks schon frei, wenn er an der Reihe ist.
        List<BlockPos> order = new ArrayList<>(found);
        order.sort((a, b) -> Integer.compare(depth(b, dir), depth(a, dir)));
        return new Plan(Status.OK, found, order);
    }

    /** Wie weit vorne ein Block in Bewegungsrichtung liegt. */
    public static int depth(BlockPos pos, Direction dir) {
        return pos.getX() * dir.getStepX() + pos.getY() * dir.getStepY() + pos.getZ() * dir.getStepZ();
    }

    /** Hilfsmittel für Tests: eine leere Menge. */
    static Set<BlockPos> none() {
        return new HashSet<>();
    }
}
