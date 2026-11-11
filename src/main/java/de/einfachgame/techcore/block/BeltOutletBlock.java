package de.einfachgame.techcore.block;

import de.einfachgame.techcore.transport.BeltKind;
import net.minecraft.world.level.block.BaseEntityBlock;

/** Auslass: legt alles, was in seine Zelle kommt, in das Inventar davor oder darunter. */
public class BeltOutletBlock extends BeltBlock {


    public BeltOutletBlock(Properties settings) {
        super(settings, BeltKind.OUTLET);
    }

}
