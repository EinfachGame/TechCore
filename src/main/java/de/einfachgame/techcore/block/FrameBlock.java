package de.einfachgame.techcore.block;

import de.einfachgame.techcore.mover.MovableBlock;
import net.minecraft.world.level.block.Block;

/** Der Konstruktionsrahmen: der Baustein beweglicher Bauwerke. Verbundene Rahmen bewegen sich gemeinsam. */
public class FrameBlock extends Block implements MovableBlock {


    public FrameBlock(Properties settings) {
        super(settings);
    }

}
