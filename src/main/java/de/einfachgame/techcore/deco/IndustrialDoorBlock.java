package de.einfachgame.techcore.deco;

import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.BlockSetType;

/** Industrietür aus Stahl. Lässt sich mit der Hand öffnen (wie eine Kupfertür) und mit Redstone. */
public class IndustrialDoorBlock extends DoorBlock {

    public IndustrialDoorBlock(Properties settings) {
        super(BlockSetType.COPPER, settings);
    }
}
