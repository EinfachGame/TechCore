package de.einfachgame.techcore.oil;

import de.einfachgame.techcore.registry.ModOil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Zapfsäule für Benzin bzw. Diesel. Sie zieht ihren Kraftstoff aus einem Tank/Speicher daneben oder darunter
 * (es wird also nichts erzeugt). Rechtsklick öffnet die Anzeige: Fahrzeug in der Nähe (bis 4 Blöcke), dessen
 * Tankinhalt, Start/Stopp und Kanister-Platz. Benzin: Sportwagen. Diesel: Diesellok.
 */
public class GasPumpBlock extends OilMachineBlock {

    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 16, 13);
    public final boolean diesel;

    public GasPumpBlock(boolean diesel, Properties settings) {
        super(settings);
        this.diesel = diesel;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GasPumpBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult use(Level world, BlockPos pos, Player player) {
        if (world.getBlockEntity(pos) instanceof GasPumpBlockEntity be) {
            player.openMenu(be);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        return ticker(world, type, ModOil.GAS_PUMP_ENTITY, GasPumpBlockEntity::tick);
    }
}
