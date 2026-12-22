package de.einfachgame.kieztutorial;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

final class TutorialListener implements Listener {

    private final KiezTutorialPlugin plugin;

    TutorialListener(KiezTutorialPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void beimBeitreten(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        // kurz warten, bis der Spieler fertig geladen ist
        plugin.getServer().getScheduler().runTaskLater(plugin.host(), () -> {
            if (!p.isOnline()) return;
            int s = plugin.gespeicherterSchritt(p);
            if (s >= 0) plugin.fortsetzenFallsAktiv(p);
            else autoStart(p);
        }, 40L);
    }

    @EventHandler
    public void beimWeltwechsel(PlayerChangedWorldEvent e) {
        autoStart(e.getPlayer());
    }

    private void autoStart(Player p) {
        if (!plugin.getConfig().getBoolean("auto-start", true)) return;
        if (plugin.laeuft(p) || plugin.gespeicherterSchritt(p) >= 0) return;
        if (!KiezTutorialPlugin.tutorialWelt.test(p, p.getWorld())) return;
        plugin.starte(p, true);
    }

    @EventHandler
    public void beimVerlassen(PlayerQuitEvent e) {
        plugin.stoppe(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void blockGesetzt(BlockPlaceEvent e) {
        TutorialSitzung s = plugin.sitzung(e.getPlayer());
        if (s != null) s.blockGesetzt(e.getBlockPlaced());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void blockAbgebaut(BlockBreakEvent e) {
        TutorialSitzung s = plugin.sitzung(e.getPlayer());
        if (s != null) s.blockEntfernt(e.getBlock());
    }
}
