package de.einfachgame.techcore.rail;

import net.minecraft.world.level.block.PoweredRailBlock;

/**
 * Haltepunkt: Ohne Redstone-Signal bremst er jede Lore bis zum Stillstand. Mit Signal (Hebel, Knopf) gibt er
 * Schwung wie eine Antriebsschiene aus Vanilla. Braucht keinen Strom.
 */
public class HaltRailBlock extends PoweredRailBlock {

    @SuppressWarnings({"unchecked", "rawtypes"})

    public HaltRailBlock(Properties settings) {
        super(settings);
    }

}
