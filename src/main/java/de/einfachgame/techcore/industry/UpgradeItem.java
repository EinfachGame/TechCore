package de.einfachgame.techcore.industry;

import net.minecraft.world.item.Item;

/**
 * Upgrade-Modul: mit Rechtsklick auf eine TechCore-Industriemaschine einbauen (höchstens 4 je Art).
 * Die Beschreibung kommt aus den Sprachdateien ("tooltip.techcore.<name>").
 */
public class UpgradeItem extends Item {

    private final UpgradeType type;

    public UpgradeItem(UpgradeType type, Properties settings) {
        super(settings);
        this.type = type;
    }

    public UpgradeType upgradeType() {
        return type;
    }
}
