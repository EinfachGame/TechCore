package de.einfachgame.techcore.energy;

/** Ein Block-Speicher, der Energie erzeugt (zum Beispiel der Generator). */
public interface EnergyProducer {

    EnergyBuffer getEnergyBuffer();

    /** Wie viel Energie in der letzten Sekunde erzeugt wurde. */
    int getProducedPerSecond();
}
