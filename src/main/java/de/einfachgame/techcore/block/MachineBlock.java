package de.einfachgame.techcore.block;

import de.einfachgame.techcore.energy.EnergyConnectable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Gemeinsame Grundlage der neuen Maschinen: Kabel verbinden sich, Rechtsklick öffnet die Oberfläche. */
public abstract class MachineBlock extends BaseEntityBlock implements EnergyConnectable {

    protected MachineBlock(Properties settings) {
        super(settings);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                 BlockHitResult hit) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof MenuProvider factory) {
            player.openMenu(factory);
        }
        return InteractionResult.SUCCESS;
    }
}
