package de.einfachgame.kiezstory.map.structures;

import de.einfachgame.kiezstory.map.District;
import de.einfachgame.kiezstory.map.build.BlockBuffer;
import de.einfachgame.kiezstory.map.build.BuildContext;
import de.einfachgame.kiezstory.map.build.Palette;
import de.einfachgame.kiezstory.map.build.Shapes;

import static de.einfachgame.kiezstory.map.build.Palette.*;
import static de.einfachgame.kiezstory.map.build.Shapes.G;
import static de.einfachgame.kiezstory.map.build.Shapes.FLOOR_Y;

/**
 * Werkstatt des alten Ingenieurs – hier startet die Story (Spawn-Punkt).
 * Schon in Stufe 0 brennt hier als Einziges ein Notlicht. Mit den Stufen bekommt sie
 * einen Anbau (3), Neon (4) und eine gläserne Leitzentrale auf dem Dach (5).
 */
public final class WorkshopCell extends CellPiece {

    public WorkshopCell(int cx, int cz) {
        super(cx, cz, District.WERKSTATT, 30);
    }

    /** Spawn-Punkt vor der Werkstatt (relativ zum Häuserblock). */
    public static int[] spawnOffset() {
        return new int[]{19, 3};
    }

    @Override
    public void draw(BlockBuffer buf, BuildContext ctx) {
        Shapes.reset(buf, of("andesite"));
        pave(buf, ctx);
        int ax = x0 + 8, bx = x0 + 31, az = z0 + 8, bz = z0 + 27, h = 8;
        buf.walls(ax, G, az, bx, G + h - 1, bz, BRICK);
        buf.fill(ax + 1, FLOOR_Y, az + 1, bx - 1, FLOOR_Y, bz - 1, of("polished_andesite"));
        buf.fill(ax, G + h, az, bx, G + h, bz, of("dark_oak_planks"));
        // Fenster
        for (int x = ax + 2; x < bx - 1; x++) {
            if ((x - ax) % 4 == 0) continue;
            buf.set(x, G + 3, az, ctx.stage == 0 ? of("brown_stained_glass_pane") : GLASS_CLEAR);
            buf.set(x, G + 4, az, ctx.stage == 0 ? of("brown_stained_glass_pane") : GLASS_CLEAR);
        }
        // Garagentor
        int mx = x0 + 19;
        for (int x = mx - 3; x <= mx + 2; x++)
            for (int y = G; y < G + 4; y++) buf.set(x, y, az, AIR);
        for (int x = mx - 4; x <= mx + 3; x++) buf.set(x, G + 4, az, of("yellow_concrete"));
        // Notlicht schon in Stufe 0
        buf.set(mx, G + h - 1, az + 6, ctx.lights() ? CEIL_LIGHT : of("redstone_lamp[lit=true]"));
        buf.setIfAir(mx, G + h - 2, az + 6, LIGHT12);
        if (ctx.lights()) {
            for (int x = ax + 4; x < bx; x += 5)
                for (int z = az + 4; z < bz; z += 5) buf.set(x, G + h - 1, z, CEIL_LIGHT);
        }
        // Werkbänke, Amboss, Generator-Attrappe
        buf.set(ax + 2, G, az + 2, of("crafting_table"));
        buf.set(ax + 3, G, az + 2, of("smithing_table"));
        buf.set(ax + 4, G, az + 2, of("anvil[facing=north]"));
        buf.set(ax + 2, G, bz - 2, of("blast_furnace[facing=south,lit=" + (ctx.lights() ? "true" : "false") + "]"));
        buf.set(ax + 3, G, bz - 2, of("barrel[facing=up,open=false]"));
        buf.set(ax + 4, G, bz - 2, of("barrel[facing=up,open=false]"));
        buf.fill(bx - 5, G, bz - 5, bx - 2, G + 2, bz - 2, of("iron_block"));
        buf.set(bx - 4, G + 3, bz - 4, of("lightning_rod"));
        buf.set(bx - 3, G + 1, bz - 6, ctx.lights() ? of("lime_stained_glass") : of("black_stained_glass"));
        // Schild
        Shapes.sign(buf, mx + 4, G + 2, az - 1, "north", ctx.neon() ? "cyan" : "orange", "WERKSTATT", "Ingenieur", "Anfänger", "willkommen");

        // Anbau ab Stufe 3
        if (ctx.cleanRoads()) {
            buf.walls(ax, G + h + 1, az, ax + 11, G + h + 5, bz, of("gray_concrete"));
            for (int z = az + 2; z < bz - 1; z += 3) buf.set(ax, G + h + 3, z, of("light_blue_stained_glass"));
            buf.fill(ax, G + h + 6, az, ax + 11, G + h + 6, bz, ROOF);
            if (ctx.lights()) buf.set(ax + 5, G + h + 5, az + 10, CEIL_LIGHT);
        }
        // Leitzentrale aus Glas ab Stufe 5
        if (ctx.holo()) {
            int gx = bx - 10;
            buf.walls(gx, G + h + 1, az + 4, bx - 2, G + h + 4, bz - 4, of("cyan_stained_glass"));
            buf.fill(gx, G + h + 5, az + 4, bx - 2, G + h + 5, bz - 4, of("polished_blackstone"));
            buf.set(gx + 4, G + h + 4, az + 9, CEIL_LIGHT);
            Shapes.antenna(buf, bx - 3, G + h + 6, bz - 5, 7);
        }
        // Neon-Kante
        if (ctx.neon()) {
            Shapes.neonLineX(buf, ax, bx, G + h, az, "cyan", -1);
            Shapes.neonLineX(buf, ax, bx, G + h, bz, "cyan", 1);
        }
        // Weg zum Tor
        for (int z = z0; z < az; z++)
            for (int x = mx - 2; x <= mx + 1; x++)
                buf.set(x, FLOOR_Y, z, ctx.cleanRoads() ? of("polished_deepslate") : of("stone_bricks"));
        if (ctx.holo()) {
            for (int z = z0 + 1; z < az; z += 2) {
                buf.set(mx - 3, FLOOR_Y, z, Palette.neonGlass("cyan"));
                buf.set(mx - 3, FLOOR_Y - 1, z, CEIL_LIGHT);
                buf.set(mx + 2, FLOOR_Y, z, Palette.neonGlass("cyan"));
                buf.set(mx + 2, FLOOR_Y - 1, z, CEIL_LIGHT);
            }
        }
    }
}
