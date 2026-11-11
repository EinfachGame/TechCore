package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.MechanicalRecipeMachineBlockEntity;
import de.einfachgame.techcore.mechanical.MechanicalPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Gemeinsame Grundlage von Presse, Säge und Mühle: Sie hängen an jeder Seite an einer Welle oder einem Zahnrad,
 * leiten die Drehung nicht weiter und öffnen mit Rechtsklick ihre Oberfläche.
 */
public abstract class MechanicalRecipeMachineBlock extends BaseEntityBlock implements MechanicalPart {

    protected MechanicalRecipeMachineBlock(Properties settings) {
        super(settings);
    }

    @Override
    public boolean connects(Level world, BlockPos pos, BlockState state, Direction side) {
        return true;
    }

    @Override
    public boolean isLeaf() {
        return true;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                 BlockHitResult hit) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof MechanicalRecipeMachineBlockEntity machine) {
            player.openMenu(machine);
        }
        return InteractionResult.SUCCESS;
    }
}
