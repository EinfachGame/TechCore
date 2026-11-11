package de.einfachgame.techcore.economy;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Bankautomat: Erze, Barren und Edelsteine einzahlen (Rechtsklick mit dem Stapel in der Hand), der Wert wird in
 * Groschen gutgeschrieben. Mit leerer Hand: Kontostand. Schleichen + leere Hand: Wertetabelle.
 */
public class AtmBlock extends Block {

    public AtmBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(BlockStateProperties.HORIZONTAL_FACING,
                Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        int value = Economy.valueOf(stack.getItem());
        if (value <= 0) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!world.isClientSide()) {
            int count = stack.getCount();
            long total = (long) value * count;
            Economy.rememberName(player.getUUID(), player.getName().getString());
            Economy.add(player.getUUID(), total, "Einzahlung: " + count + "x " + stack.getHoverName().getString());
            stack.shrink(count);
            world.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.6f, 1.4f);
            player.sendOverlayMessage(Component.translatable("message.techcore.atm.deposit", total,
                    Economy.balance(player.getUUID())).withStyle(ChatFormatting.GOLD));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!world.isClientSide()) {
            Economy.rememberName(player.getUUID(), player.getName().getString());
            if (player.isShiftKeyDown()) {
                StringBuilder b = new StringBuilder();
                int i = 0;
                for (var e : Economy.values().entrySet()) {
                    if (i++ > 0) {
                        b.append(", ");
                    }
                    b.append(e.getKey().replace('_', ' ')).append(' ').append(e.getValue());
                }
                player.sendSystemMessage(Component.translatable("message.techcore.atm.rates", b.toString()));
            } else {
                player.sendOverlayMessage(Component.translatable("message.techcore.atm.balance",
                        Economy.balance(player.getUUID())).withStyle(ChatFormatting.GOLD));
            }
        }
        return InteractionResult.SUCCESS;
    }
}
