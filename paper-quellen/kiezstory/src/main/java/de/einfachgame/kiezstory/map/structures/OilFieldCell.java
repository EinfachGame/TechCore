package de.einfachgame.kiezstory.map.structures;

import de.einfachgame.kiezstory.map.District;
import de.einfachgame.kiezstory.map.build.BlockBuffer;
import de.einfachgame.kiezstory.map.build.BuildContext;
import de.einfachgame.kiezstory.map.build.Shapes;
import org.bukkit.block.data.BlockData;

import static de.einfachgame.kiezstory.map.build.Palette.*;
import static de.einfachgame.kiezstory.map.build.Shapes.G;
import static de.einfachgame.kiezstory.map.build.Shapes.FLOOR_Y;

/**
 * Ölfeld (Kapitel 3): Pferdekopfpumpen, Bohrturm, Öltanks, Pipeline, Ölpfützen.
 * Vorher umgekippt und rostig, danach gelb-schwarz lackiert mit roten Warnlichtern.
 */
public final class OilFieldCell extends CellPiece {

    private final int variant;

    public OilFieldCell(int cx, int cz, int variant) {
        super(cx, cz, District.OELFELD, 34);
        this.variant = variant;
    }

    @Override
    public void draw(BlockBuffer buf, BuildContext ctx) {
        Shapes.reset(buf, COARSE);
        boolean ok = restored(ctx);
        // Boden: Sand/Erde mit Ölflecken
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                double n = ctx.h(x, 4, z, 151);
                BlockData b = n < 0.08 ? of("black_concrete_powder") : n < 0.4 ? COARSE : n < 0.6 ? of("packed_mud") : GRAVEL;
                buf.set(x, FLOOR_Y, z, b);
            }
        // Ölpfützen
        int[][] puddles = {{x0 + 30, z0 + 8}, {x0 + 8, z0 + 30}};
        for (int[] p : puddles) {
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++)
                    if (dx * dx + dz * dz <= 5) buf.set(p[0] + dx, FLOOR_Y, p[1] + dz, of("coal_block"));
        }

        pumpjack(buf, ctx, x0 + 4, z0 + 5, ok, true);
        pumpjack(buf, ctx, x0 + 22, z0 + 26, ok, false);
        if (variant % 2 == 0) {
            derrick(buf, ctx, x0 + 26, z0 + 4, ok);
        } else {
            pumpjack(buf, ctx, x0 + 24, z0 + 6, ok, true);
        }
        // Öltanks (liegend)
        for (int i = 0; i < 3; i++) {
            int tx = x0 + 4, tz = z0 + 22 + i * 5;
            BlockData t = ok ? of("black_concrete") : of("brown_terracotta");
            buf.fill(tx, G, tz, tx + 10, G + 2, tz + 2, t);
            buf.fill(tx, G + 1, tz - 0, tx + 10, G + 1, tz, ok ? of("yellow_concrete") : t);
            if (ok) {
                buf.set(tx + 5, G + 3, tz + 1, of("iron_trapdoor[facing=north,half=bottom,open=false,powered=false,waterlogged=false]"));
            }
        }
        // Pipeline zum Rand (Richtung Tankstelle/Raffinerie)
        BlockData pipe = ok ? COPPER_GRATE : COPPER_GRATE_OLD;
        for (int x = x0 + 15; x <= x1; x++) {
            if (!ok && ctx.h(x, 0, z0 + 20, 152) < 0.15) continue;
            buf.set(x, G, z0 + 20, pipe);
            if (x % 6 == 0) buf.set(x, G, z0 + 21, of("polished_blackstone_wall[up=true]"));
        }
        if (ok && ctx.neon()) {
            Shapes.sign(buf, x0 + 20, G + 1, z0 + 19, "north", "orange", "ÖLFELD", "Rauchen", "verboten!", "");
            buf.set(x0 + 20, G, z0 + 19, of("polished_blackstone"));
        }
        if (!ok) {
            Shapes.rubble(buf, ctx, x0 + 34, z0 + 34, 2);
            Shapes.wreck(buf, ctx, x0 + 14, z0 + 34, true);
        }
    }

    /** Pferdekopfpumpe. */
    private void pumpjack(BlockBuffer buf, BuildContext ctx, int x, int z, boolean ok, boolean alongX) {
        BlockData beam = ok ? of("yellow_concrete") : of("brown_terracotta");
        BlockData base = ok ? of("gray_concrete") : of("cracked_stone_bricks");
        int L = 11;
        // Fundament
        for (int i = 0; i < L; i++) {
            int bx = alongX ? x + i : x, bz = alongX ? z : z + i;
            buf.set(bx, G, bz, base);
            buf.set(alongX ? bx : bx + 2, G, alongX ? bz + 2 : bz, base);
        }
        if (ok) {
            // Bock (A-Gestell)
            int px = alongX ? x + 5 : x + 1, pz = alongX ? z + 1 : z + 5;
            for (int y = G + 1; y <= G + 5; y++) {
                buf.set(alongX ? px : px - 1, y, alongX ? pz - 1 : pz, IRON_BARS);
                buf.set(alongX ? px : px + 1, y, alongX ? pz + 1 : pz, IRON_BARS);
            }
            // Schwengel
            for (int i = 1; i < L - 1; i++) {
                int bx = alongX ? x + i : px, bz = alongX ? pz : z + i;
                buf.set(bx, G + 6, bz, beam);
            }
            // Pferdekopf
            int hx = alongX ? x + 1 : px, hz = alongX ? pz : z + 1;
            buf.set(hx, G + 5, hz, beam);
            buf.set(hx, G + 4, hz, beam);
            for (int y = G + 1; y <= G + 3; y++) buf.set(hx, y, hz, CHAIN);
            buf.set(hx, G, hz, of("iron_block"));
            // Gegengewicht
            int cx2 = alongX ? x + L - 3 : px, cz2 = alongX ? pz : z + L - 3;
            buf.fill(cx2, G + 3, cz2, alongX ? cx2 + 1 : cx2, G + 5, alongX ? cz2 : cz2 + 1, of("iron_block"));
            // Motor
            buf.set(alongX ? x + L - 2 : px + 1, G + 1, alongX ? pz + 1 : z + L - 2, of("blast_furnace[facing=north,lit=true]"));
            if (ctx.lights()) {
                buf.set(alongX ? px : px, G + 7, alongX ? pz : pz, of("red_stained_glass"));
                buf.setIfAir(alongX ? px : px, G + 8, alongX ? pz : pz, LIGHT12);
            }
        } else {
            // umgekippt: Schwengel liegt am Boden
            for (int i = 1; i < L - 1; i++) {
                int bx = alongX ? x + i : x + 1, bz = alongX ? z + 1 : z + i;
                buf.set(bx, G, bz, beam);
            }
            buf.set(alongX ? x + 5 : x + 1, G + 1, alongX ? z + 1 : z + 5, IRON_BARS);
        }
    }

    /** Bohrturm (Gittermast). */
    private void derrick(BlockBuffer buf, BuildContext ctx, int x, int z, boolean ok) {
        int h = ok ? 26 : 11;
        BlockData corner = ok ? of("yellow_concrete") : of("brown_terracotta");
        for (int y = 0; y < h; y++) {
            int in = y / 9; // verjüngt sich
            int ax = x + in, az = z + in, bx = x + 7 - in, bz = z + 7 - in;
            buf.set(ax, G + y, az, corner);
            buf.set(bx, G + y, az, corner);
            buf.set(ax, G + y, bz, corner);
            buf.set(bx, G + y, bz, corner);
            if (y % 4 == 0) {
                for (int i = ax + 1; i < bx; i++) {
                    buf.set(i, G + y, az, BARS_X);
                    buf.set(i, G + y, bz, BARS_X);
                }
                for (int i = az + 1; i < bz; i++) {
                    buf.set(ax, G + y, i, BARS_Z);
                    buf.set(bx, G + y, i, BARS_Z);
                }
            }
        }
        // Bohrgestänge in der Mitte
        for (int y = G; y < G + h - 2; y++) buf.set(x + 3, y, z + 3, CHAIN);
        buf.fill(x + 1, G, z + 1, x + 6, G, z + 6, ok ? of("polished_andesite") : GRAVEL);
        if (ok) {
            buf.set(x + 3, G + h, z + 3, of("red_stained_glass"));
            buf.setIfAir(x + 3, G + h + 1, z + 3, LIGHT15);
            if (ctx.neon()) {
                for (int y = G + 2; y < G + h; y += 4) buf.setIfAir(x - 1, y, z, LIGHT12);
            }
        }
    }
}
