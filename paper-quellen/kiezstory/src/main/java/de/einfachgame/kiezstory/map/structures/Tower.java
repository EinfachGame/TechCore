package de.einfachgame.kiezstory.map.structures;

import de.einfachgame.kiezstory.map.build.BlockBuffer;
import de.einfachgame.kiezstory.map.build.BuildContext;
import de.einfachgame.kiezstory.map.build.Palette;
import de.einfachgame.kiezstory.map.build.Shapes;
import org.bukkit.block.data.BlockData;

import static de.einfachgame.kiezstory.map.build.Palette.*;
import static de.einfachgame.kiezstory.map.build.Shapes.G;

/**
 * Ein Hochhaus, das mit den Stufen wächst.
 *
 * Ruine:   Stumpf mit ausgefranster Kante, kaputte Scheiben, Spinnweben, Schutt.
 * Danach:  wächst Stufe für Stufe, oben Baugerüst + Kran, immer mehr Fenster leuchten.
 * Ab 4:    Neon-Kanten und Werbetafel.
 * Stufe 6: volle Höhe, Neon-Krone, Antenne, bei großen Türmen Landeplatz und Lichtstrahl.
 */
public final class Tower {

    public int x, z;          // Nordwest-Ecke
    public int w, d;          // Grundfläche
    public int finalHeight;   // Höhe in Stufe 6
    public BlockData frame = FRAME[0];
    public BlockData glass = GLASS[0];
    public String neon = "magenta";
    public int style;         // 0 = Bänder, 1 = Säulen, 2 = Schachbrett
    public boolean setback;   // oben schmaler
    public boolean mega;      // großer Turm (Landeplatz)
    public boolean crane;     // Kran während des Wachstums
    public boolean beacon;    // Lichtstrahl in Stufe 6
    public boolean billboard; // Werbetafel an der Fassade
    public int unlock = 1;    // ab welcher Stufe wiederaufgebaut

    /** Aktuelle Höhe (vielfaches von 4) für eine Stufe. */
    public int heightFor(int stage) {
        double f;
        if (stage < unlock) f = 0.28;
        else {
            double p = (double) (stage - unlock) / Math.max(1, 6 - unlock);
            f = 0.45 + 0.55 * p;
        }
        int h = (int) Math.round(finalHeight * f / 4.0) * 4;
        return Math.max(8, h);
    }

    public boolean complete(int stage) {
        return stage >= 6;
    }

    public void draw(BlockBuffer buf, BuildContext ctx) {
        boolean ruin = ctx.stage < unlock;
        int h = heightFor(ctx.stage);
        int setY = setback && h >= 36 ? (int) (h * 0.62) / 4 * 4 : Integer.MAX_VALUE;
        int sinceUnlock = ctx.stage - unlock;
        double litFraction = ruin || !ctx.lights() ? 0 : Math.min(0.92, 0.3 + 0.13 * sinceUnlock);

        for (int y = G; y < G + h; y++) {
            int ry = y - G;
            int in = ry >= setY ? 2 : 0;
            int ax = x + in, az = z + in, bx = x + w - 1 - in, bz = z + d - 1 - in;
            boolean floorLine = ry % 4 == 0;

            // Fassade
            for (int px = ax; px <= bx; px++) {
                facade(buf, ctx, px, y, az, px - ax, bx - ax, floorLine, ruin, ry, h, 0, -1);
                facade(buf, ctx, px, y, bz, px - ax, bx - ax, floorLine, ruin, ry, h, 0, 1);
            }
            for (int pz = az + 1; pz < bz; pz++) {
                facade(buf, ctx, ax, y, pz, pz - az, bz - az, floorLine, ruin, ry, h, -1, 0);
                facade(buf, ctx, bx, y, pz, pz - az, bz - az, floorLine, ruin, ry, h, 1, 0);
            }

            // Zwischendecken + Deckenlicht
            if (floorLine && ry > 0) {
                int floorNo = ry / 4;
                for (int px = ax + 1; px < bx; px++) {
                    for (int pz = az + 1; pz < bz; pz++) {
                        if (ruin && ctx.h(px, y, pz, 91) < 0.25 + (ry > h - 8 ? 0.4 : 0)) continue;
                        BlockData f = ruin ? FLOOR_OLD : FLOOR;
                        if (!ruin && litFraction > 0 && (px - ax) % 4 == 2 && (pz - az) % 4 == 2) {
                            int quadrant = (px - ax) * 2 / Math.max(1, bx - ax) + 2 * ((pz - az) * 2 / Math.max(1, bz - az));
                            if (ctx.h(x, floorNo, z, 70 + quadrant) < litFraction) f = CEIL_LIGHT;
                        }
                        buf.set(px, y, pz, f);
                    }
                }
            }
            // Spinnweben in Ruinen
            if (ruin && ry % 4 == 1) {
                for (int i = 0; i < 3; i++) {
                    int px = ax + 1 + (int) (ctx.h(x, y, i, 92) * Math.max(1, bx - ax - 1));
                    int pz = az + 1 + (int) (ctx.h(z, y, i, 93) * Math.max(1, bz - az - 1));
                    buf.setIfAir(px, y, pz, COBWEB);
                }
            }
            // Absatz bei Rücksprung
            if (ry == setY) {
                buf.fill(x, y - 1, z, x + w - 1, y - 1, z + d - 1, ROOF);
                if (ctx.neon() && !ruin) {
                    Shapes.neonLineX(buf, x, x + w - 1, y, z, neon, -1);
                    Shapes.neonLineX(buf, x, x + w - 1, y, z + d - 1, neon, 1);
                }
            }
        }

        int topIn = h - 1 >= setY ? 2 : 0;
        int ax = x + topIn, az = z + topIn, bx = x + w - 1 - topIn, bz = z + d - 1 - topIn;
        int roofY = G + h;

        if (ruin) {
            // Ausgefranste Kante: von oben Blöcke wegnehmen
            for (int px = ax; px <= bx; px++) {
                for (int pz = az; pz <= bz; pz++) {
                    int drop = (int) (ctx.h(px, 0, pz, 94) * 7);
                    for (int y = roofY - drop; y < roofY; y++) buf.set(px, y, pz, AIR);
                }
            }
            Shapes.rubble(buf, ctx, x - 1, z + d / 2, 2);
            Shapes.rubble(buf, ctx, x + w / 2, z + d, 2);
            return;
        }

        // Dach
        buf.fill(ax, roofY, az, bx, roofY, bz, ROOF);
        boolean done = complete(ctx.stage);
        if (done) {
            // Neon-Krone
            for (int px = ax; px <= bx; px++) {
                Shapes.neon(buf, px, roofY + 1, az, neon, 0, -1);
                Shapes.neon(buf, px, roofY + 1, bz, neon, 0, 1);
            }
            for (int pz = az; pz <= bz; pz++) {
                Shapes.neon(buf, ax, roofY + 1, pz, neon, -1, 0);
                Shapes.neon(buf, bx, roofY + 1, pz, neon, 1, 0);
            }
            int mx = (ax + bx) / 2, mz = (az + bz) / 2;
            if (mega) {
                // Landeplatz
                buf.fill(mx - 4, roofY + 1, mz - 4, mx + 4, roofY + 1, mz + 4, of("black_concrete"));
                for (int i = -2; i <= 2; i++) {
                    buf.set(mx - 2, roofY + 1, mz + i, MARK_WHITE);
                    buf.set(mx + 2, roofY + 1, mz + i, MARK_WHITE);
                }
                buf.set(mx - 1, roofY + 1, mz, MARK_WHITE);
                buf.set(mx, roofY + 1, mz, MARK_WHITE);
                buf.set(mx + 1, roofY + 1, mz, MARK_WHITE);
                for (int i = -4; i <= 4; i += 4) {
                    buf.set(mx + i, roofY + 1, mz - 4, PINK_LIGHT);
                    buf.set(mx + i, roofY + 1, mz + 4, PINK_LIGHT);
                }
                if (beacon) Shapes.beacon(buf, ax + 2, roofY + 1, az + 2, neon);
                Shapes.antenna(buf, bx - 2, roofY + 1, bz - 2, 14);
            } else {
                Shapes.antenna(buf, mx, roofY + 1, mz, 6 + (int) (ctx.h(x, 3, z, 95) * 8));
                if (beacon) Shapes.beacon(buf, ax + 2, roofY + 1, az + 2, neon);
            }
        } else {
            // Brüstung
            buf.walls(ax, roofY + 1, az, bx, roofY + 1, bz, frame);
            // Baustelle oben: Gerüst + Kran
            for (int px = ax; px <= bx; px += 2) {
                buf.set(px, roofY + 2, az, SCAFFOLD);
                buf.set(px, roofY + 2, bz, SCAFFOLD);
            }
            for (int pz = az; pz <= bz; pz += 2) {
                buf.set(ax, roofY + 2, pz, SCAFFOLD);
                buf.set(bx, roofY + 2, pz, SCAFFOLD);
            }
            if (crane) {
                Shapes.crane(buf, ctx, ax + 2, roofY + 1, az + 2, 10, Math.min(16, (bx - ax) + 6), ((x + z) & 1) == 0);
            }
        }
        // Dach-Technik
        if (ctx.stage >= 2) {
            Shapes.acUnit(buf, bx - 2, roofY + 1, az + 2);
            Shapes.acUnit(buf, bx - 4, roofY + 1, az + 2);
        }
        if (ctx.holo()) Shapes.dish(buf, ax + 2, roofY + 1, bz - 3);

        // Eingang + Vordach
        lobby(buf, ctx);

        // Werbetafel
        if (billboard && h >= 24) {
            int by = setY != Integer.MAX_VALUE ? G + setY - 8 : G + h - 14;
            int bw = Math.min(10, w - 4);
            Shapes.billboard(buf, ctx, x + (w - bw) / 2, by, z - 1, bw, 6, false, -1, neon);
        }
    }

    private void facade(BlockBuffer buf, BuildContext ctx, int px, int y, int pz, int i, int len,
                        boolean floorLine, boolean ruin, int ry, int h, int outX, int outZ) {
        boolean corner = i == 0 || i == len;
        BlockData b;
        if (corner) {
            if (!ruin && ctx.neon() && ry > 3) {
                Shapes.neon(buf, px, y, pz, neon, outX, outZ);
                return;
            }
            b = frame;
        } else if (floorLine) {
            b = frame;
        } else {
            boolean window = switch (style) {
                case 1 -> i % 3 != 0;
                case 2 -> ((i + ry / 4) % 2) == 0 || i % 4 == 1;
                default -> i % 4 != 0;
            };
            if (!window) b = frame;
            else if (ruin) {
                double n = ctx.h(px, y, pz, 96);
                b = n < 0.3 ? AIR : n < 0.75 ? GLASS_DEAD : GLASS_DEAD2;
            } else b = glass;
        }
        if (ruin && b == frame && ctx.h(px, y, pz, 97) < 0.15) b = BRICK_OLD;
        buf.set(px, y, pz, b);
    }

    private void lobby(BlockBuffer buf, BuildContext ctx) {
        int mx = x + w / 2;
        // Tür an der Nordseite
        for (int y = G; y < G + 3; y++) {
            buf.set(mx - 1, y, z, y < G + 2 ? AIR : GLASS_CLEAR);
            buf.set(mx, y, z, y < G + 2 ? AIR : GLASS_CLEAR);
        }
        buf.set(mx - 1, G - 1, z, of("polished_andesite"));
        buf.set(mx, G - 1, z, of("polished_andesite"));
        if (ctx.cleanRoads()) {
            // Vordach mit Licht
            buf.fill(mx - 3, G + 3, z - 2, mx + 2, G + 3, z - 1, of("polished_blackstone_slab[type=top,waterlogged=false]"));
            buf.set(mx - 1, G + 3, z - 2, ctx.neon() ? Palette.neon(neon) : CEIL_LIGHT);
            buf.set(mx, G + 3, z - 2, ctx.neon() ? Palette.neon(neon) : CEIL_LIGHT);
            buf.setIfAir(mx - 1, G + 2, z - 2, LIGHT15);
        }
    }
}
