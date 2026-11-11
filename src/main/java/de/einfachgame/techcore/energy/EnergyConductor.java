package de.einfachgame.techcore.energy;

import de.einfachgame.techcore.TechCoreConfig;

/**
 * Markiert Blöcke, die Energie weiterleiten (Kabel). Bessere Kabel
 * überschreiben nur den Durchsatz, das Netz selbst bleibt gleich.
 */
public interface EnergyConductor extends EnergyConnectable {

    /** Wie viel Energie pro Tick durch dieses Kabel passt. */
    default int getTransferPerTick() {
        return TechCoreConfig.CABLE_TRANSFER_PER_TICK;
    }
}
