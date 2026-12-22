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
 * Zentrum: großer Platz mit Brunnen und Bildschirm-Säulen.
 * Stufe 0 ausgetrocknet und voller Schutt, ab 1 Wasser und Licht, ab 4 Neon-Ring,
 * ab 5 Werbe-Säulen als leuchtende Displays.
 */
public final class PlazaCell extends CellPiece {

    private final int variant;

    public PlazaCell(int cx, int cz, int variant) {
        super(cx, cz, District.ZENTRUM, 24);
        this.variant = variant;
    }

    @Override
    public void draw(BlockBuffer buf, BuildContext ctx) {
        Shapes.reset(buf, of("andesite"));
        int mx = x0 + 19, mz = z0 + 19;
        // Boden: Muster in Ringen
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                double d = Math.sqrt((x - mx) * (x - mx) + (z - mz) * (z - mz));
                BlockData b;
                if (ctx.stage == 0) {
                    double n = ctx.h(x, 10, z, 211);
                    b = n < 0.2 ? of("cracked_stone_bricks") : n < 0.3 ? GRAVEL : n < 0.35 ? MOSS : of("stone_bricks");
                } else if (ctx.stage < 3) {
                    b = ((int) d) % 4 == 0 ? of("polished_andesite") : of("stone_bricks");
                } else {
                    b = ((int) d) % 4 == 0 ? of("polished_blackstone") : ((x + z) % 2 == 0 ? of("polished_deepslate") : of("deepslate_tiles"));
                }
                buf.set(x, FLOOR_Y, z, b);
                if (ctx.neon() && Math.abs(d - 16) < 0.6) {
                    buf.set(x, FLOOR_Y, z, Palette.neonGlass(variant % 2 == 0 ? "magenta" : "cyan"));
                    buf.set(x, FLOOR_Y - 1, z, CEIL_LIGHT);
                }
            }
        fountain(buf, ctx, mx, mz);

        // vier Bildschirm-Säulen
        int[][] cols = {{x0 + 5, z0 + 5}, {x0 + 33, z0 + 5}, {x0 + 5, z0 + 33}, {x0 + 33, z0 + 33}};
        String[] colors = {"magenta", "cyan", "purple", "lime"};
        for (int i = 0; i < 4; i++) {
            int px = cols[i][0], pz = cols[i][1];
            if (ctx.stage == 0) {
                buf.fill(px, G, pz, px + 1, G + 3 + i, pz + 1, of("cracked_stone_bricks"));
                Shapes.rubble(buf, ctx, px + 3, pz + 2, 1);
                continue;
            }
            int h = ctx.neon() ? 12 : 8;
            buf.fill(px, G, pz, px + 1, G + h, pz + 1, of("polished_blackstone"));
            if (ctx.lights()) {
                buf.set(px, G + h + 1, pz, ctx.neon() ? PINK_LIGHT : WARM_LIGHT);
                buf.set(px + 1, G + h + 1, pz + 1, ctx.neon() ? PINK_LIGHT : WARM_LIGHT);
            }
            if (ctx.neon()) {
                for (int y = G + 3; y < G + h; y++) {
                    BlockData scr = ctx.holo() ? Palette.neonGlass(colors[(i + y) % 4]) : Palette.neon(colors[i]);
                    buf.set(px, y, pz, scr);
                    buf.set(px + 1, y, pz + 1, scr);
                    buf.setIfAir(px - 1, y, pz, LIGHT15);
                    buf.setIfAir(px + 2, y, pz + 1, LIGHT15);
                }
            }
        }
        // Bänke + Bäume
        for (int a = 0; a < 4; a++) {
            int bx = mx + (a == 0 ? 9 : a == 1 ? -9 : 0), bz = mz + (a == 2 ? 9 : a == 3 ? -9 : 0);
            if (ctx.stage >= 1) {
                buf.set(bx, G, bz, of("dark_oak_slab[type=bottom,waterlogged=false]"));
                buf.set(bx + (a < 2 ? 0 : 1), G, bz + (a < 2 ? 1 : 0), of("dark_oak_slab[type=bottom,waterlogged=false]"));
            }
            int tx = mx + (a % 2 == 0 ? 12 : -12), tz = mz + (a < 2 ? 12 : -12);
            if (ctx.stage >= 2) {
                buf.set(tx, FLOOR_Y, tz, GRASS);
                Shapes.tree(buf, ctx, tx, G, tz, true);
            } else {
                Shapes.tree(buf, ctx, tx, G, tz, false);
            }
        }
        if (ctx.stage == 0) {
            Shapes.wreck(buf, ctx, x0 + 12, z0 + 26, true);
            Shapes.rubble(buf, ctx, x0 + 26, z0 + 12, 2);
        }
    }

    private void fountain(BlockBuffer buf, BuildContext ctx, int mx, int mz) {
        boolean water = ctx.stage >= 1;
        for (int x = mx - 5; x <= mx + 5; x++)
            for (int z = mz - 5; z <= mz + 5; z++) {
                double d = Math.sqrt((x - mx) * (x - mx) + (z - mz) * (z - mz));
                if (d > 5.4) continue;
                if (d > 4.5) {
                    buf.set(x, G, z, ctx.stage >= 3 ? of("polished_blackstone_bricks") : of("stone_bricks"));
                    if (ctx.stage == 0 && ctx.h(x, 0, z, 212) < 0.3) buf.set(x, G, z, AIR);
                } else {
                    buf.set(x, FLOOR_Y, z, water ? WATER : of("mud"));
                    buf.set(x, FLOOR_Y - 1, z, water && ctx.lights() && ((x + z) & 1) == 0 ? of("sea_lantern") : of("stone_bricks"));
                }
            }
        // Säule in der Mitte
        int h = ctx.stage == 0 ? 2 : 4 + Math.min(ctx.stage, 4);
        for (int y = G - 1; y < G + h; y++) buf.set(mx, y, mz, ctx.stage >= 3 ? of("polished_blackstone_bricks") : of("stone_bricks"));
        if (water) {
            buf.set(mx, G + h, mz, ctx.neon() ? Palette.neonGlass(variant % 2 == 0 ? "magenta" : "cyan") : WARM_LIGHT);
            buf.set(mx, G + h + 1, mz, WATER); // Wasser läuft herunter
        }
    }
}
