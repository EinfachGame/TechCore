package de.einfachgame.techcore.economy;

import de.einfachgame.techcore.energy.EnergyConnectable;
import de.einfachgame.techcore.fluid.FluidConnectable;
import de.einfachgame.techcore.registry.ModEconomy;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
 * Strom- bzw. Wasserzähler. Hinten: Anschluss des Verkäufers, vorne (Pfeil): Anschluss des Käufers.
 * Besitzer: Rechtsklick Preis +1, Schleichen + Rechtsklick Preis -1.
 * Andere Spieler: Rechtsklick = Vertrag abschließen, Schleichen + Rechtsklick = Vertrag kündigen.
 */
public class UtilityMeterBlock extends BaseEntityBlock {

    public UtilityMeterBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(BlockStateProperties.HORIZONTAL_FACING,
                Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }

    /** Der Pfeil (Ausgang zum Käufer) zeigt vom Spieler weg. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                context.getHorizontalDirection());
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (!world.isClientSide() && placer instanceof Player p && world.getBlockEntity(pos) instanceof UtilityMeterBlockEntity be) {
            Economy.rememberName(p.getUUID(), p.getName().getString());
            be.setOwner(p.getUUID());
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (world.isClientSide() || !(world.getBlockEntity(pos) instanceof UtilityMeterBlockEntity be)) {
            return InteractionResult.SUCCESS;
        }
        Economy.rememberName(player.getUUID(), player.getName().getString());
        Component unit = Component.translatable(be.isWater() ? "unit.techcore.water" : "unit.techcore.energy");
        if (be.owner() == null) {
            be.setOwner(player.getUUID());
        }
        if (player.getUUID().equals(be.owner())) {
            be.setPrice(be.price() + (player.isShiftKeyDown() ? -1 : 1));
            player.sendOverlayMessage(Component.translatable("message.techcore.meter.price", be.price(), unit)
                    .withStyle(ChatFormatting.GOLD));
        } else if (player.isShiftKeyDown()) {
            if (player.getUUID().equals(be.customer())) {
                be.setCustomer(null);
                player.sendOverlayMessage(Component.translatable("message.techcore.meter.cancelled"));
            }
        } else if (be.customer() == null) {
            be.setCustomer(player.getUUID());
            player.sendSystemMessage(Component.translatable("message.techcore.meter.signed",
                    Economy.nameOf(be.owner()), be.price(), unit).withStyle(ChatFormatting.GREEN));
        } else {
            player.sendOverlayMessage(Component.translatable("message.techcore.meter.info",
                    Economy.nameOf(be.owner()), Economy.nameOf(be.customer()), be.price(), unit));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new UtilityMeterBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() ? null
                : createTickerHelper(type, ModEconomy.METER_ENTITY, UtilityMeterBlockEntity::tick);
    }

    /** Stromzähler: Kabel verbinden sich, die Netze bleiben aber getrennt. */
    public static class Power extends UtilityMeterBlock implements EnergyConnectable {
        public Power(Properties settings) {
            super(settings);
        }
    }

    /** Wasserzähler: Rohre verbinden sich. */
    public static class Water extends UtilityMeterBlock implements FluidConnectable {
        public Water(Properties settings) {
            super(settings);
        }
    }
}
