package de.einfachgame.kiezstory.netz;

import de.einfachgame.kiezstory.KiezStoryPlugin;
import de.einfachgame.kiezstory.Msg;
import de.einfachgame.kiezstory.PlayerData;
import de.einfachgame.techcoreplugin.dev.Sites;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Die Stadt-Webseite jedes Spielers.
 * Vor dem Umzug liegt sie auf "Ottos Server" (Datei webseiten.yml),
 * nach dem Umzug ist sie eine echte TechCore-Webseite (tech://...) auf dem eigenen Server.
 * Aktuell ist sie, wenn sie in den letzten X Stunden geändert wurde.
 */
final class WebseitenVerwaltung {

    static final String SEITEN_MUSTER = "[a-z0-9_-]{1,20}";

    static final class Webseite {
        String domain;               // null = noch auf Ottos Server
        long letzteAenderung;        // Millisekunden
        int hash;                    // Inhalt der TechCore-Seite beim letzten Blick
        final Map<String, String> seiten = new LinkedHashMap<>();
    }

    private final KiezNetz netz;
    private final KiezStoryPlugin plugin;
    private final File datei;
    private final Map<UUID, Webseite> webseiten = new HashMap<>();
    private final Set<UUID> gewarnt = new HashSet<>();
    private boolean geaendert;

    WebseitenVerwaltung(KiezNetz netz) {
        this.netz = netz;
        this.plugin = netz.plugin();
        this.datei = new File(plugin.getDataFolder(), "webseiten.yml");
    }

    Webseite von(UUID spieler) {
        return webseiten.get(spieler);
    }

    // ---------- Prüfen (alle 5 Sekunden für Spieler in der Kiez-Welt) ----------

    void pruefe(Player p, PlayerData d) {
        if (KiezNetz.kapitel(d) < netz.einstellungen().webseiteAbKapitel) return;
        UUID id = p.getUniqueId();
        long jetzt = System.currentTimeMillis();
        Webseite w = webseiten.get(id);

        if (w == null) {
            w = new Webseite();
            w.letzteAenderung = jetzt;
            w.seiten.put("start", "# " + p.getName() + "s Kiez\n"
                    + "Willkommen in meiner Stadt! Hier gibt es bald News.");
            webseiten.put(id, w);
            geaendert = true;
            Msg.otto(p, "Jede Stadt braucht eine Webseite. Ich hab dir auf meinem alten Server Platz gemacht. "
                    + "Nimm ein Buch und Feder, schreib rein, was bei dir los ist, und tipp /webseite schreiben. "
                    + "Und halt sie aktuell!");
            return;
        }

        if (w.domain != null) {
            Sites.Site site = Sites.get(w.domain);
            if (site == null) {
                // TechCore-Seite wurde gelöscht: zurück auf Ottos Server, Inhalt ist leider weg
                w.domain = null;
                w.letzteAenderung = 0;
                geaendert = true;
                Msg.send(p, "<red>Deine TechCore-Webseite gibt es nicht mehr.</red> <gray>Sie liegt wieder auf Ottos Server – schreib sie neu mit /webseite schreiben.</gray>");
            } else {
                int h = site.pages.hashCode();
                if (h != w.hash) {
                    w.hash = h;
                    w.letzteAenderung = jetzt;
                    geaendert = true;
                    gewarnt.remove(id);
                    Msg.send(p, "<green>Webseite aktualisiert.</green> <gray>Deine Einwohner sind informiert.</gray>");
                }
            }
        }

        if (istVeraltet(id)) {
            if (gewarnt.add(id)) {
                Msg.otto(p, w.domain != null && !istOnline(w)
                        ? "Deine Webseite ist offline! Läuft dein Server noch? Solange zahlen die Leute weniger Steuern."
                        : "Auf deiner Webseite ist seit Tagen nichts Neues passiert. Die Leute zahlen weniger Steuern, bis du sie aktualisierst!");
            }
        } else {
            gewarnt.remove(id);
        }
    }

    private boolean istOnline(Webseite w) {
        if (w.domain == null) return true; // Ottos Server läuft immer
        Sites.Site site = Sites.get(w.domain);
        return site != null && Sites.online(site);
    }

    /** Veraltet = zu lange nicht geändert oder (nach dem Umzug) offline. Ohne Webseite: nicht veraltet. */
    boolean istVeraltet(UUID spieler) {
        Webseite w = webseiten.get(spieler);
        if (w == null) return false;
        if (!istOnline(w)) return true;
        return System.currentTimeMillis() - w.letzteAenderung > netz.einstellungen().veraltetNachStunden * 3_600_000L;
    }

    /** Stunden, bis die Webseite als veraltet gilt (0 = schon veraltet). */
    long stundenBisVeraltet(UUID spieler) {
        Webseite w = webseiten.get(spieler);
        if (w == null) return 0;
        long rest = w.letzteAenderung + netz.einstellungen().veraltetNachStunden * 3_600_000L - System.currentTimeMillis();
        return rest <= 0 ? 0 : (rest + 3_599_999L) / 3_600_000L;
    }

    // ---------- Schreiben, Löschen, Umziehen ----------

    /** Speichert eine Seite. Gibt eine Fehlermeldung zurück oder null, wenn alles geklappt hat. */
    String schreiben(Player p, String seite, String text) {
        Webseite w = webseiten.get(p.getUniqueId());
        if (w == null) return "Du hast noch keine Webseite. Geh einmal in die Kiez-Welt.";
        if (!seite.matches(SEITEN_MUSTER)) return "Seitenname: 1 bis 20 Zeichen, nur a-z, 0-9, _ und -";

        if (w.domain != null) {
            String fehler = Sites.savePage(p.getUniqueId(), w.domain, seite, text);
            if (fehler != null) return fehler;
            Sites.Site site = Sites.get(w.domain);
            if (site != null) w.hash = site.pages.hashCode();
        } else {
            if (!w.seiten.containsKey(seite) && w.seiten.size() >= netz.einstellungen().maxSeiten) {
                return "Höchstens " + netz.einstellungen().maxSeiten + " Seiten auf Ottos Server.";
            }
            w.seiten.put(seite, text);
        }
        w.letzteAenderung = System.currentTimeMillis();
        gewarnt.remove(p.getUniqueId());
        geaendert = true;
        return null;
    }

    String loeschen(Player p, String seite) {
        Webseite w = webseiten.get(p.getUniqueId());
        if (w == null) return "Du hast noch keine Webseite.";
        if (w.domain != null) return "Deine Webseite liegt auf deinem Server. Seiten löschst du am PC im Web-Editor.";
        if (seite.equals("start")) return "Die Startseite kann nicht gelöscht werden.";
        if (w.seiten.remove(seite) == null) return "Diese Seite gibt es nicht.";
        geaendert = true;
        return null;
    }

    /** Zieht die Webseite auf den eigenen TechCore-Server um. Fehlermeldung oder null. */
    String umziehen(Player p, PlayerData d, String adresse) {
        Webseite w = webseiten.get(p.getUniqueId());
        if (w == null) return "Du hast noch keine Webseite. Geh einmal in die Kiez-Welt.";
        if (w.domain != null) return "Deine Webseite ist schon umgezogen: tech://" + w.domain;
        if (KiezNetz.kapitel(d) < netz.einstellungen().umzugAbKapitel) {
            return "Der Umzug auf einen eigenen Server geht erst ab Kapitel " + netz.einstellungen().umzugAbKapitel + ".";
        }
        String fehler = Sites.create(p.getUniqueId(), p.getName(), adresse, p.getName() + "s Kiez");
        if (fehler != null) return fehler;
        String domain = Sites.domain(adresse);
        Sites.Site site = domain == null ? null : Sites.get(domain);
        if (site == null) return "Die Webseite wurde angelegt, aber nicht gefunden. Schau am PC im Web-Editor nach.";

        for (Map.Entry<String, String> e : w.seiten.entrySet()) {
            String f = Sites.savePage(p.getUniqueId(), domain, e.getKey(), e.getValue());
            if (f != null) plugin.getLogger().warning("Seite " + e.getKey() + " von " + p.getName() + " nicht übernommen: " + f);
        }
        w.domain = domain;
        w.seiten.clear();
        w.hash = site.pages.hashCode();
        w.letzteAenderung = System.currentTimeMillis();
        gewarnt.remove(p.getUniqueId());
        geaendert = true;
        return null;
    }

    /** Text einer Seite (Ottos Server oder TechCore) oder null. */
    String text(Webseite w, String seite) {
        if (w.domain == null) return w.seiten.get(seite);
        Sites.Site site = Sites.get(w.domain);
        return site == null ? null : site.pages.get(seite);
    }

    Set<String> seitenNamen(Webseite w) {
        if (w.domain == null) return w.seiten.keySet();
        Sites.Site site = Sites.get(w.domain);
        return site == null ? Set.of() : site.pages.keySet();
    }

    // ---------- Speichern ----------

    void laden() {
        webseiten.clear();
        if (!datei.exists()) return;
        YamlConfiguration c = YamlConfiguration.loadConfiguration(datei);
        for (String key : c.getKeys(false)) {
            ConfigurationSection s = c.getConfigurationSection(key);
            if (s == null) continue;
            UUID id;
            try {
                id = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                continue;
            }
            Webseite w = new Webseite();
            w.domain = s.getString("domain");
            w.letzteAenderung = s.getLong("letzte-aenderung");
            w.hash = s.getInt("hash");
            ConfigurationSection seiten = s.getConfigurationSection("seiten");
            if (seiten != null) {
                for (String name : seiten.getKeys(false)) {
                    w.seiten.put(name, seiten.getString(name, ""));
                }
            }
            webseiten.put(id, w);
        }
        geaendert = false;
    }

    void speichernWennNoetig() {
        if (geaendert) speichern();
    }

    void speichern() {
        YamlConfiguration c = new YamlConfiguration();
        for (Map.Entry<UUID, Webseite> e : webseiten.entrySet()) {
            String p = e.getKey().toString();
            Webseite w = e.getValue();
            c.set(p + ".domain", w.domain);
            c.set(p + ".letzte-aenderung", w.letzteAenderung);
            c.set(p + ".hash", w.hash);
            for (Map.Entry<String, String> s : w.seiten.entrySet()) {
                c.set(p + ".seiten." + s.getKey(), s.getValue());
            }
        }
        try {
            c.save(datei);
            geaendert = false;
        } catch (IOException ex) {
            plugin.getLogger().warning("webseiten.yml konnte nicht gespeichert werden: " + ex.getMessage());
        }
    }
}
