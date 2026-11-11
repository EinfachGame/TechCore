package de.einfachgame.techcore.energy;

/**
 * Ein Speicher (zum Beispiel der Akku). Er nimmt Energie von Erzeugern auf
 * und gibt sie an Maschinen weiter, aber nie an andere Speicher.
 */
public interface EnergyStorageDevice extends EnergyConsumer {

    @Override
    default int getUsedPerSecond() {
        return 0;
    }

    @Override
    default boolean isStarved() {
        return false;
    }
}
