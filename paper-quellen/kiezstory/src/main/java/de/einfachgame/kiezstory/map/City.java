package de.einfachgame.kiezstory.map;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * Eine Stadt auf der Karte. Es kann mehrere Städte geben (z. B. eine pro Spieler),
 * jede liegt an ihrem eigenen Ursprung (Nordwest-Ecke) in der Welt.
 */
public final class City {

    private final String name;
    private final String worldName;
    private final int originX;
    private final int originZ;
    private int stage;
    private boolean built;
    private int population = -1; // -1 = automatisch nach Stufe

    public City(String name, String worldName, int originX, int originZ, int stage, boolean built) {
        this.name = name;
        this.worldName = worldName;
        this.originX = originX;
        this.originZ = originZ;
        this.stage = stage;
        this.built = built;
    }

    public String name() { return name; }
    public String worldName() { return worldName; }
    public World world() { return Bukkit.getWorld(worldName); }
    public int originX() { return originX; }
    public int originZ() { return originZ; }
    public int stage() { return stage; }
    public void stage(int stage) { this.stage = stage; }
    public boolean built() { return built; }
    public void built(boolean built) { this.built = built; }
    public int population() { return population; }
    public void population(int population) { this.population = population; }

    /** Ob ein Ort innerhalb dieser Stadt liegt (mit Rand für die Stadtmauer). */
    public boolean contains(Location loc, CityLayout layout, int margin) {
        if (loc.getWorld() == null || !loc.getWorld().getName().equals(worldName)) return false;
        int x = loc.getBlockX() - originX;
        int z = loc.getBlockZ() - originZ;
        return x >= -margin && z >= -margin && x < layout.size() + margin && z < layout.size() + margin;
    }
}
