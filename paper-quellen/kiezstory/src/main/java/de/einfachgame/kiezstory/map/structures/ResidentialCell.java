package de.einfachgame.kiezstory.map.structures;

import de.einfachgame.kiezstory.map.District;
import de.einfachgame.kiezstory.map.build.BlockBuffer;
import de.einfachgame.kiezstory.map.build.BuildContext;
import de.einfachgame.kiezstory.map.build.Palette;
import de.einfachgame.kiezstory.map.build.Shapes;
import org.bukkit.block.data.BlockData;

import java.util.Random;

import static de.einfachgame.kiezstory.map.build.Palette.*;
import static de.einfachgame.kiezstory.map.build.Shapes.G;
import static de.einfachgame.kiezstory.map.build.Shapes.FLOOR_Y;

/**
 * Wohnviertel: Plattenbauten mit Balkonen um einen Innenhof.
 * Mit den Stufen: mehr erleuchtete Fenster, Klimaanlagen, Neon-Hochkant-Schilder,
 * und zwei Aufstockungen (Stufe 4 und 6).
 */
public final class ResidentialCell extends CellPiece {

    private static final BlockData[] WALLS = {
            of("light_gray_concrete"), of("white_terracotta"), of("cyan_terracotta"),
            of("purple_terracotta"), of("light_blue_terracotta"), of("gray_concrete")
    };
    private static final String[] SIGN_WORDS = {"HOTEL", "BAR", "NUDELN", "PFANDHAUS", "KARAOKE", "TATTOO", "CYBER"};

    public ResidentialCell(int cx, int cz) {
        super(cx, cz, District.WOHNEN, 48);
    }

    @Override
    public void draw(BlockBuffer buf, BuildContext ctx) {
        Shapes.reset(buf, of("andesite"));
        pave(buf, ctx);
        boolean ok = restored(ctx);
        int since = sinceUnlock(ctx);

        for (int q = 0; q < 4; q++) {
            Random r = ctx.rng(cx, cz, 10 + q);
            int qx = x0 + (q % 2) * 20, qz = z0 + (q / 2) * 20;
            boolean alongX = (q % 2 == 0) == (q / 2 == 0);
            int w = alongX ? 16 : 9, d = alongX ? 9 : 16;
            int bx = qx + (alongX ? 2 : (q % 2 == 0 ? 2 : 9));
            int bz = qz + (alongX ? (q / 2 == 0 ? 2 : 9) : 2);
            int floors = 3 + r.nextInt(3);
            if (ok && ctx.stage >= 4) floors++;
            if (ok && ctx.stage >= 6) floors++;
            if (!ok) floors = Math.max(2, floors - 1);
            BlockData wall = WALLS[r.nextInt(WALLS.length)];
            String neon = NEON_COLORS[r.nextInt(NEON_COLORS.length)];
            double lit = ok && ctx.lights() ? Math.min(0.9, 0.35 + 0.12 * since) : 0;
            block(buf, ctx, bx, bz, w, d, floors, wall, neon, lit, ok, alongX, r);
        }

        // Innenhof
        int mx = x0 + 20, mz = z0 + 20;
        if (ok && ctx.stage >= 2) {
            for (int x = mx - 3; x <= mx + 3; x++)
                for (int z = mz - 3; z <= mz + 3; z++)
                    buf.set(x, FLOOR_Y, z, GRASS);
            Shapes.tree(buf, ctx, mx, G, mz, true);
            for (int i = -3; i <= 3; i += 6) {
                buf.set(mx + i, G, mz - 4, of("dark_oak_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]"));
                buf.set(mx + i, G, mz + 4, of("dark_oak_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]"));
            }
            if (ctx.neon()) {
                buf.set(mx - 4, FLOOR_Y, mz, CEIL_LIGHT);
                buf.set(mx + 4, FLOOR_Y, mz, CEIL_LIGHT);
            }
        } else {
            Shapes.tree(buf, ctx, mx, G, mz, false);
            Shapes.rubble(buf, ctx, mx + 3, mz - 2, 1);
            Shapes.wreck(buf, ctx, mx - 5, mz + 3, true);
        }
    }

    private void block(BlockBuffer buf, BuildContext ctx, int bx, int bz, int w, int d, int floors,
                       BlockData wall, String neon, double lit, boolean ok, boolean alongX, Random r) {
        int h = floors * 4;
        int ex = bx + w - 1, ez = bz + d - 1;
        for (int y = G; y < G + h; y++) {
            int ry = y - G;
            boolean floorLine = ry % 4 == 0;
            int floorNo = ry / 4;
            for (int x = bx; x <= ex; x++) {
                for (int z = bz; z <= ez; z++) {
                    boolean edgeX = x == bx || x == ex, edgeZ = z == bz || z == ez;
                    if (!edgeX && !edgeZ) {
                        if (floorLine && ry > 0) {
                            BlockData f = ok ? FLOOR : FLOOR_OLD;
                            if (ok && lit > 0 && (x - bx) % 3 == 1 && (z - bz) % 3 == 1
                                    && ctx.h(x / 3, floorNo, z / 3, 121) < lit) f = WARM_LIGHT;
                            if (!ok && ctx.h(x, y, z, 122) < 0.3) f = AIR;
                            buf.set(x, y, z, f);
                        }
                        continue;
                    }
                    boolean corner = edgeX && edgeZ;
                    int i = edgeZ ? x - bx : z - bz;
                    BlockData b;
                    if (corner || floorLine) b = wall;
                    else if ((i % 3) == 0) b = wall;
                    else if (ok) b = of("light_blue_stained_glass_pane");
                    else {
                        double n = ctx.h(x, y, z, 123);
                        b = n < 0.35 ? AIR : of("gray_stained_glass_pane");
                    }
                    if (!ok && b == wall && ctx.h(x, y, z, 124) < 0.12) b = of("mossy_cobblestone");
                    buf.set(x, y, z, b);
                }
            }
            // Balkone auf der Straßenseite
            if (ry % 4 == 1 && ry > 1) {
                int front = alongX ? bz - 1 : bx - 1;
                for (int i = 2; i < (alongX ? w : d) - 2; i += 4) {
                    if (!ok && ctx.h(i, ry, front, 125) < 0.5) continue;
                    for (int k = 0; k < 2; k++) {
                        int px = alongX ? bx + i + k : front, pz = alongX ? front : bz + i + k;
                        buf.set(px, y - 1, pz, of("smooth_stone_slab[type=top,waterlogged=false]"));
                        buf.set(px, y, pz, alongX ? BARS_X : BARS_Z);
                    }
                    if (ok && ctx.stage >= 3 && ctx.h(i, ry, front, 126) < 0.4) {
                        int px = alongX ? bx + i : front, pz = alongX ? front : bz + i;
                        buf.set(px, y, pz, of("iron_block")); // Klimaanlage
                    }
                }
            }
        }
        // Dach
        buf.fill(bx, G + h, bz, ex, G + h, ez, ok ? ROOF : ROOF_OLD);
        if (ok) {
            buf.walls(bx, G + h + 1, bz, ex, G + h + 1, ez, of("smooth_stone_slab[type=bottom,waterlogged=false]"));
            if (ctx.stage >= 2) {
                // Wassertank
                int tx = bx + 2, tz = bz + 2;
                buf.fill(tx, G + h + 1, tz, tx + 1, G + h + 3, tz + 1, of("barrel[facing=up,open=false]"));
                buf.set(tx, G + h + 4, tz, of("spruce_trapdoor[facing=north,half=bottom,open=false,powered=false,waterlogged=false]"));
            }
            if (ctx.holo()) Shapes.dish(buf, ex - 2, G + h + 1, ez - 2);
            if (ctx.stage >= 3) Shapes.antenna(buf, ex - 1, G + h + 1, bz + 1, 4);
        } else {
            // eingestürzte Ecke
            for (int x = ex - 3; x <= ex; x++)
                for (int z = bz; z <= bz + 3; z++)
                    for (int y = G + h - 4; y <= G + h; y++)
                        if (ctx.h(x, y, z, 127) < 0.7) buf.set(x, y, z, AIR);
            Shapes.graffiti(buf, ctx, alongX ? bx + 1 : bx, G, alongX ? bz : bz + 1, !alongX, Math.min(8, (alongX ? w : d) - 2));
        }
        // Hauseingang
        int door = alongX ? bx + w / 2 : bz + d / 2;
        int dx = alongX ? door : bx, dz = alongX ? bz : door;
        buf.set(dx, G, dz, AIR);
        buf.set(dx, G + 1, dz, AIR);
        if (ok && ctx.lights()) {
            int ox = alongX ? dx : dx - 1, oz = alongX ? dz - 1 : dz;
            buf.set(ox, G + 2, oz, of("lantern[hanging=false,waterlogged=false]"));
        }
        // Neon-Hochkant-Schild
        if (ok && ctx.neon()) {
            int sx = alongX ? bx + 1 : bx - 1, sz = alongX ? bz - 1 : bz + 1;
            for (int y = G + 3; y < G + Math.min(h, 14); y++) {
                Shapes.neon(buf, sx, y, sz, neon, alongX ? 0 : -1, alongX ? -1 : 0);
            }
            String word = SIGN_WORDS[r.nextInt(SIGN_WORDS.length)];
            String facing = alongX ? "north" : "west";
            int lx = alongX ? sx + 1 : sx, lz = alongX ? sz : sz + 1;
            Shapes.sign(buf, lx, G + 2, lz, facing, neon, "", word, "", "");
            if (ctx.holo()) buf.set(alongX ? lx + 1 : lx, G + 3, alongX ? lz : lz + 1, Palette.neonGlass(neon));
        }
    }
}
