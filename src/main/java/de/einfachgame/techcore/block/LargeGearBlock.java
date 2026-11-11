package de.einfachgame.techcore.block;

import net.minecraft.world.level.block.Block;

/** Das große Zahnrad hat 16 Zähne: Zwischen kleinem und großem Rad ändert sich die Drehzahl um den Faktor 2. */
public class LargeGearBlock extends GearBlock {


    public LargeGearBlock(Properties settings) {
        super(settings, 16, 14.0);
    }

}
