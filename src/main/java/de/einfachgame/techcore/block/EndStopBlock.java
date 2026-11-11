package de.einfachgame.techcore.block;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Der Endanschlag: ein fester Prellbock am Ende der Strecke. Eine Lore, die dagegen fährt, bleibt stehen
 * (wie an jedem festen Block). Er steht quer zur Fahrtrichtung, in die du beim Setzen schaust.
 */
public class EndStopBlock extends Block {


    public EndStopBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(BlockStateProperties.HORIZONTAL_AXIS,
                Direction.Axis.Z));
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
}
