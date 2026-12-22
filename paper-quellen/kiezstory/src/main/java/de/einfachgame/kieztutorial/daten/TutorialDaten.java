package de.einfachgame.kieztutorial.daten;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import de.einfachgame.kieztutorial.KiezTutorialPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.logging.Logger;

/** Laedt und speichert tutorial.yml und die Leitungsarten aus config.yml. */
public final class TutorialDaten {

    private final KiezTutorialPlugin plugin;
    private final Logger log;
    private final File datei;
    private YamlConfiguration yml;

    private String weltName = "kiez";
    private final List<TutorialSchritt> schritte = new ArrayList<>();
    private final Map<String, Leitungstyp> leitungen = new LinkedHashMap<>();

    public TutorialDaten(KiezTutorialPlugin plugin) {
        this.plugin = plugin;
        this.log = plugin.getLogger();
        this.datei = new File(plugin.getDataFolder(), "tutorial.yml");
    }

    public void laden() {
        plugin.reloadConfig();
        ladeLeitungen(plugin.getConfig());

        yml = YamlConfiguration.loadConfiguration(datei);
        weltName = yml.getString("welt", "kiez");
        schritte.clear();

        ConfigurationSection sek = yml.getConfigurationSection("schritte");
        if (sek == null) {
            log.warning("tutorial.yml hat keinen Bereich 'schritte'.");
            return;
        }
        for (String id : sek.getKeys(false)) {
            ConfigurationSection s = sek.getConfigurationSection(id);
            if (s == null) continue;
            TutorialSchritt schritt = ladeSchritt(id, s);
            if (schritt != null) schritte.add(schritt);
        }
        // Was in tutorial.yml noch fehlt, setzt KiezStory aus dem Stadtplan (gleich in jeder Spielerwelt)
        KiezTutorialPlugin.standardPunkte.accept(this);
        log.info(schritte.size() + " Tutorial-Schritte geladen.");
    }

    private void ladeLeitungen(FileConfiguration cfg) {
        leitungen.clear();
        ConfigurationSection sek = cfg.getConfigurationSection("leitungen");
        if (sek == null) return;
        for (String key : sek.getKeys(false)) {
            ConfigurationSection s = sek.getConfigurationSection(key);
            if (s == null) continue;
            leitungen.put(key.toLowerCase(Locale.ROOT), new Leitungstyp(
                    key,
                    s.getString("name", key),
                    s.getString("symbol", "▶"),
                    farbe(s.getString("farbe"), Color.YELLOW),
                    material(s.getString("box-block"), Material.WHITE_STAINED_GLASS),
                    materialien(s.getStringList("materialien"), "leitungen." + key),
                    techcore(s.getStringList("materialien"))));
        }
    }

    private TutorialSchritt ladeSchritt(String id, ConfigurationSection s) {
        SchrittTyp typ;
        try {
            typ = SchrittTyp.valueOf(s.getString("typ", "GEHE_ZU").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            log.warning("Schritt '" + id + "': unbekannter typ '" + s.getString("typ") + "' – uebersprungen.");
            return null;
        }

        String titel = s.getString("titel", id);
        String text = s.getString("text", "");
        double radius = s.getDouble("radius", 3.0);

        String bauName = s.getString("name", "Block");
        String symbol = s.getString("symbol", "■");
        Color farbe = farbe(s.getString("farbe"), Color.AQUA);
        Material boxBlock = material(s.getString("box-block"), Material.LIGHT_BLUE_STAINED_GLASS);
        Set<Material> mats = materialien(s.getStringList("materialien"), "schritte." + id);
        Set<String> tcIds = techcore(s.getStringList("materialien"));

        if (typ == SchrittTyp.LEITUNG) {
            String art = s.getString("leitung", "strom").toLowerCase(Locale.ROOT);
            Leitungstyp lt = leitungen.get(art);
            if (lt == null) {
                log.warning("Schritt '" + id + "': Leitung '" + art + "' steht nicht in config.yml – uebersprungen.");
                return null;
            }
            bauName = lt.name();
            symbol = lt.symbol();
            farbe = s.isSet("farbe") ? farbe : lt.farbe();
            boxBlock = s.isSet("box-block") ? boxBlock : lt.boxBlock();
            mats = s.isSet("materialien") ? mats : lt.materialien();
            tcIds = s.isSet("materialien") ? tcIds : lt.techcore();
        }

        TutorialSchritt schritt = new TutorialSchritt(id, typ, titel, text, radius,
                bauName, symbol, farbe, boxBlock, mats, tcIds);

        schritt.setZiel(BlockPos.parse(s.getString("ziel")));
        String listenName = typ == SchrittTyp.LEITUNG ? "route" : "bloecke";
        for (String p : s.getStringList(listenName)) {
            BlockPos pos = BlockPos.parse(p);
            if (pos != null) schritt.positionen().add(pos);
            else log.warning("Schritt '" + id + "': Position '" + p + "' ist ungueltig.");
        }
        if ((typ == SchrittTyp.BAUEN || typ == SchrittTyp.LEITUNG) && mats.isEmpty() && tcIds.isEmpty()) {
            log.warning("Schritt '" + id + "': keine gueltigen materialien – der Schritt kann nicht fertig werden!");
        }
        return schritt;
    }

    /** Schreibt Ziel und Positionen eines Schritts zurueck in tutorial.yml. */
    public boolean speichern(TutorialSchritt schritt) {
        String pfad = "schritte." + schritt.id();
        if (schritt.typ() == SchrittTyp.GEHE_ZU) {
            yml.set(pfad + ".ziel", schritt.ziel() == null ? null : schritt.ziel().alsText());
        } else {
            String listenName = schritt.typ() == SchrittTyp.LEITUNG ? "route" : "bloecke";
            List<String> liste = new ArrayList<>();
            for (BlockPos p : schritt.positionen()) liste.add(p.alsText());
            yml.set(pfad + "." + listenName, liste);
        }
        try {
            yml.save(datei);
            return true;
        } catch (IOException e) {
            log.severe("tutorial.yml konnte nicht gespeichert werden: " + e.getMessage());
            return false;
        }
    }

    /** "techcore:cable" usw.: TechCore-Bloecke (die sind alle Notenbloecke, darum ueber ihre Kennung). */
    private static Set<String> techcore(List<String> namen) {
        Set<String> set = new HashSet<>();
        for (String n : namen) {
            if (n.toLowerCase(Locale.ROOT).startsWith("techcore:")) set.add(n.substring(9).toLowerCase(Locale.ROOT));
        }
        return set;
    }

    private Set<Material> materialien(List<String> namen, String wo) {
        Set<Material> set = EnumSet.noneOf(Material.class);
        for (String n : namen) {
            if (n.toLowerCase(Locale.ROOT).startsWith("techcore:")) continue;
            Material m = Material.matchMaterial(n);
            if (m == null || !m.isBlock()) log.warning(wo + ": '" + n + "' ist kein Block-Material.");
            else set.add(m);
        }
        return set;
    }

    private Material material(String name, Material standard) {
        if (name == null) return standard;
        Material m = Material.matchMaterial(name);
        if (m == null || !m.isBlock()) {
            log.warning("'" + name + "' ist kein Block-Material – nehme " + standard);
            return standard;
        }
        return m;
    }

    public static Color farbe(String hex, Color standard) {
        if (hex == null) return standard;
        try {
            return Color.fromRGB(Integer.parseInt(hex.replace("#", "").trim(), 16) & 0xFFFFFF);
        } catch (NumberFormatException e) {
            return standard;
        }
    }

    public String weltName() { return weltName; }
    public List<TutorialSchritt> schritte() { return schritte; }

    public TutorialSchritt schritt(String id) {
        for (TutorialSchritt s : schritte) if (s.id().equalsIgnoreCase(id)) return s;
        return null;
    }
}
