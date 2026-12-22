package de.einfachgame.kiezstory.map.structures;

import de.einfachgame.kiezstory.map.District;
import de.einfachgame.kiezstory.map.build.BlockBuffer;
import de.einfachgame.kiezstory.map.build.BuildContext;
import de.einfachgame.kiezstory.map.build.Palette;
import de.einfachgame.kiezstory.map.build.Shapes;
import org.bukkit.block.data.BlockData;

import java.util.Random;

import static de.einfachgame.kiezstory.map.build.Palette.*;
import static de.einfachgame.kiezstory.map.build.Shapes.G;
import static de.einfachgame.kiezstory.map.build.Shapes.FLOOR_Y;

/**
 * Neon-Markt (Kapitel 4): Gassen-Kreuz mit Marktständen, ringsum schmale Ladenhäuser mit Schildern,
 * über den Gassen hängen Lichterketten. Vorher verlassen und eingefallen.
 *
 * Aufteilung: Gassen bei x/z = 16..22, Ladenhäuser in den vier Ecken (je drei nebeneinander).
 */
public final class MarketCell extends CellPiece {

    private static final String[] SHOPS = {"RAMEN", "CHIPS", "MODS", "IMPLANTE", "KEBAB", "ARCADE",
            "REPARATUR", "BOBA", "DROHNEN", "SUSHI", "SPIELE", "KABEL"};
    private static final String[] WALLS = {"pink_terracotta", "cyan_terracotta", "purple_terracotta",
            "gray_concrete", "white_terracotta", "light_blue_terracotta"};

    public MarketCell(int cx, int cz) {
        super(cx, cz, District.MARKT, 30);
    }

    @Override
    public void draw(BlockBuffer buf, BuildContext ctx) {
        Shapes.reset(buf, of("andesite"));
        boolean ok = restored(ctx);
        Random r = ctx.rng(cx, cz, 40);

        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                boolean alley = (x >= x0 + 16 && x <= x0 + 22) || (z >= z0 + 16 && z <= z0 + 22);
                BlockData b;
                if (ok) b = alley ? (((x + z) & 1) == 0 ? of("polished_blackstone_bricks") : of("polished_blackstone"))
                        : of("stone_bricks");
                else b = ctx.h(x, 8, z, 191) < 0.3 ? GRAVEL : of("cracked_polished_blackstone_bricks");
                buf.set(x, FLOOR_Y, z, b);
            }

        // Ladenhäuser: oben schauen sie nach Süden, unten nach Norden in die Gasse
        for (int q = 0; q < 4; q++) {
            int qx = x0 + (q % 2) * 23;
            boolean top = q < 2;
            int hz = top ? z0 + 2 : z0 + 25;
            for (int i = 0; i < 3; i++) {
                shophouse(buf, ctx, qx + 1 + i * 5, hz, top, ok, r, q * 3 + i);
            }
        }

        // Marktstände
        int[] xs = {x0 + 1, x0 + 5, x0 + 9, x0 + 25, x0 + 29, x0 + 33};
        for (int i = 0; i < xs.length; i++) stall(buf, ctx, xs[i], z0 + 17, true, ok, NEON_COLORS[r.nextInt(NEON_COLORS.length)]);
        int[] zs = {z0 + 1, z0 + 5, z0 + 9, z0 + 25, z0 + 29, z0 + 33};
        for (int i = 0; i < zs.length; i++) stall(buf, ctx, x0 + 17, zs[i], false, ok, NEON_COLORS[r.nextInt(NEON_COLORS.length)]);

        // Lichterketten
        if (ok && ctx.lights()) {
            BlockData chainX = of("iron_chain[axis=x,waterlogged=false]");
            BlockData chainZ = of("iron_chain[axis=z,waterlogged=false]");
            for (int i = 0; i < 40; i++) {
                int y = G + 8 - (int) Math.round(Math.abs(Math.sin(i / 39.0 * Math.PI * 3)));
                buf.set(x0 + i, y, z0 + 19, chainX);
                buf.set(x0 + 19, y, z0 + i, chainZ);
                if (i % 3 == 0) {
                    BlockData lamp = ctx.neon() ? ((i / 3) % 2 == 0 ? PINK_LIGHT : CEIL_LIGHT) : of("lantern[hanging=true,waterlogged=false]");
                    buf.set(x0 + i, y - 1, z0 + 19, lamp);
                    if (i != 18) buf.set(x0 + 19, y - 1, z0 + i, lamp);
                }
            }
        }

        // Torbogen am Nordeingang
        if (ok) {
            for (int y = G; y < G + 9; y++) {
                buf.set(x0 + 16, y, z0, of("red_concrete"));
                buf.set(x0 + 22, y, z0, of("red_concrete"));
            }
            for (int x = x0 + 15; x <= x0 + 23; x++) {
                if (ctx.neon()) Shapes.neon(buf, x, G + 9, z0, "red", 0, -1);
                else buf.set(x, G + 9, z0, of("red_concrete"));
                buf.set(x, G + 10, z0, of("dark_oak_slab[type=bottom,waterlogged=false]"));
            }
            Shapes.sign(buf, x0 + 19, G + 8, z0 + 1, "south", "red", "", "NEON-MARKT", "", "");
            buf.set(x0 + 19, G + 8, z0, of("red_concrete"));
        } else {
            Shapes.rubble(buf, ctx, x0 + 19, z0 + 19, 2);
        }
    }

    /** Schmales Ladenhaus, 5 breit, 12 tief. */
    private void shophouse(BlockBuffer buf, BuildContext ctx, int x, int z, boolean faceSouth, boolean ok, Random r, int idx) {
        int w = 5, d = 12;
        int floors = 2 + r.nextInt(3);
        if (ok && ctx.holo()) floors++;
        if (!ok) floors = Math.max(1, floors - 1);
        int h = floors * 4;
        int ex = x + w - 1, ez = z + d - 1;
        BlockData wall = ok ? of(WALLS[r.nextInt(WALLS.length)]) : of("cracked_stone_bricks");
        buf.walls(x, G, z, ex, G + h - 1, ez, wall);
        for (int f = 1; f < floors; f++) buf.fill(x + 1, G + f * 4, z + 1, ex - 1, G + f * 4, ez - 1, ok ? FLOOR : FLOOR_OLD);
        buf.fill(x, G + h, z, ex, G + h, ez, ok ? ROOF : ROOF_OLD);

        int fz = faceSouth ? ez : z;      // Vorderseite
        int out = faceSouth ? 1 : -1;     // Richtung Gasse
        String facing = faceSouth ? "south" : "north";

        for (int f = 0; f < floors; f++) {
            for (int k = 1; k < w - 1; k++) {
                int wx = x + k;
                BlockData glass = ok
                        ? (ctx.lights() && ctx.h(wx, f, fz, 192) < 0.4 + 0.1 * ctx.stage ? of("yellow_stained_glass_pane") : of("black_stained_glass_pane"))
                        : (ctx.h(wx, f, fz, 193) < 0.5 ? AIR : of("gray_stained_glass_pane"));
                if (f == 0) {
                    // offene Ladenfront
                    buf.set(wx, G, fz, AIR);
                    buf.set(wx, G + 1, fz, AIR);
                    buf.set(wx, G + 2, fz, ok ? glass : AIR);
                } else {
                    buf.set(wx, G + f * 4 + 1, fz, glass);
                    buf.set(wx, G + f * 4 + 2, fz, glass);
                }
            }
        }
        if (ok) {
            buf.fill(x + 1, G, z + 4, ex - 1, G, z + 4, of("spruce_slab[type=top,waterlogged=false]")); // Theke
            if (ctx.lights()) buf.set(x + 2, G + 3, z + 6, WARM_LIGHT);
        }

        String col = NEON_COLORS[idx % NEON_COLORS.length];
        if (ok && ctx.neon()) {
            for (int k = 0; k < w; k++) Shapes.neon(buf, x + k, G + 3, fz, col, 0, out);
            Shapes.sign(buf, x + 2, G + 4, fz + out, facing, col, "", SHOPS[(idx + r.nextInt(3)) % SHOPS.length], "", "");
            // Hochkant-Leuchtschild ab Stufe 5
            if (ctx.holo() && floors >= 3) {
                for (int y = G + 5; y < G + h; y++) {
                    buf.set(ex, y, fz + out, Palette.neonGlass(col));
                    buf.setIfAir(ex, y, fz + 2 * out, LIGHT15);
                }
            }
        } else if (ok) {
            Shapes.sign(buf, x + 2, G + 4, fz + out, facing, "white", "", SHOPS[(idx + r.nextInt(3)) % SHOPS.length], "", "");
        }
        if (ok && ctx.stage >= 4) Shapes.acUnit(buf, x + 1, G + h + 1, z + 1);
        if (!ok && idx % 3 == 1) Shapes.graffiti(buf, ctx, x, G, fz, false, 4);
    }

    /** Marktstand 3 x 2 mit Stoffdach. */
    private void stall(BlockBuffer buf, BuildContext ctx, int x, int z, boolean alongX, boolean ok, String color) {
        int lx = alongX ? 3 : 2, lz = alongX ? 2 : 3;
        if (!ok) {
            buf.set(x, G, z, of("oak_slab[type=bottom,waterlogged=false]"));
            buf.set(x + 1, G, z + 1, of("barrel[facing=up,open=true]"));
            if (ctx.h(x, 0, z, 194) < 0.5) buf.set(x + lx - 1, G, z, COBWEB);
            return;
        }
        for (int dx = 0; dx < lx; dx++)
            for (int dz = 0; dz < lz; dz++) {
                buf.set(x + dx, G, z + dz, of("spruce_slab[type=bottom,waterlogged=false]"));
                buf.set(x + dx, G + 3, z + dz, Palette.wool(color));
            }
        int[][] posts = {{x, z}, {x + lx - 1, z}, {x, z + lz - 1}, {x + lx - 1, z + lz - 1}};
        for (int[] p : posts) {
            buf.set(p[0], G + 1, p[1], of("spruce_fence"));
            buf.set(p[0], G + 2, p[1], of("spruce_fence"));
        }
        BlockData[] goods = {of("melon"), of("pumpkin"), of("barrel[facing=up,open=false]"), of("hay_block")};
        buf.set(x + (alongX ? 1 : 0), G + 1, z + (alongX ? 0 : 1), goods[(x + z) & 3]);
        if (ctx.lights()) buf.set(x + (alongX ? 1 : 1), G + 2, z + (alongX ? 1 : 1), of("lantern[hanging=true,waterlogged=false]"));
        if (ctx.neon()) buf.setIfAir(x + 1, G + 4, z + 1, LIGHT12);
    }
}
