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
 * Rechenzentrum (Kapitel 5 – Netzwerk): schwarzer Würfel mit Cyan-Datenleitungen und Serverreihen,
 * daneben Funkmast, Satellitenschüsseln und Kühlaggregate. Stufe 6: Datenstrahl in den Himmel.
 */
public final class DataCenterCell extends CellPiece {

    private final int variant;

    public DataCenterCell(int cx, int cz, int variant) {
        super(cx, cz, District.RECHENZENTRUM, 62);
        this.variant = variant % 2;
    }

    @Override
    public void draw(BlockBuffer buf, BuildContext ctx) {
        Shapes.reset(buf, of("stone"));
        boolean ok = restored(ctx);
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                double n = ctx.h(x, 7, z, 181);
                buf.set(x, FLOOR_Y, z, ok ? (((x ^ z) & 7) == 0 ? of("cyan_terracotta") : of("polished_deepslate"))
                        : (n < 0.2 ? GRAVEL : n < 0.3 ? COARSE : of("cobbled_deepslate")));
            }
        if (variant == 0) dataCube(buf, ctx, ok);
        else antennaField(buf, ctx, ok);
    }

    private void dataCube(BlockBuffer buf, BuildContext ctx, boolean ok) {
        int ax = x0 + 4, bx = x0 + 35, az = z0 + 4, bz = z0 + 35, h = 18;
        BlockData wall = ok ? of("black_concrete") : of("gray_concrete");
        buf.walls(ax, G, az, bx, G + h - 1, bz, wall);
        buf.fill(ax, G + h, az, bx, G + h, bz, ok ? of("polished_blackstone") : ROOF_OLD);
        // Datenleitungen (Schaltkreis-Muster) auf der Fassade
        String c = "cyan";
        for (int y = G + 3; y < G + h; y += 5) {
            for (int x = ax; x <= bx; x++) {
                boolean on = ok ? ((x * 7 + y) % 11 != 0) : ctx.h(x, y, az, 182) < 0.3;
                if (!on) continue;
                if (ok && ctx.holo()) {
                    Shapes.neon(buf, x, y, az, c, 0, -1);
                    Shapes.neon(buf, x, y, bz, c, 0, 1);
                } else {
                    buf.set(x, y, az, ok ? Palette.neon(c) : of("cyan_terracotta"));
                    buf.set(x, y, bz, ok ? Palette.neon(c) : of("cyan_terracotta"));
                }
            }
            for (int z = az; z <= bz; z++) {
                boolean on = ok ? ((z * 5 + y) % 9 != 0) : ctx.h(ax, y, z, 183) < 0.3;
                if (!on) continue;
                if (ok && ctx.holo()) {
                    Shapes.neon(buf, ax, y, z, c, -1, 0);
                    Shapes.neon(buf, bx, y, z, c, 1, 0);
                } else {
                    buf.set(ax, y, z, ok ? Palette.neon(c) : of("cyan_terracotta"));
                    buf.set(bx, y, z, ok ? Palette.neon(c) : of("cyan_terracotta"));
                }
            }
        }
        // senkrechte Verbindungen
        for (int x = ax + 4; x < bx; x += 7)
            for (int y = G + 3; y < G + h - 2; y++)
                buf.set(x, y, az, ok ? Palette.neon(ctx.holo() ? "magenta" : "cyan") : wall);
        // Eingang
        int mx = (ax + bx) / 2;
        for (int y = G; y < G + 3; y++) for (int x = mx - 1; x <= mx + 1; x++) buf.set(x, y, az, ok ? GLASS_CLEAR : AIR);
        buf.set(mx, G, az, AIR);
        buf.set(mx, G + 1, az, AIR);
        // Serverreihen innen
        for (int row = 0; row < 6; row++) {
            int rz = az + 4 + row * 5;
            for (int x = ax + 3; x <= bx - 3; x++) {
                if (x == mx) continue;
                for (int y = G; y < G + 3; y++) {
                    BlockData rack = ok ? ((x + y) % 3 == 0 ? (ctx.holo() ? of("sea_lantern") : of("redstone_lamp"))
                            : of("polished_blackstone")) : (ctx.h(x, y, rz, 184) < 0.3 ? AIR : of("blackstone"));
                    buf.set(x, y, rz, rack);
                    buf.set(x, y, rz + 1, ok ? of("observer[facing=south,powered=false]") : rack);
                }
            }
        }
        if (ok && ctx.lights())
            for (int x = ax + 3; x < bx; x += 4)
                for (int z = az + 2; z < bz; z += 5) buf.set(x, G + h - 1, z, of("sea_lantern"));
        // Dach: Kühlung + Strahl
        if (ok) {
            for (int i = 0; i < 4; i++) {
                int ux = ax + 4 + i * 7;
                buf.fill(ux, G + h + 1, bz - 6, ux + 3, G + h + 2, bz - 3, of("iron_block"));
                buf.set(ux + 1, G + h + 3, bz - 5, of("iron_trapdoor[facing=north,half=bottom,open=false,powered=false,waterlogged=false]"));
            }
            if (ctx.finale()) Shapes.beacon(buf, mx, G + h + 1, (az + bz) / 2, "cyan");
            if (ctx.holo()) Shapes.sign(buf, mx + 3, G + 3, az - 1, "north", "cyan", "DATENKNOTEN", "Kiez-Netz", "online", "");
        } else {
            Shapes.rubble(buf, ctx, bx + 2, bz - 4, 1);
            Shapes.graffiti(buf, ctx, ax + 2, G, az, false, 12);
        }
    }

    private void antennaField(BlockBuffer buf, BuildContext ctx, boolean ok) {
        // Großer Funkmast (Gitter)
        int mx = x0 + 10, mz = z0 + 10;
        int h = ok ? 55 : 18;
        for (int y = 0; y < h; y++) {
            int in = y / 18;
            for (int[] c : new int[][]{{-3 + in, -3 + in}, {3 - in, -3 + in}, {-3 + in, 3 - in}, {3 - in, 3 - in}}) {
                buf.set(mx + c[0], G + y, mz + c[1], (y % 6 == 0 && ok) ? of("red_concrete") : of("white_concrete"));
            }
            if (y % 5 == 0) {
                int r = 3 - in;
                for (int i = -r; i <= r; i++) {
                    buf.set(mx + i, G + y, mz - r, BARS_X);
                    buf.set(mx + i, G + y, mz + r, BARS_X);
                    buf.set(mx - r, G + y, mz + i, BARS_Z);
                    buf.set(mx + r, G + y, mz + i, BARS_Z);
                }
            }
        }
        if (ok) {
            Shapes.antenna(buf, mx, G + h, mz, 6);
            if (ctx.lights()) {
                for (int y = G + 12; y < G + h; y += 12) buf.setIfAir(mx + 4, y, mz, LIGHT12);
            }
            if (ctx.holo()) {
                for (int y = G + 10; y < G + h; y += 10) {
                    buf.set(mx - 3 + (y - G) / 18, y, mz, Palette.neon("magenta"));
                }
            }
        }
        // Satellitenschüssel-Feld
        for (int i = 0; i < 6; i++) {
            int dx = x0 + 22 + (i % 3) * 6, dz = z0 + 6 + (i / 3) * 8;
            if (ok) {
                bigDish(buf, dx, dz);
            } else if (i % 2 == 0) {
                buf.set(dx, G, dz, ROD);
            }
        }
        // Kühlaggregate
        for (int i = 0; i < 4; i++) {
            int ux = x0 + 4 + i * 9, uz = z0 + 28;
            buf.fill(ux, G, uz, ux + 6, G + 2, uz + 6, ok ? of("light_gray_concrete") : of("gray_concrete_powder"));
            buf.fill(ux + 1, G + 3, uz + 1, ux + 5, G + 3, uz + 5, ok ? of("iron_trapdoor[facing=north,half=bottom,open=false,powered=false,waterlogged=false]") : AIR);
            if (ok && ctx.holo()) {
                buf.set(ux + 3, G + 1, uz - 1, of("cyan_stained_glass"));
                buf.setIfAir(ux + 3, G + 1, uz - 2, LIGHT12);
            }
        }
    }

    private void bigDish(BlockBuffer buf, int x, int z) {
        buf.set(x, G, z, of("polished_blackstone"));
        buf.set(x, G + 1, z, of("polished_blackstone_wall[up=true]"));
        buf.fill(x - 1, G + 2, z - 1, x + 1, G + 2, z + 1, of("smooth_quartz_slab[type=bottom,waterlogged=false]"));
        buf.set(x, G + 2, z, of("smooth_quartz"));
        buf.set(x - 2, G + 3, z, of("smooth_quartz_slab[type=bottom,waterlogged=false]"));
        buf.set(x + 2, G + 3, z, of("smooth_quartz_slab[type=bottom,waterlogged=false]"));
        buf.set(x, G + 3, z - 2, of("smooth_quartz_slab[type=bottom,waterlogged=false]"));
        buf.set(x, G + 3, z + 2, of("smooth_quartz_slab[type=bottom,waterlogged=false]"));
        buf.set(x, G + 3, z, ROD);
    }
}
