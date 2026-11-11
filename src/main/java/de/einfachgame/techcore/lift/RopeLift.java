package de.einfachgame.techcore.lift;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.block.AbstractWinchBlock;
import de.einfachgame.techcore.block.HookBlock;
import de.einfachgame.techcore.block.LiftStopBlock;
import de.einfachgame.techcore.block.RopeBlock;
import de.einfachgame.techcore.block.TrolleyBlock;
import de.einfachgame.techcore.mover.MovableBlock;
import de.einfachgame.techcore.mover.StructureMover;
import de.einfachgame.techcore.mover.StructurePlan;
import de.einfachgame.techcore.registry.ModLifts;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Die Verbindung zwischen der Seilzug-Logik (LiftCore) und der echten Minecraft-Welt: Wie sieht eine Zelle aus,
 * wie wird ein Seilstück gelegt oder entfernt, wie wird das Bauwerk bewegt. Dazu ein paar Hilfen für Winden,
 * Haken und Endanschläge.
 */
public final class RopeLift {

    private RopeLift() {
    }

    /** Seilstücke melden Nachbarn und Clients wie jeder normale Blockwechsel. */
    private static final int ROPE_FLAGS = Block.UPDATE_ALL;

    /** Die echte Welt als Field für LiftCore. */
    public static final class WorldField implements LiftCore.Field {

        private final Level world;
        private final Direction facing;

        /** "facing" ist die Seilrichtung der Winde (bestimmt die Achse neu gelegter Seilstücke). */
        public WorldField(Level world, Direction facing) {
            this.world = world;
            this.facing = facing;
        }

        @Override
        public LiftCore.Kind kindAt(BlockPos pos) {
            BlockState state = world.getBlockState(pos);
            if (state.isAir()) {
                return LiftCore.Kind.AIR;
            }
            Block block = state.getBlock();
            if (block instanceof RopeBlock) {
                return LiftCore.Kind.ROPE;
            }
            if (block instanceof HookBlock) {
                return LiftCore.Kind.HOOK;
            }
            if (block instanceof AbstractWinchBlock || block instanceof TrolleyBlock) {
                return LiftCore.Kind.DRIVE;
            }
            if (block instanceof MovableBlock) {
                return LiftCore.Kind.LOAD;
            }
            return LiftCore.Kind.OTHER;
        }

        @Override
        public boolean isLoaded(BlockPos pos) {
            return isChunkLoaded(world, pos);
        }

        @Override
        public boolean isFree(BlockPos pos) {
            return world.getBlockState(pos).isAir() && !world.isOutsideBuildHeight(pos)
                    && world.getWorldBorder().isWithinBounds(pos);
        }

        @Override
        public Object takeRope(BlockPos pos) {
            BlockState state = world.getBlockState(pos);
            world.setBlock(pos, Blocks.AIR.defaultBlockState(), ROPE_FLAGS);
            return state;
        }

        @Override
        public void putBackRope(BlockPos pos, Object token) {
            world.setBlock(pos, (BlockState) token, ROPE_FLAGS);
        }

        @Override
        public void releaseRope(BlockPos pos, Object token) {
            BlockState state = (BlockState) token;
            if (state.hasProperty(RopeBlock.MANUAL) && state.getValue(RopeBlock.MANUAL)) {
                // Ein von Hand gesetztes Seil geht nicht verloren: Es fällt als Gegenstand heraus.
                Block.dropResources(state, world, pos);
            }
        }

        @Override
        public void layRope(BlockPos pos) {
            if (world.getBlockState(pos).isAir()) {
                world.setBlock(pos, ModLifts.ROPE.defaultBlockState()
                        .setValue(BlockStateProperties.AXIS, facing.getAxis())
                        .setValue(RopeBlock.MANUAL, false), ROPE_FLAGS);
            }
        }

        @Override
        public boolean move(StructurePlan.Plan plan, Direction dir) {
            List<Entity> riders = StructureMover.collectRiders(world, plan.order());
            if (StructureMover.blockedByLiving(world, plan, dir, riders)) {
                return false;
            }
            return StructureMover.apply(world, plan.order(), dir, riders);
        }
    }

    public static boolean isChunkLoaded(Level world, BlockPos pos) {
        return world.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }

    /** Was die Winde im Ruhezustand über ihr Seil und ihre Last weiß (für Anzeige und Leistungsbedarf). */
    public record Info(boolean hook, BlockPos hookPos, int length, int blocks, int status) {
    }

    /**
     * Untersucht Seil und Last (füllt dabei Lücken im Seil). "status" ist ein Zustand aus LiftStatus:
     * NO_HOOK, UNLOADED, TOO_BIG, CONFLICT oder IDLE, wenn alles in Ordnung ist.
     */
    public static Info inspect(Level world, BlockPos winch, Direction facing) {
        WorldField field = new WorldField(world, facing);
        LiftCore.Probe probe = LiftCore.probe(field, winch, facing, TechCoreConfig.ROPE_MAX_LENGTH, true);
        if (probe.status() == RopeScan.Status.UNLOADED) {
            return new Info(false, null, 0, 0, LiftStatus.UNLOADED);
        }
        if (probe.status() != RopeScan.Status.OK) {
            return new Info(false, null, 0, 0, LiftStatus.NO_HOOK);
        }
        StructurePlan.Plan plan = LiftCore.loadPlan(field, probe.hook(), facing, TechCoreConfig.MOVER_MAX_BLOCKS);
        int status = switch (plan.status()) {
            case TOO_BIG -> LiftStatus.TOO_BIG;
            case CONFLICT -> LiftStatus.CONFLICT;
            case UNLOADED -> LiftStatus.UNLOADED;
            default -> LiftStatus.IDLE;
        };
        return new Info(true, probe.hook(), probe.length(), plan.positions().size(), status);
    }

    /**
     * Steht neben dieser Zelle ein Endanschlag? Nicht geladene Nachbarzellen werden nie angefasst.
     */
    public static boolean stopNear(Level world, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockPos neighbour = pos.relative(side);
            if (isChunkLoaded(world, neighbour) && world.getBlockState(neighbour).getBlock() instanceof LiftStopBlock) {
                return true;
            }
        }
        return false;
    }

    /**
     * Sucht von einem Haken aus die Winde, an der er hängt: Von jeder Seite her dem Seil nach oben folgen
     * (oder die Winde steht direkt am Haken). Gibt die Position der Winde zurück, sonst null.
     */
    public static BlockPos findWinch(Level world, BlockPos hook) {
        for (Direction toward : Direction.values()) {
            for (int distance = 1; distance <= TechCoreConfig.ROPE_MAX_LENGTH + 1; distance++) {
                BlockPos cell = hook.relative(toward, distance);
                if (!isChunkLoaded(world, cell)) {
                    break;
                }
                BlockState state = world.getBlockState(cell);
                if (state.getBlock() instanceof AbstractWinchBlock
                        && state.getValue(BlockStateProperties.FACING) == toward.getOpposite()) {
                    return cell;
                }
                boolean rope = state.getBlock() instanceof RopeBlock
                        && state.getValue(BlockStateProperties.AXIS) == toward.getAxis();
                if (!rope) {
                    break;
                }
            }
        }
        return null;
    }
}
