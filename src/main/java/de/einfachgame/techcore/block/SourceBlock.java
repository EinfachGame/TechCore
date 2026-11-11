package de.einfachgame.techcore.block;

import de.einfachgame.techcore.mechanical.MechanicalPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Grundlage der Antriebe (Elektromotor, Handkurbel). Die Vorderseite mit dem Wellenstumpf ist die
 * Abtriebsseite. Setzt man den Antrieb an einen Block, zeigt er auf diesen Block.
 */
public abstract class SourceBlock extends BaseEntityBlock implements MechanicalPart {

    protected SourceBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(BlockStateProperties.FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(BlockStateProperties.FACING, context.getClickedFace().getOpposite());
    }

    @Override
    public boolean connects(Level world, BlockPos pos, BlockState state, Direction side) {
        return side == state.getValue(BlockStateProperties.FACING);
    }

    @Override
    public boolean isLeaf() {
        return true;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }
}
