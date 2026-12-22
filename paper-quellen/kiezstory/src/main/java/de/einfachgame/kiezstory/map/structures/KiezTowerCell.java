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
 * Der Kiez-Turm: das Wahrzeichen in der Mitte. Startet als Stumpf und wächst
 * mit jedem Kapitel, bis er in Stufe 6 mit 150 Blöcken, Neon-Krone und Lichtstrahl fertig ist.
 */
public final class KiezTowerCell extends CellPiece {

    public KiezTowerCell(int cx, int cz) {
        super(cx, cz, District.TURM, 180);
    }

    @Override
    public void draw(BlockBuffer buf, BuildContext ctx) {
        Shapes.reset(buf, of("andesite"));
        pave(buf, ctx);

        Tower t = new Tower();
        t.x = x0 + 5;
        t.z = z0 + 5;
        t.w = 30;
        t.d = 30;
        t.finalHeight = 150;
        t.frame = of("polished_blackstone");
        t.glass = of("cyan_stained_glass");
        t.neon = "cyan";
        t.style = 1;
        t.setback = true;
        t.mega = true;
        t.crane = true;
        t.beacon = true;
        t.billboard = true;
        t.unlock = 1;
        t.draw(buf, ctx);

        if (ctx.stage == 0) {
            for (int i = 0; i < 4; i++) Shapes.rubble(buf, ctx, x0 + 3 + i * 10, z0 + 2, 2);
            return;
        }

        // Riesige Bildschirme an Ost- und Westseite ab Stufe 4
        int h = t.heightFor(ctx.stage);
        if (h > 40) {
            int by = G + (int) (h * 0.62) / 4 * 4 - 12;
            Shapes.billboard(buf, ctx, x0 + 4, by, z0 + 9, 12, 8, true, -1, "magenta");
            Shapes.billboard(buf, ctx, x0 + 35, by, z0 + 9, 12, 8, true, 1, "cyan");
        }
        // Säulen-Neon am Eingang
        if (ctx.neon()) {
            for (int y = G; y < G + 8; y++) {
                Shapes.neon(buf, x0 + 14, y, z0 + 4, "magenta", 0, -1);
                Shapes.neon(buf, x0 + 25, y, z0 + 4, "magenta", 0, -1);
            }
            Shapes.sign(buf, x0 + 19, G + 4, z0 + 4, "north", "cyan", "KIEZ-TURM", "TechCore", "Zentrale", "");
        }
        // Zierbrunnen vor dem Turm
        if (ctx.lights()) {
            for (int x = x0 + 17; x <= x0 + 22; x++) {
                buf.set(x, FLOOR_Y, z0 + 1, ctx.neon() ? CEIL_LIGHT : of("stone_bricks"));
                buf.set(x, G, z0 + 1, ctx.neon() ? Palette.neonGlass("cyan") : of("stone_brick_slab[type=bottom,waterlogged=false]"));
            }
        }
    }
}
