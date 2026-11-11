package de.einfachgame.techcore.reactor;

import de.einfachgame.techcore.oil.OilMachineBlock;
import de.einfachgame.techcore.registry.ModReactor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Anschluss in der Reaktorwand. Kühlwasser-Einlass (mit Kühlpumpe: braucht 1 Energie je 10 mB Wasser) bzw.
 * Dampf-Auslass (gibt Dampf an Rohre/Reaktorturbinen daneben).
 */
public class ReactorPortBlock extends OilMachineBlock {

    public final boolean inlet;

    public ReactorPortBlock(boolean inlet, Properties settings) {
        super(settings);
        this.inlet = inlet;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ReactorPortBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult use(Level world, BlockPos pos, Player player) {
        if (world.getBlockEntity(pos) instanceof ReactorPortBlockEntity be) {
            player.sendOverlayMessage(be.describe().copy().withStyle(ChatFormatting.AQUA));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        return ticker(world, type, ModReactor.PORT_ENTITY, ReactorPortBlockEntity::tick);
    }
}
