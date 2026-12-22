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
 * Tankstelle (Kapitel 3): großes Dach über drei Zapfsäulen-Inseln, Shop, Preis-Mast, Waschanlage.
 * Vorher eingestürzt mit Wracks. Danach neon-beleuchtet, ab Stufe 5 mit E-Ladesäulen.
 */
public final class GasStationCell extends CellPiece {

    public GasStationCell(int cx, int cz) {
        super(cx, cz, District.TANKSTELLE, 24);
    }

    @Override
    public void draw(BlockBuffer buf, BuildContext ctx) {
        Shapes.reset(buf, ASPHALT);
        boolean ok = restored(ctx);
        // Hofbelag
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                BlockData b = ASPHALT;
                if (!ok) {
                    double n = ctx.h(x, 5, z, 161);
                    b = n < 0.15 ? CRACK : n < 0.25 ? GRAVEL : n < 0.3 ? COARSE : ASPHALT_OLD;
                } else if (ctx.cleanRoads() && (z == z0 + 6 || z == z0 + 23) && (x % 4 < 2)) b = MARK_WHITE;
                buf.set(x, FLOOR_Y, z, b);
            }

        canopy(buf, ctx, ok);
        shop(buf, ctx, ok);
        pylon(buf, ctx, ok);
        carWash(buf, ctx, ok);

        if (!ok) {
            Shapes.wreck(buf, ctx, x0 + 10, z0 + 14, true);
            Shapes.wreck(buf, ctx, x0 + 22, z0 + 11, true);
            Shapes.wreck(buf, ctx, x0 + 33, z0 + 4, false);
            Shapes.rubble(buf, ctx, x0 + 3, z0 + 36, 2);
        } else if (ctx.stage >= 3) {
            Shapes.car(buf, ctx, x0 + 10, z0 + 16, true);
            if (ctx.stage >= 4) Shapes.car(buf, ctx, x0 + 22, z0 + 11, true);
        }
    }

    private void canopy(BlockBuffer buf, BuildContext ctx, boolean ok) {
        int ax = x0 + 5, bx = x0 + 30, az = z0 + 8, bz = z0 + 21, y = G + 6;
        // Pfeiler
        int[][] pillars = {{ax + 1, az + 1}, {bx - 1, az + 1}, {ax + 1, bz - 1}, {bx - 1, bz - 1}, {(ax + bx) / 2, az + 1}, {(ax + bx) / 2, bz - 1}};
        for (int[] p : pillars) {
            int top = ok ? y : (ctx.h(p[0], 0, p[1], 162) < 0.5 ? G + 2 : y);
            for (int yy = G; yy < top; yy++) buf.set(p[0], yy, p[1], ok ? of("white_concrete") : of("light_gray_concrete"));
        }
        // Dach
        for (int x = ax; x <= bx; x++)
            for (int z = az; z <= bz; z++) {
                if (!ok && x > (ax + bx) / 2 + 1) continue; // halbes Dach eingestürzt
                boolean edge = x == ax || x == bx || z == az || z == bz;
                BlockData b = edge ? (ok ? Palette.neon(ctx.neon() ? "magenta" : "red") : of("red_terracotta")) : of("white_concrete");
                buf.set(x, y, z, b);
                if (ok && ctx.lights() && !edge && (x - ax) % 3 == 1 && (z - az) % 3 == 1) buf.set(x, y, z, CEIL_LIGHT);
                if (ok && ctx.neon() && edge && ((x + z) & 1) == 0) {
                    int ox = x == ax ? -1 : x == bx ? 1 : 0, oz = z == az ? -1 : z == bz ? 1 : 0;
                    buf.setIfAir(x + ox, y, z + oz, LIGHT15);
                }
            }
        if (!ok) {
            // heruntergefallenes Dachstück schräg am Boden
            for (int i = 0; i < 10; i++)
                for (int z = az; z <= bz; z += 1)
                    buf.set((ax + bx) / 2 + 3 + i, G + Math.max(0, 4 - i / 2), z, i == 0 ? of("red_terracotta") : of("white_concrete"));
        }
        // Zapfsäulen-Inseln
        for (int i = 0; i < 3; i++) {
            int px = ax + 5 + i * 8, pz = (az + bz) / 2;
            buf.fill(px - 1, G, pz - 2, px + 1, G, pz + 2, of("smooth_stone_slab[type=bottom,waterlogged=false]"));
            if (ok) {
                for (int k = -1; k <= 1; k += 2) {
                    buf.set(px, G, pz + k, of("iron_block"));
                    buf.set(px, G + 1, pz + k, ctx.neon() ? Palette.neonGlass(i == 1 ? "lime" : "cyan") : of("white_concrete"));
                    buf.set(px, G + 2, pz + k, of("smooth_quartz_slab[type=bottom,waterlogged=false]"));
                }
                buf.set(px - 1, G + 1, pz - 1, CHAIN);
                if (ctx.holo() && i == 2) {
                    // E-Ladesäule
                    buf.set(px + 1, G + 1, pz + 2, of("light_blue_concrete"));
                    buf.set(px + 1, G + 2, pz + 2, of("sea_lantern"));
                }
            } else {
                buf.set(px, G, pz, of("iron_trapdoor[facing=north,half=bottom,open=true,powered=false,waterlogged=false]"));
            }
        }
    }

    private void shop(BlockBuffer buf, BuildContext ctx, boolean ok) {
        int ax = x0 + 6, bx = x0 + 21, az = z0 + 26, bz = z0 + 36;
        buf.walls(ax, G, az, bx, G + 4, bz, ok ? of("white_concrete") : of("light_gray_terracotta"));
        // Glasfront
        for (int x = ax + 1; x < bx; x++)
            for (int y = G; y <= G + 3; y++) {
                BlockData g = ok ? GLASS_CLEAR : (ctx.h(x, y, az, 163) < 0.5 ? AIR : of("gray_stained_glass_pane"));
                buf.set(x, y, az, g);
            }
        buf.fill(ax, G + 5, az, bx, G + 5, bz, ok ? of("gray_concrete") : ROOF_OLD);
        buf.set(ax + 7, G, az, AIR);
        buf.set(ax + 7, G + 1, az, AIR);
        // Regale innen
        for (int x = ax + 2; x < bx - 1; x += 3)
            for (int z = az + 3; z < bz - 1; z++)
                buf.set(x, G, z, ok ? of("bookshelf") : of("oak_slab[type=bottom,waterlogged=false]"));
        if (ok && ctx.lights()) {
            for (int x = ax + 2; x < bx; x += 3) buf.set(x, G + 4, az + 5, CEIL_LIGHT);
        }
        if (ok && ctx.neon()) {
            for (int x = ax; x <= bx; x++) Shapes.neon(buf, x, G + 4, az, (x & 1) == 0 ? "magenta" : "cyan", 0, -1);
            Shapes.sign(buf, ax + 3, G + 3, az - 1, "north", "magenta", "SHOP", "Snacks", "Energy", "24/7");
        }
        if (!ok) Shapes.graffiti(buf, ctx, ax, G, bz, false, 10);
    }

    private void pylon(BlockBuffer buf, BuildContext ctx, boolean ok) {
        int px = x0 + 35, pz = z0 + 3;
        int h = ok ? 12 : 5;
        for (int y = G; y < G + h; y++) buf.set(px, y, pz, of("polished_blackstone"));
        if (!ok) return;
        buf.fill(px - 2, G + 7, pz, px + 2, G + 11, pz, ctx.neon() ? of("black_concrete") : of("white_concrete"));
        if (ctx.neon()) {
            buf.walls(px - 2, G + 7, pz, px + 2, G + 11, pz, Palette.neon("magenta"));
            buf.set(px - 1, G + 10, pz, Palette.neon("lime"));
            buf.set(px + 1, G + 10, pz, Palette.neon("lime"));
            buf.set(px, G + 9, pz, Palette.neon("cyan"));
            buf.set(px, G + 8, pz, Palette.neon("cyan"));
            for (int x = px - 2; x <= px + 2; x++)
                for (int y = G + 7; y <= G + 11; y++) {
                    buf.setIfAir(x, y, pz + 1, LIGHT15);
                    buf.setIfAir(x, y, pz - 1, LIGHT15);
                }
        }
        Shapes.sign(buf, px, G + 6, pz + 1, "south", "lime", "SUPER 1,79", "DIESEL 1,59", "STROM 0,39", "");
    }

    private void carWash(BlockBuffer buf, BuildContext ctx, boolean ok) {
        int ax = x0 + 26, bx = x0 + 37, az = z0 + 26, bz = z0 + 37;
        for (int z = az; z <= bz; z++) {
            for (int y = G; y <= G + 5; y++) {
                buf.set(ax, y, z, ok ? of("light_blue_concrete") : of("light_blue_terracotta"));
                buf.set(bx, y, z, ok ? of("light_blue_concrete") : of("light_blue_terracotta"));
            }
        }
        if (ok) {
            buf.fill(ax, G + 6, az, bx, G + 6, bz, of("white_concrete"));
            for (int z = az + 2; z < bz; z += 3) {
                buf.set(ax + 1, G + 2, z, of("blue_wool"));
                buf.set(bx - 1, G + 2, z, of("blue_wool"));
            }
            if (ctx.neon()) {
                for (int x = ax; x <= bx; x++) Shapes.neon(buf, x, G + 6, az, "cyan", 0, -1);
                Shapes.sign(buf, (ax + bx) / 2, G + 5, az - 1, "north", "cyan", "WASCHSTRASSE", "Neon-Glanz", "", "");
            }
        } else {
            for (int x = ax; x <= bx; x += 3) buf.set(x, G + 6, az + 4, of("white_concrete"));
            buf.set(ax + 3, G, az + 5, COBWEB);
        }
    }
}
