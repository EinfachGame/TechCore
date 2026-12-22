package de.einfachgame.kiezstory.netz;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

/**
 * Liest die Einstellungen aus plugins/KiezStory/netz.yml.
 * Fehlt die Datei, wird sie aus dem Plugin (src/main/resources/netz.yml) kopiert.
 */
final class NetzEinstellungen {

    // Internet (Funkmasten kommen aus TechCore: Block "radio_tower")
    final int internetBonusProzent;

    // Webseite
    final int webseiteAbKapitel;
    final int umzugAbKapitel;
    final long veraltetNachStunden;
    final int veraltetAbzugProzent;
    final int maxZeichen;
    final int maxSeiten;

    private NetzEinstellungen(YamlConfiguration c) {
        internetBonusProzent = c.getInt("internet.steuer-bonus-prozent", 25);

        webseiteAbKapitel = c.getInt("webseite.ab-kapitel", 1);
        umzugAbKapitel = c.getInt("webseite.umzug-ab-kapitel", 5);
        veraltetNachStunden = Math.max(1, c.getLong("webseite.veraltet-nach-stunden", 72));
        veraltetAbzugProzent = c.getInt("webseite.veraltet-steuer-abzug-prozent", 25);
        maxZeichen = Math.max(100, c.getInt("webseite.max-zeichen-pro-seite", 4000));
        maxSeiten = Math.max(1, c.getInt("webseite.max-seiten", 20));
    }

    static NetzEinstellungen laden(JavaPlugin plugin) {
        File datei = new File(plugin.getDataFolder(), "netz.yml");
        if (!datei.exists()) {
            plugin.saveResource("netz.yml", false);
        }
        return new NetzEinstellungen(YamlConfiguration.loadConfiguration(datei));
    }
}
