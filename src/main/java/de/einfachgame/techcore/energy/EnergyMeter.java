package de.einfachgame.techcore.energy;

/**
 * Merkt sich, wie viel Energie in den letzten 20 Ticks (= 1 Sekunde)
 * erzeugt oder verbraucht wurde. Wird nur für Anzeigen benutzt.
 */
public class EnergyMeter {

    private final int[] values = new int[20];
    private int index = 0;
    private int sum = 0;

    /** Einmal pro Tick aufrufen (auch mit 0). */
    public void record(int amount) {
        sum -= values[index];
        values[index] = amount;
        sum += amount;
        index = (index + 1) % values.length;
    }

    /** Summe der letzten 20 Ticks = Energie pro Sekunde. */
    public int getPerSecond() {
        return sum;
    }
}
