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
 * Bauplätze für Spieler: vier Grundstücke (je 17 x 17) pro Häuserblock.
 *
 * WICHTIG: Das Innere eines Bauplatzes wird nur beim allerersten Bau angelegt (glatte Fläche).
 * Beim Aufstufen bleibt alles, was Spieler dort gebaut haben, unangetastet –
 * nur Rand, Wege, Laternen und Schilder werden moderner.
 */
public final class PlotCell extends CellPiece {

    public static final int PLOT = 17;

    private final int firstNumber;

    public PlotCell(int cx, int cz, int plotCellNumber) {
        super(cx, cz, District.BAUPLATZ, 12);
        this.firstNumber = plotCellNumber * 4 + 1;
    }

    /** Die vier Grundstücke als {x, z} relativ zur Nordwest-Ecke des Häuserblocks. */
    public static int[][] plotOffsets() {
        return new int[][]{{2, 2}, {21, 2}, {2, 21}, {21, 21}};
    }

    @Override
    public void draw(BlockBuffer buf, BuildContext ctx) {
        Shapes.reset(buf, of("andesite"));
        // Wege zwischen den Grundstücken
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++)
                buf.set(x, FLOOR_Y, z, ctx.cleanRoads() ? of("polished_deepslate") : (ctx.h(x, 12, z, 231) < 0.3 ? GRAVEL : of("andesite")));

        int[][] offs = plotOffsets();
        for (int i = 0; i < 4; i++) {
            int px = x0 + offs[i][0], pz = z0 + offs[i][1];
            int ex = px + PLOT - 1, ez = pz + PLOT - 1;
            // Inneres: nur beim ersten Bau anlegen, sonst nicht anfassen
            for (int x = px; x <= ex; x++)
                for (int z = pz; z <= ez; z++)
                    for (int y = buf.minY; y <= buf.maxY(); y++) {
                        if (ctx.firstBuild) {
                            if (y < FLOOR_Y) buf.set(x, y, z, STONE);
                            else if (y == FLOOR_Y) buf.set(x, y, z, of("smooth_stone"));
                            else buf.set(x, y, z, AIR);
                        } else {
                            buf.set(x, y, z, null);
                        }
                    }
            // Rand (eine Reihe außen um das Grundstück)
            String col = NEON_COLORS[(firstNumber + i) % NEON_COLORS.length];
            for (int x = px - 1; x <= ex + 1; x++) {
                border(buf, ctx, x, pz - 1, col, 0, -1);
                border(buf, ctx, x, ez + 1, col, 0, 1);
            }
            for (int z = pz; z <= ez; z++) {
                border(buf, ctx, px - 1, z, col, -1, 0);
                border(buf, ctx, ex + 1, z, col, 1, 0);
            }
            // Ecklaternen
            int[][] corners = {{px - 1, pz - 1}, {ex + 1, pz - 1}, {px - 1, ez + 1}, {ex + 1, ez + 1}};
            for (int[] c : corners) {
                buf.set(c[0], G, c[1], of("polished_blackstone_wall[up=true]"));
                buf.set(c[0], G + 1, c[1], of("polished_blackstone_wall[up=true]"));
                buf.set(c[0], G + 2, c[1], ctx.lights() ? (ctx.neon() ? Palette.neonGlass(col) : WARM_LIGHT) : of("black_stained_glass"));
                if (ctx.neon()) buf.setIfAir(c[0], G + 3, c[1], LIGHT15);
            }
            // Schild mit Nummer an der Nordseite (außen am Pfosten)
            int sx = px + PLOT / 2;
            buf.set(sx, G, pz - 1, of("polished_blackstone"));
            Shapes.sign(buf, sx, G, pz - 2, "north", ctx.neon() ? col : "white",
                    "BAUPLATZ", "#" + (firstNumber + i), "frei bebaubar", "");
        }
    }

    private void border(BlockBuffer buf, BuildContext ctx, int x, int z, String col, int ox, int oz) {
        if (ctx.holo()) {
            buf.set(x, FLOOR_Y, z, Palette.neonGlass(col));
            buf.set(x, FLOOR_Y - 1, z, CEIL_LIGHT);
        } else if (ctx.neon()) {
            buf.set(x, FLOOR_Y, z, Palette.neon(col));
        } else {
            buf.set(x, FLOOR_Y, z, of("polished_blackstone"));
        }
    }
}
