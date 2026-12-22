package de.einfachgame.kiezstory.map.structures;

import de.einfachgame.kiezstory.map.District;
import de.einfachgame.kiezstory.map.build.BlockBuffer;
import de.einfachgame.kiezstory.map.build.BuildContext;
import de.einfachgame.kiezstory.map.build.Palette;
import de.einfachgame.kiezstory.map.build.Shapes;
import org.bukkit.block.data.BlockData;

import static de.einfachgame.kiezstory.map.build.Palette.*;
import static de.einfachgame.kiezstory.map.build.Shapes.G;
import static de.einfachgame.kiezstory.map.build.Shapes.FLOOR_Y;

/**
 * Gaskraftwerk (Kapitel 4): Turbinenhalle mit Schloten, Kühltürme mit Dampf,
 * Kugelgastanks und Umspannwerk. Vorher dunkel und kaputt.
 */
public final class PowerPlantCell extends CellPiece {

    private final int variant;

    public PowerPlantCell(int cx, int cz, int variant) {
        super(cx, cz, District.KRAFTWERK, 58);
        this.variant = variant % 4;
    }

    @Override
    public void draw(BlockBuffer buf, BuildContext ctx) {
        Shapes.reset(buf, of("stone"));
        boolean ok = restored(ctx);
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                double n = ctx.h(x, 6, z, 171);
                buf.set(x, FLOOR_Y, z, ok ? ((x + z) % 7 == 0 ? of("gray_concrete") : of("smooth_stone"))
                        : (n < 0.25 ? GRAVEL : n < 0.35 ? COARSE : of("andesite")));
            }
        switch (variant) {
            case 0 -> turbineHall(buf, ctx, ok);
            case 1 -> Shapes.coolingTower(buf, ctx, x0 + 20, z0 + 20, ok ? 44 : 30, 16,
                    ok ? of("light_gray_concrete") : of("gray_concrete_powder"), !ok, ok);
            case 2 -> gasSpheres(buf, ctx, ok);
            default -> {
                Shapes.coolingTower(buf, ctx, x0 + 20, z0 + 20, ok ? 38 : 24, 14,
                        ok ? of("light_gray_concrete") : of("gray_concrete_powder"), !ok, ok);
            }
        }
        if (variant == 1 || variant == 3) {
            if (ok && ctx.holo()) {
                // Warnlichter am Rand oben
                for (int a = 0; a < 4; a++) {
                    int px = x0 + 20 + (a % 2 == 0 ? (a == 0 ? 10 : -10) : 0);
                    int pz = z0 + 20 + (a % 2 == 1 ? (a == 1 ? 10 : -10) : 0);
                    buf.setIfAir(px, G + (variant == 1 ? 45 : 39), pz, of("red_stained_glass"));
                }
            }
            if (ok && ctx.neon()) Shapes.sign(buf, x0 + 20, G + 1, z0 + 2, "north", "lime", "KÜHLTURM", "Zutritt", "verboten", "");
            if (ok && ctx.neon()) buf.set(x0 + 20, G + 1, z0 + 3, of("polished_blackstone"));
        }
    }

    private void turbineHall(BlockBuffer buf, BuildContext ctx, boolean ok) {
        int ax = x0 + 3, bx = x0 + 34, az = z0 + 10, bz = z0 + 29, h = 16;
        BlockData wall = ok ? of("gray_concrete") : of("cracked_stone_bricks");
        buf.walls(ax, G, az, bx, G + h, bz, wall);
        // große Fenster
        for (int x = ax + 2; x < bx - 1; x++) {
            if ((x - ax) % 5 == 0) continue;
            for (int y = G + 4; y < G + h - 2; y++) {
                BlockData g = ok ? (ctx.lights() ? of("light_blue_stained_glass") : GLASS_CLEAR)
                        : (ctx.h(x, y, az, 172) < 0.45 ? AIR : GLASS_DEAD);
                buf.set(x, y, az, g);
                buf.set(x, y, bz, g);
            }
        }
        // Tonnendach
        for (int z = az; z <= bz; z++) {
            for (int x = ax; x <= bx; x++) {
                double t = (double) (x - ax) / (bx - ax);
                int yy = G + h + (int) Math.round(Math.sin(Math.PI * t) * 4);
                if (!ok && ctx.h(x, yy, z, 173) < 0.15) continue;
                buf.set(x, yy, z, ok ? COPPER_NEW : COPPER_OLD);
            }
        }
        // Turbinen innen
        for (int i = 0; i < 3; i++) {
            int tx = ax + 6 + i * 9, tz = az + 9;
            Shapes.cylinder(buf, tx, tz, 2.5, G, G + 3, ok ? of("iron_block") : of("raw_iron_block"), false);
            if (ok && ctx.lights()) buf.set(tx, G + 4, tz, CEIL_LIGHT);
        }
        if (ok && ctx.lights())
            for (int x = ax + 3; x < bx; x += 5)
                for (int z = az + 3; z < bz; z += 5) buf.set(x, G + h - 1, z, CEIL_LIGHT);
        // Schlote
        for (int s = 0; s < 2; s++) {
            int sx = x0 + 8 + s * 20, sz = z0 + 3;
            int sh = ok ? 52 : 22;
            for (int y = G; y < G + sh; y++) {
                boolean stripe = ok && (y - G) > sh - 10 && ((y - G) / 3) % 2 == 0;
                Shapes.cylinder(buf, sx, sz, 2, y, y, stripe ? of("red_concrete") : (ok ? of("white_concrete") : of("light_gray_terracotta")), true);
            }
            if (ok) {
                buf.set(sx, G + sh - 2, sz, HAY);
                buf.set(sx, G + sh - 1, sz, CAMPFIRE);
                buf.set(sx + 2, G + sh, sz, of("red_stained_glass"));
                buf.setIfAir(sx + 2, G + sh + 1, sz, LIGHT12);
            }
        }
        // Rohre von den Schloten zur Halle
        for (int z = z0 + 5; z < az; z++) {
            buf.set(x0 + 8, G + 6, z, ok ? COPPER_GRATE : COPPER_GRATE_OLD);
            buf.set(x0 + 28, G + 6, z, ok ? COPPER_GRATE : COPPER_GRATE_OLD);
        }
        buf.set((ax + bx) / 2, G, az, AIR);
        buf.set((ax + bx) / 2, G + 1, az, AIR);
        if (ok && ctx.neon()) {
            for (int x = ax + 6; x <= bx - 6; x++) Shapes.neon(buf, x, G + h - 1, az, "lime", 0, -1);
            Shapes.sign(buf, (ax + bx) / 2 + 2, G + 2, az - 1, "north", "lime", "GASKRAFTWERK", "Kiez-Energie", "", "");
        }
        if (!ok) Shapes.rubble(buf, ctx, x0 + 36, z0 + 35, 2);
    }

    private void gasSpheres(BlockBuffer buf, BuildContext ctx, boolean ok) {
        BlockData shell = ok ? of("white_concrete") : of("light_gray_terracotta");
        int[][] pos = {{x0 + 11, z0 + 11}, {x0 + 28, z0 + 11}};
        for (int[] p : pos) {
            // Beine
            for (int a = 0; a < 6; a++) {
                double ang = a * Math.PI / 3;
                int lx = p[0] + (int) Math.round(Math.cos(ang) * 6), lz = p[1] + (int) Math.round(Math.sin(ang) * 6);
                for (int y = G; y < G + 8; y++) buf.set(lx, y, lz, ok ? of("gray_concrete") : of("brown_terracotta"));
            }
            Shapes.sphere(buf, p[0], G + 13, p[1], 7.5, shell, null, false);
            if (ok) {
                Shapes.cylinder(buf, p[0], p[1], 7.6, G + 13, G + 13, Palette.neon(ctx.neon() ? "lime" : "gray"), true);
                buf.set(p[0], G + 21, p[1], of("red_stained_glass"));
                buf.setIfAir(p[0], G + 22, p[1], LIGHT12);
            } else {
                for (int y = G + 13; y < G + 19; y++) buf.set(p[0] + 7, y, p[1] - 1, AIR);
            }
        }
        // Umspannwerk
        for (int i = 0; i < 4; i++) {
            int tx = x0 + 5 + i * 8, tz = z0 + 28;
            buf.fill(tx, G, tz, tx + 3, G + 3, tz + 3, ok ? of("gray_concrete") : of("cracked_stone_bricks"));
            for (int k = 0; k < 3; k++) buf.set(tx + k, G + 4, tz + 1, ROD);
            for (int y = G; y < G + 10; y++) buf.set(tx + 1, y, tz + 6, ok ? IRON_BARS : (y < G + 4 ? IRON_BARS : AIR));
            if (ok) buf.set(tx + 1, G + 10, tz + 6, ROD);
            if (ok && ctx.neon()) buf.setIfAir(tx + 2, G + 4, tz + 1, LIGHT12);
        }
        for (int x = x0 + 2; x <= x0 + 37; x++) {
            buf.setIfAir(x, G, z0 + 25, BARS_X);
            buf.setIfAir(x, G, z0 + 38, BARS_X);
        }
        if (ok && ctx.neon()) {
            Shapes.sign(buf, x0 + 20, G + 1, z0 + 24, "north", "lime", "ACHTUNG", "Hochspannung", "", "");
            buf.set(x0 + 20, G, z0 + 24, of("polished_blackstone"));
        }
    }
}
