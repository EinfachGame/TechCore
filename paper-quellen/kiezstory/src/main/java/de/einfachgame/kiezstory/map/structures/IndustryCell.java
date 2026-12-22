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
 * Industriegebiet (Kapitel 2): Fabrikhallen mit Sägezahndach und Schornstein,
 * Tanklager mit Rohren, Container-Hof mit Portalkran.
 * Vorher: rostig, kaputt, kein Rauch. Danach: frisch, Rauch, Licht, Warnstreifen.
 */
public final class IndustryCell extends CellPiece {

    private final int variant;

    public IndustryCell(int cx, int cz, int variant) {
        super(cx, cz, District.INDUSTRIE, 45);
        this.variant = variant % 3;
    }

    @Override
    public void draw(BlockBuffer buf, BuildContext ctx) {
        Shapes.reset(buf, of("andesite"));
        boolean ok = restored(ctx);
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                double n = ctx.h(x, 3, z, 131);
                buf.set(x, FLOOR_Y, z, ok ? (n < 0.1 ? of("gray_concrete") : of("stone"))
                        : (n < 0.2 ? GRAVEL : n < 0.3 ? COARSE : n < 0.35 ? of("coal_block") : of("andesite")));
            }
        switch (variant) {
            case 0 -> factory(buf, ctx, ok);
            case 1 -> tankFarm(buf, ctx, ok);
            default -> containerYard(buf, ctx, ok);
        }
        fence(buf, ctx, ok);
    }

    /** Fabrikhalle mit Sägezahndach + Schornstein. */
    private void factory(BlockBuffer buf, BuildContext ctx, boolean ok) {
        int hx = x0 + 3, hz = z0 + 4, w = 30, d = 22, h = 10;
        BlockData wall = ok ? BRICK : of("cracked_stone_bricks");
        BlockData roof = ok ? COPPER_NEW : COPPER_OLD;
        buf.walls(hx, G, hz, hx + w - 1, G + h - 1, hz + d - 1, wall);
        // Fensterbänder
        for (int x = hx + 2; x < hx + w - 2; x++) {
            if ((x - hx) % 4 == 0) continue;
            for (int y = G + 4; y <= G + 6; y++) {
                BlockData g = ok ? (ctx.lights() ? of("yellow_stained_glass") : GLASS_CLEAR)
                        : (ctx.h(x, y, hz, 132) < 0.4 ? AIR : GLASS_DEAD);
                buf.set(x, y, hz, g);
                buf.set(x, y, hz + d - 1, g);
            }
        }
        // Sägezahndach (Stufen in Z-Richtung)
        for (int row = 0; row < d; row += 4) {
            for (int x = hx; x < hx + w; x++) {
                for (int k = 0; k < 4 && row + k < d; k++) {
                    int z = hz + row + k;
                    int y = G + h + k;
                    if (!ok && ctx.h(x, y, z, 133) < 0.18) continue; // Löcher
                    buf.set(x, y, z, roof);
                    if (k == 3) {
                        // senkrechte Glasfläche des Sägezahns
                        for (int yy = G + h; yy < y; yy++)
                            buf.set(x, yy, z + 1 < hz + d ? z + 1 : z, ok ? GLASS_CLEAR : GLASS_DEAD);
                    }
                }
            }
        }
        // Hallenboden + Licht
        for (int x = hx + 1; x < hx + w - 1; x++)
            for (int z = hz + 1; z < hz + d - 1; z++) {
                buf.set(x, FLOOR_Y, z, ok ? of("polished_andesite") : of("cracked_stone_bricks"));
                if (ok && ctx.lights() && (x - hx) % 5 == 2 && (z - hz) % 5 == 2) buf.set(x, G + h - 1, z, CEIL_LIGHT);
            }
        // Maschinen in der Halle
        for (int i = 0; i < 4; i++) {
            int mx = hx + 4 + i * 6, mz = hz + 8;
            buf.fill(mx, G, mz, mx + 2, G + 2, mz + 3, ok ? of("iron_block") : of("raw_iron_block"));
            buf.set(mx + 1, G + 3, mz + 1, ok ? of("blast_furnace[facing=north,lit=true]") : of("blast_furnace[facing=north,lit=false]"));
        }
        // Rolltor
        for (int x = hx + 12; x < hx + 18; x++)
            for (int y = G; y < G + 6; y++)
                buf.set(x, y, hz, ok ? (y == G + 5 ? of("yellow_concrete") : AIR) : of("iron_bars"));
        if (ok) {
            for (int x = hx + 11; x < hx + 19; x++) {
                buf.set(x, FLOOR_Y, hz - 1, ((x & 1) == 0) ? HAZARD_Y : HAZARD_B);
                buf.set(x, FLOOR_Y, hz - 2, ((x & 1) == 1) ? HAZARD_Y : HAZARD_B);
            }
        }
        // Schornstein
        chimney(buf, ctx, hx + w - 5, hz + d - 5, ok, ok ? 32 : 18);
        if (ok && ctx.neon()) {
            for (int x = hx + 2; x < hx + 11; x++) Shapes.neon(buf, x, G + 8, hz - 0, "orange", 0, -1);
            Shapes.sign(buf, hx + 6, G + 7, hz - 1, "north", "orange", "TECHCORE", "Werk 1", "", "");
        }
        Shapes.billboard(buf, ctx, hx + 19, G + 3, hz - 1, 8, 4, false, -1, "lime");
    }

    private void chimney(BlockBuffer buf, BuildContext ctx, int x, int z, boolean ok, int h) {
        for (int y = G; y < G + h; y++) {
            for (int dx = 0; dx < 3; dx++)
                for (int dz = 0; dz < 3; dz++) {
                    if (dx == 1 && dz == 1) continue;
                    BlockData b = ((y - G) % 8 < 2 && ok) ? of("red_concrete") : BRICK;
                    if (!ok && y > G + h - 4 && ctx.h(x + dx, y, z + dz, 134) < 0.5) continue;
                    buf.set(x + dx, y, z + dz, b);
                }
        }
        if (ok) {
            buf.set(x + 1, G + h - 2, z + 1, HAY);
            buf.set(x + 1, G + h - 1, z + 1, CAMPFIRE);
            if (ctx.stage >= 4) {
                buf.set(x, G + h, z, of("red_stained_glass"));
                buf.setIfAir(x, G + h + 1, z, LIGHT12);
            }
        }
    }

    /** Tanklager mit Rohrleitungen. */
    private void tankFarm(BlockBuffer buf, BuildContext ctx, boolean ok) {
        BlockData shell = ok ? of("white_concrete") : of("light_gray_terracotta");
        BlockData band = ok ? Palette.neon(ctx.neon() ? "cyan" : "gray") : of("brown_terracotta");
        int[][] pos = {{x0 + 9, z0 + 10}, {x0 + 28, z0 + 10}, {x0 + 9, z0 + 29}};
        for (int[] p : pos) {
            Shapes.cylinder(buf, p[0], p[1], 6, G, G + 12, shell, true);
            Shapes.cylinder(buf, p[0], p[1], 6, G + 13, G + 13, ok ? of("light_gray_concrete") : of("gray_concrete_powder"), false);
            Shapes.cylinder(buf, p[0], p[1], 6, G + 6, G + 6, band, true);
            if (!ok) {
                // aufgerissen
                for (int y = G + 8; y <= G + 13; y++) buf.set(p[0] + 6, y, p[1], AIR);
                for (int y = G + 9; y <= G + 13; y++) buf.set(p[0] + 6, y, p[1] + 1, AIR);
            } else if (ctx.lights()) {
                buf.set(p[0], G + 14, p[1], of("red_stained_glass"));
                buf.setIfAir(p[0], G + 15, p[1], LIGHT12);
            }
            // Treppe außen
            for (int i = 0; i < 12; i++) buf.set(p[0] - 7, G + i, p[1] - 3 + (i % 6), of("iron_bars"));
        }
        // Rohrbrücke
        BlockData pipe = ok ? COPPER_GRATE : COPPER_GRATE_OLD;
        for (int x = x0 + 15; x <= x0 + 22; x++) {
            buf.set(x, G + 5, z0 + 10, pipe);
            buf.set(x, G + 5, z0 + 11, pipe);
        }
        for (int z = z0 + 16; z <= z0 + 23; z++) {
            buf.set(x0 + 9, G + 5, z, pipe);
            buf.set(x0 + 10, G + 5, z, pipe);
        }
        for (int z = z0 + 10; z <= z0 + 36; z++) buf.set(x0 + 36, G + 3, z, pipe);
        for (int y = G; y < G + 5; y += 1) {
            buf.set(x0 + 18, y, z0 + 10, IRON_BARS);
            buf.set(x0 + 9, y, z0 + 20, IRON_BARS);
        }
        // Pumpenhaus
        int px = x0 + 24, pz = z0 + 24;
        buf.walls(px, G, pz, px + 10, G + 5, pz + 10, ok ? of("gray_concrete") : of("cracked_stone_bricks"));
        buf.fill(px, G + 6, pz, px + 10, G + 6, pz + 10, ok ? COPPER_NEW : COPPER_OLD);
        buf.set(px + 5, G, pz, AIR);
        buf.set(px + 5, G + 1, pz, AIR);
        if (ok && ctx.lights()) buf.set(px + 5, G + 5, pz + 5, CEIL_LIGHT);
        if (ok && ctx.neon()) Shapes.sign(buf, px + 4, G + 2, pz - 1, "north", "cyan", "TANKLAGER", "Gefahr!", "", "");
        if (!ok) {
            Shapes.rubble(buf, ctx, x0 + 30, z0 + 33, 2);
            Shapes.wreck(buf, ctx, x0 + 20, z0 + 3, true);
        }
    }

    /** Container-Hof mit Portalkran. */
    private void containerYard(BlockBuffer buf, BuildContext ctx, boolean ok) {
        String[] cols = {"red", "blue", "green", "orange", "cyan", "gray", "white", "purple"};
        Random r = ctx.rng(cx, cz, 30);
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 4; col++) {
                int bx = x0 + 3 + col * 9, bz = z0 + 4 + row * 8;
                int stack = 1 + r.nextInt(3);
                if (!ok) stack = Math.max(1, stack - 1);
                for (int s = 0; s < stack; s++) {
                    String c = cols[r.nextInt(cols.length)];
                    BlockData side = ok ? of(c + "_concrete") : of(c + "_terracotta");
                    int y = G + s * 3;
                    buf.fill(bx, y, bz, bx + 6, y + 2, bz + 2, side);
                    // Rillen
                    for (int x = bx; x <= bx + 6; x += 2) buf.set(x, y + 1, bz - 0, ok ? of(c + "_terracotta") : side);
                }
                if (!ok && r.nextDouble() < 0.3) buf.set(bx + 3, G, bz + 3, COBWEB);
            }
        }
        // Portalkran über dem Hof
        BlockData steel = ok ? of("yellow_concrete") : of("brown_terracotta");
        int gy = G + 13;
        for (int y = G; y < gy; y++) {
            buf.set(x0 + 1, y, z0 + 2, steel);
            buf.set(x0 + 38, y, z0 + 2, steel);
            buf.set(x0 + 1, y, z0 + 37, steel);
            buf.set(x0 + 38, y, z0 + 37, steel);
        }
        int bridgeZ = z0 + 2 + (ok ? (ctx.stage * 5) % 30 : 12);
        for (int x = x0 + 1; x <= x0 + 38; x++) {
            buf.set(x, gy, z0 + 2, steel);
            buf.set(x, gy, z0 + 37, steel);
            buf.set(x, gy, bridgeZ, steel);
        }
        for (int z = z0 + 2; z <= z0 + 37; z++) {
            buf.set(x0 + 1, gy, z, steel);
            buf.set(x0 + 38, gy, z, steel);
        }
        buf.fill(x0 + 18, gy - 2, bridgeZ, x0 + 20, gy - 1, bridgeZ, ok ? GLASS_CLEAR : GLASS_DEAD);
        for (int y = gy - 3; y > G + 9; y--) buf.set(x0 + 19, y, bridgeZ, CHAIN);
        if (ok && ctx.lights()) {
            buf.set(x0 + 1, gy + 1, z0 + 2, of("red_stained_glass"));
            buf.setIfAir(x0 + 1, gy + 2, z0 + 2, LIGHT12);
            buf.set(x0 + 38, gy + 1, z0 + 37, of("red_stained_glass"));
            buf.setIfAir(x0 + 38, gy + 2, z0 + 37, LIGHT12);
            for (int x = x0 + 4; x <= x0 + 36; x += 8) buf.set(x, gy - 1, bridgeZ, CEIL_LIGHT);
        }
    }

    /** Zaun ums Gelände mit Tor. */
    private void fence(BlockBuffer buf, BuildContext ctx, boolean ok) {
        for (int x = x0; x <= x1; x++) {
            if (x > x0 + 16 && x < x0 + 23) continue; // Tor Nord
            if (ok || ctx.h(x, 0, z0, 141) < 0.7) buf.setIfAir(x, G, z0, BARS_X);
            if (ok || ctx.h(x, 0, z1, 141) < 0.7) buf.setIfAir(x, G, z1, BARS_X);
        }
        for (int z = z0; z <= z1; z++) {
            if (ok || ctx.h(x0, 0, z, 142) < 0.7) buf.setIfAir(x0, G, z, BARS_Z);
            if (ok || ctx.h(x1, 0, z, 142) < 0.7) buf.setIfAir(x1, G, z, BARS_Z);
        }
        if (ok && ctx.neon()) {
            for (int x = x0 + 17; x <= x0 + 22; x++) Shapes.neon(buf, x, G + 4, z0, "orange", 0, -1);
            for (int y = G; y < G + 4; y++) {
                buf.set(x0 + 16, y, z0, of("polished_blackstone"));
                buf.set(x0 + 23, y, z0, of("polished_blackstone"));
            }
        }
    }
}
