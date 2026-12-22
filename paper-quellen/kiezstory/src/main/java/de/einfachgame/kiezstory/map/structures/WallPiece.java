package de.einfachgame.kiezstory.map.structures;

import de.einfachgame.kiezstory.map.CityLayout;
import de.einfachgame.kiezstory.map.build.BlockBuffer;
import de.einfachgame.kiezstory.map.build.BuildContext;
import de.einfachgame.kiezstory.map.build.Palette;
import de.einfachgame.kiezstory.map.build.Piece;
import de.einfachgame.kiezstory.map.build.Shapes;
import org.bukkit.block.data.BlockData;

import static de.einfachgame.kiezstory.map.build.Palette.*;
import static de.einfachgame.kiezstory.map.build.Shapes.G;
import static de.einfachgame.kiezstory.map.build.Shapes.FLOOR_Y;

/**
 * Die Stadtmauer – eine Seite pro Stück (0 = Nord, 1 = Süd, 2 = West, 3 = Ost).
 * Stufe 0: Lücken, Graffiti. Bis Stufe 3 repariert, mit Toren an jeder Straße.
 * Ab 4 Neon-Band oben, ab 5 Wachtürme mit Suchscheinwerfern.
 */
public final class WallPiece implements Piece {

    private static final int H = 14;
    private final int side;

    public WallPiece(int side) {
        this.side = side;
    }

    @Override
    public String label() {
        return "Stadtmauer " + new String[]{"Nord", "Süd", "West", "Ost"}[side];
    }

    @Override
    public BlockBuffer createBuffer(BuildContext ctx) {
        int s = ctx.layout.size();
        int o = CityLayout.WALL_OUT;
        int minY = FLOOR_Y - 9;
        int sy = G + H + 12 - minY;
        return switch (side) {
            case 0 -> new BlockBuffer(ctx.wx(-o), minY, ctx.wz(-o), s + 2 * o, sy, o);
            case 1 -> new BlockBuffer(ctx.wx(-o), minY, ctx.wz(s), s + 2 * o, sy, o);
            case 2 -> new BlockBuffer(ctx.wx(-o), minY, ctx.wz(0), o, sy, s);
            default -> new BlockBuffer(ctx.wx(s), minY, ctx.wz(0), o, sy, s);
        };
    }

    @Override
    public void draw(BlockBuffer buf, BuildContext ctx) {
        Shapes.reset(buf, COARSE);
        int s = ctx.layout.size();
        boolean alongX = side < 2;
        double broken = ctx.stage == 0 ? 0.35 : ctx.stage == 1 ? 0.22 : ctx.stage == 2 ? 0.1 : 0;
        boolean repaired = ctx.stage >= 3;
        int outDir = (side == 0 || side == 2) ? -1 : 1;

        for (int a = -CityLayout.WALL_OUT; a < s + CityLayout.WALL_OUT; a++) {
            if (!alongX && (a < 0 || a >= s)) continue;
            // Boden: Weg innen, Ödland außen
            for (int t = 0; t < CityLayout.WALL_OUT; t++) {
                int depth = t + 1; // 1 = direkt an der Stadt, 6 = ganz außen
                int[] p = pos(ctx, s, a, depth);
                BlockData ground = depth <= 2 ? (repaired ? of("polished_deepslate") : of("andesite"))
                        : (ctx.h(p[0], 13, p[1], 241) < 0.4 ? GRAVEL : COARSE);
                buf.set(p[0], FLOOR_Y, p[1], ground);
            }
            boolean gate = a >= 0 && a < s && (a % CityLayout.PITCH) < CityLayout.ROAD;
            int ca = ((a % CityLayout.PITCH) + CityLayout.PITCH) % CityLayout.PITCH;
            boolean corner = a < 0 || a >= s;
            for (int depth = 3; depth <= 4; depth++) {
                int[] p = pos(ctx, s, a, depth);
                if (gate) {
                    // Torbogen
                    if (repaired) {
                        for (int y = G + 6; y < G + H; y++) buf.set(p[0], y, p[1], wallBlock(ctx, p[0], y, p[1], true));
                        if (ca == 0 || ca == CityLayout.ROAD - 1)
                            for (int y = G; y < G + 6; y++) buf.set(p[0], y, p[1], of("polished_deepslate"));
                        if (ctx.neon() && depth == (outDir < 0 ? 3 : 4)) {
                            Shapes.neon(buf, p[0], G + 6, p[1], "magenta", alongX ? 0 : outDir, alongX ? outDir : 0);
                        }
                    }
                    continue;
                }
                int top = G + H;
                if (!corner && broken > 0) {
                    double n = ctx.h(a, side, depth > 3 ? 1 : 0, 242);
                    double n2 = ctx.h(a / 5, side, 0, 243);
                    if (n2 < broken) top = G + 2 + (int) (n * 5); // eingestürzter Abschnitt
                }
                for (int y = G; y < top; y++) buf.set(p[0], y, p[1], wallBlock(ctx, p[0], y, p[1], repaired));
                // Zinnen
                if (top == G + H && depth == (outDir < 0 ? 3 : 4) && (a & 1) == 0)
                    buf.set(p[0], top, p[1], of("polished_deepslate_wall[up=true]"));
            }
            // Neon-Band an der Außenseite
            if (ctx.neon() && !gate) {
                int[] outer = pos(ctx, s, a, 4);
                int[] glow = pos(ctx, s, a, 5);
                buf.set(outer[0], G + H - 2, outer[1], Palette.neon("magenta"));
                if ((a & 1) == 0) buf.setIfAir(glow[0], G + H - 2, glow[1], LIGHT15);
                int[] inner = pos(ctx, s, a, 3);
                int[] glowIn = pos(ctx, s, a, 2);
                buf.set(inner[0], G + 4, inner[1], Palette.neon("cyan"));
                if ((a & 1) == 0) buf.setIfAir(glowIn[0], G + 4, glowIn[1], LIGHT15);
            }
            // Graffiti innen
            if (!repaired && !gate && !corner && ca == 20) {
                int[] p = pos(ctx, s, a, 3);
                Shapes.graffiti(buf, ctx, p[0], G + 1, p[1], !alongX, 6);
            }
            // Wachtürme
            if (ctx.holo() && !corner && ca == 28) tower(buf, ctx, s, a);
            // Torschild
            if (repaired && gate && ca == 4) {
                int[] p = pos(ctx, s, a, 2);
                String facing = switch (side) { case 0 -> "south"; case 1 -> "north"; case 2 -> "east"; default -> "west"; };
                int[] wallPos = pos(ctx, s, a, 3);
                buf.set(wallPos[0], G + 5, wallPos[1], of("polished_deepslate"));
                Shapes.sign(buf, p[0], G + 5, p[1], facing, ctx.neon() ? "magenta" : "white", "KIEZ", "Stadttor", "", "");
            }
        }
    }

    private BlockData wallBlock(BuildContext ctx, int x, int y, int z, boolean repaired) {
        double n = ctx.h(x, y, z, 244);
        if (repaired) return ((y - G) % 5 == 0) ? of("deepslate_tiles") : of("polished_deepslate");
        return n < 0.35 ? of("cracked_deepslate_bricks") : n < 0.55 ? of("cobbled_deepslate") : of("deepslate_bricks");
    }

    /** Position in Welt-Koordinaten: a = entlang der Mauer, depth = 1..6 von der Stadt nach außen. */
    private int[] pos(BuildContext ctx, int s, int a, int depth) {
        return switch (side) {
            case 0 -> new int[]{ctx.wx(a), ctx.wz(-depth)};
            case 1 -> new int[]{ctx.wx(a), ctx.wz(s - 1 + depth)};
            case 2 -> new int[]{ctx.wx(-depth), ctx.wz(a)};
            default -> new int[]{ctx.wx(s - 1 + depth), ctx.wz(a)};
        };
    }

    private void tower(BlockBuffer buf, BuildContext ctx, int s, int a) {
        for (int d = 0; d < 4; d++) {
            for (int depth = 2; depth <= 5; depth++) {
                int[] p = pos(ctx, s, a + d, depth);
                boolean edge = d == 0 || d == 3 || depth == 2 || depth == 5;
                for (int y = G; y < G + H + 6; y++) {
                    if (edge) buf.set(p[0], y, p[1], (y > G + H + 1 && y < G + H + 5 && (d == 1 || d == 2 || depth == 3 || depth == 4))
                            ? of("cyan_stained_glass") : of("polished_deepslate"));
                }
                buf.set(p[0], G + H + 6, p[1], of("polished_blackstone_slab[type=bottom,waterlogged=false]"));
                if (!edge) buf.set(p[0], G + H + 1, p[1], of("polished_deepslate"));
            }
        }
        int[] c = pos(ctx, s, a + 1, 3);
        buf.set(c[0], G + H + 5, c[1], CEIL_LIGHT);
        int[] top = pos(ctx, s, a + 2, 4);
        buf.set(top[0], G + H + 7, top[1], of("end_rod[facing=up]"));
        buf.set(top[0], G + H + 8, top[1], of("end_rod[facing=up]"));
        buf.setIfAir(top[0], G + H + 9, top[1], LIGHT15);
    }
}
