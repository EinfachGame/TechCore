package de.einfachgame.techcore.entity;

/** Ein Fahrzeug mit Akku, das an der Ladesäule geladen werden kann (Elektroauto, Elektrolok). */
public interface Chargeable {

    /** Lädt; gibt zurück, wie viel wirklich aufgenommen wurde. */
    int charge(int amount);

    int storedEnergy();

    int energyCapacity();
}
