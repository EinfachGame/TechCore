package de.einfachgame.techcore.mover;

/**
 * Ein Block-Speicher, dessen Daten beim Bewegen ausdrücklich mitwandern (Frachtrahmen: Inhalt, Anker: Einstellungen).
 * Die Daten werden übergeben, nicht kopiert: Danach ist der alte Speicher leer. So entsteht nichts doppelt.
 */
public interface MovableData {

    void takeOver(MovableData from);
}
