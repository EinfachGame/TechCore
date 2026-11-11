package de.einfachgame.techcore.block;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Die Richtungsumkehr dreht die Drehrichtung um: Auf der Seite am positiven Ende der Achse läuft alles gegenläufig. */
public class ReverserBlock extends AxisPartBlock {


    public ReverserBlock(Properties settings) {
        super(settings);
    }


    @Override
    public int edgeSign(BlockState state, Direction side) {
        return side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? -1 : 1;
    }

    @Override
    protected VoxelShape shapeFor(Direction.Axis axis) {
        return Shapes.or(box(axis, 6, 10, 0, 16), box(axis, 5, 11, 6, 10));
    }
}
