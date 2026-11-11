package de.einfachgame.techcore.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Deko-Ventil: Rohrstück mit Handrad oben. */
public class ValveBlock extends Block {

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0, 4, 4, 16, 12, 12),
            Block.box(5, 12, 5, 11, 14, 11),
            Block.box(2, 14, 2, 14, 16, 14));

    public ValveBlock(Properties settings) {
        super(settings);
    }


    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
