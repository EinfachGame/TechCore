package de.einfachgame.techcore.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Die Kupplung gibt die Drehung weiter, solange sie kein Redstone-Signal bekommt. Mit Signal trennt sie das Netz. */
public class ClutchBlock extends AxisPartBlock {


    public ClutchBlock(Properties settings) {
        super(settings);
    }


    @Override
    public boolean connects(Level world, BlockPos pos, BlockState state, Direction side) {
        return super.connects(world, pos, state, side) && !world.hasNeighborSignal(pos);
    }

    @Override
    protected VoxelShape shapeFor(Direction.Axis axis) {
        return Shapes.or(box(axis, 6, 10, 0, 16), box(axis, 4, 12, 5, 11));
    }
}
