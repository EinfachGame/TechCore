package de.einfachgame.techcore.block;

import de.einfachgame.techcore.TechCoreConfig;
import net.minecraft.world.level.block.Block;

/** Verstärktes Kabel: gleiche Bauweise wie das normale Kabel, aber mit höherem Durchsatz. */
public class StrongCableBlock extends CableBlock {


    public StrongCableBlock(Properties settings) {
        super(settings);
    }


    @Override
    public int getTransferPerTick() {
        return TechCoreConfig.STRONG_CABLE_TRANSFER_PER_TICK;
    }
}
