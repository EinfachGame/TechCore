package de.einfachgame.techcore.construct;

import de.einfachgame.techcore.registry.ModConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Kolbenstange des Mechanischen Kolbens (entsteht beim Ausfahren, kein eigenes Item). Fehlt hinter ihr die Stange
 * oder der Kolben, verschwindet sie (so bleiben nach dem Abbauen keine Stangen stehen).
 */
public class PistonPoleBlock extends Block {

    public static final BooleanProperty HEAD = BooleanProperty.create("head");

    public PistonPoleBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(BlockStateProperties.FACING, Direction.NORTH)
                .setValue(HEAD, true));
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.FACING, HEAD);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader world, ScheduledTickAccess tickView,
                                                   BlockPos pos, Direction direction, BlockPos neighborPos,
                                                   BlockState neighborState, RandomSource random) {
        Direction facing = state.getValue(BlockStateProperties.FACING);
        if (direction == facing.getOpposite()) {
            boolean ok = (neighborState.is(this) && neighborState.getValue(BlockStateProperties.FACING) == facing)
                    || (neighborState.is(ModConstruct.MECHANICAL_PISTON)
                    && neighborState.getValue(BlockStateProperties.FACING) == facing);
            if (!ok) {
                return Blocks.AIR.defaultBlockState();
            }
        }
        return state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        Direction f = state.getValue(BlockStateProperties.FACING);
        VoxelShape rod = switch (f.getAxis()) {
            case X -> Block.box(0, 6, 6, 16, 10, 10);
            case Y -> Block.box(6, 0, 6, 10, 16, 10);
            case Z -> Block.box(6, 6, 0, 10, 10, 16);
        };
        if (!state.getValue(HEAD)) {
            return rod;
        }
        VoxelShape plate = switch (f) {
            case NORTH -> Block.box(0, 0, 0, 16, 16, 4);
            case SOUTH -> Block.box(0, 0, 12, 16, 16, 16);
            case WEST -> Block.box(0, 0, 0, 4, 16, 16);
            case EAST -> Block.box(12, 0, 0, 16, 16, 16);
            case UP -> Block.box(0, 12, 0, 16, 16, 16);
            case DOWN -> Block.box(0, 0, 0, 16, 4, 16);
        };
        return Shapes.or(rod, plate);
    }
}
