package de.einfachgame.techcore.winter;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Pistenmarkierung (blau = leicht, rot = mittel, schwarz = schwer). Ein dünner Stab am Pistenrand. Wer mit Ski oder
 * Snowboard daran vorbeifährt, sieht oben die Schwierigkeit der Piste.
 */
public class PisteMarkerBlock extends Block {

    private static final VoxelShape SHAPE = Block.box(6.5, 0, 6.5, 9.5, 16, 9.5);

    /** 0 = blau, 1 = rot, 2 = schwarz. */
    public final int level;

    public PisteMarkerBlock(int level, Properties settings) {
        super(settings);
        this.level = level;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
