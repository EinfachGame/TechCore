package de.einfachgame.kiezstory;

import org.bukkit.Axis;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;

import java.util.Random;

import static de.einfachgame.kiezstory.Build.G;

/**
 * Baut einen Wohnturm im Cyberpunk-Stil (13 x 13 Blöcke, 6 bis 13 Stockwerke).
 * Alte Türme sind dunkel und verfallen, Neubauten glänzen. In jedem Stockwerk hängt eine Lampe,
 * an den Ecken, am Eingang und auf dem Dach sitzen Neon-Leuchten – alles geht an, sobald der Turm Strom hat.
 *
 * Örtliche Koordinaten: i = 0..12 von West nach Ost, j = 0..12 von der Eingangsseite nach hinten.
 */
final class TowerBuilder {

    static final int SIZE = 13;

    private record Style(Material frame, Material band, Material wall, BlockData glass, Material glassMat) {
    }

    private final World w;
    private final House h;
    private final Random r;
    private final boolean old;
    private final boolean decor;
    private final int floors;
    private final Style s;
    private final BlockFace front;
    private final int[] colors;

    private TowerBuilder(World w, House h, Random r, int floors, boolean decor) {
        this.w = w;
        this.h = h;
        this.r = r;
        this.old = !h.neubau;
        this.decor = decor;
        this.floors = floors;
        this.front = h.north ? BlockFace.NORTH : BlockFace.SOUTH;
        int v = Math.floorMod(Math.floorDiv(h.x, 20) * 7 + Math.floorDiv(h.z, 20) * 3 + floors, 4);
        Material glass = switch (v) {
            case 0 -> Material.CYAN_STAINED_GLASS_PANE;
            case 1 -> Material.LIGHT_BLUE_STAINED_GLASS_PANE;
            case 2 -> Material.PURPLE_STAINED_GLASS_PANE;
            default -> Material.BLACK_STAINED_GLASS_PANE;
        };
        if (old) {
            glass = v % 2 == 0 ? Material.GRAY_STAINED_GLASS_PANE : Material.BLACK_STAINED_GLASS_PANE;
        }
        this.s = switch (v) {
            case 0 -> new Style(Material.POLISHED_BLACKSTONE, Material.GRAY_CONCRETE, old ? Material.CRACKED_DEEPSLATE_BRICKS : Material.DEEPSLATE_BRICKS, null, glass);
            case 1 -> new Style(Material.BLACK_CONCRETE, Material.LIGHT_GRAY_CONCRETE, old ? Material.CYAN_TERRACOTTA : Material.LIGHT_GRAY_CONCRETE, null, glass);
            case 2 -> new Style(Material.POLISHED_DEEPSLATE, Material.BLACK_CONCRETE, old ? Material.GRAY_TERRACOTTA : Material.GRAY_CONCRETE, null, glass);
            default -> new Style(Material.POLISHED_BASALT, Material.SMOOTH_BASALT, old ? Material.TUFF_BRICKS : Material.POLISHED_TUFF, null, glass);
        };
        this.colors = new int[]{Math.floorMod(v + h.x / 7, 5), Math.floorMod(v + 2 + h.z / 5, 5), Math.floorMod(v + 4, 5)};
    }

    /** Baut den Turm und trägt Anschluss, Lampen und Neon in {@code h} ein. */
    static void build(World w, House h, Random r, int floors, boolean decor) {
        new TowerBuilder(w, h, r, floors, decor).build();
    }

    private int X(int i) {
        return h.x + i;
    }

    private int Z(int j) {
        return h.north ? h.z + j : h.z + SIZE - 1 - j;
    }

    private Block at(int i, int y, int j) {
        return w.getBlockAt(X(i), y, Z(j));
    }

    private void put(int i, int y, int j, Material m) {
        Build.set(at(i, y, j), m);
    }

    private void put(int i, int y, int j, BlockData d) {
        at(i, y, j).setBlockData(d, false);
    }

    private void neon(int i, int y, int j, int color) {
        if (old && r.nextInt(100) < 12) {
            put(i, y, j, Material.BLACK_CONCRETE); // kaputte Röhre
            return;
        }
        Build.neon(h.neon, w, X(i), y, Z(j), color);
    }

    private boolean chance(int p) {
        return r.nextInt(100) < p;
    }

    private void build() {
        h.lamps.clear();
        h.neon.clear();
        int top = G + floors * 4;
        // freiräumen und Vorplatz
        for (int i = -2; i <= SIZE + 1; i++) {
            for (int j = -5; j <= SIZE + 1; j++) {
                for (int y = G + 1; y <= top + 10; y++) {
                    Block b = at(i, y, j);
                    if (!b.getType().isAir()) {
                        b.setType(Material.AIR, false);
                    }
                }
                boolean plaza = j < 0;
                put(i, G, j, plaza ? (chance(15) ? Material.CRACKED_STONE_BRICKS : Material.POLISHED_ANDESITE)
                        : Material.SMOOTH_STONE);
            }
        }
        shell(top);
        entrance();
        roof(top);
        neonDecor(top);
        if (old) {
            decay(top);
        }
        if (!decor) {
            anschluss();
        }
    }

    private void shell(int top) {
        for (int f = 0; f < floors; f++) {
            int base = G + f * 4;
            for (int i = 0; i < SIZE; i++) {
                for (int j = 0; j < SIZE; j++) {
                    boolean edgeI = i == 0 || i == SIZE - 1;
                    boolean edgeJ = j == 0 || j == SIZE - 1;
                    // Decke dieses Stockwerks (= Boden des nächsten)
                    put(i, base + 4, j, (edgeI || edgeJ) ? s.band : Material.GRAY_CONCRETE);
                    if (f == 0) {
                        put(i, G, j, Material.POLISHED_ANDESITE);
                    }
                    if (!(edgeI || edgeJ)) {
                        continue;
                    }
                    boolean pillar = (edgeI && edgeJ) || (edgeI && j % 4 == 0) || (edgeJ && i % 4 == 0);
                    for (int y = base + 1; y <= base + 3; y++) {
                        if (pillar) {
                            put(i, y, j, Build.axis(s.frame, Axis.Y));
                        } else if (y <= base + 2) {
                            window(i, y, j, edgeI);
                        } else {
                            put(i, y, j, s.wall);
                        }
                    }
                }
            }
            // Lampe mitten in der Decke jedes Stockwerks
            put(6, base + 4, 6, Material.REDSTONE_LAMP);
            h.lamps.add(new int[]{X(6), base + 4, Z(6)});
            // Leiter (Treppenhaus) hinten links
            for (int y = base + 1; y <= base + 4; y++) {
                put(1, y, SIZE - 2, Build.facing(Material.LADDER, front));
            }
        }
    }

    private void window(int i, int y, int j, boolean inSideWall) {
        if (old && chance(30)) {
            put(i, y, j, Material.AIR);
            return;
        }
        put(i, y, j, inSideWall
                ? Build.faces(s.glassMat, BlockFace.NORTH, BlockFace.SOUTH)
                : Build.faces(s.glassMat, BlockFace.EAST, BlockFace.WEST));
    }

    private void entrance() {
        // 3 breiter Eingang
        for (int i = 5; i <= 7; i++) {
            for (int y = G + 1; y <= G + 3; y++) {
                put(i, y, 0, Material.AIR);
            }
        }
        if (!old) {
            put(5, G + 1, 0, Build.faces(Material.GLASS_PANE, BlockFace.EAST, BlockFace.WEST));
            put(5, G + 2, 0, Build.faces(Material.GLASS_PANE, BlockFace.EAST, BlockFace.WEST));
            put(7, G + 1, 0, Build.faces(Material.GLASS_PANE, BlockFace.EAST, BlockFace.WEST));
            put(7, G + 2, 0, Build.faces(Material.GLASS_PANE, BlockFace.EAST, BlockFace.WEST));
        }
        // Vordach mit Neon-Kante
        for (int i = 3; i <= 9; i++) {
            for (int j = -2; j <= -1; j++) {
                put(i, G + 4, j, Build.slab(Material.POLISHED_BLACKSTONE_SLAB, false));
            }
            neon(i, G + 4, -3, colors[0]);
        }
        // Empfang
        put(6, G + 1, 4, Material.POLISHED_BLACKSTONE);
        put(5, G + 1, 4, Material.POLISHED_BLACKSTONE);
        put(7, G + 1, 4, Material.POLISHED_BLACKSTONE);
        // Pflanzkübel am Eingang
        for (int i : new int[]{2, 10}) {
            put(i, G + 1, -2, Material.POLISHED_BLACKSTONE_BRICKS);
            put(i, G + 2, -2, old ? Material.DEAD_BUSH : Material.FLOWERING_AZALEA);
        }
    }

    private void roof(int top) {
        // Brüstung
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                if (i == 0 || j == 0 || i == SIZE - 1 || j == SIZE - 1) {
                    put(i, top + 1, j, Build.slab(Material.POLISHED_BLACKSTONE_SLAB, false));
                }
            }
        }
        // Klimaanlagen
        for (int[] p : new int[][]{{3, 3}, {8, 4}, {4, 9}}) {
            put(p[0], top + 1, p[1], Material.IRON_BLOCK);
            put(p[0] + 1, top + 1, p[1], Material.IRON_BLOCK);
            put(p[0], top + 2, p[1], Build.trapdoor(Material.IRON_TRAPDOOR, BlockFace.NORTH, false, false));
            put(p[0] + 1, top + 2, p[1], Build.trapdoor(Material.IRON_TRAPDOOR, BlockFace.NORTH, false, false));
        }
        // Antenne
        int ah = 4 + r.nextInt(6);
        for (int y = top + 1; y <= top + ah; y++) {
            put(10, y, 10, Material.IRON_BARS);
        }
        put(10, top + ah + 1, 10, Material.LIGHTNING_ROD);
        neon(10, top + ah, 9, Build.PINK);
        // Neubau: Wassertank oder Dachgarten; alt: Wassertank
        if (old || chance(50)) {
            for (int i = 6; i <= 8; i++) {
                for (int j = 7; j <= 9; j++) {
                    put(i, top + 1, j, (i == 7 || j == 8) ? Material.AIR : Material.DARK_OAK_FENCE);
                    for (int y = top + 2; y <= top + 4; y++) {
                        put(i, y, j, Material.SPRUCE_PLANKS);
                    }
                }
            }
        } else {
            for (int i = 2; i <= 6; i++) {
                for (int j = 6; j <= 10; j++) {
                    put(i, top + 1, j, Material.MOSS_BLOCK);
                }
            }
            put(4, top + 2, 8, Build.leaves(Material.FLOWERING_AZALEA_LEAVES));
            put(3, top + 2, 7, Material.FLOWERING_AZALEA);
        }
        // Dampf aus dem Lüftungsschacht
        if (!old) {
            put(2, top + 1, 2, Build.campfire());
            put(2, top + 2, 2, Build.trapdoor(Material.IRON_TRAPDOOR, BlockFace.NORTH, true, false));
        }
    }

    private void neonDecor(int top) {
        // senkrechte Neon-Streifen an den vorderen Ecken (außen)
        for (int y = G + 5; y <= top; y++) {
            neon(-1, y, 0, colors[0]);
            neon(SIZE, y, 0, colors[0]);
        }
        // Neon-Band um das Dach
        for (int i = 0; i < SIZE; i++) {
            neon(i, top, -1, colors[1]);
            neon(i, top, SIZE, colors[1]);
        }
        for (int j = 0; j < SIZE; j++) {
            neon(-1, top, j, colors[1]);
            neon(SIZE, top, j, colors[1]);
        }
        // Leuchtreklame an der Front (Streifenmuster)
        int y0 = G + 9 + (floors > 8 ? 4 : 0);
        for (int i = 2; i <= 10; i++) {
            for (int y = y0; y <= y0 + 2; y++) {
                Block b = at(i, y, -1);
                if ((i + y) % 3 == 0 || y == y0 + 1) {
                    Build.neon(h.neon, w, b.getX(), b.getY(), b.getZ(), y == y0 + 1 ? colors[2] : colors[1]);
                } else {
                    b.setType(Material.BLACK_CONCRETE, false);
                }
            }
        }
        // Klimakästen an den Seitenwänden
        for (int f = 1; f < floors; f += 2) {
            Block side = at(SIZE, G + f * 4 + 2, 2 + r.nextInt(9));
            if (side.getType().isAir()) {
                side.setBlockData(Build.trapdoor(Material.IRON_TRAPDOOR, BlockFace.EAST, true, false), false);
            }
        }
    }

    private void decay(int top) {
        // oberste Etage teilweise eingestürzt
        int cut = top - 4 + r.nextInt(3);
        int corner = r.nextInt(2);
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                boolean inCorner = corner == 0 ? (i + j < 9) : (i - j > 4);
                if (!inCorner) {
                    continue;
                }
                for (int y = cut + (i % 3); y <= top + 12; y++) {
                    Block b = at(i, y, j);
                    if (!b.getType().isAir()) {
                        b.setType(Material.AIR, false);
                    }
                }
            }
        }
        // Spinnweben und Moos
        for (int k = 0; k < floors * 2; k++) {
            int y = G + 1 + r.nextInt(floors * 4);
            Block b = at(1 + r.nextInt(11), y, 1 + r.nextInt(11));
            if (b.getType().isAir()) {
                b.setType(chance(50) ? Material.COBWEB : Material.MOSS_CARPET, false);
            }
        }
        // Ranken außen
        for (int k = 0; k < 14; k++) {
            int i = r.nextBoolean() ? -1 : SIZE;
            int j = 1 + r.nextInt(SIZE - 2);
            BlockFace face = i < 0 ? BlockFace.EAST : BlockFace.WEST;
            int start = G + 1 + r.nextInt(10);
            for (int y = start + 6; y >= start; y--) {
                Block b = at(i, y, j);
                if (b.getType().isAir()) {
                    b.setBlockData(Build.faces(Material.VINE, face), false);
                }
            }
        }
        // Feuertreppe an der Ostseite
        for (int f = 1; f < floors - 1; f++) {
            int y = G + f * 4;
            for (int j = 3; j <= 8; j++) {
                put(SIZE, y, j, Build.slab(Material.POLISHED_DEEPSLATE_SLAB, true));
                put(SIZE + 1, y + 1, j, Build.faces(Material.IRON_BARS, BlockFace.NORTH, BlockFace.SOUTH));
            }
            for (int y2 = y + 1; y2 <= y + 4; y2++) {
                put(SIZE, y2, 8, Build.facing(Material.LADDER, BlockFace.EAST));
            }
        }
        // Schutt vor dem Eingang
        for (int k = 0; k < 6; k++) {
            int i = r.nextInt(SIZE);
            int j = -1 - r.nextInt(3);
            if (i == 10 || at(i, G + 1, j).getType() != Material.AIR) {
                continue;
            }
            put(i, G + 1, j, chance(50) ? Material.COBBLED_DEEPSLATE_SLAB : Material.GRAVEL);
        }
    }

    private void anschluss() {
        // Hausanschluss: ein echtes TechCore-Kabelstück vorne rechts an der Wand, mit Sockel und Schild
        Block a = at(10, G + 1, -1);
        h.ax = a.getX();
        h.ay = a.getY();
        h.az = a.getZ();
        Build.set(a.getRelative(BlockFace.DOWN), Material.POLISHED_BLACKSTONE_BRICKS);
        Build.set(a.getRelative(front), Material.AIR);
        Build.set(a.getRelative(BlockFace.UP), Material.AIR);
        TechCoreBridge.placeCable(a);
        Build.set(at(10, G + 1, 0), Material.WAXED_CHISELED_COPPER);
        Build.wallSign(at(10, G + 2, -1), front, "Hausanschluss", "Kabel hier", "anlegen", h.neubau ? "(Neubau)" : "");
        Build.set(at(11, G + 1, -1), Material.AIR);
        Build.set(at(9, G + 1, -1), Material.AIR);
    }
}
