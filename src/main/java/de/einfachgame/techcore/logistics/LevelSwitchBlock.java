package de.einfachgame.techcore.logistics;

import de.einfachgame.techcore.registry.ModLogistics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
 * Füllstandsschalter (Schwellenwertschalter): misst die Kiste oder Maschine vor sich. Ab der eingestellten Füllung
 * gibt er volles Redstone-Signal. Rechtsklick +5 %, Schleichen -5 %, mit Hebel in der Hand: umkehren.
 * Damit lassen sich z. B. Maschinen anhalten, wenn das Lager voll ist.
 */
public class LevelSwitchBlock extends BaseEntityBlock {

    public LevelSwitchBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(BlockStateProperties.POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // Die Messseite zeigt auf den angeklickten Block (oder in Blickrichtung)
        Direction d = context.getClickedFace().getAxis().isHorizontal() ? context.getClickedFace().getOpposite()
                : context.getHorizontalDirection();
        return this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, d);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter world, BlockPos pos, Direction direction) {
        return state.getValue(BlockStateProperties.POWERED) ? 15 : 0;
    }

    @Override
    protected InteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level world,
                                          BlockPos pos, Player player, net.minecraft.world.InteractionHand hand,
                                          BlockHitResult hit) {
        if (!stack.is(net.minecraft.world.item.Items.LEVER)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof ControlBlockEntity be) {
            be.toggleInverted();
            player.sendOverlayMessage(Component.translatable(be.inverted() ? "message.techcore.level_switch.inverted"
                    : "message.techcore.level_switch.normal"));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof ControlBlockEntity be) {
            be.change(player.isShiftKeyDown() ? -5 : 5);
            player.sendOverlayMessage(Component.translatable("message.techcore.level_switch.set", be.setting(),
                    be.lastFill() < 0 ? "-" : be.lastFill() + " %"));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ControlBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        return world.isClientSide() ? null
                : createTickerHelper(type, ModLogistics.CONTROL_ENTITY, ControlBlockEntity::tick);
    }
}
