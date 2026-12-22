package de.einfachgame.kiezstory.map;

import de.einfachgame.kiezstory.map.build.BuildContext;
import de.einfachgame.kiezstory.map.build.BuildJob;
import de.einfachgame.kiezstory.map.build.BuildManager;
import de.einfachgame.kiezstory.map.life.CityLife;
import de.einfachgame.kiezstory.map.structures.WorkshopCell;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Der Map-Baustein für den Kiez-Story-Modus. Wird später vom großen Plugin so benutzt:
 *
 * <pre>
 *   KiezMap map = new KiezMap(this);   // in onEnable()
 *   map.enable();
 *   ...
 *   map.setStage("kiez", 3);           // wenn ein Kapitel geschafft ist
 *   ...
 *   map.disable();                     // in onDisable()
 * </pre>
 *
 * Einstellungen stehen in plugins/&lt;Plugin&gt;/karte.yml.
 */
public final class KiezMap {

    public static final String DEFAULT_CITY = "kiez";

    private final JavaPlugin plugin;
    private final CityRegistry registry;
    /** Wird nach jedem fertigen Bau aufgerufen (auch bei /kiezmap bauen) – das Story-Plugin setzt dann die Hausanschlüsse. */
    private java.util.function.Consumer<City> afterBuild;
    /** Findet zu einem Spielernamen die Stadt (für /kiezmap ... <spieler>). */
    private java.util.function.Function<String, City> nameLookup;
    private CityLayout layout;
    private BuildManager builds;
    private CityLife life;
    private YamlConfiguration cfg;

    public KiezMap(JavaPlugin plugin) {
        this.plugin = plugin;
        this.registry = new CityRegistry(plugin);
    }

    // ------------------------------------------------------------------ Start / Stopp

    /**
     * KiezStory-Fassung: Es gibt keine gemeinsame Welt "kiez" mehr. Jeder Spieler hat seine eigene Welt
     * mit genau einer Stadt; die Städte legt das Story-Plugin an (cityFor).
     */
    public void enable() {
        loadConfig();
        builds = new BuildManager(plugin, cfg.getInt("bau-ms-pro-tick", 25));
        registry.load();

        life = new CityLife(plugin, () -> layout, registry);
        life.configure(cfg.getBoolean("leben.aktiv", true), cfg.getInt("leben.max-einwohner", 60));
        life.start();

        PluginCommand cmd = plugin.getCommand("kiezmap");
        if (cmd != null) {
            MapCommand mc = new MapCommand(this);
            cmd.setExecutor(mc);
            cmd.setTabCompleter(mc);
        }
    }

    /** Stimmung (ewige Nacht, Regen, keine Monster) für eine Spielerwelt einstellen. */
    public void applyMood(World w) {
        KiezWorld.applyMood(w, cfg.getBoolean("ewige-nacht", true), cfg.getBoolean("regen", true));
    }

    /**
     * Stadt mit diesem Namen holen oder (noch ungebaut) an fester Stelle in der Welt anlegen.
     * Gebaut wird sie erst mit build(...).
     */
    public City cityFor(String name, String worldName, int originX, int originZ) {
        City c = registry.get(name);
        if (c == null || !c.worldName().equals(worldName) || c.originX() != originX || c.originZ() != originZ) {
            if (c != null) {
                registry.remove(name);
            }

            c = registry.createAt(name, worldName, originX, originZ);
        }

        return c;
    }

    /** Läuft gerade ein Bauauftrag für diese Welt (oder wartet einer)? Dann darf sie nicht entladen werden. */
    public boolean busy(String worldName) {
        return builds.busyFor(worldName);
    }

    public void disable() {
        if (builds != null) builds.cancelAll();
        if (life != null) life.stop();
        registry.save();
    }

    /** Liest karte.yml neu (Bezirks-Karte, Stimmung, Tempo, Leben). */
    public List<String> reload() {
        List<String> warnings = loadConfig();
        builds.setBudget(cfg.getInt("bau-ms-pro-tick", 25));
        for (City c : registry.all()) {
            World w = c.world();
            if (w != null) applyMood(w);
        }
        life.configure(cfg.getBoolean("leben.aktiv", true), cfg.getInt("leben.max-einwohner", 60));
        return warnings;
    }

    private List<String> loadConfig() {
        File f = new File(plugin.getDataFolder(), "karte.yml");
        if (!f.exists()) plugin.saveResource("karte.yml", false);
        cfg = YamlConfiguration.loadConfiguration(f);
        List<String> warnings = new ArrayList<>();
        layout = CityLayout.fromRows(cfg.getStringList("bezirke"), warnings);
        for (String w : warnings) plugin.getLogger().warning(w);
        return warnings;
    }

    // ------------------------------------------------------------------ API für das Story-Plugin

    public CityLayout layout() { return layout; }
    public CityRegistry cities() { return registry; }
    public BuildManager builds() { return builds; }
    public CityLife life() { return life; }
    public JavaPlugin plugin() { return plugin; }
    public String worldName() { return cfg.getString("welt", "kiez"); }
    public int spacing() { return Math.max(layout.size() + 2 * CityLayout.WALL_OUT + 32, cfg.getInt("stadt-abstand", 600)); }

    public City city(String name) {
        City c = registry.get(name);
        if (c == null && nameLookup != null) c = nameLookup.apply(name);
        return c;
    }

    public void onAfterBuild(java.util.function.Consumer<City> hook) { this.afterBuild = hook; }
    public void nameLookup(java.util.function.Function<String, City> lookup) { this.nameLookup = lookup; }
    public int maxCitizens() { return cfg.getInt("leben.max-einwohner", 60); }

    /**
     * Setzt eine Stadt auf eine Stufe (0 bis 6) und baut die Änderungen.
     * Gibt false zurück, wenn es die Stadt nicht gibt.
     */
    public boolean setStage(String cityName, int stage) {
        City c = registry.get(cityName);
        if (c == null) return false;
        build(c, stage);
        return true;
    }

    /** Baut eine Stadt (komplett oder nur die Unterschiede) auf der gewünschten Stufe. */
    public void build(City city, int stage) {
        build(city, stage, false, null);
    }

    /** Wie build, danach läuft whenDone (z. B. Hausanschlüsse setzen, Spieler hinbringen). */
    public void build(City city, int stage, Runnable whenDone) {
        build(city, stage, false, whenDone);
    }

    public void build(City city, int stage, boolean freshTunnels) {
        build(city, stage, freshTunnels, null);
    }

    /**
     * Wie build, aber mit freshTunnels = true werden die Versorgungsgänge neu angelegt
     * (z. B. für eine Stadt, die vor dem Einbau der Gänge gebaut wurde). ACHTUNG: leert die Gänge.
     */
    public void build(City city, int stage, boolean freshTunnels, Runnable whenDone) {
        int s = Math.max(0, Math.min(BuildContext.MAX_STAGE, stage));
        World w = KiezWorld.loadOrCreate(city.worldName());
        boolean first = !city.built();
        BuildContext ctx = new BuildContext(city, layout, s, first, freshTunnels);
        BuildJob job = new BuildJob(w, ctx, CityPlanner.plan(layout), () -> {
            city.stage(s);
            city.built(true);
            registry.save();
            life.refresh(city);
            if (whenDone != null) whenDone.run();
            if (afterBuild != null) afterBuild.accept(city);
        });
        builds.submit(job);
    }

    /** Nicht mehr benutzt: Städte entstehen mit der eigenen Welt jedes Spielers (/techcore). */
    public City createCity(String name) {
        return null;
    }

    /** Fest eingestellte Einwohnerzahl (für das Steuer-System später). -1 = automatisch nach Stufe. */
    public void setPopulation(String cityName, int population) {
        City c = registry.get(cityName);
        if (c == null || c.population() == population) return;
        c.population(population);
        registry.save();
    }

    /** Spawn vor der Werkstatt des Ingenieurs (oder Stadtmitte). */
    public Location spawn(City city) {
        World w = KiezWorld.loadOrCreate(city.worldName());
        for (int cx = 0; cx < layout.grid(); cx++)
            for (int cz = 0; cz < layout.grid(); cz++)
                if (layout.district(cx, cz) == District.WERKSTATT) {
                    int[] o = WorkshopCell.spawnOffset();
                    return new Location(w, city.originX() + CityLayout.cellMin(cx) + o[0] + 0.5, CityLayout.GROUND,
                            city.originZ() + CityLayout.cellMin(cz) + o[1] + 0.5, 0f, 0f);
                }
        int mid = layout.size() / 2;
        return new Location(w, city.originX() + mid + 0.5, CityLayout.GROUND, city.originZ() + mid + 0.5);
    }

    /** In welcher Stadt steht jemand? (oder null) */
    public City cityAt(Location loc) {
        for (City c : registry.all()) if (c.contains(loc, layout, CityLayout.WALL_OUT)) return c;
        return null;
    }

    /** In welchem Bezirk steht jemand? (oder null = Straße / außerhalb) */
    public District districtAt(Location loc) {
        City c = cityAt(loc);
        if (c == null) return null;
        return layout.districtAtRelative(loc.getBlockX() - c.originX(), loc.getBlockZ() - c.originZ());
    }

    /** Ob ein Ort in den unterirdischen Strom-/Wasser-Gängen liegt (dort darf gebaut werden). */
    public boolean isInUtilityTunnel(Location loc) {
        City c = cityAt(loc);
        if (c == null) return false;
        return de.einfachgame.kiezstory.map.build.Underground.isInside(layout,
                loc.getBlockX() - c.originX(), loc.getBlockY(), loc.getBlockZ() - c.originZ());
    }

    /** Ob ein Ort auf einem Spieler-Bauplatz liegt (dort darf gebaut werden). */
    public boolean isOnPlot(Location loc) {
        City c = cityAt(loc);
        if (c == null) return false;
        int rx = loc.getBlockX() - c.originX(), rz = loc.getBlockZ() - c.originZ();
        if (layout.districtAtRelative(rx, rz) != District.BAUPLATZ) return false;
        int lx = (rx % CityLayout.PITCH) - CityLayout.ROAD, lz = (rz % CityLayout.PITCH) - CityLayout.ROAD;
        for (int[] o : de.einfachgame.kiezstory.map.structures.PlotCell.plotOffsets()) {
            if (lx >= o[0] && lx < o[0] + de.einfachgame.kiezstory.map.structures.PlotCell.PLOT
                    && lz >= o[1] && lz < o[1] + de.einfachgame.kiezstory.map.structures.PlotCell.PLOT) return true;
        }
        return false;
    }
}
