package de.einfachgame.kiezstory;

import org.bukkit.Axis;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static de.einfachgame.kiezstory.Build.G;
import static de.einfachgame.kiezstory.Build.set;

/**
 * Baut die Cyberpunk-Stadt „Neo-Kiez“ auf einem Grundstück (240 x 240 Blöcke).
 *
 * Aufbau (Norden ist oben):
 *   Nordwesten: Industriegebiet – Fabrikhalle, Schornsteine, Silos, Containerhof (Kapitel 2)
 *   Nordosten:  Konzernturm „Kiez-Werke“ (Ingenieur Otto), Neon-Plaza mit Markt (Händler), Skyline-Türme
 *   Mitte:      zwei breite Alleen mit Mittelstreifen und Hochbahn
 *   Südwesten:  Wohnviertel – 6 alte Wohntürme und 3 Bauplätze für neue Türme
 *   Südosten:   2 freie Bauflächen zum Selberbauen, 2 Bauplätze, Tankstelle (Kapitel 3)
 *   Rand:       Stadtmauer mit Neon
 */
public final class TownBuilder {

    static final int AV = 112;   // Allee x/z 112..124, Gehwege 108..111 und 125..128
    static final int AV_END = 124;

    private TownBuilder() {
    }

    // ------------------------------------------------------------------ Positionen

    /** Die 6 alten Wohntürme im Südwesten (Eingang nach Norden). */
    public static List<House> oldHouses(int plot) {
        int ox = Plots.originX(plot), oz = Plots.originZ(plot);
        List<House> list = new ArrayList<>();
        for (int z : new int[]{136, 172}) {
            for (int x : new int[]{8, 46, 84}) {
                list.add(new House(ox + x, oz + z, true, false));
            }
        }
        return list;
    }

    /** Bauplätze für neue Wohntürme, in der Reihenfolge, in der sie bebaut werden. */
    public static List<House> lots(int plot) {
        int ox = Plots.originX(plot), oz = Plots.originZ(plot);
        List<House> list = new ArrayList<>();
        for (int x : new int[]{8, 46, 84}) {
            list.add(new House(ox + x, oz + 208, true, true));
        }
        for (int x : new int[]{134, 162}) {
            list.add(new House(ox + x, oz + 196, true, true));
        }
        return list;
    }

    /** Die freien Bauflächen zum Selberbauen: {x1, z1, x2, z2} in Weltkoordinaten. */
    public static List<int[]> freeZones(int plot) {
        int ox = Plots.originX(plot), oz = Plots.originZ(plot);
        return List.of(
                new int[]{ox + 134, oz + 134, ox + 177, oz + 177},
                new int[]{ox + 186, oz + 134, ox + 229, oz + 177});
    }

    public static Location spawn(World w, int plot) {
        return new Location(w, Plots.originX(plot) + 172.5, G + 1, Plots.originZ(plot) + 64.5, 180f, 0f);
    }

    public static Location ottoSpot(World w, int plot) {
        return new Location(w, Plots.originX(plot) + 172.5, G + 1, Plots.originZ(plot) + 60.5, 0f, 0f);
    }

    public static Location traderSpot(World w, int plot) {
        return new Location(w, Plots.originX(plot) + 146.5, G + 1, Plots.originZ(plot) + 95.5, 0f, 0f);
    }

    /** Laternenköpfe entlang der Alleen – sie gehen an, sobald mindestens 3 Gebäude Strom haben. */
    public static List<Block> streetLamps(World w, int plot) {
        int ox = Plots.originX(plot), oz = Plots.originZ(plot);
        List<Block> list = new ArrayList<>();
        for (int k = 8; k < Plots.SIZE; k += 16) {
            if (k > 100 && k < 136) {
                continue;
            }
            list.add(w.getBlockAt(ox + k, G + 6, oz + 109));
            list.add(w.getBlockAt(ox + k, G + 6, oz + 127));
            list.add(w.getBlockAt(ox + 109, G + 6, oz + k));
            list.add(w.getBlockAt(ox + 127, G + 6, oz + k));
        }
        return list;
    }

    // ------------------------------------------------------------------ Aufbau

    /**
     * Baut die Stadt in kleinen Schritten (ein Schritt pro Tick).
     * Trägt die alten Wohntürme in {@code d.houses} und das Stadt-Neon in {@code d.cityNeon} ein.
     */
    public static void buildTown(Plugin plugin, World w, int plot, PlayerData d, Runnable done) {
        int ox = Plots.originX(plot), oz = Plots.originZ(plot);
        Random r = new Random(plot * 7919L + 13);
        List<int[]> neon = new ArrayList<>();
        List<House> houses = new ArrayList<>();
        List<Runnable> steps = new ArrayList<>();

        for (int row = 0; row < Plots.SIZE; row += 8) {
            final int from = row;
            steps.add(() -> ground(w, ox, oz, from, Math.min(Plots.SIZE, from + 8), r));
        }
        steps.add(() -> cityWall(w, ox, oz, neon));
        steps.add(() -> avenues(w, ox, oz, r, neon));
        steps.add(() -> alleys(w, ox, oz, r));
        for (House h : oldHouses(plot)) {
            steps.add(() -> {
                TowerBuilder.build(w, h, r, 6 + r.nextInt(4), false);
                houses.add(h);
            });
        }
        for (House h : lots(plot)) {
            steps.add(() -> buildLot(w, h, r));
        }
        steps.add(() -> freeZone(w, freeZones(plot).get(0), r, neon, false));
        steps.add(() -> freeZone(w, freeZones(plot).get(1), r, neon, true));
        for (int part = 0; part < 4; part++) {
            final int p = part;
            steps.add(() -> headquarters(w, ox, oz, r, neon, p));
        }
        steps.add(() -> plaza(w, ox, oz, r, neon));
        steps.add(() -> market(w, ox, oz, neon));
        for (int[] t : new int[][]{{200, 10, 13}, {218, 44, 10}, {136, 12, 11}, {218, 80, 8}}) {
            steps.add(() -> {
                House deco = new House(ox + t[0], oz + t[1], false, true);
                TowerBuilder.build(w, deco, r, t[2], true);
                neon.addAll(deco.neon);
                billboard(w, deco.x - 1, G + 8 + r.nextInt(10), deco.z + 3, BlockFace.WEST, r, neon);
            });
        }
        steps.add(() -> factoryHall(w, ox, oz, r, neon));
        steps.add(() -> factoryYard(w, ox, oz, r));
        steps.add(() -> gasStation(w, ox + 186, oz + 186, r, neon));
        steps.add(() -> monorail(w, ox, oz, r, neon));
        steps.add(() -> streetFurniture(w, ox, oz, plot, r, neon));
        steps.add(() -> {
            d.houses.clear();
            d.houses.addAll(houses);
            d.cityNeon = neon;
        });
        steps.add(done);

        new BukkitRunnable() {
            int i = 0;

            @Override
            public void run() {
                if (i >= steps.size()) {
                    cancel();
                    return;
                }
                try {
                    steps.get(i++).run();
                } catch (Exception e) {
                    plugin.getLogger().warning("Fehler beim Bauen der Stadt (Schritt " + i + "): " + e);
                    e.printStackTrace();
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    /** Neuer Wohnturm (Kauf beim Händler). */
    public static void buildHouse(World w, House h, Random r) {
        TowerBuilder.build(w, h, r, 10 + r.nextInt(3), false);
    }

    // ------------------------------------------------------------------ Boden, Mauer, Alleen

    private static void ground(World w, int ox, int oz, int fromZ, int toZ, Random r) {
        for (int x = 0; x < Plots.SIZE; x++) {
            for (int z = fromZ; z < toZ; z++) {
                for (int y = G + 1; y <= G + 4; y++) {
                    Block b = w.getBlockAt(ox + x, y, oz + z);
                    if (!b.getType().isAir()) {
                        b.setType(Material.AIR, false);
                    }
                }
                int roll = r.nextInt(100);
                Material m = roll < 55 ? Material.STONE_BRICKS : roll < 75 ? Material.POLISHED_ANDESITE
                        : roll < 85 ? Material.CRACKED_STONE_BRICKS : roll < 93 ? Material.ANDESITE : Material.COBBLESTONE;
                set(w, ox + x, G, oz + z, m);
                if (roll == 99) {
                    set(w, ox + x, G + 1, oz + z, Material.DEAD_BUSH);
                    set(w, ox + x, G, oz + z, Material.COARSE_DIRT);
                } else if (roll >= 96) {
                    set(w, ox + x, G + 1, oz + z, Material.MOSS_CARPET);
                }
            }
        }
    }

    private static void cityWall(World w, int ox, int oz, List<int[]> neon) {
        for (int k = 0; k < Plots.SIZE; k++) {
            if (k >= 108 && k <= 128) {
                continue; // Tore an den Alleen
            }
            for (int[] p : new int[][]{{k, 0}, {k, Plots.SIZE - 1}, {0, k}, {Plots.SIZE - 1, k}}) {
                for (int y = G + 1; y <= G + 4; y++) {
                    set(w, ox + p[0], y, oz + p[1], k % 12 == 0 ? Material.POLISHED_BLACKSTONE : Material.POLISHED_BLACKSTONE_BRICKS);
                }
                if (k % 4 == 0) {
                    Build.neon(neon, w, ox + p[0], G + 5, oz + p[1], (k / 12) % 2 == 0 ? Build.CYAN : Build.PINK);
                } else {
                    w.getBlockAt(ox + p[0], G + 5, oz + p[1]).setBlockData(Build.slab(Material.POLISHED_BLACKSTONE_SLAB, false), false);
                }
            }
        }
    }

    private static void avenues(World w, int ox, int oz, Random r, List<int[]> neon) {
        for (int k = 0; k < Plots.SIZE; k++) {
            for (int s = AV; s <= AV_END; s++) {
                road(w, ox + k, oz + s, r);
                road(w, ox + s, oz + k, r);
            }
            boolean crossing = k >= 108 && k <= 128;
            // Mittelstreifen mit Neon-Leitlinie
            if (!crossing) {
                set(w, ox + k, G, oz + 118, Material.POLISHED_BLACKSTONE);
                set(w, ox + 118, G, oz + k, Material.POLISHED_BLACKSTONE);
                if (k % 3 == 0) {
                    Build.neon(neon, w, ox + k, G, oz + 118, Build.CYAN);
                    Build.neon(neon, w, ox + 118, G, oz + k, Build.PINK);
                }
                // Fahrbahnmarkierung
                if (k % 6 < 3) {
                    set(w, ox + k, G, oz + 115, Material.WHITE_CONCRETE);
                    set(w, ox + k, G, oz + 121, Material.WHITE_CONCRETE);
                    set(w, ox + 115, G, oz + k, Material.WHITE_CONCRETE);
                    set(w, ox + 121, G, oz + k, Material.WHITE_CONCRETE);
                }
                // Gehwege
                for (int s : new int[]{108, 109, 110, 111, 125, 126, 127, 128}) {
                    boolean curb = s == 111 || s == 125;
                    Material m = curb ? Material.POLISHED_BLACKSTONE_BRICKS
                            : (r.nextInt(10) == 0 ? Material.CRACKED_DEEPSLATE_TILES : Material.DEEPSLATE_TILES);
                    walk(w, ox + k, oz + s, m);
                    walk(w, ox + s, oz + k, m);
                }
            }
        }
        // Zebrastreifen
        for (int s = AV; s <= AV_END; s++) {
            for (int k : new int[]{104, 105, 131, 132}) {
                if (s % 2 == 0) {
                    set(w, ox + k, G, oz + s, Material.WHITE_CONCRETE);
                    set(w, ox + s, G, oz + k, Material.WHITE_CONCRETE);
                }
            }
        }
        // Pfützen
        for (int k = 0; k < 16; k++) {
            int a = r.nextInt(Plots.SIZE), b = AV + r.nextInt(13);
            if (a > 100 && a < 136) {
                continue;
            }
            boolean main = r.nextBoolean();
            set(w, main ? ox + a : ox + b, G, main ? oz + b : oz + a, Material.WATER);
        }
    }

    private static void road(World w, int x, int z, Random r) {
        int roll = r.nextInt(50);
        set(w, x, G, z, roll == 0 ? Material.COBBLED_DEEPSLATE : roll == 1 ? Material.GRAY_CONCRETE : Material.BLACK_CONCRETE);
        set(w, x, G + 1, z, Material.AIR);
        set(w, x, G + 2, z, Material.AIR);
    }

    private static void walk(World w, int x, int z, Material m) {
        set(w, x, G, z, m);
        set(w, x, G + 1, z, Material.AIR);
        set(w, x, G + 2, z, Material.AIR);
    }

    /** Gassen zwischen den Wohntürmen und Zufahrten. */
    private static void alleys(World w, int ox, int oz, Random r) {
        for (int x = 2; x < 107; x++) {
            for (int z : new int[]{153, 154, 155, 189, 190, 191}) {
                set(w, ox + x, G, oz + z, r.nextInt(6) == 0 ? Material.COBBLED_DEEPSLATE : Material.POLISHED_DEEPSLATE);
            }
        }
        for (int z = 129; z < 238; z++) {
            for (int x : new int[]{29, 30, 31, 67, 68, 69}) {
                set(w, ox + x, G, oz + z, r.nextInt(6) == 0 ? Material.COBBLED_DEEPSLATE : Material.POLISHED_DEEPSLATE);
            }
        }
        // Rohre an den Gassen (Dampfrohre)
        for (int k = 0; k < 10; k++) {
            int x = ox + 4 + r.nextInt(100), z = oz + 154;
            for (int y = G + 1; y <= G + 3; y++) {
                set(w, x, y, z + (k % 2 == 0 ? -1 : 1), y == G + 3 ? Material.LIGHTNING_ROD : Material.IRON_BARS);
            }
        }
        // Mülltonnen und Kisten
        for (int k = 0; k < 14; k++) {
            int x = ox + 4 + r.nextInt(100), z = oz + (k % 2 == 0 ? 152 : 192);
            Block b = w.getBlockAt(x, G + 1, z);
            if (b.getType().isAir()) {
                b.setType(r.nextBoolean() ? Material.BARREL : Material.COMPOSTER, false);
            }
        }
    }

    // ------------------------------------------------------------------ Bauplätze und freie Bauflächen

    private static void buildLot(World w, House h, Random r) {
        int s = TowerBuilder.SIZE;
        for (int i = -1; i <= s; i++) {
            for (int j = -1; j <= s; j++) {
                boolean edge = i == -1 || j == -1 || i == s || j == s;
                set(w, h.x + i, G, h.z + j, edge ? ((i + j) % 2 == 0 ? Material.YELLOW_CONCRETE : Material.BLACK_CONCRETE)
                        : (r.nextInt(3) == 0 ? Material.GRAVEL : Material.SMOOTH_STONE));
            }
        }
        // Gerüst-Ecken und Material
        for (int[] c : new int[][]{{0, 0}, {s - 1, 0}, {0, s - 1}, {s - 1, s - 1}}) {
            for (int y = G + 1; y <= G + 5; y++) {
                set(w, h.x + c[0], y, h.z + c[1], Material.SCAFFOLDING);
            }
        }
        set(w, h.x + 3, G + 1, h.z + 4, Material.IRON_BLOCK);
        set(w, h.x + 4, G + 1, h.z + 4, Material.IRON_BLOCK);
        set(w, h.x + 3, G + 2, h.z + 4, Material.IRON_BLOCK);
        set(w, h.x + 8, G + 1, h.z + 7, Material.BARREL);
        Build.standingSign(w.getBlockAt(h.x + 6, G + 1, h.z - 2), BlockFace.NORTH,
                "Bauplatz", "Neuer Wohnturm", "beim Händler", "kaufen");
    }

    private static void freeZone(World w, int[] zone, Random r, List<int[]> neon, boolean crane) {
        int x1 = zone[0], z1 = zone[1], x2 = zone[2], z2 = zone[3];
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                set(w, x, G, z, edge ? (((x + z) / 2) % 2 == 0 ? Material.YELLOW_CONCRETE : Material.BLACK_CONCRETE)
                        : Material.SMOOTH_STONE);
                set(w, x, G + 1, z, Material.AIR);
            }
        }
        // Flutlicht-Masten in den Ecken
        for (int[] c : new int[][]{{x1, z1}, {x2, z1}, {x1, z2}, {x2, z2}}) {
            for (int y = G + 1; y <= G + 7; y++) {
                set(w, c[0], y, c[1], Material.POLISHED_BLACKSTONE_WALL);
            }
            Build.neon(neon, w, c[0], G + 8, c[1], Build.CYAN);
        }
        Build.standingSign(w.getBlockAt(x1 + 4, G + 1, z1 - 1), BlockFace.NORTH,
                "Freie Baufläche", "Hier darfst du", "selbst bauen!", "Hausanschluss: Händler");
        Build.standingSign(w.getBlockAt(x1 - 1, G + 1, z1 + 4), BlockFace.WEST,
                "Freie Baufläche", "Hier darfst du", "selbst bauen!", "Hausanschluss: Händler");
        // Material-Stapel
        for (int k = 0; k < 3; k++) {
            int x = x1 + 3 + k * 2, z = z2 - 3;
            set(w, x, G + 1, z, k == 0 ? Material.IRON_BLOCK : k == 1 ? Material.BLACK_CONCRETE : Material.GLASS);
        }
        if (crane) {
            // Baukran
            int cx = x2 - 4, cz = z2 - 4;
            for (int y = G + 1; y <= G + 28; y++) {
                for (int dx = 0; dx < 2; dx++) {
                    for (int dz = 0; dz < 2; dz++) {
                        set(w, cx + dx, y, cz + dz, (y % 4 == 0) ? Material.YELLOW_CONCRETE : Material.YELLOW_STAINED_GLASS);
                    }
                }
            }
            for (int x = cx - 22; x <= cx + 6; x++) {
                set(w, x, G + 29, cz, Material.YELLOW_CONCRETE);
                if (x % 3 == 0) {
                    set(w, x, G + 30, cz, Material.YELLOW_STAINED_GLASS);
                }
            }
            for (int x = cx + 3; x <= cx + 6; x++) {
                set(w, x, G + 28, cz, Material.IRON_BLOCK);
            }
            for (int y = G + 18; y <= G + 28; y++) {
                w.getBlockAt(cx - 16, y, cz).setBlockData(Build.axis(Build.CHAIN, Axis.Y), false);
            }
            set(w, cx - 16, G + 17, cz, Material.IRON_BLOCK);
            Build.neon(neon, w, cx - 22, G + 29, cz, Build.ORANGE);
            Build.neon(neon, w, cx, G + 30, cz, Build.ORANGE);
        }
    }

    // ------------------------------------------------------------------ Konzernturm, Plaza, Markt

    private static void headquarters(World w, int ox, int oz, Random r, List<int[]> neon, int part) {
        int x0 = ox + 160, z0 = oz + 30, x1 = ox + 184, z1 = oz + 54; // 25 x 25, Eingang im Süden
        int floors = 15;
        int fromFloor = part * 4, toFloor = Math.min(floors, fromFloor + 4);
        for (int f = fromFloor; f < toFloor; f++) {
            int base = G + f * 4;
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    boolean edgeX = x == x0 || x == x1, edgeZ = z == z0 || z == z1;
                    // Decke
                    set(w, x, base + 4, z, (edgeX || edgeZ) ? Material.BLACK_CONCRETE : Material.LIGHT_GRAY_CONCRETE);
                    if (f == 0) {
                        set(w, x, G, z, Material.POLISHED_DIORITE);
                    }
                    if (!(edgeX || edgeZ)) {
                        for (int y = base + 1; y <= base + 3; y++) {
                            set(w, x, y, z, Material.AIR);
                        }
                        continue;
                    }
                    boolean pillar = (edgeX && edgeZ) || (edgeX && (z - z0) % 6 == 0) || (edgeZ && (x - x0) % 6 == 0);
                    for (int y = base + 1; y <= base + 3; y++) {
                        if (pillar) {
                            set(w, x, y, z, Material.POLISHED_BLACKSTONE);
                        } else {
                            w.getBlockAt(x, y, z).setBlockData(edgeX
                                    ? Build.faces(Material.CYAN_STAINED_GLASS_PANE, BlockFace.NORTH, BlockFace.SOUTH)
                                    : Build.faces(Material.CYAN_STAINED_GLASS_PANE, BlockFace.EAST, BlockFace.WEST), false);
                        }
                    }
                }
            }
            // Leiter-Schacht
            for (int y = base + 1; y <= base + 4; y++) {
                w.getBlockAt(x1 - 1, y, z0 + 1).setBlockData(Build.facing(Material.LADDER, BlockFace.SOUTH), false);
            }
        }
        if (part == 0) {
            // Eingangshalle
            for (int x = ox + 170; x <= ox + 174; x++) {
                for (int y = G + 1; y <= G + 3; y++) {
                    set(w, x, y, z1, Material.AIR);
                }
                w.getBlockAt(x, G + 4, z1 + 1).setBlockData(Build.slab(Material.POLISHED_BLACKSTONE_SLAB, true), false);
                w.getBlockAt(x, G + 4, z1 + 2).setBlockData(Build.slab(Material.POLISHED_BLACKSTONE_SLAB, true), false);
                Build.neon(neon, w, x, G + 4, z1 + 3, Build.CYAN);
            }
            for (int x = ox + 168; x <= ox + 176; x++) {
                set(w, x, G + 1, oz + 40, Material.POLISHED_BLACKSTONE);
            }
            set(w, ox + 172, G + 2, oz + 40, Material.LECTERN);
            set(w, ox + 165, G + 3, oz + 45, Material.LANTERN);
            set(w, ox + 179, G + 3, oz + 45, Material.LANTERN);
            Build.wallSign(w.getBlockAt(ox + 172, G + 5, z1 + 1), BlockFace.SOUTH, "KIEZ-WERKE", "Energie fuer", "Neo-Kiez", "seit 2062");
        }
        if (part == 3) {
            int top = G + floors * 4;
            // Neon-Streifen an allen vier Ecken
            for (int y = G + 5; y <= top; y++) {
                for (int[] c : new int[][]{{x0 - 1, z0}, {x1 + 1, z0}, {x0 - 1, z1}, {x1 + 1, z1}}) {
                    Build.neon(neon, w, c[0], y, c[1], Build.CYAN);
                }
            }
            // Riesiges Logo-Band an der Front (zwei Neon-Ringe)
            for (int x = x0 + 2; x <= x1 - 2; x++) {
                Build.neon(neon, w, x, top - 6, z1 + 1, Build.PINK);
                Build.neon(neon, w, x, top - 2, z1 + 1, Build.PINK);
            }
            for (int y = top - 5; y <= top - 3; y++) {
                for (int x = x0 + 2; x <= x1 - 2; x++) {
                    set(w, x, y, z1 + 1, ((x - x0) % 4 == 0) ? Material.BLACK_CONCRETE : Material.GRAY_CONCRETE);
                }
                Build.neon(neon, w, x0 + 2, y, z1 + 1, Build.PINK);
                Build.neon(neon, w, x1 - 2, y, z1 + 1, Build.PINK);
            }
            // Dach: Hubschrauberlandeplatz und Antennen
            for (int x = x0 + 6; x <= x0 + 14; x++) {
                for (int z = z0 + 8; z <= z0 + 16; z++) {
                    double d = Math.hypot(x - (x0 + 10), z - (z0 + 12));
                    set(w, x, top + 1, z, d < 4.6 && d > 3.4 ? Material.YELLOW_CONCRETE : Material.GRAY_CONCRETE);
                }
            }
            for (int[] a : new int[][]{{x1 - 3, z0 + 3, 14}, {x1 - 6, z0 + 3, 9}, {x1 - 3, z1 - 3, 11}}) {
                for (int y = top + 1; y <= top + a[2]; y++) {
                    set(w, a[0], y, a[1], Material.IRON_BARS);
                }
                set(w, a[0], top + a[2] + 1, a[1], Material.LIGHTNING_ROD);
                Build.neon(neon, w, a[0], top + a[2], a[1] + 1, Build.PINK);
            }
            for (int x = x0; x <= x1; x++) {
                for (int z : new int[]{z0, z1}) {
                    w.getBlockAt(x, top + 1, z).setBlockData(Build.slab(Material.POLISHED_BLACKSTONE_SLAB, false), false);
                }
            }
            // Trafo-Station neben dem Turm
            for (int x = x1 + 3; x <= x1 + 7; x++) {
                for (int z = z1 - 6; z <= z1 - 2; z++) {
                    for (int y = G + 1; y <= G + 3; y++) {
                        set(w, x, y, z, Material.GRAY_CONCRETE);
                    }
                    set(w, x, G + 4, z, Material.IRON_BLOCK);
                }
            }
            Build.wallSign(w.getBlockAt(x1 + 5, G + 2, z1 - 1), BlockFace.SOUTH, "Vorsicht", "Hochspannung", "(abgeschaltet)", "");
        }
    }

    private static void plaza(World w, int ox, int oz, Random r, List<int[]> neon) {
        for (int x = ox + 134; x <= ox + 236; x++) {
            for (int z = oz + 58; z <= oz + 105; z++) {
                if (w.getBlockAt(x, G + 1, z).getType().isAir()) {
                    set(w, x, G, z, ((x + z) % 2 == 0) ? Material.POLISHED_DIORITE : Material.POLISHED_ANDESITE);
                }
            }
        }
        // Hologramm-Brunnen
        int cx = ox + 190, cz = oz + 80;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= 4.4) {
                    set(w, cx + dx, G, cz + dz, d > 3.4 ? Material.POLISHED_BLACKSTONE_BRICKS : Material.WATER);
                    if (d > 3.4) {
                        set(w, cx + dx, G + 1, cz + dz, Material.POLISHED_BLACKSTONE_BRICK_WALL);
                    }
                }
            }
        }
        for (int y = G + 1; y <= G + 6; y++) {
            set(w, cx, y, cz, Material.TINTED_GLASS);
        }
        for (int y = G + 2; y <= G + 6; y += 2) {
            Build.neon(neon, w, cx, y, cz, Build.CYAN);
        }
        Build.neon(neon, w, cx, G + 7, cz, Build.PINK);
        // Sitzbänke und Pflanzkübel
        for (int k = 0; k < 6; k++) {
            int x = ox + 140 + k * 15;
            for (int dx = 0; dx < 3; dx++) {
                w.getBlockAt(x + dx, G + 1, oz + 104).setBlockData(Build.stairs(Material.POLISHED_BLACKSTONE_BRICK_STAIRS, BlockFace.NORTH, false), false);
            }
            set(w, x + 5, G + 1, oz + 104, Material.POLISHED_BLACKSTONE_BRICKS);
            w.getBlockAt(x + 5, G + 2, oz + 104).setBlockData(Build.leaves(Material.AZALEA_LEAVES), false);
        }
        // Werbetafeln auf Masten
        billboardOnPole(w, ox + 205, oz + 66, r, neon);
        billboardOnPole(w, ox + 150, oz + 66, r, neon);
    }

    private static void market(World w, int ox, int oz, List<int[]> neon) {
        Material[][] awnings = {
                {Material.MAGENTA_WOOL, Material.BLACK_WOOL}, {Material.CYAN_WOOL, Material.BLACK_WOOL},
                {Material.YELLOW_WOOL, Material.BLACK_WOOL}, {Material.LIME_WOOL, Material.BLACK_WOOL}};
        int[] colors = {Build.PINK, Build.CYAN, Build.YELLOW, Build.GREEN};
        for (int k = 0; k < 4; k++) {
            int x0 = ox + 138 + k * 10, z0 = oz + 86;
            for (int x = x0; x <= x0 + 6; x++) {
                for (int z = z0; z <= z0 + 7; z++) {
                    boolean back = z == z0;
                    boolean side = x == x0 || x == x0 + 6;
                    for (int y = G + 1; y <= G + 3; y++) {
                        set(w, x, y, z, back || (side && z < z0 + 5) ? Material.POLISHED_BLACKSTONE_BRICKS : Material.AIR);
                    }
                    set(w, x, G + 4, z, awnings[k][(x - x0) % 2]);
                }
                // Theke
                w.getBlockAt(x, G + 1, z0 + 6).setBlockData(Build.slab(Material.DARK_OAK_SLAB, true), false);
                Build.neon(neon, w, x, G + 4, z0 + 8, colors[k]);
            }
            set(w, x0 + 1, G + 1, z0 + 1, Material.BARREL);
            set(w, x0 + 2, G + 1, z0 + 1, Material.BARREL);
            set(w, x0 + 5, G + 1, z0 + 1, Material.CHEST);
            set(w, x0 + 3, G + 2, z0 + 6, Material.LANTERN);
        }
        Build.wallSign(w.getBlockAt(ox + 146, G + 3, oz + 95), BlockFace.SOUTH, "NEON-MARKT", "Technik gegen", "Kiezmark", "");
    }

    /** Werbetafel an einer Wand: Rahmen mit Neon-Muster. */
    private static void billboard(World w, int x, int y0, int z0, BlockFace facing, Random r, List<int[]> neon) {
        int c1 = r.nextInt(5), c2 = r.nextInt(5);
        for (int k = 0; k < 7; k++) {
            for (int y = y0; y < y0 + 5; y++) {
                boolean frame = k == 0 || k == 6 || y == y0 || y == y0 + 4;
                int z = z0 + k;
                if (frame) {
                    set(w, x, y, z, Material.BLACK_CONCRETE);
                } else if ((k * 3 + y) % 4 != 0) {
                    Build.neon(neon, w, x, y, z, (y - y0) == 2 ? c2 : c1);
                } else {
                    set(w, x, y, z, Material.GRAY_CONCRETE);
                }
            }
        }
    }

    private static void billboardOnPole(World w, int x, int z, Random r, List<int[]> neon) {
        for (int y = G + 1; y <= G + 8; y++) {
            set(w, x, y, z, Material.POLISHED_BLACKSTONE_WALL);
        }
        int c1 = r.nextInt(5), c2 = r.nextInt(5);
        for (int k = -5; k <= 5; k++) {
            for (int y = G + 9; y <= G + 14; y++) {
                boolean frame = k == -5 || k == 5 || y == G + 9 || y == G + 14;
                if (frame) {
                    set(w, x + k, y, z, Material.BLACK_CONCRETE);
                } else if ((k + y) % 3 != 0) {
                    Build.neon(neon, w, x + k, y, z, y >= G + 12 ? c1 : c2);
                } else {
                    set(w, x + k, y, z, Material.GRAY_CONCRETE);
                }
            }
        }
    }

    // ------------------------------------------------------------------ Industrie

    private static void factoryHall(World w, int ox, int oz, Random r, List<int[]> neon) {
        int x0 = ox + 8, z0 = oz + 14, x1 = ox + 68, z1 = oz + 44;
        int wallTop = G + 12;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                set(w, x, G, z, r.nextInt(5) == 0 ? Material.CRACKED_STONE_BRICKS : Material.SMOOTH_STONE);
                boolean edgeX = x == x0 || x == x1, edgeZ = z == z0 || z == z1;
                if (!(edgeX || edgeZ)) {
                    continue;
                }
                boolean pillar = (edgeZ && (x - x0) % 6 == 0) || (edgeX && (z - z0) % 6 == 0) || (edgeX && edgeZ);
                for (int y = G + 1; y <= wallTop; y++) {
                    Material m;
                    if (pillar) {
                        m = Material.POLISHED_DEEPSLATE;
                    } else if (y >= G + 5 && y <= G + 9) {
                        m = Material.IRON_BARS;
                    } else {
                        m = r.nextInt(6) == 0 ? Material.CRACKED_DEEPSLATE_BRICKS : Material.DEEPSLATE_BRICKS;
                    }
                    if (x < x0 + 14 && z < z0 + 9 && y > G + 3 + (x - x0) / 2) {
                        m = Material.AIR; // eingestürzte Ecke
                    }
                    if (m == Material.IRON_BARS) {
                        w.getBlockAt(x, y, z).setBlockData(edgeX
                                ? Build.faces(Material.IRON_BARS, BlockFace.NORTH, BlockFace.SOUTH)
                                : Build.faces(Material.IRON_BARS, BlockFace.EAST, BlockFace.WEST), false);
                    } else {
                        set(w, x, y, z, m);
                    }
                }
            }
        }
        // Tor nach Osten
        for (int z = oz + 26; z <= oz + 32; z++) {
            for (int y = G + 1; y <= G + 7; y++) {
                set(w, x1, y, z, Material.AIR);
            }
        }
        // Sägezahn-Dach (Shed-Dach) – teilweise eingestürzt
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int k = (z - z0) % 6;
                boolean collapsed = (x > x0 + 20 && x < x0 + 32) || (x < x0 + 14 && z < z0 + 9);
                if (collapsed && r.nextInt(4) > 0) {
                    continue;
                }
                int y = wallTop + 1 + k / 2;
                set(w, x, y, z, k == 5 ? Material.LIGHT_BLUE_STAINED_GLASS : Material.MUD_BRICKS);
            }
        }
        for (int x = x0 + 21; x < x0 + 32; x += 3) {
            for (int z = z0; z <= z1; z++) {
                w.getBlockAt(x, wallTop + 1, z).setBlockData(Build.axis(Material.STRIPPED_DARK_OAK_LOG, Axis.Z), false);
            }
        }
        // Schornsteine
        chimney(w, ox + 12, oz + 4, G + 40, r);
        chimney(w, ox + 24, oz + 4, G + 33, r);
        chimney(w, ox + 36, oz + 4, G + 26, r);
        // Innen: Maschinenreihen, Förderband, Schutt
        for (int x = x0 + 3; x < x1 - 3; x++) {
            set(w, x, G + 1, oz + 29, Material.RAIL);
        }
        for (int k = 0; k < 9; k++) {
            int mx = x0 + 4 + k * 6, mz = oz + 22;
            set(w, mx, G + 1, mz, Material.BLAST_FURNACE);
            set(w, mx + 1, G + 1, mz, Material.IRON_BLOCK);
            set(w, mx + 1, G + 2, mz, Material.HOPPER);
            set(w, mx, G + 2, mz, r.nextBoolean() ? Material.COBWEB : Material.ANVIL);
            set(w, mx, G + 1, mz + 14, Material.SMITHING_TABLE);
            set(w, mx + 1, G + 1, mz + 14, Material.BARREL);
        }
        for (int k = 0; k < 60; k++) {
            int x = x0 + 1 + r.nextInt(x1 - x0 - 1), z = z0 + 1 + r.nextInt(z1 - z0 - 1);
            Block b = w.getBlockAt(x, G + 1, z);
            if (b.getType().isAir()) {
                b.setType(new Material[]{Material.GRAVEL, Material.COBBLED_DEEPSLATE_SLAB, Material.MOSS_CARPET, Material.COBWEB}[r.nextInt(4)], false);
            }
        }
        // Leuchtschrift über dem Tor (aus)
        for (int z = oz + 24; z <= oz + 34; z++) {
            Build.neon(neon, w, x1 + 1, G + 9, z, Build.ORANGE);
        }
        Build.wallSign(w.getBlockAt(x1 + 1, G + 8, oz + 29), BlockFace.EAST, "Kiez-Metall", "Werk 1", "", "Kapitel 2");
    }

    private static void chimney(World w, int x, int z, int top, Random r) {
        for (int y = G + 1; y <= top; y++) {
            for (int dx = 0; dx < 3; dx++) {
                for (int dz = 0; dz < 3; dz++) {
                    if (dx == 1 && dz == 1 && y > G + 1) {
                        set(w, x + dx, y, z + dz, Material.AIR);
                        continue;
                    }
                    if (y > top - 3 && r.nextInt(3) == 0) {
                        continue;
                    }
                    set(w, x + dx, y, z + dz, (y - G) % 8 == 0 ? Material.POLISHED_DEEPSLATE : Material.BRICKS);
                }
            }
        }
    }

    private static void factoryYard(World w, int ox, int oz, Random r) {
        // Silos
        for (int[] s : new int[][]{{82, 14}, {96, 14}}) {
            int cx = ox + s[0], cz = oz + s[1];
            for (int y = G + 1; y <= G + 18; y++) {
                for (int dx = -4; dx <= 4; dx++) {
                    for (int dz = -4; dz <= 4; dz++) {
                        double d = Math.hypot(dx, dz);
                        if (d <= 4.2 && d > 3.2) {
                            set(w, cx + dx, y, cz + dz, y % 5 == 0 ? Material.IRON_BLOCK : Material.LIGHT_GRAY_TERRACOTTA);
                        } else if (y == G + 18 && d <= 3.2) {
                            set(w, cx + dx, y, cz + dz, Material.SMOOTH_STONE_SLAB);
                        }
                    }
                }
            }
        }
        // Containerhof
        Material[] colors = {Material.RED_TERRACOTTA, Material.BLUE_TERRACOTTA, Material.GREEN_TERRACOTTA,
                Material.ORANGE_TERRACOTTA, Material.CYAN_TERRACOTTA, Material.PURPLE_TERRACOTTA};
        for (int k = 0; k < 12; k++) {
            int cx = ox + 10 + (k % 6) * 15, cz = oz + 54 + (k / 6) * 16;
            int stack = 1 + r.nextInt(3);
            for (int level = 0; level < stack; level++) {
                Material c = colors[r.nextInt(colors.length)];
                for (int dx = 0; dx < 8; dx++) {
                    for (int dz = 0; dz < 3; dz++) {
                        for (int y = G + 1 + level * 3; y <= G + 3 + level * 3; y++) {
                            set(w, cx + dx, y, cz + dz, c);
                        }
                    }
                }
            }
            for (int dz = 0; dz < 3; dz++) {
                w.getBlockAt(cx + 8, G + 2, cz + dz).setBlockData(Build.trapdoor(Material.IRON_TRAPDOOR, BlockFace.EAST, true, false), false);
            }
        }
        // Zaun um das Gelände
        BlockData barsX = Build.faces(Material.IRON_BARS, BlockFace.EAST, BlockFace.WEST);
        for (int x = ox + 2; x <= ox + 104; x++) {
            if (r.nextInt(7) > 0 && (x < ox + 50 || x > ox + 58)) {
                w.getBlockAt(x, G + 1, oz + 104).setBlockData(barsX, false);
                w.getBlockAt(x, G + 2, oz + 104).setBlockData(barsX, false);
            }
        }
    }

    // ------------------------------------------------------------------ Tankstelle

    private static void gasStation(World w, int x0, int z0, Random r, List<int[]> neon) {
        for (int x = x0; x <= x0 + 48; x++) {
            for (int z = z0; z <= z0 + 48; z++) {
                set(w, x, G, z, r.nextInt(12) == 0 ? Material.CRACKED_DEEPSLATE_TILES : Material.BLACK_CONCRETE);
                set(w, x, G + 1, z, Material.AIR);
            }
        }
        for (int[] p : new int[][]{{10, 10}, {34, 10}, {10, 26}, {34, 26}}) {
            for (int y = G + 1; y <= G + 6; y++) {
                set(w, x0 + p[0], y, z0 + p[1], Material.POLISHED_BLACKSTONE);
            }
        }
        for (int x = x0 + 7; x <= x0 + 37; x++) {
            for (int z = z0 + 7; z <= z0 + 29; z++) {
                boolean edge = x == x0 + 7 || x == x0 + 37 || z == z0 + 7 || z == z0 + 29;
                boolean hole = x > x0 + 26 && x < x0 + 33 && z > z0 + 14 && z < z0 + 21;
                if (hole && !edge) {
                    continue;
                }
                if (edge) {
                    Build.neon(neon, w, x, G + 7, z, Build.PINK);
                } else {
                    set(w, x, G + 7, z, Material.BLACK_CONCRETE);
                }
            }
        }
        for (int px : new int[]{18, 26}) {
            for (int z = z0 + 14; z <= z0 + 22; z++) {
                w.getBlockAt(x0 + px, G + 1, z).setBlockData(Build.slab(Material.SMOOTH_STONE_SLAB, false), false);
            }
            for (int pz : new int[]{15, 21}) {
                set(w, x0 + px, G + 1, z0 + pz, Material.BLACK_CONCRETE);
                Build.neon(neon, w, x0 + px, G + 2, z0 + pz, Build.CYAN);
                set(w, x0 + px, G + 3, z0 + pz, Material.BLACK_CONCRETE);
            }
        }
        // Shop
        for (int x = x0 + 6; x <= x0 + 20; x++) {
            for (int z = z0 + 34; z <= z0 + 44; z++) {
                boolean edge = x == x0 + 6 || x == x0 + 20 || z == z0 + 34 || z == z0 + 44;
                for (int y = G + 1; y <= G + 4; y++) {
                    if (!edge) {
                        set(w, x, y, z, Material.AIR);
                    } else if (z == z0 + 34 && (y == G + 2 || y == G + 3) && x > x0 + 6 && x < x0 + 20) {
                        w.getBlockAt(x, y, z).setBlockData(Build.faces(Material.BLACK_STAINED_GLASS_PANE, BlockFace.EAST, BlockFace.WEST), false);
                    } else {
                        set(w, x, y, z, Material.GRAY_CONCRETE);
                    }
                }
                set(w, x, G + 5, z, edge ? Material.BLACK_CONCRETE : Material.GRAY_CONCRETE);
            }
        }
        for (int x = x0 + 7; x <= x0 + 19; x++) {
            Build.neon(neon, w, x, G + 5, z0 + 33, Build.YELLOW);
        }
        set(w, x0 + 13, G + 1, z0 + 34, Material.AIR);
        set(w, x0 + 13, G + 2, z0 + 34, Material.AIR);
        // Preisturm
        for (int y = G + 1; y <= G + 10; y++) {
            set(w, x0 + 44, y, z0 + 4, Material.IRON_BARS);
        }
        for (int z = z0 + 2; z <= z0 + 6; z++) {
            for (int y = G + 11; y <= G + 15; y++) {
                boolean frame = z == z0 + 2 || z == z0 + 6 || y == G + 11 || y == G + 15;
                if (frame) {
                    set(w, x0 + 44, y, z, Material.BLACK_CONCRETE);
                } else {
                    Build.neon(neon, w, x0 + 44, y, z, y == G + 13 ? Build.PINK : Build.YELLOW);
                }
            }
        }
        Build.car(w, x0 + 19, z0 + 16, false, Material.WHITE_TERRACOTTA, r);
        Build.standingSign(w.getBlockAt(x0 + 24, G + 1, z0 - 1), BlockFace.NORTH, "Tankstelle", "kein Strom", "kein Benzin", "Kapitel 3");
    }

    // ------------------------------------------------------------------ Hochbahn, Laternen, Autos

    private static void monorail(World w, int ox, int oz, Random r, List<int[]> neon) {
        int deck = G + 14;
        for (int x = 0; x < Plots.SIZE; x++) {
            boolean broken = x > 196 && x < 206;
            if (broken) {
                continue; // eingestürztes Stück
            }
            for (int z = 116; z <= 120; z++) {
                boolean rail = z == 116 || z == 120;
                w.getBlockAt(ox + x, deck, oz + z).setBlockData(Build.slab(Material.POLISHED_DEEPSLATE_SLAB, false), false);
                if (rail) {
                    w.getBlockAt(ox + x, deck + 1, oz + z).setBlockData(Build.faces(Material.IRON_BARS, BlockFace.EAST, BlockFace.WEST), false);
                }
            }
            if (x % 4 == 0) {
                Build.neon(neon, w, ox + x, deck - 1, oz + 118, Build.PINK);
            }
            if (x % 24 == 6 && (x < 106 || x > 130)) {
                for (int y = G + 1; y < deck; y++) {
                    for (int dz = 117; dz <= 119; dz++) {
                        if (dz == 118 || y > deck - 3) {
                            set(w, ox + x, y, oz + dz, Material.POLISHED_DEEPSLATE);
                        }
                    }
                }
            }
        }
        // Trümmer unter dem eingestürzten Stück
        for (int k = 0; k < 30; k++) {
            set(w, ox + 196 + r.nextInt(11), G + 1 + r.nextInt(2), oz + 114 + r.nextInt(9), r.nextBoolean() ? Material.POLISHED_DEEPSLATE : Material.COBBLED_DEEPSLATE);
        }
        // Liegengebliebener Zug
        for (int x = ox + 30; x <= ox + 52; x++) {
            boolean gap = (x - ox) % 8 == 6;
            for (int z = 117; z <= 119; z++) {
                for (int y = deck + 1; y <= deck + 3; y++) {
                    Material m;
                    if (gap) {
                        m = y == deck + 2 && z == 118 ? Material.BLACK_CONCRETE : Material.AIR;
                    } else if (y == deck + 3) {
                        m = Material.LIGHT_GRAY_CONCRETE;
                    } else if (y == deck + 2 && z != 118) {
                        m = Material.CYAN_STAINED_GLASS;
                    } else {
                        m = Material.WHITE_CONCRETE;
                    }
                    set(w, x, y, oz + z, m);
                }
            }
            if (!gap) {
                Build.neon(neon, w, x, deck + 1, oz + 117, Build.CYAN);
            }
        }
    }

    private static void streetFurniture(World w, int ox, int oz, int plot, Random r, List<int[]> neon) {
        for (Block lamp : streetLamps(w, plot)) {
            for (int y = G + 1; y < lamp.getY(); y++) {
                set(w, lamp.getX(), y, lamp.getZ(), Material.POLISHED_BLACKSTONE_WALL);
            }
            set(lamp, Material.REDSTONE_LAMP);
            w.getBlockAt(lamp.getX(), lamp.getY() + 1, lamp.getZ()).setBlockData(Build.slab(Material.POLISHED_BLACKSTONE_SLAB, false), false);
            Build.neon(neon, w, lamp.getX(), lamp.getY() - 2, lamp.getZ(), Build.CYAN);
        }
        // Verlassene Autos mit Unterboden-Neon
        int[][] cars = {{30, 113, 1}, {150, 121, 1}, {210, 113, 1}, {113, 40, 0}, {121, 170, 0}, {113, 210, 0}};
        Material[] paints = {Material.MAGENTA_TERRACOTTA, Material.BLACK_CONCRETE, Material.WHITE_TERRACOTTA, Material.YELLOW_TERRACOTTA};
        for (int k = 0; k < cars.length; k++) {
            int[] c = cars[k];
            boolean alongX = c[2] == 1;
            Build.car(w, ox + c[0], oz + c[1], alongX, paints[k % paints.length], r);
            for (int l = 1; l <= 2; l++) {
                Build.neon(neon, w, ox + c[0] + (alongX ? l : 0), G, oz + c[1] + (alongX ? 0 : l), Build.PINK);
            }
        }
    }
}
