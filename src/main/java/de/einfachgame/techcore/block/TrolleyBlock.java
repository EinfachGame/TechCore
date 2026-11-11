package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.TrolleyBlockEntity;
import de.einfachgame.techcore.energy.EnergyConnectable;
import de.einfachgame.techcore.mover.MovableBlock;
import de.einfachgame.techcore.registry.ModLifts;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Der Laufwagen: hängt direkt unter einem Kranarm und fährt an ihm entlang. Alles, was über bewegliche Blöcke
 * mit ihm verbunden ist (Winde, Seil, Haken, Last), fährt mit. Er braucht Strom (Kabelreihe neben dem Arm
 * wie eine Schleifleitung). Rechtsklick öffnet die Steuerung mit Vor, Zurück, Stopp und vier Haltepunkten.
 */
public class TrolleyBlock extends BaseEntityBlock implements MovableBlock, EnergyConnectable {


    private static final VoxelShape SHAPE = Block.box(2, 2, 2, 14, 16, 14);

    public TrolleyBlock(Properties settings) {
        super(settings);
    }


    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TrolleyBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                 BlockHitResult hit) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof TrolleyBlockEntity trolley) {
            player.openMenu(trolley);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (world.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModLifts.TROLLEY_ENTITY, TrolleyBlockEntity::tick);
    }
}
