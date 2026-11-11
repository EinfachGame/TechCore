package de.einfachgame.techcore.construct;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * Verschiebt einzelne Blöcke samt Inhalt (Kisten, Maschinen, Schilder ...). Der Inhalt wird als Daten kopiert und
 * der alte Block ohne Herausfallen entfernt, so wird nichts verdoppelt und nichts geht verloren.
 */
public final class BlockMoving {

    /** Setzen ohne Drops, ohne Ersetz-Rückrufe, ohne Nachbar-Updates (die kommen gesammelt danach). */
    public static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_SUPPRESS_DROPS
            | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;

    private BlockMoving() {
    }

    /** Darf dieser Block verschoben werden? (Grundgestein, Portale usw. nicht.) */
    public static boolean canMove(Level world, BlockPos pos, BlockState state) {
        if (state.isAir()) {
            return false;
        }
        if (state.getDestroySpeed(world, pos) < 0) {
            return false;
        }
        return switch (state.getPistonPushReaction()) {
            case IMMOVEABLE -> false;
            default -> true;
        };
    }

    /** Wird der Block beim Schieben zerstört (Blumen, Fackeln, Türen ...)? */
    public static boolean breaksWhenPushed(BlockState state) {
        return switch (state.getPistonPushReaction()) {
            case POPPED -> true;
            default -> state.canBeReplaced();
        };
    }

    /** Bewegt einen Block von "from" nach "to" (das Ziel muss frei sein). */
    public static void move(Level world, BlockPos from, BlockPos to) {
        BlockState state = world.getBlockState(from);
        BlockEntity old = world.getBlockEntity(from);
        CompoundTag data = old != null ? old.saveWithoutMetadata(world.registryAccess()) : null;
        if (old != null) {
            world.removeBlockEntity(from);
        }
        world.setBlock(from, Blocks.AIR.defaultBlockState(), FLAGS);
        world.setBlock(to, state, FLAGS);
        if (data != null) {
            BlockEntity fresh = world.getBlockEntity(to);
            if (fresh != null) {
                fresh.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), data));
                fresh.setChanged();
            }
        }
    }

    /** Nach dem Verschieben: Nachbarn informieren (Redstone, Kabel, Rohre verbinden sich neu). */
    public static void update(Level world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        world.updateNeighborsAt(pos, state.getBlock());
        state.updateNeighbourShapes(world, pos, Block.UPDATE_ALL);
    }
}
