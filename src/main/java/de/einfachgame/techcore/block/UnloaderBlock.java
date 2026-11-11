package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.UnloaderBlockEntity;
import de.einfachgame.techcore.energy.EnergyConnectable;
import de.einfachgame.techcore.registry.ModPipes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Entladeblock: kommt unter eine Schiene. Steht oder fährt ein Wagen mit Inventar (TechCore-Wagen, Kistenlore,
 * Trichterlore) darüber, holt er die Gegenstände heraus und legt sie in die Kiste darunter oder daneben (oder in ein
 * Rohr). Rechtsklick schaltet auf Beladen um (dann geht es andersherum). Braucht wenig Strom: 1 je Gegenstand.
 */
public class UnloaderBlock extends BaseEntityBlock implements EnergyConnectable {


    public UnloaderBlock(Properties settings) {
        super(settings);
    }


    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                 BlockHitResult hit) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof UnloaderBlockEntity unloader) {
            unloader.toggleMode(player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new UnloaderBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (world.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModPipes.UNLOADER_ENTITY, UnloaderBlockEntity::tick);
    }
}
