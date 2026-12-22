package de.einfachgame.kiezstory.dashboard;

/**
 * Alles, was das Dashboard anzeigt. Wird von der Sidebar-Klasse gefüllt.
 *
 * @param auftrag     Titel des aktuellen Auftrags, oder null wenn es gerade keinen gibt
 * @param steuerIn    Sekunden bis zur nächsten Steuer-Zahlung (negativ = unbekannt)
 */
public record DashboardDaten(
        long kiezmark,
        int einwohner,
        int haeuserMitStrom,
        int haeuser,
        int steuerIn,
        int kapitel,
        String kapitelName,
        String auftrag,
        int fortschritt,
        int ziel) {
}
