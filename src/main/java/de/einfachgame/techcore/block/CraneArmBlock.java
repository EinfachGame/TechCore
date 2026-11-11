package de.einfachgame.techcore.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Das Kranarm-Stück: die Bahn für den Laufwagen. Mehrere Stücke in einer Reihe ergeben den Kranarm. Der Wagen
 * hängt direkt darunter und fährt in Richtung der Reihe. Der Kranarm selbst bewegt sich nicht.
 * Die Reihe zeigt in die Richtung, in die man schaut, wenn man das Stück setzt.
 */
public class CraneArmBlock extends Block {


    private static final VoxelShape SHAPE_X = Block.box(0, 0, 4, 16, 8, 12);
    private static final VoxelShape SHAPE_Z = Block.box(4, 0, 0, 12, 8, 16);

    public CraneArmBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_AXIS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, context.getHorizontalDirection().getAxis());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return state.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X ? SHAPE_X : SHAPE_Z;
    }
}
