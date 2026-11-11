package de.einfachgame.techcore.train;

import java.util.UUID;

/** Ein Wagen, der an einen anderen Wagen (seinen "Vordermann") gekuppelt werden kann. */
public interface Coupleable {

    UUID coupledTo();

    void setCoupledTo(UUID leader);
}
