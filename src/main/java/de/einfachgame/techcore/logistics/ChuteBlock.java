package de.einfachgame.techcore.logistics;

import de.einfachgame.techcore.registry.ModLogistics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Rutsche: senkrechter Itemweg nach unten (siehe ChuteBlockEntity). */
public class ChuteBlock extends BaseEntityBlock {

    private static final VoxelShape SHAPE = Shapes.join(Block.box(2, 0, 2, 14, 16, 14),
            Block.box(4, 2, 4, 12, 16, 12), net.minecraft.world.phys.shapes.BooleanOp.ONLY_FIRST);

    public ChuteBlock(Properties settings) {
        super(settings);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChuteBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type, ModLogistics.CHUTE_ENTITY, ChuteBlockEntity::tick);
    }
}
