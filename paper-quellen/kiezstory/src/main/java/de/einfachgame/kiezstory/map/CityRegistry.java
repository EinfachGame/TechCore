package de.einfachgame.kiezstory.map;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Speichert alle Städte in plugins/&lt;Plugin&gt;/cities.yml (Name, Welt, Ursprung, Stufe).
 */
public final class CityRegistry {

    private final Plugin plugin;
    private final File file;
    private final Map<String, City> cities = new LinkedHashMap<>();

    public CityRegistry(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "cities.yml");
    }

    public void load() {
        cities.clear();
        if (!file.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection sec = yml.getConfigurationSection("staedte");
        if (sec == null) return;
        for (String key : sec.getKeys(false)) {
            ConfigurationSection c = sec.getConfigurationSection(key);
            if (c == null) continue;
            City city = new City(key, c.getString("welt", "kiez"), c.getInt("x"), c.getInt("z"),
                    c.getInt("stufe", 0), c.getBoolean("gebaut", false));
            city.population(c.getInt("einwohner", -1));
            cities.put(key.toLowerCase(Locale.ROOT), city);
        }
    }

    public void save() {
        YamlConfiguration yml = new YamlConfiguration();
        for (City c : cities.values()) {
            String p = "staedte." + c.name() + ".";
            yml.set(p + "welt", c.worldName());
            yml.set(p + "x", c.originX());
            yml.set(p + "z", c.originZ());
            yml.set(p + "stufe", c.stage());
            yml.set(p + "gebaut", c.built());
            yml.set(p + "einwohner", c.population());
        }
        try {
            plugin.getDataFolder().mkdirs();
            yml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("cities.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
    }

    public City get(String name) {
        return name == null ? null : cities.get(name.toLowerCase(Locale.ROOT));
    }

    public Collection<City> all() { return cities.values(); }

    /**
     * Legt eine neue Stadt an. Städte liegen nebeneinander auf der X-Achse
     * (Platz 0 bei x=0, Platz 1 bei x=Abstand, ...).
     */
    public City create(String name, String world, int spacing) {
        int slot = 0;
        boolean taken;
        do {
            taken = false;
            for (City c : cities.values()) {
                if (c.worldName().equals(world) && c.originX() == slot * spacing && c.originZ() == 0) {
                    taken = true;
                    break;
                }
            }
            if (taken) slot++;
        } while (taken);
        City city = new City(name, world, slot * spacing, 0, 0, false);
        cities.put(name.toLowerCase(Locale.ROOT), city);
        save();
        return city;
    }

    /** Legt eine Stadt an fester Stelle an (eine Stadt pro Spielerwelt). */
    public City createAt(String name, String world, int originX, int originZ) {
        City city = new City(name, world, originX, originZ, 0, false);
        cities.put(name.toLowerCase(Locale.ROOT), city);
        save();
        return city;
    }

    public void remove(String name) {
        cities.remove(name.toLowerCase(Locale.ROOT));
        save();
    }
}
