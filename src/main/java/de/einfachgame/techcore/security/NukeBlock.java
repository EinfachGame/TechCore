package de.einfachgame.techcore.security;

import de.einfachgame.techcore.registry.ModSecurity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Atombombe (Spiel-Sprengsatz). Wer sie setzt, legt einen Startcode fest. Mit dem Code wird sie scharf geschaltet:
 * 15 Sekunden Countdown (Warnung an alle in der Nähe), dann eine riesige Explosion mit Krater. Während des
 * Countdowns entschärft der Code sie wieder. Funktioniert nur, wenn die Spielregel "tntExplodes" an ist.
 * Abbauen nur entsperrt.
 */
public class NukeBlock extends BaseEntityBlock {

    public NukeBlock(Properties settings) {
        super(settings);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NukeBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (placer instanceof Player p && world.getBlockEntity(pos) instanceof NukeBlockEntity be) {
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

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof NukeBlockEntity be
                && (be.countdown() >= 0 || !be.lock().isUnlockedFor(player, player.level().getGameTime()))) {
            return 0f;
        }
        return super.getDestroyProgress(state, player, world, pos);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type, ModSecurity.NUKE_ENTITY, NukeBlockEntity::tick);
    }
}
