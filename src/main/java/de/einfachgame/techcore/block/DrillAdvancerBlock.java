package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.DrillAdvancerBlockEntity;
import de.einfachgame.techcore.registry.ModMachines;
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
 * Der Bohrvortrieb. Er schiebt die ganze Bohrmaschine (mit Motor, Generator, Akkus, Wellen, Kabeln, Rahmen ...)
 * von selbst einen Block weiter, sobald die Bohrmaschine den Weg frei gebohrt hat. Der Pfeil zeigt die
 * Fahrtrichtung; beim Setzen zeigt er in den Block, den du anklickst (wie bei der Bohrmaschine).
 * Rechtsklick zeigt den Zustand, Hocken und Rechtsklick dreht ihn. Ein Redstone-Signal hält ihn an.
 */
public class DrillAdvancerBlock extends BaseEntityBlock {


    public DrillAdvancerBlock(Properties settings) {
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DrillAdvancerBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                 BlockHitResult hit) {
        if (!world.isClientSide()) {
            if (player.isShiftKeyDown()) {
                Direction[] all = Direction.values();
                Direction next = all[(state.getValue(BlockStateProperties.FACING).ordinal() + 1) % all.length];
                world.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.FACING, next));
            }
            if (world.getBlockEntity(pos) instanceof DrillAdvancerBlockEntity advancer) {
                advancer.report(player, world.getBlockState(pos).getValue(BlockStateProperties.FACING));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (world.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModMachines.ADVANCER_ENTITY, DrillAdvancerBlockEntity::tick);
    }
}
