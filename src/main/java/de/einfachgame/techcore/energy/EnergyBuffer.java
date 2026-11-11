package de.einfachgame.techcore.energy;

/**
 * Ein einfacher Energiespeicher. Wird vom Generator benutzt und später auch
 * von Kabeln und Maschinen. Energie kann nie unter 0 oder über die Kapazität gehen.
 */
public class EnergyBuffer {

    private int capacity;
    private int amount;

    public EnergyBuffer(int capacity) {
        this.capacity = capacity;
    }

    public int getAmount() {
        return amount;
    }

    public int getCapacity() {
        return capacity;
    }

    /** Neue Größe (Kapazitäts-Upgrade). Zu viel Energie wird abgeschnitten. */
    public void setCapacity(int newCapacity) {
        this.capacity = Math.max(1, newCapacity);
        this.amount = Math.min(this.amount, this.capacity);
    }

    /** Wie viel Energie noch hineinpasst. */
    public int getFreeSpace() {
        return capacity - amount;
    }

    /** Setzt den Wert direkt (nur zum Laden aus der Welt). Wird auf 0 bis Kapazität begrenzt. */
    public void setAmount(int newAmount) {
        this.amount = Math.max(0, Math.min(capacity, newAmount));
    }

    /** Füllt bis zu "max" Energie ein. Gibt zurück, wie viel wirklich aufgenommen wurde. */
    public int insert(int max) {
        int accepted = Math.max(0, Math.min(max, getFreeSpace()));
        amount += accepted;
        return accepted;
    }

    /** Entnimmt bis zu "max" Energie. Gibt zurück, wie viel wirklich entnommen wurde. */
    public int extract(int max) {
        int taken = Math.max(0, Math.min(max, amount));
        amount -= taken;
        return taken;
    }
}
