package de.einfachgame.techcore.rail;

import net.minecraft.world.level.block.RailBlock;

/**
 * Normale TechCore-Schiene. Sie verhält sich genau wie eine Vanilla-Schiene: Kurven und Steigungen entstehen von
 * selbst, an Abzweigungen schaltet ein Redstone-Signal die Weiche um. Jede Lore fährt darauf.
 * (Auch "Kurvenschiene" und "Weiche" sind jetzt solche Schienen – Kurven und Weichen bildet jede Schiene selbst.)
 */
public class TechRailBlock extends RailBlock {

    @SuppressWarnings({"unchecked", "rawtypes"})

    public TechRailBlock(Properties settings) {
        super(settings);
    }

}
