package de.einfachgame.techcore.transport;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Ein Block, der Gegenstände weiterschiebt (Förderband und alle Förder-Bausteine). */
public interface BeltSegment {

    /** In welche Richtung der Block Gegenstände schiebt (bei Schächten: nach oben). */
    Direction getFlow(BlockState state);
}
