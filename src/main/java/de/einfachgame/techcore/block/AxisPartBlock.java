package de.einfachgame.techcore.block;

import de.einfachgame.techcore.mechanical.MechanicalPart;
import de.einfachgame.techcore.mechanical.MechanicalProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Grundlage für Welle, Zahnräder, Kupplung, Richtungsumkehr und Drehzahlmesser: ein Teil mit einer Achse
 * (wie ein Baumstamm), das an beiden Enden Drehung weitergibt. Es hat keinen Block-Speicher.
 */
public abstract class AxisPartBlock extends Block implements MechanicalPart {

    protected AxisPartBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Y)
                .setValue(MechanicalProperties.SPINNING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.AXIS, MechanicalProperties.SPINNING);
    }

    /** Die Achse zeigt in die Richtung, in die man das Teil an eine Fläche setzt (wie bei Baumstämmen). */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(BlockStateProperties.AXIS, context.getClickedFace().getAxis());
    }

    @Override
    public boolean connects(Level world, BlockPos pos, BlockState state, Direction side) {
        return side.getAxis() == state.getValue(BlockStateProperties.AXIS);
    }

    /** Ein Quader um die Achse: Breite von w0 bis w1, Dicke entlang der Achse von t0 bis t1 (in 16tel Blöcken). */
    protected static VoxelShape box(Direction.Axis axis, double w0, double w1, double t0, double t1) {
        return switch (axis) {
            case X -> Block.box(t0, w0, w0, t1, w1, w1);
            case Y -> Block.box(w0, t0, w0, w1, t1, w1);
            case Z -> Block.box(w0, w0, t0, w1, w1, t1);
        };
    }

    /** Die Form des Teils. Standard: eine dünne Stange wie die Welle. */
    protected VoxelShape shapeFor(Direction.Axis axis) {
        return box(axis, 6, 10, 0, 16);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return shapeFor(state.getValue(BlockStateProperties.AXIS));
    }
}
