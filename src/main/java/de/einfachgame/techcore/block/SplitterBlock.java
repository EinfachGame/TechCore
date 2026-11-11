package de.einfachgame.techcore.block;

import de.einfachgame.techcore.transport.BeltKind;
import net.minecraft.world.level.block.BaseEntityBlock;

/** Verteiler: verteilt Gegenstände abwechselnd nach vorne, links und rechts (wohin ein Band oder Inventar wartet). */
public class SplitterBlock extends BeltBlock {


    public SplitterBlock(Properties settings) {
        super(settings, BeltKind.SPLITTER);
    }

}
