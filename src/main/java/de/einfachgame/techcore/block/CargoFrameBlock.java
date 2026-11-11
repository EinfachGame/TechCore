package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.CargoBlockEntity;
import de.einfachgame.techcore.mover.MovableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Der Frachtrahmen: ein Rahmenblock mit Inventar (9 Plätze). Der Inhalt wandert beim Bewegen mit. */
public class CargoFrameBlock extends BaseEntityBlock implements MovableBlock {


    public CargoFrameBlock(Properties settings) {
        super(settings);
    }


    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CargoBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                 BlockHitResult hit) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof CargoBlockEntity cargo) {
            player.openMenu(cargo);
        }
        return InteractionResult.SUCCESS;
    }
}
