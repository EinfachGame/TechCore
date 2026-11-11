package de.einfachgame.techcore.reactor;

import de.einfachgame.techcore.oil.OilMachineBlock;
import de.einfachgame.techcore.registry.ModReactor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Reaktor-Kontrollblock: in eine Wand des Reaktors setzen, Bildschirm nach außen. Rechtsklick = Steuerung. */
public class ReactorControllerBlock extends OilMachineBlock {

    public ReactorControllerBlock(Properties settings) {
        super(settings);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ReactorControllerBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult use(Level world, BlockPos pos, Player player) {
        if (world.getBlockEntity(pos) instanceof ReactorControllerBlockEntity be) {
            be.recheck();
            player.openMenu(be);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        return ticker(world, type, ModReactor.CONTROLLER_ENTITY, ReactorControllerBlockEntity::tick);
    }
}
