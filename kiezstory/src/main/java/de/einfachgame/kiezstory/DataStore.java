package de.einfachgame.kiezstory;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/** Lädt und speichert die Spielerdaten als JSON-Dateien. */
public class DataStore {

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final File folder;
    private final File plotFile;
    private final Logger log;
    private final Map<UUID, PlayerData> cache = new HashMap<>();
    private int nextPlot;

    public DataStore(File dataFolder, Logger log) {
        this.folder = new File(dataFolder, "spieler");
        this.plotFile = new File(dataFolder, "grundstuecke.yml");
        this.log = log;
        folder.mkdirs();
        nextPlot = YamlConfiguration.loadConfiguration(plotFile).getInt("naechstes", 0);
    }

    public PlayerData get(Player p) {
        PlayerData d = get(p.getUniqueId());
        d.name = p.getName();
        return d;
    }

    public PlayerData get(UUID id) {
        return cache.computeIfAbsent(id, this::load);
    }

    /** Sucht einen Spieler nach Namen (auch offline, falls schon einmal geladen oder gespeichert). */
    public PlayerData byName(String name) {
        for (PlayerData d : cache.values()) {
            if (name.equalsIgnoreCase(d.name)) {
                return d;
            }
        }
        File[] files = folder.listFiles((dir, n) -> n.endsWith(".json"));
        if (files != null) {
            for (File f : files) {
                try {
                    UUID id = UUID.fromString(f.getName().replace(".json", ""));
                    PlayerData d = get(id);
                    if (name.equalsIgnoreCase(d.name)) {
                        return d;
                    }
                } catch (IllegalArgumentException ignored) {
                    // keine gültige Datei
                }
            }
        }
        return null;
    }

    private PlayerData load(UUID id) {
        File f = new File(folder, id + ".json");
        if (f.exists()) {
            try {
                PlayerData d = gson.fromJson(Files.readString(f.toPath(), StandardCharsets.UTF_8), PlayerData.class);
                if (d != null) {
                    d.uuid = id;
                    if (d.houses == null) {
                        d.houses = new java.util.ArrayList<>();
                    }
                    return d;
                }
            } catch (Exception e) {
                log.warning("Spielerdaten " + f.getName() + " konnten nicht gelesen werden: " + e.getMessage());
            }
        }
        PlayerData d = new PlayerData();
        d.uuid = id;
        return d;
    }

    public int takeNextPlot() {
        int n = nextPlot++;
        YamlConfiguration y = new YamlConfiguration();
        y.set("naechstes", nextPlot);
        try {
            y.save(plotFile);
        } catch (IOException e) {
            log.warning("grundstuecke.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
        return n;
    }

    public void save(PlayerData d) {
        try {
            Files.writeString(new File(folder, d.uuid + ".json").toPath(), gson.toJson(d), StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.warning("Spielerdaten von " + d.name + " konnten nicht gespeichert werden: " + e.getMessage());
        }
    }

    public void saveAll() {
        cache.values().forEach(this::save);
    }

    public Iterable<PlayerData> loaded() {
        return cache.values();
    }

    /** Spieler, der dieses Grundstück besitzt (nur unter den geladenen Spielern). */
    public PlayerData ownerOf(int plot) {
        for (PlayerData d : cache.values()) {
            if (d.plot == plot) {
                return d;
            }
        }
        return null;
    }
}
