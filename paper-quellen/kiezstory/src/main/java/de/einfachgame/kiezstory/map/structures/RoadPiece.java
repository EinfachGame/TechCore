package de.einfachgame.kiezstory.map.structures;

import de.einfachgame.kiezstory.map.CityLayout;
import de.einfachgame.kiezstory.map.build.BlockBuffer;
import de.einfachgame.kiezstory.map.build.BuildContext;
import de.einfachgame.kiezstory.map.build.Palette;
import de.einfachgame.kiezstory.map.build.Piece;
import de.einfachgame.kiezstory.map.build.Shapes;
import org.bukkit.block.data.BlockData;

import java.util.Random;

import static de.einfachgame.kiezstory.map.build.Palette.*;
import static de.einfachgame.kiezstory.map.build.Shapes.G;
import static de.einfachgame.kiezstory.map.build.Shapes.FLOOR_Y;

/**
 * Eine komplette Straße (eine Linie im Raster), entweder in X- oder in Z-Richtung.
 * Kreuzungen gehören zu den X-Straßen.
 *
 * Querschnitt (8 breit): 0-1 Gehweg | 2-5 Fahrbahn | 6-7 Gehweg
 *
 * Stufe 0: Risse, Schutt, Autowracks, kaputte Laternen
 * Stufe 1: Laternen an, Hauptstraße frei
 * Stufe 2: Bäumchen in den Pflanzkübeln
 * Stufe 3: neuer Belag, frische Markierungen, Zebrastreifen, alle Straßen frei
 * Stufe 4: Neon-Laternen
 * Stufe 5: leuchtende Bordsteinkanten, Hochbahn auf der Hauptstraße
 */
public final class RoadPiece implements Piece {

    private static final int TOP = G + 20;

    private final int line;
    private final boolean alongX;

    public RoadPiece(int line, boolean alongX) {
        this.line = line;
        this.alongX = alongX;
    }

    @Override
    public String label() {
        return "Straße " + (alongX ? "Ost-West " : "Nord-Süd ") + (line + 1);
    }

    @Override
    public BlockBuffer createBuffer(BuildContext ctx) {
        int len = ctx.layout.size();
        int off = CityLayout.roadMin(line);
        int minY = FLOOR_Y - 9;
        if (alongX) {
            return new BlockBuffer(ctx.wx(0), minY, ctx.wz(off), len, TOP - minY + 1, CityLayout.ROAD);
        }
        return new BlockBuffer(ctx.wx(off), minY, ctx.wz(0), CityLayout.ROAD, TOP - minY + 1, len);
    }

    /** Welt-Koordinaten aus (Länge a, Breite w) */
    private int X(BuildContext ctx, int a, int w) {
        return alongX ? ctx.wx(a) : ctx.wx(CityLayout.roadMin(line) + w);
    }

    private int Z(BuildContext ctx, int a, int w) {
        return alongX ? ctx.wz(CityLayout.roadMin(line) + w) : ctx.wz(a);
    }

    private void put(BlockBuffer b, BuildContext ctx, int a, int w, int y, BlockData d) {
        b.set(X(ctx, a, w), y, Z(ctx, a, w), d);
    }

    private static boolean inCrossing(int a) {
        return (a % CityLayout.PITCH) < CityLayout.ROAD;
    }

    @Override
    public void draw(BlockBuffer buf, BuildContext ctx) {
        Shapes.reset(buf, ASPHALT);
        int len = ctx.layout.size();
        boolean main = line == ctx.layout.mainRoad();
        // Bis Stufe 2 liegt Schutt auf den Nebenstraßen, auf der Hauptstraße nur in Stufe 0
        boolean debris = ctx.stage == 0 || (!ctx.cleanRoads() && !main);
        double crackChance = ctx.stage == 0 ? 0.22 : ctx.cleanRoads() ? 0.0 : 0.08;
        String glowColor = main ? "purple" : alongX ? "cyan" : "magenta";

        for (int a = 0; a < len; a++) {
            boolean crossing = inCrossing(a);
            int ca = a % CityLayout.PITCH;
            for (int w = 0; w < CityLayout.ROAD; w++) {
                boolean walk = w <= 1 || w >= 6;
                int x = X(ctx, a, w), z = Z(ctx, a, w);
                BlockData top;
                if (crossing) {
                    boolean corner = walk && (ca <= 1 || ca >= 6);
                    top = corner ? sidewalk(ctx, w) : ASPHALT;
                } else if (walk) {
                    top = sidewalk(ctx, w);
                } else {
                    top = ASPHALT;
                    // Markierung in der Mitte (gestrichelt)
                    if (w == 3 && (a % 6) < 3) {
                        if (ctx.cleanRoads()) top = MARK_YELLOW;
                        else if (ctx.h(x, 0, z, 61) < 0.35) top = of("light_gray_concrete");
                    }
                    // Zebrastreifen direkt neben Kreuzungen
                    if (ctx.cleanRoads() && (ca == 8 || ca == 9 || ca == 46 || ca == 47) && (w % 2 == 0)) {
                        top = MARK_WHITE;
                    }
                }
                if (top == ASPHALT && crackChance > 0) {
                    double n = ctx.h(x, 1, z, 62);
                    if (n < crackChance * 0.5) top = CRACK;
                    else if (n < crackChance * 0.8) top = ASPHALT_OLD;
                    else if (n < crackChance) top = GRAVEL;
                }
                if (crossing && !walk && ctx.cleanRoads() && (ca == 2 || ca == 5) && (w == 2 || w == 5)) {
                    top = of("light_gray_concrete"); // Kreuzungs-Markierung
                }
                buf.set(x, FLOOR_Y, z, top);

                // Leuchtende Bordsteinkante ab Stufe 5
                if (ctx.holo() && (w == 1 || w == 6) && !crossing && (a & 1) == 0) {
                    buf.set(x, FLOOR_Y, z, Palette.neonGlass(glowColor));
                    buf.set(x, FLOOR_Y - 1, z, CEIL_LIGHT);
                }
            }
            if (crossing) continue;

            // Laternen
            if (ca % 16 == 4) Shapes.lamp(buf, ctx, X(ctx, a, 1), Z(ctx, a, 1), alongX ? 0 : 1, alongX ? 1 : 0);
            if (ca % 16 == 12) Shapes.lamp(buf, ctx, X(ctx, a, 6), Z(ctx, a, 6), alongX ? 0 : -1, alongX ? -1 : 0);

            // Pflanzkübel
            if (ca == 20 || ca == 36) {
                int x = X(ctx, a, 0), z = Z(ctx, a, 0);
                if (ctx.stage >= 2) {
                    buf.set(x, FLOOR_Y, z, MOSS);
                    buf.set(x, G, z, ctx.neon() ? of("flowering_azalea") : of("azalea"));
                } else {
                    buf.set(x, FLOOR_Y, z, COARSE);
                    buf.set(x, G, z, DEAD_BUSH);
                }
            }
            // Bank + Mülleimer
            if (ca == 28) {
                int x = X(ctx, a, 7), z = Z(ctx, a, 7);
                String face = alongX ? "north" : "west";
                if (ctx.lights()) {
                    buf.set(x, G, z, of("dark_oak_stairs[facing=" + oppos(face) + ",half=bottom,shape=straight,waterlogged=false]"));
                    put(buf, ctx, a + 1, 7, G, of("cauldron"));
                } else {
                    buf.set(x, G, z, of("dark_oak_slab[type=bottom,waterlogged=false]"));
                }
            }
            // Hydrant
            if (ca == 32) put(buf, ctx, a, 0, G, of("red_nether_brick_wall[up=true]"));
            // Bus-/Bahn-Haltestelle mit Wartehäuschen ab Stufe 3 an der Hauptstraße
            if (main && ctx.cleanRoads() && ca == 24) shelter(buf, ctx, a);
        }

        if (debris) drawDebris(buf, ctx, len, main);
        if (ctx.holo() && main) drawMonorail(buf, ctx, len);
        if (ctx.holo() && alongX) drawCrossingTrack(buf, ctx);

        // Die Kreuzungsflächen gehören den X-Straßen -> bei Z-Straßen nicht anfassen
        if (!alongX) {
            for (int a = 0; a < len; a++) {
                if (!inCrossing(a)) continue;
                for (int w = 0; w < CityLayout.ROAD; w++) {
                    int x = X(ctx, a, w), z = Z(ctx, a, w);
                    for (int y = buf.minY; y <= buf.maxY(); y++) buf.set(x, y, z, null);
                }
            }
        }
    }

    private static String oppos(String f) {
        return switch (f) {
            case "north" -> "south";
            case "south" -> "north";
            case "west" -> "east";
            default -> "west";
        };
    }

    private BlockData sidewalk(BuildContext ctx, int w) {
        boolean edge = w == 0 || w == 7;
        if (ctx.cleanRoads()) return edge ? SIDEWALK_NEW_EDGE : SIDEWALK_NEW;
        return edge ? SIDEWALK_EDGE : SIDEWALK;
    }

    private void shelter(BlockBuffer buf, BuildContext ctx, int a) {
        for (int i = 0; i < 4; i++) {
            put(buf, ctx, a + i, 7, G, of("glass_pane"));
            put(buf, ctx, a + i, 7, G + 1, of("glass_pane"));
            put(buf, ctx, a + i, 6, G + 2, of("polished_blackstone_slab[type=bottom,waterlogged=false]"));
            put(buf, ctx, a + i, 7, G + 2, of("polished_blackstone_slab[type=bottom,waterlogged=false]"));
        }
        put(buf, ctx, a + 1, 6, G + 2, ctx.neon() ? of("cyan_stained_glass") : of("polished_blackstone_slab[type=bottom,waterlogged=false]"));
        put(buf, ctx, a + 1, 6, G + 1, ctx.neon() ? LIGHT15 : AIR);
    }

    private void drawDebris(BlockBuffer buf, BuildContext ctx, int len, boolean main) {
        int segments = ctx.layout.grid();
        for (int s = 0; s < segments; s++) {
            Random r = ctx.rng(line * 31 + (alongX ? 7 : 3), s, 99);
            int segStart = s * CityLayout.PITCH + CityLayout.ROAD;
            int piles = 1 + r.nextInt(3);
            for (int i = 0; i < piles; i++) {
                int a = segStart + 3 + r.nextInt(CityLayout.CELL - 6);
                int w = 2 + r.nextInt(4);
                Shapes.rubble(buf, ctx, X(ctx, a, w), Z(ctx, a, w), 1 + r.nextInt(2));
            }
            if (r.nextDouble() < 0.7) {
                int a = segStart + 4 + r.nextInt(CityLayout.CELL - 10);
                int w = r.nextBoolean() ? 2 : 4;
                Shapes.wreck(buf, ctx, X(ctx, a, w), Z(ctx, a, w), alongX);
            }
            // Spinnweben an den Laternen
            if (r.nextDouble() < 0.5) {
                int a = segStart + r.nextInt(CityLayout.CELL);
                put(buf, ctx, a, 1, G, COBWEB);
            }
        }
    }

    private void drawMonorail(BlockBuffer buf, BuildContext ctx, int len) {
        int ty = G + 16;
        for (int a = 0; a < len; a++) {
            int ca = a % CityLayout.PITCH;
            // Fahrbahn der Bahn
            for (int w = 2; w <= 5; w++) put(buf, ctx, a, w, ty, of("smooth_quartz"));
            put(buf, ctx, a, 2, ty + 1, of("polished_blackstone_wall[up=true]"));
            put(buf, ctx, a, 5, ty + 1, of("polished_blackstone_wall[up=true]"));
            if (a % 6 == 0) {
                put(buf, ctx, a, 3, ty, CEIL_LIGHT);
                put(buf, ctx, a, 4, ty, CEIL_LIGHT);
            }
            // Pfeiler
            if (!inCrossing(a) && ca % 24 == 20) {
                for (int y = G; y < ty - 1; y++) {
                    put(buf, ctx, a, 0, y, of("polished_deepslate"));
                    put(buf, ctx, a, 7, y, of("polished_deepslate"));
                }
                for (int w = 0; w <= 7; w++) put(buf, ctx, a, w, ty - 1, of("polished_blackstone"));
                put(buf, ctx, a, 0, ty - 2, Palette.neon("purple"));
                put(buf, ctx, a, 7, ty - 2, Palette.neon("purple"));
                put(buf, ctx, a, 1, ty - 2, LIGHT15);
                put(buf, ctx, a, 6, ty - 2, LIGHT15);
            }
        }
    }

    /** Wo die Hochbahn der Nord-Süd-Hauptstraße eine Kreuzung quert. */
    private void drawCrossingTrack(BlockBuffer buf, BuildContext ctx) {
        int main = ctx.layout.mainRoad();
        int a0 = CityLayout.roadMin(main);
        int ty = G + 16;
        for (int w = 0; w < CityLayout.ROAD; w++) {
            for (int d = 2; d <= 5; d++) {
                put(buf, ctx, a0 + d, w, ty, of("smooth_quartz"));
            }
            put(buf, ctx, a0 + 2, w, ty + 1, line == main ? AIR : of("polished_blackstone_wall[up=true]"));
            put(buf, ctx, a0 + 5, w, ty + 1, line == main ? AIR : of("polished_blackstone_wall[up=true]"));
        }
    }
}
