package de.einfachgame.techcore.block;

import de.einfachgame.techcore.mechanical.MechanicalProperties;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Grundlage der Zahnräder. Sie geben Drehung an beiden Enden der Achse weiter und greifen seitlich in
 * Zahnräder mit gleicher Achse. Beim Eingriff dreht sich die Richtung um, die Drehzahl ändert sich
 * im Verhältnis der Zähne (kleines Rad 8 Zähne, großes Rad 16 Zähne).
 */
public abstract class GearBlock extends AxisPartBlock {

    private final int teeth;
    private final double discSize;

    protected GearBlock(Properties settings, int teeth, double discSize) {
        super(settings);
        this.registerDefaultState(this.defaultBlockState().setValue(MechanicalProperties.REVERSED, false));
        this.teeth = teeth;
        this.discSize = discSize;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MechanicalProperties.REVERSED);
    }

    @Override
    public int teeth() {
        return teeth;
    }

    @Override
    public Direction.Axis gearAxis(BlockState state) {
        return state.getValue(BlockStateProperties.AXIS);
    }

    @Override
    protected VoxelShape shapeFor(Direction.Axis axis) {
        double edge = (16 - discSize) / 2;
        return Shapes.or(box(axis, 6, 10, 0, 16), box(axis, edge, 16 - edge, 6, 10));
    }
}
