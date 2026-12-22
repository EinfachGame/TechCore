package de.einfachgame.kieztutorial;

import de.einfachgame.kieztutorial.anzeige.AnzeigeHelfer;
import de.einfachgame.kieztutorial.daten.TutorialDaten;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Logger;

/**
 * KiezTutorial – interaktives Tutorial fuer den Kiez-Story-Modus.
 *
 * Jetzt ein Teil von KiezStory (kein eigenes Plugin mehr). KiezStory startet es mit
 *   new KiezTutorialPlugin(this).aktivieren();
 * Einstellungen: plugins/KiezStory/tutorial-einstellungen.yml, Ablauf: plugins/KiezStory/tutorial.yml.
 *
 *   KiezTutorialPlugin.instanz().starte(spieler, false);
 *   und auf TutorialSchrittFertigEvent / TutorialFertigEvent hoeren.
 */
public final class KiezTutorialPlugin {

    private static KiezTutorialPlugin instanz;

    /** In welcher Welt laeuft das Tutorial fuer diesen Spieler? (KiezStory: nur in seiner eigenen Stadt-Welt) */
    public static volatile BiPredicate<Player, World> tutorialWelt = (p, w) -> w.getName().equals("kiez");
    /** TechCore-Kennung eines Blocks (z. B. "cable") oder null – fuer Materialien wie "techcore:cable". */
    public static volatile Function<Block, String> techcoreId = b -> null;
    /** Setzt Punkte fuer Schritte, die in tutorial.yml noch nicht eingerichtet sind (aus dem Stadtplan). */
    public static volatile Consumer<TutorialDaten> standardPunkte = d -> { };

    private final JavaPlugin host;
    private final File configDatei;
    private YamlConfiguration config;

    private final Map<UUID, TutorialSitzung> sitzungen = new HashMap<>();
    private TutorialDaten daten;
    private NamespacedKey fortschrittKey;
    private long tick;

    public static KiezTutorialPlugin instanz() {
        return instanz;
    }

    public KiezTutorialPlugin(JavaPlugin host) {
        this.host = host;
        this.configDatei = new File(host.getDataFolder(), "tutorial-einstellungen.yml");
    }

    // Kleine Weiterleitungen, damit der Rest des Tutorials unveraendert bleiben kann
    public JavaPlugin host() { return host; }
    public YamlConfiguration getConfig() { if (config == null) reloadConfig(); return config; }
    public void reloadConfig() { config = YamlConfiguration.loadConfiguration(configDatei); }
    public File getDataFolder() { return host.getDataFolder(); }
    public Logger getLogger() { return host.getLogger(); }
    public Server getServer() { return host.getServer(); }

    public void aktivieren() {
        instanz = this;
        if (!configDatei.exists()) host.saveResource("tutorial-einstellungen.yml", false);
        if (!new File(getDataFolder(), "tutorial.yml").exists()) host.saveResource("tutorial.yml", false);
        reloadConfig();

        AnzeigeHelfer.init(host);
        fortschrittKey = new NamespacedKey(host, "schritt");
        daten = new TutorialDaten(this);
        daten.laden();

        // alte Anzeigen entfernen, falls nach einem Absturz welche uebrig sind
        for (World w : getServer().getWorlds()) {
            for (Entity e : w.getEntities()) if (AnzeigeHelfer.istAnzeige(e)) e.remove();
        }

        getServer().getPluginManager().registerEvents(new TutorialListener(this), host);
        TutorialBefehl befehl = new TutorialBefehl(this);
        PluginCommand cmd = host.getCommand("kieztutorial");
        if (cmd != null) {
            cmd.setExecutor(befehl);
            cmd.setTabCompleter(befehl);
        }

        getServer().getScheduler().runTaskTimer(host, () -> {
            tick++;
            for (TutorialSitzung s : new ArrayList<>(sitzungen.values())) {
                try {
                    s.tick(tick);
                } catch (RuntimeException ex) {
                    getLogger().warning("Fehler im Tutorial von " + s.spieler().getName() + ": " + ex);
                }
            }
        }, 1L, 1L);

        // nach /reload: laufende Tutorials der Online-Spieler weiterfuehren
        for (Player p : getServer().getOnlinePlayers()) fortsetzenFallsAktiv(p);
    }

    public void abschalten() {
        for (TutorialSitzung s : sitzungen.values()) s.beenden();
        sitzungen.clear();
    }

    // ------------------------------------------------------------------
    //  Oeffentliche Steuerung
    // ------------------------------------------------------------------

    /**
     * Startet das Tutorial.
     * @param vonVorne true = bei Schritt 1 beginnen, false = beim gespeicherten Schritt weitermachen
     */
    public void starte(Player p, boolean vonVorne) {
        stoppe(p);
        int start = vonVorne ? 0 : gespeicherterSchritt(p);
        if (start < 0 || start >= daten.schritte().size()) start = 0;
        if (daten.schritte().isEmpty()) {
            p.sendMessage("Das Tutorial hat noch keine Schritte.");
            return;
        }
        TutorialSitzung s = new TutorialSitzung(this, p);
        sitzungen.put(p.getUniqueId(), s);
        s.starteSchritt(start);
    }

    /** Beendet die Anzeigen, der Fortschritt bleibt gespeichert. */
    public void stoppe(Player p) {
        TutorialSitzung s = sitzungen.remove(p.getUniqueId());
        if (s != null) s.beenden();
    }

    public boolean laeuft(Player p) {
        return sitzungen.containsKey(p.getUniqueId());
    }

    /** Hat der Spieler das Tutorial schon komplett geschafft? */
    public boolean istFertig(Player p) {
        return gespeicherterSchritt(p) >= daten.schritte().size();
    }

    /** Beim Beitreten / nach Reload: unfertiges Tutorial fortsetzen. */
    void fortsetzenFallsAktiv(Player p) {
        int s = gespeicherterSchritt(p);
        if (s >= 0 && s < daten.schritte().size()) starte(p, false);
    }

    void ueberspringen(Player p) {
        TutorialSitzung s = sitzungen.get(p.getUniqueId());
        if (s != null) s.ueberspringen();
    }

    void neuLaden() {
        daten.laden();
        for (TutorialSitzung s : sitzungen.values()) s.schrittNeuLaden();
    }

    /** Nach einer Aenderung im Editor die laufenden Sitzungen auffrischen. */
    void sitzungenAuffrischen() {
        for (TutorialSitzung s : sitzungen.values()) s.schrittNeuLaden();
    }

    // ------------------------------------------------------------------
    //  Intern
    // ------------------------------------------------------------------

    TutorialSitzung sitzung(Player p) {
        return sitzungen.get(p.getUniqueId());
    }

    void sitzungEntfernen(Player p) {
        sitzungen.remove(p.getUniqueId());
    }

    TutorialDaten daten() {
        return daten;
    }

    /** -1 = noch nie gestartet, Anzahl Schritte = fertig */
    int gespeicherterSchritt(Player p) {
        return p.getPersistentDataContainer().getOrDefault(fortschrittKey, PersistentDataType.INTEGER, -1);
    }

    void speichereFortschritt(Player p, int schritt) {
        p.getPersistentDataContainer().set(fortschrittKey, PersistentDataType.INTEGER, schritt);
    }

    void fortschrittLoeschen(Player p) {
        p.getPersistentDataContainer().remove(fortschrittKey);
    }
}
