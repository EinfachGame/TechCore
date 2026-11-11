package de.einfachgame.techcore.transport;

import net.minecraft.util.StringRepresentable;

/**
 * Schräge eines Förderbandes oder einer Schiene (wie bei Vanilla-Schienen).
 *
 * Förderband: UP = steigt in Laufrichtung an, DOWN = fällt in Laufrichtung ab.
 * Schiene:    UP = steigt zur positiven Seite der Achse an (Süden bzw. Osten),
 *             DOWN = steigt zur negativen Seite an (Norden bzw. Westen).
 * Das schräge Teil liegt immer auf der unteren Ebene, das nächste Teil eine Ebene höher.
 */
public enum Slope implements StringRepresentable {
    FLAT("flat"),
    UP("up"),
    DOWN("down");

    private final String name;

    Slope(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
