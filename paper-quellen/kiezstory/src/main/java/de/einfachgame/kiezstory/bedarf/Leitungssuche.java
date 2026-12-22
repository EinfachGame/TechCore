package de.einfachgame.kiezstory.bedarf;

import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.Blocks;
import de.einfachgame.techcoreplugin.block.Kind;
import de.einfachgame.techcoreplugin.fluid.FluidHolder;
import de.einfachgame.techcoreplugin.fluid.FluidType;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Sucht vom Hausanschluss aus über TechCore-Rohre nach Tanks/Pumpen
 * und nimmt dort Wasser oder Gas heraus.
 *
 * Ablauf:
 *  1. Rund um den Hausanschluss (Radius aus config) ein passendes Rohr suchen
 *     (Wasser = PIPE, Gas = GAS_PIPE).
 *  2. Vom Rohr aus alle verbundenen Rohre ablaufen (höchstens max-rohre).
 *  3. Alle Maschinen neben den Rohren merken, die als Quelle erlaubt sind.
 *  4. Aus diesen Quellen die nötige Menge entnehmen – Tanks zuerst.
 */
public final class Leitungssuche {

    private static final BlockFace[] SEITEN = {
            BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST,
            BlockFace.WEST, BlockFace.UP, BlockFace.DOWN
    };

    private final BedarfEinstellungen e;

    public Leitungssuche(BedarfEinstellungen e) {
        this.e = e;
    }

    /** Versucht, dem Haus Wasser zu liefern. true = hat geklappt. */
    public boolean liefereWasser(Block anschluss, int menge) {
        return liefere(anschluss, Kind.PIPE, Set.of(FluidType.WATER), menge);
    }

    /** Versucht, dem Haus Gas zu liefern. true = hat geklappt. */
    public boolean liefereGas(Block anschluss, int menge) {
        return liefere(anschluss, Kind.GAS_PIPE, e.gasarten, menge);
    }

    private boolean liefere(Block anschluss, Kind rohrArt, Set<FluidType> arten, int menge) {
        if (anschluss == null || arten.isEmpty()) return false;
        if (menge <= 0) return true; // nichts nötig -> gilt als versorgt

        List<FluidHolder> quellen = findeQuellen(anschluss, rohrArt);
        if (quellen.isEmpty()) return false;

        // Erst nur prüfen (simulate = true), ob insgesamt genug da ist ...
        int verfuegbar = 0;
        for (FluidHolder q : quellen) {
            for (FluidType t : arten) {
                verfuegbar += q.drain(t, menge - verfuegbar, true);
                if (verfuegbar >= menge) break;
            }
            if (verfuegbar >= menge) break;
        }
        if (verfuegbar < menge) return false;

        // ... dann wirklich entnehmen (simulate = false).
        int rest = menge;
        for (FluidHolder q : quellen) {
            for (FluidType t : arten) {
                rest -= q.drain(t, rest, false);
                if (rest <= 0) return true;
            }
        }
        return rest <= 0;
    }

    /** Alle erlaubten Quellen, die über Rohre mit dem Anschluss verbunden sind. Tanks zuerst. */
    private List<FluidHolder> findeQuellen(Block anschluss, Kind rohrArt) {
        World w = anschluss.getWorld();
        ArrayDeque<Block> offen = new ArrayDeque<>();
        Set<Block> gesehen = new HashSet<>();
        Set<Tile> gefunden = new LinkedHashSet<>();

        // 1. Startrohre rund um den Anschluss suchen
        int r = e.anschlussRadius;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    Block b = anschluss.getRelative(dx, dy, dz);
                    if (!geladen(w, b)) continue;
                    if (istArt(b, rohrArt) && gesehen.add(b)) offen.add(b);
                }
            }
        }

        // 2. + 3. Rohrnetz ablaufen und Quellen daneben merken
        int gezaehlt = 0;
        while (!offen.isEmpty() && gezaehlt < e.maxRohre) {
            Block rohr = offen.poll();
            gezaehlt++;
            for (BlockFace f : SEITEN) {
                Block n = rohr.getRelative(f);
                if (!geladen(w, n) || gesehen.contains(n)) continue;
                if (istArt(n, rohrArt)) {
                    gesehen.add(n);
                    offen.add(n);
                } else {
                    Tile t = tileBei(n);
                    if (t != null && t instanceof FluidHolder && erlaubt(n)) {
                        gefunden.add(t);
                    }
                }
            }
        }

        // 4. Tanks (Speicher) zuerst, dann Pumpen/Maschinen
        List<FluidHolder> tanks = new ArrayList<>();
        List<FluidHolder> andere = new ArrayList<>();
        for (Tile t : gefunden) {
            FluidHolder h = (FluidHolder) t;
            if (h.isStorage()) tanks.add(h); else andere.add(h);
        }
        tanks.addAll(andere);
        return tanks;
    }

    private boolean erlaubt(Block b) {
        BlockDef d = Blocks.defOf(b);
        return d != null && e.quellen.contains(d.kind());
    }

    private static boolean istArt(Block b, Kind art) {
        BlockDef d = Blocks.defOf(b);
        return d != null && d.kind() == art;
    }

    private static Tile tileBei(Block b) {
        TileStore store = TileStore.get();
        if (store == null) return null;
        Tile t = store.at(b);
        if (t == null) {
            // Mehrblock-Maschinen: Haupt-Block nachschauen
            Block basis = Blocks.base(b);
            if (basis != null && !basis.equals(b)) t = store.at(basis);
        }
        return t;
    }

    private static boolean geladen(World w, Block b) {
        return w.isChunkLoaded(b.getX() >> 4, b.getZ() >> 4);
    }
}
