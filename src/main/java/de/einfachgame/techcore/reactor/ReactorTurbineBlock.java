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
 * Reaktorturbine mit Generator: nimmt Dampf (Rohr oder direkt vom Dampf-Auslass), macht daraus Strom
 * (1 mB Dampf = 2,5 Energie, bis 400 mB je Tick) und gibt 90 % als Kondenswasser nach unten ab (für einen
 * geschlossenen Kühlkreislauf zurück zum Einlass). Kabel anschließen.
 */
public class ReactorTurbineBlock extends OilMachineBlock {

    public ReactorTurbineBlock(Properties settings) {
        super(settings);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ReactorTurbineBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult use(Level world, BlockPos pos, Player player) {
        if (world.getBlockEntity(pos) instanceof ReactorTurbineBlockEntity be) {
            player.sendOverlayMessage(be.describe().copy().withStyle(ChatFormatting.AQUA));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        return ticker(world, type, ModReactor.TURBINE_ENTITY, ReactorTurbineBlockEntity::tick);
    }
}
