package de.einfachgame.techcore.security;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Zahlencode-Kiste (27 Plätze) bzw. Industrie-Codekiste (54 Plätze). Rechtsklick öffnet das Zahlenschloss; erst
 * nach dem richtigen Code öffnet sich das Kisteninventar. Abbauen geht nur, wenn sie für dich entsperrt ist.
 * Trichter und Rohre kommen nicht an den Inhalt heran.
 */
public class CodeChestBlock extends BaseEntityBlock {

    public final int slots;

    public CodeChestBlock(int slots, Properties settings) {
        super(settings);
        this.slots = slots;
        this.registerDefaultState(this.getStateDefinition().any()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(BlockStateProperties.OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.OPEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CodeChestBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (placer instanceof Player p && world.getBlockEntity(pos) instanceof CodeChestBlockEntity be) {
            be.lock().claim(p);
            be.lockChanged();
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (player instanceof ServerPlayer sp) {
            KeypadNet.open(sp, pos, "");
        }
        return InteractionResult.SUCCESS;
    }

    /** Gesperrt: lässt sich nicht abbauen (auch nicht mit Spitzhacke). */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof LockedBlock locked && player.level() != null
                && !locked.lock().isUnlockedFor(player, player.level().getGameTime())) {
            return 0f;
        }
        return super.getDestroyProgress(state, player, world, pos);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return false;
    }

}
