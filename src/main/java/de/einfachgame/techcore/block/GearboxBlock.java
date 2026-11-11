package de.einfachgame.techcore.block;

import de.einfachgame.techcore.mechanical.MechanicalPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Das Getriebe verbindet alle sechs Seiten und verteilt die Drehung gleichmäßig in alle Richtungen. */
public class GearboxBlock extends Block implements MechanicalPart {


    public GearboxBlock(Properties settings) {
        super(settings);
    }


    @Override
    public boolean connects(Level world, BlockPos pos, BlockState state, Direction side) {
        return true;
    }
}
