package de.einfachgame.techcore.industry;

import de.einfachgame.techcore.registry.ModIndustry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Eingebaute Upgrades einer Maschine.
 * Tempo: Arbeitspause geteilt durch (1 + Anzahl). Effizienz: je Stück 15 % weniger Strom/Dampf.
 * Kapazität: je Stück +100 % Speicher (Strom und Flüssigkeit). Reichweite: je Stück +2 Blöcke.
 */
public final class Upgrades {

    private final int[] counts = new int[UpgradeType.values().length];

    public int get(UpgradeType type) {
        return counts[type.ordinal()];
    }

    /** Baut ein Upgrade ein. false = schon 4 drin (oder die Maschine nimmt diese Art nicht). */
    public boolean add(UpgradeType type) {
        if (counts[type.ordinal()] >= UpgradeType.MAX) {
            return false;
        }
        counts[type.ordinal()]++;
        return true;
    }

    public int total() {
        int t = 0;
        for (int c : counts) {
            t += c;
        }
        return t;
    }

    /** Wartezeit zwischen zwei Arbeitsschritten. */
    public int interval(int base) {
        return Math.max(1, base / (1 + get(UpgradeType.SPEED)));
    }

    /** Verbrauch mit Effizienz-Upgrades (mindestens 1). */
    public int cost(int base) {
        if (base <= 0) {
            return 0;
        }
        return Math.max(1, Math.round(base * (1f - 0.15f * get(UpgradeType.EFFICIENCY))));
    }

    public int capacity(int base) {
        return base * (1 + get(UpgradeType.CAPACITY));
    }

    public int range(int base) {
        return base + 2 * get(UpgradeType.RANGE);
    }

    public void write(ValueOutput view) {
        for (UpgradeType t : UpgradeType.values()) {
            view.putInt("Upgrade_" + t.key(), counts[t.ordinal()]);
        }
    }

    public void read(ValueInput view) {
        for (UpgradeType t : UpgradeType.values()) {
            counts[t.ordinal()] = Math.max(0, Math.min(UpgradeType.MAX, view.getIntOr("Upgrade_" + t.key(), 0)));
        }
    }

    /** Beim Abbauen fallen die Upgrades als Gegenstände heraus (nichts geht verloren). */
    public void drop(Level world, BlockPos pos) {
        for (UpgradeType t : UpgradeType.values()) {
            int n = counts[t.ordinal()];
            if (n > 0) {
                Containers.dropItemStack(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        new ItemStack(ModIndustry.upgradeItem(t), n));
            }
            counts[t.ordinal()] = 0;
        }
    }
}
