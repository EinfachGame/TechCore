package de.einfachgame.techcore.reactor;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/** Reaktor-Kontrollterminal: öffnet die Steuerung des nächsten Reaktors im Umkreis von 16 Blöcken. */
public class ReactorTerminalBlock extends Block {

    public ReactorTerminalBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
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
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ReactorControllerBlockEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-16, -8, -16), pos.offset(16, 8, 16))) {
            if (world.getBlockEntity(p) instanceof ReactorControllerBlockEntity c) {
                double d = p.distSqr(pos);
                if (d < bestD) {
                    bestD = d;
                    best = c;
                }
            }
        }
        if (best == null) {
            player.sendOverlayMessage(Component.translatable("message.techcore.reactor_terminal.none")
                    .withStyle(ChatFormatting.RED));
        } else {
            best.recheck();
            player.openMenu(best);
        }
        return InteractionResult.SUCCESS;
    }
}
