package de.einfachgame.kieztutorial.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Wird ausgeloest, wenn ein Spieler das ganze Tutorial geschafft hat. */
public final class TutorialFertigEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player spieler;

    public TutorialFertigEvent(Player spieler) {
        this.spieler = spieler;
    }

    public Player getSpieler() { return spieler; }

    @Override
    public @NotNull HandlerList getHandlers() { return HANDLERS; }

    public static HandlerList getHandlerList() { return HANDLERS; }
}
