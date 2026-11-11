package de.einfachgame.techcore.fluid;

import net.minecraft.core.Direction;

/**
 * Ein Block-Speicher für Flüssigkeiten. Die Methodennamen sind mit Absicht keine Minecraft-Namen (siehe
 * MechanicalSource: gleichnamige Methoden würden im fertigen Spiel umbenannt).
 */
public interface FluidHolder {

    /** Nimmt bis zu "amount" auf und gibt zurück, wie viel wirklich aufgenommen wurde (oder würde). */
    int acceptFluid(FluidType type, int amount, Direction from, boolean simulate);

    /** Gibt bis zu "amount" ab (nur diese Sorte) und gibt zurück, wie viel wirklich abgegeben wurde. */
    int drainFluid(FluidType type, int amount, Direction to, boolean simulate);

    /** Für Anzeigen: alle Speicher dieses Blocks. */
    FluidTank[] fluidTanks();

    /** Gleicht sich dieser Block mit Rohren aus (Tank, Rohr)? Maschinen nehmen nur auf oder geben nur ab. */
    default boolean isPassiveStorage() {
        return false;
    }
}
