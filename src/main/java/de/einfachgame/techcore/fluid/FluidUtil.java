package de.einfachgame.techcore.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Hilfen zum Verschieben von Flüssigkeiten zwischen Blöcken. Nichts entsteht doppelt, nichts geht verloren. */
public final class FluidUtil {

    private FluidUtil() {
    }

    public static FluidHolder holderAt(Level world, BlockPos pos) {
        if (!world.hasChunkAt(pos)) {
            return null;
        }
        BlockEntity be = world.getBlockEntity(pos);
        return be instanceof FluidHolder h ? h : null;
    }

    /** Schiebt bis zu "max" der Sorte aus dem Speicher in den Nachbarn in Richtung "dir". */
    public static int push(Level world, BlockPos pos, FluidTank from, Direction dir, int max) {
        if (from.amount() <= 0) {
            return 0;
        }
        FluidHolder target = holderAt(world, pos.relative(dir));
        if (target == null) {
            return 0;
        }
        FluidType type = from.type();
        int can = target.acceptFluid(type, Math.min(max, from.amount()), dir.getOpposite(), true);
        if (can <= 0) {
            return 0;
        }
        int taken = from.extract(type, can, false);
        int put = target.acceptFluid(type, taken, dir.getOpposite(), false);
        if (put < taken) {
            from.insert(type, taken - put, false); // zurück, nichts geht verloren
        }
        return put;
    }

    /** Schiebt in alle Nachbarn, die aufnehmen (Reihenfolge rundum, damit sich alles gleichmäßig verteilt). */
    public static int pushAround(Level world, BlockPos pos, FluidTank from, int maxEach) {
        int moved = 0;
        int start = (int) (world.getGameTime() % 6);
        for (int i = 0; i < 6; i++) {
            moved += push(world, pos, from, Direction.values()[(start + i) % 6], maxEach);
        }
        return moved;
    }
}
