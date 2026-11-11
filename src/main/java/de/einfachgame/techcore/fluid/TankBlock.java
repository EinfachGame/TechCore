package de.einfachgame.techcore.fluid;

import de.einfachgame.techcore.registry.ModSteam;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Tank mit Glaswänden: Man sieht Füllstand und Sorte. Mit Eimern füllen und leeren, Rechtsklick zeigt den Inhalt.
 * Tanks übereinander laufen nach unten zusammen.
 */
public class TankBlock extends BaseEntityBlock implements FluidConnectable {

    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 8);
    public static final IntegerProperty FLUID = IntegerProperty.create("fluid", 0, 7);

    public TankBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(LEVEL, 0).setValue(FLUID, 0));
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL, FLUID);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos,
                                         Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(world.getBlockEntity(pos) instanceof TankBlockEntity tank)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        FluidType fill = stack.is(Items.WATER_BUCKET) ? FluidType.WATER
                : stack.is(Items.LAVA_BUCKET) ? FluidType.LAVA : null;
        if (fill != null) {
            if (!world.isClientSide()) {
                if (tank.acceptFluid(fill, 1000, Direction.UP, true) == 1000) {
                    tank.acceptFluid(fill, 1000, Direction.UP, false);
                    if (!player.isCreative()) {
                        player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                    }
                    world.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1f, 1f);
                } else {
                    player.sendOverlayMessage(Component.translatable("message.techcore.tank.no_room"));
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(Items.BUCKET)) {
            if (!world.isClientSide()) {
                FluidType type = tank.tank().type();
                if ((type == FluidType.WATER || type == FluidType.LAVA) && tank.tank().amount() >= 1000) {
                    tank.drainFluid(type, 1000, Direction.UP, false);
                    ItemStack filled = new ItemStack(type == FluidType.WATER ? Items.WATER_BUCKET : Items.LAVA_BUCKET);
                    stack.consume(1, player);
                    if (stack.isEmpty()) {
                        player.setItemInHand(hand, filled);
                    } else if (!player.getInventory().add(filled)) {
                        player.getInventory().placeItemBackInInventory(filled, net.minecraft.util.Prediction.SERVER_ONLY);
                    }
                    world.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1f, 1f);
                } else {
                    player.sendOverlayMessage(Component.translatable("message.techcore.tank.not_enough"));
                }
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof TankBlockEntity tank) {
            player.sendOverlayMessage(Component.translatable("message.techcore.tank.info", tank.tank().describe()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TankBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        if (world.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModSteam.TANK_ENTITY, TankBlockEntity::tick);
    }
}
