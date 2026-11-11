package de.einfachgame.techcore.security;

import de.einfachgame.techcore.registry.ModSecurity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Zahlencode-Tür (normale Minecraft-Tür mit Ober- und Unterteil). Rechtsklick auf die geschlossene Tür öffnet das
 * Zahlenschloss, eine offene Tür schließt man mit Rechtsklick. Sie schließt nach der Autosperre-Zeit von selbst.
 * Redstone öffnet sie nur, wenn der Besitzer das erlaubt hat. Gesperrt lässt sie sich nicht abbauen.
 * Die große Fabriktür öffnet gleiche Türen direkt daneben mit (Doppeltür bis 2 Flügel je Seite).
 */
public class CodeDoorBlock extends DoorBlock implements EntityBlock {

    public final boolean factory;

    public CodeDoorBlock(BlockSetType type, boolean factory, Properties settings) {
        super(type, settings);
        this.factory = factory;
    }

    static BlockPos lower(BlockState state, BlockPos pos) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new CodeDoorBlockEntity(pos, state) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (world.isClientSide() || type != ModSecurity.CODE_DOOR_ENTITY) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<CodeDoorBlockEntity>) CodeDoorBlockEntity::tick;
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (placer instanceof Player p && world.getBlockEntity(lower(state, pos)) instanceof CodeDoorBlockEntity be) {
            be.lock().claim(p);
            be.lockChanged();
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(player instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }
        if (isOpen(state)) {
            this.setOpen(player, world, state, pos, false);
            return InteractionResult.SUCCESS;
        }
        KeypadNet.open(sp, lower(state, pos), "");
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState state, Level world, BlockPos pos, Block block, Orientation orientation,
                                   boolean moved) {
        if (world.getBlockEntity(lower(state, pos)) instanceof CodeDoorBlockEntity be && be.lock().redstoneAllowed()) {
            super.neighborChanged(state, world, pos, block, orientation, moved);
        }
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter world, BlockPos pos) {
        BlockPos low = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        if (world.getBlockEntity(low) instanceof LockedBlock locked
                && !locked.lock().isUnlockedFor(player, player.level().getGameTime())) {
            return 0f;
        }
        return super.getDestroyProgress(state, player, world, pos);
    }

    /** Tür (und bei der Fabriktür die Nachbarflügel) öffnen. */
    void openAll(Level world, BlockPos lowerPos, Player player) {
        BlockState state = world.getBlockState(lowerPos);
        if (!(state.getBlock() instanceof CodeDoorBlock)) {
            return;
        }
        this.setOpen(player, world, state, lowerPos, true);
        if (factory) {
            Direction facing = state.getValue(FACING);
            for (Direction side : new Direction[]{facing.getClockWise(), facing.getCounterClockWise()}) {
                for (int k = 1; k <= 2; k++) {
                    BlockPos p = lowerPos.relative(side, k);
                    BlockState other = world.getBlockState(p);
                    if (other.getBlock() == this && other.getValue(FACING) == facing
                            && other.getValue(HALF) == DoubleBlockHalf.LOWER) {
                        this.setOpen(player, world, other, p, true);
                        if (world.getBlockEntity(p) instanceof CodeDoorBlockEntity be) {
                            be.scheduleClose(world.getGameTime(), be.lock().autoLockSeconds());
                        }
                    } else {
                        break;
                    }
                }
            }
        }
    }
}
