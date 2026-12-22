package de.einfachgame.kiezstory.map.structures;

import de.einfachgame.kiezstory.map.District;
import de.einfachgame.kiezstory.map.build.BlockBuffer;
import de.einfachgame.kiezstory.map.build.BuildContext;
import de.einfachgame.kiezstory.map.build.Palette;
import de.einfachgame.kiezstory.map.build.Shapes;

import java.util.Random;

import static de.einfachgame.kiezstory.map.build.Palette.*;
import static de.einfachgame.kiezstory.map.build.Shapes.G;
import static de.einfachgame.kiezstory.map.build.Shapes.FLOOR_Y;

/**
 * Neon-Park (Kapitel 2): vorher tote Erde mit kahlen Bäumen, danach Wiese, Kirschbäume,
 * Teich mit Licht, Bänke. Ab Stufe 4 leuchtende Wege, ab 5 ein Pavillon mit Neon-Dach.
 */
public final class ParkCell extends CellPiece {

    public ParkCell(int cx, int cz) {
        super(cx, cz, District.PARK, 20);
    }

    @Override
    public void draw(BlockBuffer buf, BuildContext ctx) {
        Shapes.reset(buf, COARSE);
        boolean ok = restored(ctx);
        Random r = ctx.rng(cx, cz, 50);
        int mx = x0 + 19, mz = z0 + 19;

        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                boolean path = Math.abs(x - mx) <= 1 || Math.abs(z - mz) <= 1
                        || Math.abs(Math.sqrt((x - mx) * (x - mx) + (z - mz) * (z - mz)) - 13) < 1.2;
                double n = ctx.h(x, 9, z, 201);
                if (path) {
                    buf.set(x, FLOOR_Y, z, ok ? of("gravel") : of("coarse_dirt"));
                    if (ok && ctx.neon() && ((x + z) % 5 == 0)) {
                        buf.set(x, FLOOR_Y, z, Palette.neonGlass("lime"));
                        buf.set(x, FLOOR_Y - 1, z, of("verdant_froglight"));
                    }
                } else if (ok) {
                    buf.set(x, FLOOR_Y, z, GRASS);
                    if (n < 0.18) buf.set(x, G, z, SHORT_GRASS);
                    else if (n < 0.22) buf.set(x, G, z, of(new String[]{"allium", "blue_orchid", "pink_tulip", "cornflower"}[(int) (n * 1000) % 4]));
                } else {
                    buf.set(x, FLOOR_Y, z, n < 0.5 ? COARSE : n < 0.7 ? of("rooted_dirt") : GRAVEL);
                    if (n > 0.95) buf.set(x, G, z, DEAD_BUSH);
                }
            }

        // Teich in der Mitte
        for (int x = mx - 5; x <= mx + 5; x++)
            for (int z = mz - 5; z <= mz + 5; z++) {
                double d = Math.sqrt((x - mx) * (x - mx) + (z - mz) * (z - mz));
                if (d > 5.3) continue;
                if (ok) {
                    buf.set(x, FLOOR_Y, z, WATER);
                    buf.set(x, FLOOR_Y - 1, z, ctx.lights() && ((x + z) & 1) == 0 ? of("sea_lantern") : of("dark_prismarine"));
                    buf.set(x, G, z, AIR);
                } else {
                    buf.set(x, FLOOR_Y, z, of("mud"));
                    buf.set(x, FLOOR_Y - 1, z, of("mud"));
                }
            }
        if (ok && ctx.holo()) {
            // Pavillon im Teich
            for (int y = G; y < G + 5; y++) {
                buf.set(mx - 2, y, mz - 2, of("dark_oak_fence"));
                buf.set(mx + 2, y, mz - 2, of("dark_oak_fence"));
                buf.set(mx - 2, y, mz + 2, of("dark_oak_fence"));
                buf.set(mx + 2, y, mz + 2, of("dark_oak_fence"));
            }
            buf.fill(mx - 2, FLOOR_Y, mz - 2, mx + 2, FLOOR_Y, mz + 2, of("dark_oak_planks"));
            for (int x = mx - 3; x <= mx + 3; x++)
                for (int z = mz - 3; z <= mz + 3; z++)
                    buf.set(x, G + 5, z, Palette.neonGlass(((x + z) & 1) == 0 ? "magenta" : "purple"));
            buf.set(mx, G + 4, mz, CEIL_LIGHT);
            buf.fill(mx - 1, FLOOR_Y, mz - 5, mx + 1, FLOOR_Y, mz - 3, of("dark_oak_planks")); // Steg
        }

        // Bäume
        for (int i = 0; i < 14; i++) {
            int tx = x0 + 2 + r.nextInt(36), tz = z0 + 2 + r.nextInt(36);
            double d = Math.sqrt((tx - mx) * (tx - mx) + (tz - mz) * (tz - mz));
            if (d < 7 || Math.abs(d - 13) < 2.5 || Math.abs(tx - mx) <= 2 || Math.abs(tz - mz) <= 2) continue;
            Shapes.tree(buf, ctx, tx, G, tz, ok);
        }
        // Bänke und Laternen am Rundweg
        for (int a = 0; a < 8; a++) {
            double ang = a * Math.PI / 4 + Math.PI / 8;
            int bx = mx + (int) Math.round(Math.cos(ang) * 15), bz = mz + (int) Math.round(Math.sin(ang) * 15);
            if (ok && ctx.stage >= 3) buf.set(bx, G, bz, of("dark_oak_slab[type=bottom,waterlogged=false]"));
            int lx = mx + (int) Math.round(Math.cos(ang) * 11), lz = mz + (int) Math.round(Math.sin(ang) * 11);
            if (ok && ctx.lights()) {
                buf.set(lx, G, lz, of("polished_blackstone_wall[up=true]"));
                buf.set(lx, G + 1, lz, of("polished_blackstone_wall[up=true]"));
                buf.set(lx, G + 2, lz, ctx.neon() ? PINK_LIGHT : of("lantern[hanging=false,waterlogged=false]"));
            }
        }
        if (ok && ctx.neon()) {
            Shapes.sign(buf, mx + 2, G + 1, z0 + 1, "north", "lime", "NEON-PARK", "Bitte Rasen", "nicht hacken", "");
            buf.set(mx + 2, G + 1, z0 + 2, of("polished_blackstone"));
            buf.set(mx + 2, G, z0 + 2, of("polished_blackstone"));
        }
    }
}
