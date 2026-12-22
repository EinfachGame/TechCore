package de.einfachgame.kiezstory.verkehr;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Verwaltet alle Straßennetze und NPC-Autos.
 *
 * Für das Story-Plugin (später):
 *   verkehr.freischalten("stadtname", true)   – sobald die Tankstelle in der Story freigeschaltet ist
 *   NpcAutoGetanktEvent                       – ein Auto hat getankt (z. B. Kiezmark für den Besitzer)
 */
public class KiezVerkehr {

    private final JavaPlugin plugin;
    private final File datei;
    /** Eigene Einstellungen (plugins/KiezStory/verkehr-einstellungen.yml), getrennt von der config.yml der Story. */
    private final File einstellungsDatei;
    private YamlConfiguration einstellungen;
    private final Map<String, VerkehrNetz> netze = new LinkedHashMap<>();
    private final Map<String, List<NpcAuto>> autos = new HashMap<>();
    private BukkitTask task;
    private long zaehler;

    // Einstellungen aus config.yml
    int autosProNetz, updateTicks, sichtweite, tankenAb, tankDauerSekunden;
    double geschwindigkeit, spurAbstand, kreuzungAbstand, abstandVorne, verbrauchProBlock;
    boolean hupen;
    private List<String> modelle, farben;

    public KiezVerkehr(JavaPlugin plugin) {
        this.plugin = plugin;
        this.datei = new File(plugin.getDataFolder(), "verkehr.yml");
        this.einstellungsDatei = new File(plugin.getDataFolder(), "verkehr-einstellungen.yml");
    }

    // ---------------------------------------------------------------- Start / Stop

    public void start() {
        einstellungenLaden();
        netzeLaden();
        aufraeumen();
        starteTask();
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        alleAutosEntfernen();
        speichern();
    }

    public void neuLaden() {
        if (task != null) task.cancel();
        alleAutosEntfernen();
        einstellungenLaden();
        netzeLaden();
        starteTask();
    }

    private void starteTask() {
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, updateTicks);
    }

    private void einstellungenLaden() {
        if (!einstellungsDatei.exists()) plugin.saveResource("verkehr-einstellungen.yml", false);
        einstellungen = YamlConfiguration.loadConfiguration(einstellungsDatei);
        FileConfiguration c = einstellungen;
        autosProNetz = Math.max(0, c.getInt("autos-pro-netz", 10));
        geschwindigkeit = Math.max(0.05, c.getDouble("geschwindigkeit", 0.3));
        updateTicks = Math.max(1, Math.min(10, c.getInt("update-ticks", 2)));
        spurAbstand = c.getDouble("spur-abstand", 2.0);
        kreuzungAbstand = Math.max(0, c.getDouble("kreuzung-abstand", 3.0));
        abstandVorne = Math.max(2, c.getDouble("abstand-vorne", 5.0));
        hupen = c.getBoolean("hupen", true);
        sichtweite = Math.max(32, c.getInt("sichtweite", 96));
        verbrauchProBlock = Math.max(0, c.getDouble("tank-verbrauch-pro-block", 0.08));
        tankenAb = c.getInt("tanken-ab", 30);
        tankDauerSekunden = Math.max(1, c.getInt("tank-dauer-sekunden", 8));
        modelle = c.getStringList("modelle");
        if (modelle.isEmpty()) modelle = List.of("kleinwagen");
        farben = c.getStringList("farben");
        if (farben.isEmpty()) farben = List.of("red");
    }

    /** Entfernt übrig gebliebene Auto-Teile (z. B. nach einem Absturz). */
    private void aufraeumen() {
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) if (e.getScoreboardTags().contains(NpcAuto.TAG)) e.remove();
        }
    }

    // ---------------------------------------------------------------- Takt

    private void tick() {
        zaehler += updateTicks;
        boolean pruefen = zaehler % 20 < updateTicks; // etwa einmal pro Sekunde
        for (VerkehrNetz n : netze.values()) {
            List<NpcAuto> liste = autos.computeIfAbsent(n.name, k -> new ArrayList<>());
            if (!n.freigeschaltet) {
                if (!liste.isEmpty()) entfernen(liste);
                continue;
            }
            liste.removeIf(a -> {
                if (a.tick(liste)) return false;
                a.entfernen();
                return true;
            });
            if (pruefen) bevoelkern(n, liste);
        }
    }

    /** Setzt neue Autos ein, wenn Spieler in der Nähe sind, und räumt sie weg, wenn keiner mehr da ist. */
    private void bevoelkern(VerkehrNetz n, List<NpcAuto> liste) {
        World w = Bukkit.getWorld(n.welt);
        if (w == null || n.knoten.isEmpty()) {
            entfernen(liste);
            return;
        }
        List<Vector> spieler = new ArrayList<>();
        for (Player p : w.getPlayers()) {
            Vector v = p.getLocation().toVector();
            if (n.abstandZumNetz(v) < sichtweite) spieler.add(v);
        }
        if (spieler.isEmpty()) {
            entfernen(liste);
            return;
        }
        double weg2 = (double) (sichtweite + 32) * (sichtweite + 32);
        liste.removeIf(a -> {
            if (naechsterSpieler(spieler, a.pos) <= weg2) return false;
            a.entfernen();
            return true;
        });

        int ziel = n.autos >= 0 ? n.autos : autosProNetz;
        if (liste.size() >= ziel) return;

        List<int[]> kanten = n.kanten();
        if (kanten.isEmpty()) return;
        double sicht2 = (double) sichtweite * sichtweite;
        int[] wahl = null;
        int[] notfall = null;
        for (int versuch = 0; versuch < 15 && wahl == null; versuch++) {
            int[] k = kanten.get(ThreadLocalRandom.current().nextInt(kanten.size()));
            if (ThreadLocalRandom.current().nextBoolean()) k = new int[]{k[1], k[0]};
            Vector a = n.pos(k[0]);
            if (!w.isChunkLoaded(a.getBlockX() >> 4, a.getBlockZ() >> 4)) continue;
            double d = naechsterSpieler(spieler, a);
            if (d > sicht2) continue;
            if (zuNah(liste, a)) continue;
            if (d > 24 * 24) wahl = k;        // nicht direkt vor der Nase auftauchen
            else if (notfall == null) notfall = k;
        }
        if (wahl == null) wahl = notfall;
        if (wahl == null) return;

        ThreadLocalRandom r = ThreadLocalRandom.current();
        String modell = modelle.get(r.nextInt(modelle.size()));
        String farbe = farben.get(r.nextInt(farben.size()));
        liste.add(new NpcAuto(this, n, w, wahl[0], wahl[1], modell, farbe));
    }

    private boolean zuNah(List<NpcAuto> liste, Vector p) {
        for (NpcAuto a : liste) if (VerkehrNetz.flach(a.pos, p) < 64) return true;
        return false;
    }

    private static double naechsterSpieler(List<Vector> spieler, Vector p) {
        double best = Double.MAX_VALUE;
        for (Vector s : spieler) best = Math.min(best, VerkehrNetz.flach(s, p));
        return best;
    }

    // ---------------------------------------------------------------- Tanken

    /** Sucht die nächste freie Zapfsäule im Netz des Autos und schickt es hin. */
    boolean tankePlanen(NpcAuto auto) {
        VerkehrNetz.Tankstelle bestT = null;
        VerkehrNetz.Zapfsaeule bestZ = null;
        double best = Double.MAX_VALUE;
        for (VerkehrNetz.Tankstelle t : auto.netz.tankstellen()) {
            for (VerkehrNetz.Zapfsaeule z : t.saeulen) {
                if (!z.frei()) continue;
                double d = VerkehrNetz.flach(z.pos, auto.pos);
                if (d < best) {
                    best = d;
                    bestT = t;
                    bestZ = z;
                }
            }
        }
        // Keine Säule frei: weiterfahren und an der nächsten Kreuzung neu versuchen
        return bestZ != null && auto.fahreZurZapfsaeule(bestT, bestZ);
    }

    // ---------------------------------------------------------------- API

    /** Schaltet die NPC-Autos in einem Netz an oder aus (z. B. wenn die Tankstelle in der Story freigeschaltet wird). */
    public boolean freischalten(String netz, boolean an) {
        VerkehrNetz n = netz(netz);
        if (n == null) return false;
        n.freigeschaltet = an;
        if (!an) entfernen(autos.getOrDefault(n.name, new ArrayList<>()));
        speichern();
        return true;
    }

    public boolean istFreigeschaltet(String netz) {
        VerkehrNetz n = netz(netz);
        return n != null && n.freigeschaltet;
    }

    public VerkehrNetz netz(String name) {
        return name == null ? null : netze.get(name.toLowerCase(Locale.ROOT));
    }

    public VerkehrNetz netzErstellen(String name, String welt) {
        return netze.computeIfAbsent(name.toLowerCase(Locale.ROOT), k -> new VerkehrNetz(k, welt));
    }

    public boolean netzLoeschen(String name) {
        VerkehrNetz n = netze.remove(name.toLowerCase(Locale.ROOT));
        if (n == null) return false;
        entfernen(autos.getOrDefault(n.name, new ArrayList<>()));
        autos.remove(n.name);
        speichern();
        return true;
    }

    public Collection<VerkehrNetz> netze() {
        return netze.values();
    }

    public List<NpcAuto> autos(String netz) {
        return autos.getOrDefault(netz.toLowerCase(Locale.ROOT), List.of());
    }

    /** Entfernt die Autos eines Netzes (sie kommen von selbst wieder, z. B. nach Änderungen am Netz). */
    public void autosNeu(String netz) {
        entfernen(autos.getOrDefault(netz.toLowerCase(Locale.ROOT), new ArrayList<>()));
    }

    // ---------------------------------------------------------------- Speichern

    private void netzeLaden() {
        netze.clear();
        if (!datei.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(datei);
        ConfigurationSection s = y.getConfigurationSection("netze");
        if (s == null) return;
        for (String name : s.getKeys(false)) {
            ConfigurationSection ns = s.getConfigurationSection(name);
            if (ns != null) netze.put(name.toLowerCase(Locale.ROOT), VerkehrNetz.laden(name.toLowerCase(Locale.ROOT), ns));
        }
    }

    public void speichern() {
        YamlConfiguration y = new YamlConfiguration();
        y.options().setHeader(List.of(
                "KiezVerkehr – Straßennetze. Am besten im Spiel mit /kverkehr bearbeiten.",
                "knoten = Kreuzungen (x, y, z), kanten = Straßen zwischen zwei Kreuzungen,",
                "tankstellen = Zapfsäulen, an denen die NPC-Autos halten und tanken."));
        ConfigurationSection s = y.createSection("netze");
        for (VerkehrNetz n : netze.values()) n.speichern(s.createSection(n.name));
        try {
            plugin.getDataFolder().mkdirs();
            y.save(datei);
        } catch (IOException e) {
            plugin.getLogger().warning("verkehr.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------- Hilfen

    private void entfernen(List<NpcAuto> liste) {
        for (NpcAuto a : liste) a.entfernen();
        liste.clear();
    }

    private void alleAutosEntfernen() {
        for (List<NpcAuto> l : autos.values()) entfernen(l);
    }

    JavaPlugin plugin() {
        return plugin;
    }
}
