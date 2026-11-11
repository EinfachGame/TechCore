package de.einfachgame.techcore.mechanical;

import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Gemeinsame Block-Eigenschaften der mechanischen Teile. */
public final class MechanicalProperties {

    private MechanicalProperties() {
    }

    /** Wahr, solange sich das Teil dreht. Steuert die animierte Textur. */
    public static final BooleanProperty SPINNING = BooleanProperty.create("spinning");

    /**
     * Nur Zahnräder: dreht sich dieses Rad andersherum als die Grundrichtung? Zwei Räder im Eingriff haben immer
     * verschiedene Werte. Das Modell dreht sich dann sichtbar andersherum und die Zähne sind um einen halben Zahn
     * versetzt, damit sie ineinander greifen.
     */
    public static final BooleanProperty REVERSED = BooleanProperty.create("reversed");
}
