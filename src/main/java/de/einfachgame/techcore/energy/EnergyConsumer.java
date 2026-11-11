package de.einfachgame.techcore.energy;

/** Ein Block-Speicher, der Energie verbraucht (zum Beispiel der Crusher). */
public interface EnergyConsumer {

    EnergyBuffer getEnergyBuffer();

    /** Wie viel Energie in der letzten Sekunde verbraucht wurde. */
    int getUsedPerSecond();

    /** True, wenn die Maschine arbeiten will, aber zu wenig Energie hat. */
    boolean isStarved();
}
