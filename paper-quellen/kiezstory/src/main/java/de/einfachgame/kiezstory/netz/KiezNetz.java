package de.einfachgame.kiezstory.netz;

import de.einfachgame.kiezstory.House;
import de.einfachgame.kiezstory.KiezStoryPlugin;
import de.einfachgame.kiezstory.Msg;
import de.einfachgame.kiezstory.PlayerData;
import de.einfachgame.kiezstory.Plots;
import de.einfachgame.techcoreplugin.funk.Funkmast;
import de.einfachgame.techcoreplugin.funk.FunkmastTile;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Netz-Teil der Kiez-Story: eigene Webseite + Internet über TechCore-Funkmasten.
 *
 * Einbau in KiezStoryPlugin:
 *   onEnable():  netz = new KiezNetz(this); netz.starte();
 *   onDisable(): if (netz != null) netz.stoppe();
 *
 * Funkmasten sind ein TechCore-Block (ab TechCore 1.4.0). Die Story fragt nur:
 * "Hat der Hausanschluss Netz?" (Funkmast.netzBei).
 *
 * Steuern: Der CityManager fragt beim Steuern-Zahlen, welche Häuser Internet haben (Zuschlag) und ob die
 * Webseite veraltet ist (Abzug). So landet alles in einer Buchung auf dem TechCore-Konto.
 */
public final class KiezNetz {

    private static KiezNetz instanz;

    private final KiezStoryPlugin plugin;
    private NetzEinstellungen einstellungen;
    private WebseitenVerwaltung webseiten;
    private BukkitTask task;
    private long runde;

    public KiezNetz(KiezStoryPlugin plugin) {
        this.plugin = plugin;
    }

    /** Für spätere Aufträge im QuestManager, z. B. KiezNetz.instanz().webseiteAktuell(uuid). */
    public static KiezNetz instanz() {
        return instanz;
    }

    public void starte() {
        instanz = this;
        einstellungen = NetzEinstellungen.laden(plugin);
        webseiten = new WebseitenVerwaltung(this);
        webseiten.laden();

        NetzBefehle befehle = new NetzBefehle(this);
        befehl("webseite", befehle);
        befehl("funkmast", befehle);

        // alle 5 Sekunden (100 Ticks)
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 40L, 100L);
        plugin.getLogger().info("Netz-Teil gestartet (Webseiten + Internet über TechCore-Funkmasten).");
    }

    public void stoppe() {
        if (task != null) task.cancel();
        if (webseiten != null) webseiten.speichern();
        instanz = null;
    }

    private void befehl(String name, NetzBefehle befehle) {
        PluginCommand c = plugin.getCommand(name);
        if (c == null) {
            plugin.getLogger().warning("Befehl /" + name + " fehlt in plugin.yml – Netz-Befehl nicht aktiv.");
            return;
        }
        c.setExecutor(befehle);
        c.setTabCompleter(befehle);
    }

    private void tick() {
        runde++;
        for (Player p : Bukkit.getOnlinePlayers()) {
            PlayerData d = plugin.store().get(p);
            // Nur in der eigenen Stadt (eigene Welt)
            if (d == null || !d.built || !plugin.inOwnWorld(p, d)) continue;
            webseiten.pruefe(p, d);
        }

        if (runde % 12 == 0) { // jede Minute
            webseiten.speichernWennNoetig();
        }
    }

    // ---------- Für die Steuer (CityManager) ----------

    /** Hat der Hausanschluss dieses (versorgten) Hauses Netz von einem Funkmast mit Strom? */
    public boolean hatInternet(House h, World w) {
        if (w == null || !h.powered) return false;
        Block a = h.anschluss(w);
        return a != null && Funkmast.netzBei(a);
    }

    /** Zuschlag in Prozent für ein Haus mit Internet. */
    public int internetBonusProzent() {
        return einstellungen.internetBonusProzent;
    }

    /** Abzug in Prozent, wenn die Webseite veraltet oder offline ist (0, wenn sie aktuell ist). */
    public int veraltetAbzugProzent(UUID spieler) {
        return webseiten.istVeraltet(spieler) ? einstellungen.veraltetAbzugProzent : 0;
    }

    /** [0] = versorgte Häuser mit Netz, [1] = versorgte Häuser insgesamt. */
    public int[] haeuserMitInternet(PlayerData d) {
        World kiez = plugin.cityWorld(d);
        int mit = 0;
        int versorgt = 0;
        if (kiez == null || d.houses == null) return new int[]{0, 0};
        for (House h : d.houses) {
            if (!h.powered) continue;
            versorgt++;
            Block a = h.anschluss(kiez);
            if (a != null && Funkmast.netzBei(a)) mit++;
        }
        return new int[]{mit, versorgt};
    }

    /** TechCore-Funkmasten in der Stadt dieses Spielers. */
    public List<FunkmastTile> funkmastenInStadt(PlayerData d) {
        List<FunkmastTile> liste = new ArrayList<>();
        World kiez = plugin.cityWorld(d);
        TileStore store = TileStore.get();
        if (kiez == null || store == null) return liste;
        for (Tile t : store.all()) {
            // Jede Spielerwelt gehört genau einem Spieler: alle Masten in seiner Welt zählen.
            if (t instanceof FunkmastTile f && f.world().equals(kiez)) {
                Block b = f.block();
                if (Plots.inField(d.plot, b.getX(), b.getZ())) liste.add(f);
            }
        }
        return liste;
    }

    // ---------- Für spätere Aufträge / Dashboard ----------

    public boolean webseiteAktuell(UUID spieler) {
        return webseiten.von(spieler) != null && !webseiten.istVeraltet(spieler);
    }

    public boolean webseiteUmgezogen(UUID spieler) {
        WebseitenVerwaltung.Webseite w = webseiten.von(spieler);
        return w != null && w.domain != null;
    }

    public int funkmastenMitStrom(UUID spieler) {
        PlayerData d = plugin.store().get(spieler);
        if (d == null) return 0;
        int n = 0;
        for (FunkmastTile f : funkmastenInStadt(d)) {
            if (f.laeuft()) n++;
        }
        return n;
    }

    // ---------- intern ----------

    static int kapitel(PlayerData d) {
        return d.completedChapters() + 1;
    }

    KiezStoryPlugin plugin() {
        return plugin;
    }

    NetzEinstellungen einstellungen() {
        return einstellungen;
    }

    WebseitenVerwaltung webseiten() {
        return webseiten;
    }
}
