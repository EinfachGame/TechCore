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
 * Reaktor-Gelände (Finale, Kapitel 6).
 * Stufe 0-3: Brachland hinter Absperrung. Stufe 4: Fundament. Stufe 5: Rohbau mit Gerüst und Kränen.
 * Stufe 6: fertige Kuppel mit leuchtendem Ring, Kühltürme dampfen, Lichtstrahl in den Himmel.
 */
public final class ReactorCell extends CellPiece {

    private final int variant;

    public ReactorCell(int cx, int cz, int variant) {
        super(cx, cz, District.REAKTOR, 56);
        this.variant = variant % 4;
    }

    @Override
    public void draw(BlockBuffer buf, BuildContext ctx) {
        Shapes.reset(buf, COARSE);
        boolean done = restored(ctx);
        boolean building = ctx.stage >= 4;
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                double n = ctx.h(x, 11, z, 221);
                BlockData b;
                if (done) b = ((x + z) % 6 == 0) ? of("yellow_concrete") : of("light_gray_concrete");
                else if (building) b = n < 0.3 ? GRAVEL : of("smooth_stone");
                else b = n < 0.4 ? COARSE : n < 0.6 ? GRAVEL : of("rooted_dirt");
                buf.set(x, FLOOR_Y, z, b);
            }
        if (variant == 0) dome(buf, ctx, done, building);
        else if (variant == 1 || variant == 2) {
            if (building) Shapes.coolingTower(buf, ctx, x0 + 20, z0 + 20, done ? 48 : 24, 16,
                    of("white_concrete"), !done, done);
            else Shapes.rubble(buf, ctx, x0 + 20, z0 + 20, 3);
        } else {
            turbineBlock(buf, ctx, done, building);
        }
        fence(buf, ctx, done);
    }

    private void dome(BlockBuffer buf, BuildContext ctx, boolean done, boolean building) {
        int mx = x0 + 19, mz = z0 + 19;
        if (!building) {
            // Absperrung + Warnschild
            Shapes.rubble(buf, ctx, mx, mz, 3);
            Shapes.sign(buf, mx, G + 1, z0 + 2, "north", "red", "SPERRGEBIET", "Reaktor", "Baustelle", "Kapitel 6");
            buf.set(mx, G + 1, z0 + 3, of("polished_blackstone"));
            buf.set(mx, G, z0 + 3, of("polished_blackstone"));
            return;
        }
        // Fundament
        Shapes.cylinder(buf, mx, mz, 16, FLOOR_Y, FLOOR_Y, of("polished_andesite"), false);
        if (ctx.stage == 4) {
            Shapes.cylinder(buf, mx, mz, 16, G, G + 2, of("gray_concrete"), true);
            Shapes.crane(buf, ctx, mx - 2, G, mz - 2, 26, 18, true);
            return;
        }
        // Zylinder + Kuppel
        int wallH = 16;
        Shapes.cylinder(buf, mx, mz, 15, G, G + wallH, done ? of("white_concrete") : of("gray_concrete"), true);
        if (done) {
            Shapes.sphere(buf, mx, G + wallH, mz, 15, of("white_concrete"), null, true);
            // leuchtender Ring
            Shapes.cylinder(buf, mx, mz, 15.2, G + wallH - 3, G + wallH - 3, Palette.neon("cyan"), true);
            for (int a = 0; a < 32; a++) {
                double ang = a * Math.PI / 16;
                int lx = mx + (int) Math.round(Math.cos(ang) * 16.3), lz = mz + (int) Math.round(Math.sin(ang) * 16.3);
                buf.setIfAir(lx, G + wallH - 3, lz, LIGHT15);
            }
            // Fensterband
            for (int a = 0; a < 24; a++) {
                double ang = a * Math.PI / 12;
                int lx = mx + (int) Math.round(Math.cos(ang) * 15), lz = mz + (int) Math.round(Math.sin(ang) * 15);
                buf.set(lx, G + 7, lz, of("cyan_stained_glass"));
                buf.set(lx, G + 8, lz, of("cyan_stained_glass"));
            }
            // Reaktorkern innen
            Shapes.cylinder(buf, mx, mz, 4, G, G + 8, of("light_blue_stained_glass"), true);
            Shapes.cylinder(buf, mx, mz, 3, G, G + 8, of("sea_lantern"), false);
            for (int x = mx - 10; x <= mx + 10; x += 5)
                for (int z = mz - 10; z <= mz + 10; z += 5) buf.set(x, G + wallH + 10, z, CEIL_LIGHT);
            // Lichtstrahl
            buf.fill(mx - 1, G + wallH + 15, mz - 1, mx + 1, G + wallH + 15, mz + 1, IRON);
            buf.set(mx, G + wallH + 16, mz, of("beacon"));
            buf.set(mx, G + wallH + 17, mz, of("cyan_stained_glass"));
            // Eingang
            for (int y = G; y < G + 4; y++) for (int x = mx - 1; x <= mx + 1; x++) buf.set(x, y, mz - 15, AIR);
            Shapes.sign(buf, mx + 3, G + 2, mz - 16, "north", "cyan", "KIEZ-REAKTOR", "Fusion", "online", "");
        } else {
            // Rohbau: halbe Kuppel aus Gerüst
            Shapes.sphere(buf, mx, G + wallH, mz, 15, SCAFFOLD, null, true);
            for (int x = mx - 15; x <= mx + 15; x++)
                for (int z = mz - 15; z <= mz + 15; z++)
                    for (int y = G + wallH + 8; y <= G + wallH + 16; y++)
                        if (buf.get(x, y, z) == SCAFFOLD) buf.set(x, y, z, AIR);
            Shapes.crane(buf, ctx, mx + 10, G, mz - 14, 34, 18, false);
        }
    }

    private void turbineBlock(BlockBuffer buf, BuildContext ctx, boolean done, boolean building) {
        if (!building) {
            Shapes.wreck(buf, ctx, x0 + 10, z0 + 10, true);
            Shapes.rubble(buf, ctx, x0 + 28, z0 + 26, 2);
            return;
        }
        int ax = x0 + 4, bx = x0 + 35, az = z0 + 8, bz = z0 + 31;
        int h = done ? 14 : 6;
        buf.walls(ax, G, az, bx, G + h, bz, done ? of("white_concrete") : of("gray_concrete"));
        if (done) {
            buf.fill(ax, G + h + 1, az, bx, G + h + 1, bz, of("light_gray_concrete"));
            for (int x = ax + 2; x < bx; x += 3) {
                buf.set(x, G + 6, az, of("cyan_stained_glass"));
                buf.set(x, G + 7, az, of("cyan_stained_glass"));
                buf.set(x, G + h, az + 6, CEIL_LIGHT);
            }
            Shapes.neonLineX(buf, ax, bx, G + h + 1, az, "cyan", -1);
            // Hochspannungsleitung Richtung Stadt
            for (int z = z0; z < az; z++) buf.set(x0 + 20, G + 12, z, of("iron_chain[axis=z,waterlogged=false]"));
            for (int y = G; y < G + 12; y++) buf.set(x0 + 20, y, z0 + 1, IRON_BARS);
        } else {
            for (int x = ax; x <= bx; x += 3) buf.set(x, G + h + 1, az, SCAFFOLD);
        }
    }

    private void fence(BlockBuffer buf, BuildContext ctx, boolean done) {
        for (int x = x0; x <= x1; x++) {
            buf.setIfAir(x, G, z0, BARS_X);
            buf.setIfAir(x, G, z1, BARS_X);
            if (done && x % 8 == 0) {
                buf.set(x, G, z0, of("yellow_concrete"));
                buf.set(x, G + 1, z0, of("red_stained_glass"));
                buf.setIfAir(x, G + 2, z0, LIGHT12);
            }
        }
        for (int z = z0; z <= z1; z++) {
            buf.setIfAir(x0, G, z, BARS_Z);
            buf.setIfAir(x1, G, z, BARS_Z);
        }
        // Tor
        for (int x = x0 + 18; x <= x0 + 21; x++) buf.set(x, G, z0, done ? AIR : BARS_X);
    }
}
