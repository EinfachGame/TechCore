package de.einfachgame.techcore.block;

import net.minecraft.world.level.block.Block;

/**
 * Der Endanschlag: Wird er neben die Bahn von Haken oder Laufwagen gesetzt, hält die Winde (oder der Wagen) an,
 * sobald sie genau neben ihm angekommen sind. In dieser Richtung geht es dort nicht weiter. Zurück darf man immer.
 * Er ist ein fester Block und gehört nicht zum beweglichen Bauwerk.
 */
public class LiftStopBlock extends Block {


    public LiftStopBlock(Properties settings) {
        super(settings);
    }

}
