package de.einfachgame.kiezstory.map.structures;

import de.einfachgame.kiezstory.map.District;
import de.einfachgame.kiezstory.map.build.BlockBuffer;
import de.einfachgame.kiezstory.map.build.BuildContext;
import de.einfachgame.kiezstory.map.build.Palette;
import de.einfachgame.kiezstory.map.build.Shapes;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static de.einfachgame.kiezstory.map.build.Palette.*;
import static de.einfachgame.kiezstory.map.build.Shapes.G;
import static de.einfachgame.kiezstory.map.build.Shapes.FLOOR_Y;

/**
 * Downtown: entweder ein Mega-Hochhaus oder vier Hochhäuser pro Block,
 * dazwischen Pflaster, Kioske und Neon.
 */
public final class DowntownCell extends CellPiece {

    public DowntownCell(int cx, int cz) {
        super(cx, cz, District.DOWNTOWN, 160);
    }

    private List<Tower> plan(BuildContext ctx) {
        Random r = ctx.rng(cx, cz, 1);
        List<Tower> towers = new ArrayList<>();
        if (r.nextDouble() < 0.3) {
            Tower t = base(r);
            t.x = x0 + 6;
            t.z = z0 + 6;
            t.w = 28;
            t.d = 28;
            t.finalHeight = 100 + r.nextInt(32);
            t.mega = true;
            t.setback = true;
            t.crane = true;
            t.beacon = r.nextBoolean();
            t.billboard = true;
            towers.add(t);
            return towers;
        }
        int skip = r.nextDouble() < 0.35 ? r.nextInt(4) : -1; // ein Viertel bleibt kleiner Platz
        for (int q = 0; q < 4; q++) {
            Tower t = base(r);
            int size = 12 + r.nextInt(5);
            int qx = x0 + (q % 2) * 20, qz = z0 + (q / 2) * 20;
            t.w = size;
            t.d = 12 + r.nextInt(5);
            t.x = qx + 2 + r.nextInt(Math.max(1, 17 - t.w));
            t.z = qz + 3 + r.nextInt(Math.max(1, 16 - t.d));
            t.finalHeight = 40 + r.nextInt(55);
            t.setback = t.finalHeight > 60 && r.nextBoolean();
            t.crane = r.nextDouble() < 0.4;
            t.billboard = r.nextDouble() < 0.5;
            if (q == skip) t.finalHeight = -1; // Marker: kein Turm
            towers.add(t);
        }
        return towers;
    }

    private static Tower base(Random r) {
        Tower t = new Tower();
        t.frame = FRAME[r.nextInt(FRAME.length)];
        t.glass = GLASS[r.nextInt(GLASS.length)];
        t.neon = NEON_COLORS[r.nextInt(NEON_COLORS.length)];
        t.style = r.nextInt(3);
        t.unlock = 1;
        return t;
    }

    @Override
    public void draw(BlockBuffer buf, BuildContext ctx) {
        Shapes.reset(buf, of("andesite"));
        pave(buf, ctx);
        int q = 0;
        for (Tower t : plan(ctx)) {
            if (t.finalHeight < 0) {
                kioskPlaza(buf, ctx, x0 + (q % 2) * 20, z0 + (q / 2) * 20);
            } else {
                t.draw(buf, ctx);
            }
            q++;
        }
        // Schutt zwischen den Ruinen
        if (!restored(ctx)) {
            Random r = ctx.rng(cx, cz, 2);
            for (int i = 0; i < 5; i++) {
                int x = x0 + 1 + r.nextInt(38), z = z0 + 1 + r.nextInt(38);
                if (buf.isAir(x, G, z)) Shapes.rubble(buf, ctx, x, z, 1);
            }
        }
    }

    /** Kleiner Platz mit Kiosk (Ramen-Bude) und Sitzplätzen. */
    private void kioskPlaza(BlockBuffer buf, BuildContext ctx, int qx, int qz) {
        boolean ok = restored(ctx);
        int kx = qx + 6, kz = qz + 6;
        // Bude 5x4
        buf.fill(kx, G, kz, kx + 4, G, kz + 3, ok ? of("dark_oak_planks") : of("stripped_dark_oak_log"));
        buf.walls(kx, G + 1, kz, kx + 4, G + 2, kz + 3, ok ? of("dark_oak_planks") : AIR);
        if (ok) {
            buf.fill(kx + 1, G + 1, kz, kx + 3, G + 1, kz, of("dark_oak_slab[type=bottom,waterlogged=false]"));
            buf.fill(kx + 1, G + 2, kz, kx + 3, G + 2, kz, AIR);
            buf.fill(kx - 1, G + 3, kz - 1, kx + 5, G + 3, kz + 4,
                    Palette.wool(ctx.neon() ? "magenta" : "red"));
            buf.set(kx + 2, G + 4, kz + 1, ctx.lights() ? PINK_LIGHT : of("black_wool"));
            if (ctx.neon()) {
                for (int i = 0; i < 5; i++) Shapes.neon(buf, kx + i, G + 3, kz - 2, i % 2 == 0 ? "cyan" : "magenta", 0, -1);
                Shapes.sign(buf, kx + 2, G + 2, kz - 1, "north", "cyan", "", "RAMEN", "24/7", "");
            }
            // Hocker
            for (int i = 0; i < 3; i++) buf.set(kx + 1 + i, G, kz - 2, of("dark_oak_fence"));
            // Bäumchen
            Shapes.tree(buf, ctx, qx + 15, G, qz + 15, ctx.stage >= 2);
        } else {
            Shapes.rubble(buf, ctx, qx + 12, qz + 12, 2);
            Shapes.tree(buf, ctx, qx + 15, G, qz + 15, false);
        }
        // Boden etwas schöner
        if (ok && ctx.stage >= 2) {
            for (int x = qx + 3; x < qx + 18; x++)
                for (int z = qz + 3; z < qz + 18; z++)
                    if (((x + z) & 3) == 0) buf.set(x, FLOOR_Y, z, of("cyan_terracotta"));
        }
    }
}
