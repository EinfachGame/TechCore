package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.AnchorBlockEntity;
import de.einfachgame.techcore.energy.EnergyConnectable;
import de.einfachgame.techcore.mover.MovableBlock;
import de.einfachgame.techcore.registry.ModMovers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Der Bauwerksanker: der Motor und die Steuerung eines beweglichen Bauwerks. Er gehört selbst zum Bauwerk.
 * Der Pfeil zeigt die Bewegungsrichtung (beim Setzen: wohin du schaust, auch nach oben oder unten).
 * Rechtsklick öffnet die Steuerung. Er braucht Strom aus dem Kabelnetz.
 */
public class AnchorBlock extends BaseEntityBlock implements MovableBlock, EnergyConnectable {


    public AnchorBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(BlockStateProperties.FACING, Direction.NORTH));
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(BlockStateProperties.FACING, context.getNearestLookingDirection());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AnchorBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                 BlockHitResult hit) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof AnchorBlockEntity anchor) {
            player.openMenu(anchor);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (world.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModMovers.ANCHOR_ENTITY, AnchorBlockEntity::tick);
    }
}
