package de.einfachgame.techcore.ropeway;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Stützenkopf einer Seilbahn: Querträger mit Rollenbatterien links und rechts. Er sitzt oben auf einem Mast, den du
 * selbst baust (zum Beispiel aus Gittern oder Stahlplatten), mindestens 4 Blöcke über dem Boden. AXIS ist die
 * Richtung der Strecke; das Bauwerkzeug dreht den Kopf beim Verbinden passend.
 */
public class RopewayPylonBlock extends Block {

    private static final VoxelShape SHAPE = Shapes.or(Block.box(5, 0, 5, 11, 12, 11), Block.box(0, 10, 0, 16, 14, 16));

    public RopewayPylonBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any()
                .setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.Z));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_AXIS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS,
                context.getHorizontalDirection().getAxis());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
