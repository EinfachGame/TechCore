package de.einfachgame.techcore.mechanical;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Ein Block im mechanischen Antriebsnetz (Welle, Zahnrad, Getriebe, Kupplung, Motor, Maschine ...).
 * Alle mechanischen Blöcke nutzen dieselbe Verbindungs- und Drehzahl-Logik (MechanicalNetwork).
 */
public interface MechanicalPart {

    /** Verbindet sich dieser Block an der Seite "side" mit einem Nachbarn? */
    boolean connects(Level world, BlockPos pos, BlockState state, Direction side);

    /** Zähne eines Zahnrads (bestimmt die Übersetzung beim Eingriff). 0 = kein Zahnrad. */
    default int teeth() {
        return 0;
    }

    /** Achse des Zahnrads. Zahnräder mit gleicher Achse greifen seitlich ineinander. Null = kein Zahnrad. */
    default Direction.Axis gearAxis(BlockState state) {
        return null;
    }

    /** Dreht sich die Richtung beim Durchlaufen dieser Seite um? (Richtungsumkehr: -1 auf einer Seite) */
    default int edgeSign(BlockState state, Direction side) {
        return 1;
    }

    /** Antriebe und Verbraucher leiten die Drehung nicht weiter. */
    default boolean isLeaf() {
        return false;
    }

    /**
     * Ausnahme für Gruppen: Darf dieser Verbraucher die Drehung trotzdem an einen gleichen Nachbarn weitergeben?
     * (Bohrmaschinen nebeneinander mit gleicher Bohrrichtung bilden einen Bohrkopf mit einem Antrieb.)
     */
    default boolean groupsWith(BlockState state, BlockState other) {
        return false;
    }
}
