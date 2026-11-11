package de.einfachgame.techcore.industry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
 * Block der Industriemaschinen. Rechtsklick öffnet das Inventar, Schleichen + Rechtsklick zeigt den Zustand,
 * Rechtsklick mit einem Upgrade baut es ein. Die Vorderseite zeigt zum Spieler.
 */
public abstract class IndustrialMachineBlock extends BaseEntityBlock {

    protected IndustrialMachineBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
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
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** Hat die Maschine ein Inventar-Menü? */
    protected boolean hasMenu() {
        return true;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos,
                                         Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof UpgradeItem upgrade) {
            if (!world.isClientSide() && world.getBlockEntity(pos) instanceof IndustrialMachineBlockEntity be) {
                UpgradeType type = upgrade.upgradeType();
                if (!be.acceptsUpgrade(type)) {
                    player.sendOverlayMessage(Component.translatable("message.techcore.upgrade.not_here"));
                } else if (be.upgrades().add(type)) {
                    stack.consume(1, player);
                    be.onUpgradesChanged();
                    player.sendOverlayMessage(Component.translatable("message.techcore.upgrade.added",
                            Component.translatable("item.techcore." + type.key() + "_upgrade"), be.upgrades().get(type),
                            UpgradeType.MAX));
                } else {
                    player.sendOverlayMessage(Component.translatable("message.techcore.upgrade.full"));
                }
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof IndustrialMachineBlockEntity be) {
            if (player.isShiftKeyDown() || !hasMenu()) {
                java.util.List<Component> lines = new java.util.ArrayList<>();
                be.appendDiagnosis(lines);
                player.sendSystemMessage(Component.empty().append(getName()).append(": ").append(be.machineStatus().text()));
                for (Component line : lines) {
                    player.sendSystemMessage(Component.literal("  ").append(line));
                }
            } else {
                player.openMenu(be);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
