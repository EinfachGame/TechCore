package de.einfachgame.kiezstory.verkehr;

import org.bukkit.Location;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Wird ausgelöst, wenn ein NPC-Auto fertig getankt hat.
 * Damit kann das Story-Plugin später z. B. dem Stadtbesitzer Kiezmark für den verkauften Sprit geben.
 */
public class NpcAutoGetanktEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final NpcAuto auto;
    private final VerkehrNetz netz;
    private final VerkehrNetz.Tankstelle tankstelle;
    private final double liter;
    private final Location ort;

    public NpcAutoGetanktEvent(NpcAuto auto, VerkehrNetz netz, VerkehrNetz.Tankstelle tankstelle, double liter, Location ort) {
        this.auto = auto;
        this.netz = netz;
        this.tankstelle = tankstelle;
        this.liter = liter;
        this.ort = ort;
    }

    public NpcAuto getAuto() { return auto; }
    public VerkehrNetz getNetz() { return netz; }
    /** Kann null sein, falls die Tankstelle während des Tankens gelöscht wurde */
    public VerkehrNetz.Tankstelle getTankstelle() { return tankstelle; }
    /** Getankte Menge (0–100, 100 = ganzer Tank) */
    public double getLiter() { return liter; }
    public Location getOrt() { return ort.clone(); }

    @Override
    public @NotNull HandlerList getHandlers() { return HANDLERS; }

    public static HandlerList getHandlerList() { return HANDLERS; }
}
