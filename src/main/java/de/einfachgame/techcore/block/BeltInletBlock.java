package de.einfachgame.techcore.block;

import de.einfachgame.techcore.transport.BeltKind;
import net.minecraft.world.level.block.BaseEntityBlock;

/** Einlass: holt Gegenstände aus der Kiste oder Maschine hinter oder über sich und legt sie auf das Band davor. Redstone-Signal stoppt ihn. */
public class BeltInletBlock extends BeltBlock {


    public BeltInletBlock(Properties settings) {
        super(settings, BeltKind.INLET);
    }

}
