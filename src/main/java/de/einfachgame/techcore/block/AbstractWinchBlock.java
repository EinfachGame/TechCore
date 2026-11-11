package de.einfachgame.techcore.block;

import de.einfachgame.techcore.mover.MovableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Gemeinsame Grundlage der beiden Winden (mechanisch und mit Motor). Der Pfeil zeigt die Seilrichtung: beim Setzen
 * dorthin, wohin du schaust (auch nach unten oder oben). Hocken und Rechtsklick dreht die Winde weiter.
 * Eine Winde gehört zum beweglichen Bauwerk, damit ein Laufwagen sie mitnehmen kann. Zur Last gehört sie nie.
 */
public abstract class AbstractWinchBlock extends BaseEntityBlock implements MovableBlock {

    /** Namen der Richtungen in der Reihenfolge von Direction: unten, oben, Norden, Süden, Westen, Osten. */
    private static final String[] DIRECTION_KEYS = {"down", "up", "north", "south", "west", "east"};

    protected AbstractWinchBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(BlockStateProperties.FACING, Direction.DOWN));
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
                player.sendOverlayMessage(Component.translatable("message.techcore.winch.facing",
                        Component.translatable("gui.techcore.mover.dir." + DIRECTION_KEYS[next.ordinal()])));
            } else {
                useWinch(world, pos, player);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Rechtsklick ohne Hocken (nur auf dem Server): Anzeige oder Oberfläche. */
    protected abstract void useWinch(Level world, BlockPos pos, Player player);
}
