package de.einfachgame.kiezstory.map.structures;

import de.einfachgame.kiezstory.map.CityLayout;
import de.einfachgame.kiezstory.map.District;
import de.einfachgame.kiezstory.map.build.BlockBuffer;
import de.einfachgame.kiezstory.map.build.BuildContext;
import de.einfachgame.kiezstory.map.build.Piece;
import org.bukkit.block.data.BlockData;

import static de.einfachgame.kiezstory.map.build.Palette.*;
import static de.einfachgame.kiezstory.map.build.Shapes.FLOOR_Y;

/**
 * Grundlage für alles, was auf einem Häuserblock (40 x 40) steht.
 */
public abstract class CellPiece implements Piece {

    protected final int cx, cz;
    protected final District district;
    /** Wie hoch über dem Boden dieser Block maximal bauen darf. */
    protected final int maxHeight;

    // werden in createBuffer gesetzt (Welt-Koordinaten des Blocks)
    protected int x0, z0, x1, z1;

    protected CellPiece(int cx, int cz, District district, int maxHeight) {
        this.cx = cx;
        this.cz = cz;
        this.district = district;
        this.maxHeight = maxHeight;
    }

    @Override
    public String label() {
        return district.displayName() + " (" + (cx + 1) + "|" + (cz + 1) + ")";
    }

    @Override
    public BlockBuffer createBuffer(BuildContext ctx) {
        x0 = ctx.wx(CityLayout.cellMin(cx));
        z0 = ctx.wz(CityLayout.cellMin(cz));
        x1 = x0 + CityLayout.CELL - 1;
        z1 = z0 + CityLayout.CELL - 1;
        int minY = FLOOR_Y - 9;
        return new BlockBuffer(x0, minY, z0, CityLayout.CELL, CityLayout.GROUND + maxHeight - minY, CityLayout.CELL);
    }

    protected boolean restored(BuildContext ctx) {
        return district.restored(ctx.stage);
    }

    /** Wie viele Stufen der Bezirk schon wiederaufgebaut ist (0 = gerade frisch, negativ = Ruine). */
    protected int sinceUnlock(BuildContext ctx) {
        return ctx.stage - district.unlockStage();
    }

    /** Pflaster für Plätze: neu (Muster) oder kaputt. */
    protected BlockData paving(BuildContext ctx, int x, int z) {
        if (restored(ctx) && ctx.stage >= 2) {
            return ((x + z) % 4 == 0) ? of("polished_blackstone") : of("polished_andesite");
        }
        double n = ctx.h(x, 2, z, 81);
        if (n < 0.15) return COARSE;
        if (n < 0.28) return GRAVEL;
        if (n < 0.4) return of("cracked_stone_bricks");
        return of("andesite");
    }

    protected void pave(BlockBuffer buf, BuildContext ctx) {
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++)
                buf.set(x, FLOOR_Y, z, paving(ctx, x, z));
    }
}
