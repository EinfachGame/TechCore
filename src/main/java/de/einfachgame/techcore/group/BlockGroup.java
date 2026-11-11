package de.einfachgame.techcore.group;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Findet Gruppen gleicher Blöcke, die sich berühren (zum Beispiel mehrere Akkus nebeneinander). So verhalten sie
 * sich wie ein einziges großes Gerät. Es werden nur geladene Bereiche durchsucht, höchstens {@link #MAX} Blöcke.
 */
public final class BlockGroup {

    public static final int MAX = 64;

    private BlockGroup() {
    }

    /**
     * Alle Blöcke der Gruppe, beginnend bei "start".
     *
     * @param belongs gehört der Nachbar (Position, Zustand) zur selben Gruppe wie der Startblock?
     */
    public static List<BlockPos> collect(Level world, BlockPos start, BiPredicate<BlockPos, BlockState> belongs) {
        List<BlockPos> result = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        BlockPos first = start.immutable();
        seen.add(first);
        queue.add(first);
        while (!queue.isEmpty() && result.size() < MAX) {
            BlockPos current = queue.poll();
            result.add(current);
            for (Direction dir : Direction.values()) {
                BlockPos next = current.relative(dir);
                if (seen.contains(next)
                        || !world.getChunkSource().hasChunk(next.getX() >> 4, next.getZ() >> 4)) {
                    continue;
                }
                if (belongs.test(next, world.getBlockState(next))) {
                    seen.add(next.immutable());
                    queue.add(next.immutable());
                }
            }
        }
        return result;
    }

    /** Ist "pos" der Anführer der Gruppe (die Position mit der kleinsten Zahl)? Nur er verteilt gemeinsam. */
    public static boolean isLeader(BlockPos pos, List<BlockPos> group) {
        long own = pos.asLong();
        for (BlockPos other : group) {
            if (other.asLong() < own) {
                return false;
            }
        }
        return true;
    }

    /** Teilt eine große Zahl in zwei Teile, die einzeln an die Oberfläche geschickt werden können. */
    public static int low(int value) {
        return value & 0x7FFF;
    }

    public static int high(int value) {
        return value >>> 15;
    }

    public static int join(int low, int high) {
        return (high << 15) | (low & 0x7FFF);
    }
}
