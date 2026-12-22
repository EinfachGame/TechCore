package de.einfachgame.kiezstory.dashboard;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Das Kiez-Dashboard: ein Kasten oben in der Mitte des Bildschirms (über eine Bossleiste),
 * gezeichnet mit Bildern und Schriften aus dem eigenen Ressourcenpaket.
 *
 * Wer das Paket ablehnt oder bei wem es nicht lädt, bekommt automatisch wieder die alte Seitenleiste.
 * Spieler können mit /kiezhud selbst umschalten.
 */
public final class Dashboard implements Listener, TabExecutor {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final String PREFIX = "<dark_gray>[<gold>Kiez</gold>]</dark_gray> ";

    private static final TextColor GOLD = TextColor.color(255, 200, 60);
    private static final TextColor AQUA = TextColor.color(85, 255, 255);
    private static final TextColor GRAU = TextColor.color(170, 170, 170);
    private static final TextColor DUNKELGRAU = TextColor.color(130, 130, 140);

    private final JavaPlugin plugin;
    private final Consumer<Player> neuAnzeigen;
    private final NamespacedKey keyWahl;
    private final boolean aktiv;
    private final boolean sidebarDazu;
    private final int verzoegerung;
    private DashboardPaket paket;

    /** null = Paket noch nicht geladen, true = geladen, false = abgelehnt/Fehler */
    private final Map<UUID, Boolean> paketStatus = new HashMap<>();
    private final Map<UUID, BossBar> leisten = new HashMap<>();

    /**
     * @param neuAnzeigen wird aufgerufen, wenn ein Spieler zwischen Dashboard und Seitenleiste wechseln soll
     */
    public Dashboard(JavaPlugin plugin, Consumer<Player> neuAnzeigen) {
        this.plugin = plugin;
        this.neuAnzeigen = neuAnzeigen;
        this.keyWahl = new NamespacedKey(plugin, "dashboard");

        FileConfiguration cfg = plugin.getConfig();
        this.aktiv = cfg.getBoolean("dashboard.aktiv", true);
        this.sidebarDazu = cfg.getBoolean("dashboard.seitenleiste-dazu", false);
        this.verzoegerung = Math.max(1, cfg.getInt("dashboard.paket-verzoegerung-ticks", 20));

        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        PluginCommand cmd = plugin.getCommand("kiezhud");
        if (cmd != null) {
            cmd.setExecutor(this);
            cmd.setTabCompleter(this);
        } else {
            plugin.getLogger().warning("Befehl 'kiezhud' fehlt in der plugin.yml – /kiezhud geht nicht.");
        }

        if (!aktiv) {
            plugin.getLogger().info("Dashboard ist in der config.yml ausgeschaltet – es gibt nur die Seitenleiste.");
            return;
        }

        try (InputStream in = plugin.getResource(DashboardPaket.DATEI)) {
            if (in == null) {
                plugin.getLogger().warning("Dashboard: " + DashboardPaket.DATEI + " fehlt im Plugin – es gibt nur die Seitenleiste.");
            } else {
                paket = new DashboardPaket(in,
                        cfg.getInt("dashboard.port", 8164),
                        cfg.getString("dashboard.url", ""),
                        cfg.getBoolean("dashboard.pflicht", false),
                        plugin.getLogger());
                paket.start();
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Dashboard: Ressourcenpaket konnte nicht gelesen werden: " + e);
        }

        // Nach /reload sind schon Spieler online – die bekommen das Paket sofort
        for (Player p : Bukkit.getOnlinePlayers()) {
            paketSenden(p);
        }
    }

    // ------------------------------------------------------------------ Abfragen

    /** Soll dieser Spieler gerade das Dashboard (statt der Seitenleiste) sehen? */
    public boolean nutzt(Player p) {
        return aktiv && paket != null && will(p) && Boolean.TRUE.equals(paketStatus.get(p.getUniqueId()));
    }

    /** Hat der Spieler das Kiez-Ressourcenpaket geladen (Dashboard, Hintergrund von Ottos Kiosk)? */
    public boolean paketGeladen(Player p) {
        return paket != null && Boolean.TRUE.equals(paketStatus.get(p.getUniqueId()));
    }

    /** Soll die alte Seitenleiste zusätzlich sichtbar bleiben? */
    public boolean seitenleisteDazu() {
        return sidebarDazu;
    }

    private boolean will(Player p) {
        Byte b = p.getPersistentDataContainer().get(keyWahl, PersistentDataType.BYTE);
        return b == null || b != 0;
    }

    // ------------------------------------------------------------------ Anzeigen

    /** Zeigt (oder aktualisiert) das Dashboard für den Spieler. */
    public void zeige(Player p, DashboardDaten d) {
        Component inhalt = bauen(d);
        BossBar bar = leisten.get(p.getUniqueId());
        if (bar == null) {
            // WEISS + Fortschritt 0: der weiße Balken ist im Paket unsichtbar, man sieht nur unseren Kasten
            bar = BossBar.bossBar(inhalt, 0f, BossBar.Color.WHITE, BossBar.Overlay.PROGRESS);
            leisten.put(p.getUniqueId(), bar);
            p.showBossBar(bar);
        } else {
            bar.name(inhalt);
        }
    }

    public void verstecke(Player p) {
        BossBar bar = leisten.remove(p.getUniqueId());
        if (bar != null) {
            p.hideBossBar(bar);
        }
    }

    public boolean sichtbar(Player p) {
        return leisten.containsKey(p.getUniqueId());
    }

    private Component bauen(DashboardDaten d) {
        HudBauer h = new HudBauer();
        h.bild(HudBauer.KASTEN, HudBauer.KASTEN_BREITE);

        // Zeile 1: Kiezmark – Einwohner – Häuser mit Strom – Steuer-Uhr
        wert(h, 8, HudBauer.SYMBOL_KIEZMARK, zahl(d.kiezmark(), 40), GOLD);
        wert(h, 62, HudBauer.SYMBOL_EINWOHNER, zahl(d.einwohner(), 40), AQUA);
        TextColor stromFarbe = d.haeuser() > 0 && d.haeuserMitStrom() >= d.haeuser()
                ? NamedTextColor.GREEN : (d.haeuserMitStrom() == 0 ? NamedTextColor.RED : NamedTextColor.YELLOW);
        wert(h, 116, HudBauer.SYMBOL_STROM, TextBreite.kuerzen(d.haeuserMitStrom() + "/" + d.haeuser(), 40), stromFarbe);
        String uhr = d.steuerIn() < 0 ? "--:--" : d.steuerIn() / 60 + ":" + String.format("%02d", d.steuerIn() % 60);
        wert(h, 170, HudBauer.SYMBOL_STEUER, uhr, GRAU);

        // Zeile 2: Auftrag + Kapitel rechts
        String kap = "Kap. " + d.kapitel();
        int kapX = 212 - TextBreite.von(kap);
        h.gehe(8).bild(HudBauer.SYMBOL_AUFTRAG, HudBauer.SYMBOL_BREITE);
        String titel = d.auftrag() == null ? "Fortsetzung folgt ..." : d.auftrag();
        h.gehe(19).text(TextBreite.kuerzen(titel, kapX - 6 - 19), HudBauer.ZEILE2, NamedTextColor.WHITE);
        h.gehe(kapX).text(kap, HudBauer.ZEILE2, DUNKELGRAU);

        // Zeile 3: Fortschrittsbalken + Zahl
        int ziel = Math.max(1, d.ziel());
        int stand = d.auftrag() == null ? 0 : Math.max(0, Math.min(ziel, d.fortschritt()));
        int stufe = Math.round(stand * 20f / ziel);
        h.gehe(8).bild((char) (HudBauer.BALKEN_0 + stufe), HudBauer.BALKEN_BREITE);
        if (d.auftrag() != null) {
            String zahl = stand + "/" + ziel;
            if (TextBreite.von(zahl) > 212 - 174) {
                zahl = (stand * 100 / ziel) + "%";
            }
            h.gehe(174).text(zahl, HudBauer.ZEILE3, stand >= ziel ? NamedTextColor.GREEN : NamedTextColor.WHITE);
        }
        return h.fertig();
    }

    private static void wert(HudBauer h, int x, char symbol, String text, TextColor farbe) {
        h.gehe(x).bild(symbol, HudBauer.SYMBOL_BREITE);
        h.gehe(x + 11).text(text, HudBauer.ZEILE1, farbe);
    }

    /** 1250 → "1.250", sehr große Zahlen kürzer ("12,5 Mio"), damit sie in maxBreite passen. */
    private static String zahl(long n, int maxBreite) {
        String s = String.format(Locale.GERMANY, "%,d", n);
        if (TextBreite.von(s) <= maxBreite) {
            return s;
        }
        if (Math.abs(n) < 1_000_000) {
            return String.format(Locale.GERMANY, "%,d T", n / 1000);
        }
        if (Math.abs(n) < 1_000_000_000) {
            return String.format(Locale.GERMANY, "%.1f Mio", n / 1_000_000d);
        }
        return String.format(Locale.GERMANY, "%.1f Mrd", n / 1_000_000_000d);
    }

    // ------------------------------------------------------------------ Paket

    private void paketSenden(Player p) {
        if (paket == null) {
            return;
        }
        paketStatus.remove(p.getUniqueId());
        if (!paket.senden(p)) {
            paketStatus.put(p.getUniqueId(), false);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        // Etwas warten: TechCore schickt sein Paket beim Betreten und löscht dabei alle anderen Pakete.
        // Unser Paket muss also NACH dem TechCore-Paket kommen.
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline()) {
                paketSenden(p);
            }
        }, verzoegerung);
    }

    @EventHandler
    public void onPaketStatus(PlayerResourcePackStatusEvent e) {
        if (!DashboardPaket.PAKET_ID.equals(e.getID())) {
            return;
        }
        Player p = e.getPlayer();
        Boolean neu = switch (e.getStatus()) {
            case SUCCESSFULLY_LOADED -> true;
            case DECLINED, FAILED_DOWNLOAD, INVALID_URL, FAILED_RELOAD, DISCARDED -> false;
            default -> null; // ACCEPTED, DOWNLOADED: noch unterwegs
        };
        if (neu == null) {
            return;
        }
        paketStatus.put(p.getUniqueId(), neu);
        if (!neu && will(p)) {
            nachricht(p, "<gray>Das Dashboard-Paket wurde nicht geladen – du siehst die Seitenleiste. "
                    + "Neu versuchen: <white>/kiezhud neu");
        }
        neuAnzeigen.accept(p);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        leisten.remove(e.getPlayer().getUniqueId());
        paketStatus.remove(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPluginAus(PluginDisableEvent e) {
        if (e.getPlugin() == plugin) {
            abschalten();
        }
    }

    /** Alles aufräumen (Leisten weg, Webserver aus). */
    public void abschalten() {
        for (Map.Entry<UUID, BossBar> en : new HashMap<>(leisten).entrySet()) {
            Player p = Bukkit.getPlayer(en.getKey());
            if (p != null) {
                p.hideBossBar(en.getValue());
            }
        }
        leisten.clear();
        if (paket != null) {
            paket.stop();
            paket = null;
        }
    }

    // ------------------------------------------------------------------ /kiezhud

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Nur im Spiel nutzbar.");
            return true;
        }
        if (!aktiv || paket == null) {
            nachricht(p, "<red>Das Dashboard ist auf diesem Server ausgeschaltet.");
            return true;
        }
        String sub = args.length == 0 ? (will(p) ? "aus" : "an") : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "an" -> {
                p.getPersistentDataContainer().set(keyWahl, PersistentDataType.BYTE, (byte) 1);
                if (Boolean.TRUE.equals(paketStatus.get(p.getUniqueId()))) {
                    nachricht(p, "<green>Dashboard an.");
                } else {
                    nachricht(p, "<yellow>Dashboard an – das Paket wird geladen ...");
                    paketSenden(p);
                }
            }
            case "aus" -> {
                p.getPersistentDataContainer().set(keyWahl, PersistentDataType.BYTE, (byte) 0);
                nachricht(p, "<gray>Dashboard aus – du siehst wieder die Seitenleiste. Wieder an: <white>/kiezhud an");
            }
            case "neu" -> {
                nachricht(p, "<yellow>Dashboard-Paket wird neu geladen ...");
                paketSenden(p);
            }
            default -> {
                nachricht(p, "<white>/kiezhud</white> <gray>– Dashboard an/aus umschalten");
                nachricht(p, "<white>/kiezhud an|aus</white> <gray>– Dashboard oder Seitenleiste");
                nachricht(p, "<white>/kiezhud neu</white> <gray>– Ressourcenpaket neu laden");
                return true;
            }
        }
        neuAnzeigen.accept(p);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : List.of("an", "aus", "neu")) {
                if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    out.add(s);
                }
            }
        }
        return out;
    }

    private static void nachricht(CommandSender to, String mini) {
        to.sendMessage(MM.deserialize(PREFIX + mini));
    }
}
