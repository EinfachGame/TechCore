package de.einfachgame.techcore.block;

import de.einfachgame.techcore.mover.MovableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Das Seil: ein dünner Block, der die Winde sichtbar mit dem Haken verbindet. Die Winde legt und entfernt Seilstücke
 * selbst, wenn sie die Last senkt oder hebt. Das Seil ist kletterbar (wie eine Leiter) und zählt zum beweglichen
 * Bauwerk, damit ein Laufwagen es mitnehmen kann.
 *
 * <p>"manual" ist wahr bei einem von Hand gesetzten Seil. Das fällt beim Abbauen als Gegenstand heraus. Von der
 * Winde gelegte Stücke lassen nichts fallen. So kann niemand Seile durch Auf- und Abfahren vermehren.
 */
public class RopeBlock extends Block implements MovableBlock {


    public static final BooleanProperty MANUAL = BooleanProperty.create("manual");

    public RopeBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Y)
                .setValue(MANUAL, true));
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.AXIS, MANUAL);
    }

    /** Das Seil zeigt in die Richtung, in die man es an eine Fläche setzt (wie ein Baumstamm). */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(BlockStateProperties.AXIS, context.getClickedFace().getAxis()).setValue(MANUAL, true);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(BlockStateProperties.AXIS)) {
            case X -> Block.box(0, 7, 7, 16, 9, 9);
            case Y -> Block.box(7, 0, 7, 9, 16, 9);
            case Z -> Block.box(7, 7, 0, 9, 9, 16);
        };
    }
}
