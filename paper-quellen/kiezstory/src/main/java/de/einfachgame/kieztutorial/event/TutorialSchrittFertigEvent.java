package de.einfachgame.kieztutorial.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Wird ausgeloest, wenn ein Spieler einen Tutorial-Schritt geschafft hat.
 * Damit kann das Story-Plugin spaeter z. B. einen Otto-Dialog starten.
 */
public final class TutorialSchrittFertigEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player spieler;
    private final String schrittId;
    private final int nummer;

    public TutorialSchrittFertigEvent(Player spieler, String schrittId, int nummer) {
        this.spieler = spieler;
        this.schrittId = schrittId;
        this.nummer = nummer;
    }

    public Player getSpieler() { return spieler; }
    public String getSchrittId() { return schrittId; }
    /** 0 = erster Schritt */
    public int getNummer() { return nummer; }

    @Override
    public @NotNull HandlerList getHandlers() { return HANDLERS; }

    public static HandlerList getHandlerList() { return HANDLERS; }
}
