package de.einfachgame.techcore.mechanical;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Ein mechanischer Verbraucher (zum Beispiel der Mechanische Zerkleinerer). */
public interface MechanicalConsumer {

    /**
     * Der Ort des Verbrauchers. Der Name ist mit Absicht NICHT "getPos" (siehe MechanicalSource):
     * Minecraft benennt getPos() im fertigen Spiel um, eine gleichnamige Methode dieser
     * Schnittstelle bliebe ohne Umsetzung. Jeder Verbraucher ist ein BlockEntity.
     */
    default BlockPos consumerPos() {
        return ((BlockEntity) this).getBlockPos();
    }

    /** Wie viel Leistung die Maschine gerade haben will (0, wenn sie nichts zu tun hat). */
    int getDemand();

    /** Der Antrieb meldet den aktuellen Zustand des Netzes (alle paar Ticks). */
    void onNetworkUpdate(long time, double speed, int direction, boolean jammed, boolean overloaded);
}
