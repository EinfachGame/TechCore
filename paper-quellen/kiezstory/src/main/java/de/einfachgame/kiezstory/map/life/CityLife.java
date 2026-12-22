package de.einfachgame.kiezstory.map.life;

import de.einfachgame.kiezstory.map.City;
import de.einfachgame.kiezstory.map.CityLayout;
import de.einfachgame.kiezstory.map.CityRegistry;
import de.einfachgame.kiezstory.map.District;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Macht die Stadt lebendig – je höher die Stufe, desto mehr ist los:
 *  - Einwohner (Dorfbewohner mit Namen) laufen auf den Gehwegen
 *  - Autos fahren auf den Straßen (ab Stufe 3)
 *  - Schwebeautos und die Hochbahn (ab Stufe 5)
 *  - schwebende Neon-Schilder über den Bezirken
 *
 * Alles wird nur erzeugt, solange ein Spieler in der Stadt ist, und wird nicht gespeichert
 * (verschwindet beim Neustart von selbst und wird neu erzeugt).
 */
public final class CityLife {

    /** Einwohner pro Stufe 0..6 (wenn keine feste Zahl gesetzt ist). */
    private static final int[] CITIZENS = {0, 6, 12, 20, 30, 42, 60};
    private static final int[] CARS = {0, 0, 0, 6, 10, 14, 20};
    private static final int[] FLYERS = {0, 0, 0, 0, 0, 10, 22};

    private static final String[] NAMES = {"Kalle", "Mo", "Jenny", "Ayşe", "Dimi", "Lina", "Rocco", "Yuki", "Bärbel",
            "Nik", "Sami", "Ole", "Zora", "Pit", "Mia", "Bodo", "Kai", "Tess", "Juri", "Elif", "Hannes", "Nova", "Ricky",
            "Uschi", "Vex", "Glitch", "Byte", "Neo", "Funke", "Draht"};
    private static final String[] JOBS = {"Mechanikerin", "Kurier", "Hacker", "Imbiss", "Netzwerkerin", "Schrotthändler",
            "Tüftlerin", "Taxifahrer", "Drohnenpilotin", "Elektriker", "Barista", "Streamerin"};
    private static final String[] CAR_COLORS = {"black", "white", "red", "cyan", "magenta", "yellow", "purple", "light_gray"};
    private static final String[] GLOW = {"magenta", "cyan", "lime", "purple", "orange", "light_blue"};

    private final Plugin plugin;
    private final Supplier<CityLayout> layout;
    private final CityRegistry registry;
    private final NamespacedKey key;
    private final Map<String, State> states = new HashMap<>();
    private final Random random = new Random();
    private BukkitTask task;
    private boolean enabled = true;
    /** KiezStory: Autos fahren über den Baustein "Verkehr" (mit Tankstellen). Dann keine eigenen Autos hier. */
    public static volatile boolean ownCars = true;
    private int maxCitizens = 60;
    private long ticks;

    public CityLife(Plugin plugin, Supplier<CityLayout> layout, CityRegistry registry) {
        this.plugin = plugin;
        this.layout = layout;
        this.registry = registry;
        this.key = new NamespacedKey(plugin, "kiez_life");
    }

    public void configure(boolean enabled, int maxCitizens) {
        this.enabled = enabled;
        this.maxCitizens = Math.max(0, maxCitizens);
        if (!enabled) despawnAll();
    }

    public boolean enabled() { return enabled; }

    public void start() {
        removeLeftovers();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 2L);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        despawnAll();
    }

    /** Nach einem Stufenwechsel: alles neu erzeugen. */
    public void refresh(City city) {
        State s = states.remove(key(city));
        if (s != null) s.removeAll();
    }

    // ------------------------------------------------------------------

    private void tick() {
        ticks += 2;
        if (!enabled) return;
        for (State s : states.values()) s.move();
        if (ticks % 10 == 0) for (State s : states.values()) s.particles();
        if (ticks % 100 == 0) checkPresence();
    }

    private void checkPresence() {
        CityLayout lay = layout.get();
        for (City city : registry.all()) {
            if (!city.built()) continue;
            World w = city.world();
            if (w == null) {
                // Welt entladen (Spielerwelt ohne Spieler): Zustand wegwerfen
                State old = states.remove(key(city));
                if (old != null) old.removeAll();
                continue;
            }
            boolean present = false;
            for (Player p : w.getPlayers()) {
                if (city.contains(p.getLocation(), lay, 48)) {
                    present = true;
                    break;
                }
            }
            String k = key(city);
            State s = states.get(k);
            if (present) {
                if (s != null && s.stage != city.stage()) {
                    s.removeAll();
                    s = null;
                }
                if (s == null) {
                    s = new State(city, lay);
                    states.put(k, s);
                }
                s.ensure();
            } else if (s != null) {
                s.removeAll();
                states.remove(k);
            }
        }
    }

    private void despawnAll() {
        for (State s : states.values()) s.removeAll();
        states.clear();
    }

    private void removeLeftovers() {
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) {
                if (e.getPersistentDataContainer().has(key, PersistentDataType.STRING)) e.remove();
            }
        }
    }

    private static String key(City c) { return c.name().toLowerCase(); }

    // ------------------------------------------------------------------

    /** Ein fahrendes Objekt (Auto, Schwebeauto, Bahnwagen) aus mehreren Block-Anzeigen. */
    private final class Mover {
        final int kind; // 0 Auto, 1 Schwebeauto, 2 Bahn
        final boolean alongX;
        final int dir;
        final double lane;     // feste Koordinate quer zur Fahrtrichtung (Welt)
        final double y;
        final double speed;
        double along;          // Position in Fahrtrichtung (Welt)
        final List<Display> parts = new ArrayList<>();

        Mover(int kind, boolean alongX, int dir, double lane, double y, double speed, double along) {
            this.kind = kind;
            this.alongX = alongX;
            this.dir = dir;
            this.lane = lane;
            this.y = y;
            this.speed = speed;
            this.along = along;
        }

        Location loc(World w) {
            double x = alongX ? along : lane;
            double z = alongX ? lane : along;
            float yaw = alongX ? (dir > 0 ? -90f : 90f) : (dir > 0 ? 0f : 180f);
            return new Location(w, x, y, z, yaw, 0f);
        }

        boolean valid() {
            for (Display d : parts) if (!d.isValid()) return false;
            return !parts.isEmpty();
        }

        void remove() {
            for (Display d : parts) if (d.isValid()) d.remove();
            parts.clear();
        }
    }

    private final class State {
        final City city;
        final CityLayout lay;
        final int stage;
        final List<Villager> citizens = new ArrayList<>();
        final List<Mover> movers = new ArrayList<>();
        final List<TextDisplay> holos = new ArrayList<>();
        final List<Location> holoSpots = new ArrayList<>();

        State(City city, CityLayout lay) {
            this.city = city;
            this.lay = lay;
            this.stage = city.stage();
        }

        World world() { return city.world(); }

        int citizenTarget() {
            int t = city.population() >= 0 ? city.population() : CITIZENS[Math.min(6, stage)];
            return Math.min(t, maxCitizens);
        }

        void ensure() {
            World w = world();
            if (w == null) return;
            citizens.removeIf(v -> !v.isValid());
            movers.removeIf(m -> {
                if (!m.valid()) { m.remove(); return true; }
                return false;
            });
            holos.removeIf(h -> !h.isValid());

            int tries = 0;
            while (citizens.size() < citizenTarget() && tries++ < 40) spawnCitizen(w);
            tries = 0;
            while (ownCars && count(0) < CARS[Math.min(6, stage)] && tries++ < 30) spawnCar(w, 0);
            tries = 0;
            while (count(1) < FLYERS[Math.min(6, stage)] && tries++ < 30) spawnCar(w, 1);
            if (stage >= 5 && count(2) == 0) spawnTrains(w);
            if (holos.isEmpty()) spawnHolos(w);
        }

        int count(int kind) {
            int n = 0;
            for (Mover m : movers) if (m.kind == kind) n++;
            return n;
        }

        void move() {
            World w = world();
            if (w == null) return;
            int size = lay.size();
            Iterator<Mover> it = movers.iterator();
            List<Mover> respawn = new ArrayList<>();
            while (it.hasNext()) {
                Mover m = it.next();
                if (!m.valid()) {
                    m.remove();
                    it.remove();
                    continue;
                }
                m.along += m.dir * m.speed * 2;
                double origin = m.alongX ? city.originX() : city.originZ();
                double rel = m.along - origin;
                boolean out = rel < 0 || rel > size;
                Location next = m.loc(w);
                if (out || !w.isChunkLoaded(next.getBlockX() >> 4, next.getBlockZ() >> 4)) {
                    if (m.kind == 2) {
                        // Bahn: einfach am anderen Ende wieder einsetzen
                        m.along = origin + (m.dir > 0 ? 0 : size);
                        m.remove();
                        build(w, m);
                        continue;
                    }
                    m.remove();
                    it.remove();
                    respawn.add(m);
                    continue;
                }
                for (Display d : m.parts) d.teleport(next);
            }
            for (Mover m : respawn) spawnCar(w, m.kind);
        }

        void particles() {
            World w = world();
            if (w == null || stage < 5) return;
            for (Location l : holoSpots) {
                if (!w.isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)) continue;
                w.spawnParticle(Particle.END_ROD, l, 3, 2.5, 0.8, 2.5, 0.01);
                if (stage >= 6) w.spawnParticle(Particle.ELECTRIC_SPARK, l, 4, 3, 1, 3, 0.05);
            }
        }

        // ---------- Einwohner ----------

        void spawnCitizen(World w) {
            int k = random.nextInt(lay.grid() + 1);
            boolean alongX = random.nextBoolean();
            int a = randomAlong();
            int wOff = random.nextBoolean() ? 1 : 6;
            double rx = alongX ? a + 0.5 : CityLayout.roadMin(k) + wOff + 0.5;
            double rz = alongX ? CityLayout.roadMin(k) + wOff + 0.5 : a + 0.5;
            Location loc = new Location(w, city.originX() + rx, CityLayout.GROUND, city.originZ() + rz);
            if (!loaded(w, loc)) return;
            Villager v = w.spawn(loc, Villager.class, vil -> {
                vil.setPersistent(false);
                Villager.Profession[] profs = {Villager.Profession.ARMORER, Villager.Profession.CARTOGRAPHER,
                        Villager.Profession.CLERIC, Villager.Profession.LIBRARIAN, Villager.Profession.TOOLSMITH,
                        Villager.Profession.WEAPONSMITH, Villager.Profession.BUTCHER, Villager.Profession.MASON,
                        Villager.Profession.FLETCHER, Villager.Profession.NONE};
                vil.setProfession(profs[random.nextInt(profs.length)]);
                vil.customName(Component.text(NAMES[random.nextInt(NAMES.length)], NamedTextColor.AQUA)
                        .append(Component.text(" · " + JOBS[random.nextInt(JOBS.length)], NamedTextColor.GRAY)));
                vil.setCustomNameVisible(false);
                tag(vil);
            });
            citizens.add(v);
        }

        int randomAlong() {
            for (int i = 0; i < 10; i++) {
                int a = 2 + random.nextInt(lay.size() - 4);
                if (a % CityLayout.PITCH >= CityLayout.ROAD) return a;
            }
            return CityLayout.ROAD + 2;
        }

        boolean loaded(World w, Location l) {
            return w.isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4);
        }

        // ---------- Verkehr ----------

        void spawnCar(World w, int kind) {
            for (int attempt = 0; attempt < 6; attempt++) {
                int k = random.nextInt(lay.grid() + 1);
                boolean alongX = random.nextBoolean();
                int dir = random.nextBoolean() ? 1 : -1;
                double laneRel;
                double y;
                double speed;
                if (kind == 0) {
                    // Rechtsverkehr: Ost-West-Straßen fahren nach Osten auf Spur 5, Nord-Süd nach Süden auf Spur 2
                    int wLane = alongX ? (dir > 0 ? 5 : 2) : (dir > 0 ? 2 : 5);
                    laneRel = CityLayout.roadMin(k) + wLane + 0.5;
                    y = CityLayout.GROUND;
                    speed = 0.25 + random.nextDouble() * 0.2;
                } else {
                    laneRel = CityLayout.roadMin(k) + 3.0 + random.nextDouble() * 2.0;
                    y = CityLayout.GROUND + 22 + random.nextInt(20);
                    speed = 0.45 + random.nextDouble() * 0.45;
                }
                double lane = (alongX ? city.originZ() : city.originX()) + laneRel;
                double along = (alongX ? city.originX() : city.originZ()) + randomAlong() + 0.5;
                Mover m = new Mover(kind, alongX, dir, lane, y, speed, along);
                if (!loaded(w, m.loc(w))) continue;
                build(w, m);
                movers.add(m);
                return;
            }
        }

        void spawnTrains(World w) {
            int main = lay.mainRoad();
            for (int axis = 0; axis < 2; axis++) {
                boolean alongX = axis == 0;
                int dir = alongX ? 1 : -1;
                double lane = (alongX ? city.originZ() : city.originX()) + CityLayout.roadMin(main) + 4.0;
                double start = (alongX ? city.originX() : city.originZ()) + random.nextInt(lay.size());
                for (int c = 0; c < 4; c++) {
                    Mover m = new Mover(2, alongX, dir, lane, CityLayout.GROUND + 17, 0.6, start - dir * c * 3.2);
                    build(w, m);
                    movers.add(m);
                }
            }
        }

        /** Baut die Block-Anzeigen eines Fahrzeugs am aktuellen Ort. */
        void build(World w, Mover m) {
            Location loc = m.loc(w);
            if (!loaded(w, loc)) return;
            if (m.kind == 2) {
                m.parts.add(part(w, loc, "white_concrete", -0.9f, 0.0f, -1.5f, 1.8f, 1.1f, 3.0f, false, null));
                m.parts.add(part(w, loc, "cyan_stained_glass", -0.92f, 0.45f, -1.3f, 1.84f, 0.4f, 2.6f, true, null));
                m.parts.add(part(w, loc, "magenta_concrete", -0.91f, 0.05f, -1.45f, 1.82f, 0.12f, 2.9f, true, null));
                return;
            }
            String color = CAR_COLORS[random.nextInt(CAR_COLORS.length)];
            m.parts.add(part(w, loc, color + "_concrete", -0.6f, 0.1f, -1.3f, 1.2f, 0.55f, 2.6f, false, null));
            m.parts.add(part(w, loc, "black_stained_glass", -0.5f, 0.65f, -0.7f, 1.0f, 0.4f, 1.3f, false, null));
            m.parts.add(part(w, loc, "sea_lantern", -0.55f, 0.3f, 1.27f, 1.1f, 0.15f, 0.06f, true, null));
            m.parts.add(part(w, loc, "red_concrete", -0.55f, 0.3f, -1.33f, 1.1f, 0.15f, 0.06f, true, null));
            if (m.kind == 1) {
                String glow = GLOW[random.nextInt(GLOW.length)];
                Color c = switch (glow) {
                    case "magenta" -> Color.FUCHSIA;
                    case "cyan", "light_blue" -> Color.AQUA;
                    case "lime" -> Color.LIME;
                    case "purple" -> Color.PURPLE;
                    default -> Color.ORANGE;
                };
                m.parts.add(part(w, loc, glow + "_concrete", -0.5f, 0.0f, -1.1f, 1.0f, 0.08f, 2.2f, true, c));
            }
        }

        BlockDisplay part(World w, Location loc, String block, float tx, float ty, float tz,
                          float sx, float sy, float sz, boolean bright, Color glow) {
            BlockData data = Bukkit.createBlockData("minecraft:" + block);
            return w.spawn(loc, BlockDisplay.class, d -> {
                d.setPersistent(false);
                d.setBlock(data);
                d.setTransformation(new Transformation(new Vector3f(tx, ty, tz), new AxisAngle4f(),
                        new Vector3f(sx, sy, sz), new AxisAngle4f()));
                d.setTeleportDuration(2);
                d.setViewRange(2.0f);
                if (bright) d.setBrightness(new Display.Brightness(15, 15));
                if (glow != null) {
                    d.setGlowing(true);
                    d.setGlowColorOverride(glow);
                }
                tag(d);
            });
        }

        // ---------- Neon-Schilder ----------

        void spawnHolos(World w) {
            holoSpots.clear();
            for (int cx = 0; cx < lay.grid(); cx++) {
                for (int cz = 0; cz < lay.grid(); cz++) {
                    District d = lay.district(cx, cz);
                    if (d.holoText() == null || !lay.isAnchor(cx, cz)) continue;
                    boolean show = d == District.WERKSTATT || (d.restored(stage) && stage >= 2);
                    if (!show) continue;
                    int height = switch (d) {
                        case KRAFTWERK, RECHENZENTRUM -> 26;
                        case REAKTOR -> 42;
                        case INDUSTRIE -> 18;
                        case TURM -> 12;
                        default -> 13;
                    };
                    double x = city.originX() + CityLayout.cellMin(cx) + 20;
                    double z = city.originZ() + CityLayout.cellMin(cz) + (d == District.TURM ? 2 : 20);
                    Location loc = new Location(w, x, CityLayout.GROUND + height, z);
                    holoSpots.add(loc);
                    if (!loaded(w, loc)) continue;
                    TextColor color = switch (d) {
                        case ZENTRUM, MARKT -> NamedTextColor.LIGHT_PURPLE;
                        case TANKSTELLE -> NamedTextColor.GREEN;
                        case INDUSTRIE -> NamedTextColor.GOLD;
                        case KRAFTWERK -> NamedTextColor.YELLOW;
                        case REAKTOR -> NamedTextColor.RED;
                        default -> NamedTextColor.AQUA;
                    };
                    float scale = stage >= 5 ? 5f : 3.5f;
                    String text = d.holoText();
                    holos.add(w.spawn(loc, TextDisplay.class, td -> {
                        td.setPersistent(false);
                        td.text(Component.text(text, color).decorate(TextDecoration.BOLD));
                        td.setBillboard(Display.Billboard.CENTER);
                        td.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                        td.setShadowed(true);
                        td.setBrightness(new Display.Brightness(15, 15));
                        td.setViewRange(3.0f);
                        td.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(),
                                new Vector3f(scale, scale, scale), new AxisAngle4f()));
                        tag(td);
                    }));
                }
            }
        }

        void removeAll() {
            for (Villager v : citizens) if (v.isValid()) v.remove();
            for (Mover m : movers) m.remove();
            for (TextDisplay t : holos) if (t.isValid()) t.remove();
            citizens.clear();
            movers.clear();
            holos.clear();
        }

        void tag(Entity e) {
            e.getPersistentDataContainer().set(key, PersistentDataType.STRING, city.name());
        }
    }
}
