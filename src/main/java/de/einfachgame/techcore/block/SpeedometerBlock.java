package de.einfachgame.techcore.block;

import de.einfachgame.techcore.mechanical.MechanicalNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Der Drehzahlmesser sitzt wie eine Welle im Netz. Rechtsklick zeigt Drehzahl, Richtung, Last und Leistung. */
public class SpeedometerBlock extends AxisPartBlock {


    public SpeedometerBlock(Properties settings) {
        super(settings);
    }


    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                 BlockHitResult hit) {
        if (!world.isClientSide()) {
            player.sendOverlayMessage(MechanicalNetwork.describe(world, pos));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape shapeFor(Direction.Axis axis) {
        return Shapes.or(box(axis, 6, 10, 0, 16), box(axis, 4, 12, 4, 12));
    }
}
