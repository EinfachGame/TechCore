package de.einfachgame.techcore.mechanical;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Ein Antrieb (Elektromotor, Handkurbel): erzeugt Drehbewegung mit einer Leistung. */
public interface MechanicalSource {

    /**
     * Der Ort des Antriebs. Diese Methode darf NICHT "getPos" heißen: Minecraft benennt seine eigene
     * Methode getPos() im fertigen Spiel um, eine gleichnamige Methode dieser Schnittstelle bliebe
     * dann ohne Umsetzung und das Spiel stürzt ab (AbstractMethodError). Jeder Antrieb ist ein
     * BlockEntity, deshalb gibt es hier eine fertige Umsetzung.
     */
    default BlockPos sourcePos() {
        return ((BlockEntity) this).getBlockPos();
    }

    /** Liefert der Antrieb gerade Leistung? (Motor ohne Strom: nein) */
    boolean isActive();

    /** Die Leistung des Antriebs, in Leistungseinheiten. */
    int getCapacity();

    /** Drehzahl in Umdrehungen pro Minute am Antrieb. */
    double getSpeed();

    /** Drehrichtung des Antriebs: +1 oder -1. */
    int getDirection();
}
