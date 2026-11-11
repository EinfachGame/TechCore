package de.einfachgame.techcore.block;

import de.einfachgame.techcore.mover.MovableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Die Lastplattform: eine flache Platte, auf der Spieler, Tiere und Gegenstände stehen können. Sie gehört zum
 * beweglichen Bauwerk, hängt am Haken (direkt oder über Rahmen) und fährt mit Aufzug und Kran mit.
 */
public class LoadPlatformBlock extends Block implements MovableBlock {


    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 3, 16);

    public LoadPlatformBlock(Properties settings) {
        super(settings);
    }


    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
