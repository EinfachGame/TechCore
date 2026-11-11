package de.einfachgame.techcore.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Schaltgetriebe: gibt die Drehung weiter wie eine Welle. Mit Redstone-Signal kehrt es die Drehrichtung auf der
 * anderen Seite um (wie eine Richtungsumkehr, aber schaltbar). Damit lassen sich Kolben, Winden und Förderwege
 * per Redstone vor- und zurückfahren.
 */
public class GearshiftBlock extends AxisPartBlock {

    public GearshiftBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.defaultBlockState().setValue(BlockStateProperties.POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlockStateProperties.POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return super.getStateForPlacement(context).setValue(BlockStateProperties.POWERED,
                context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level world, BlockPos pos, Block block, Orientation orientation,
                                   boolean moved) {
        boolean powered = world.hasNeighborSignal(pos);
        if (powered != state.getValue(BlockStateProperties.POWERED)) {
            world.setBlock(pos, state.setValue(BlockStateProperties.POWERED, powered), 3);
        }
    }

    @Override
    public int edgeSign(BlockState state, Direction side) {
        if (!state.getValue(BlockStateProperties.POWERED)) {
            return 1;
        }
        return side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? -1 : 1;
    }

    @Override
    protected VoxelShape shapeFor(Direction.Axis axis) {
        return Shapes.or(box(axis, 6, 10, 0, 16), box(axis, 3, 13, 4, 12));
    }
}
