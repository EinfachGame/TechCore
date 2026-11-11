package de.einfachgame.techcore.rail;

import net.minecraft.world.level.block.DetectorRailBlock;

/**
 * Station: eine Sensorschiene. Fährt oder steht eine Lore darauf, gibt sie ein Redstone-Signal. Zusammen mit dem
 * Entladeblock darunter und einem Haltepunkt davor wird daraus ein Bahnhof.
 */
public class StationRailBlock extends DetectorRailBlock {

    @SuppressWarnings({"unchecked", "rawtypes"})

    public StationRailBlock(Properties settings) {
        super(settings);
    }

}
