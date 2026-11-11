package de.einfachgame.techcore.oil;

import de.einfachgame.techcore.registry.ModOil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Öl-Raffinerie: macht aus Rohöl Benzin, Diesel, Schmieröl, Kunststoff und Teer. Rechtsklick öffnet die Anzeige.
 * Rohöl kommt von jeder Seite; Benzin geht nach oben, Diesel nach links, Schmieröl nach rechts heraus (von vorne
 * gesehen). Pumpen, Kesselwagen und Kanister können die Sorten auch gezielt abholen.
 */
public class RefineryBlock extends OilMachineBlock {

    public RefineryBlock(Properties settings) {
        super(settings);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RefineryBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult use(Level world, BlockPos pos, Player player) {
        if (world.getBlockEntity(pos) instanceof RefineryBlockEntity be) {
            player.openMenu(be);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        return ticker(world, type, ModOil.REFINERY_ENTITY, RefineryBlockEntity::tick);
    }
}
