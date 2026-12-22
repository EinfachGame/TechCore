package de.einfachgame.kieztutorial.daten;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.ArrayList;
import java.util.List;

/** Eine Block-Position (ganze Zahlen). */
public record BlockPos(int x, int y, int z) {

    public static BlockPos von(Block b) {
        return new BlockPos(b.getX(), b.getY(), b.getZ());
    }

    public static BlockPos von(Location l) {
        return new BlockPos(l.getBlockX(), l.getBlockY(), l.getBlockZ());
    }

    /** Liest "x y z". Gibt null zurueck, wenn der Text kaputt ist. */
    public static BlockPos parse(String text) {
        if (text == null) return null;
        String[] t = text.trim().split("[\\s,]+");
        if (t.length != 3) return null;
        try {
            return new BlockPos(Integer.parseInt(t[0]), Integer.parseInt(t[1]), Integer.parseInt(t[2]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public String alsText() {
        return x + " " + y + " " + z;
    }

    /** Ecke des Blocks (fuer Block-Anzeigen). */
    public Location ecke(World w) {
        return new Location(w, x, y, z);
    }

    /** Mitte des Blocks. */
    public Location mitte(World w) {
        return new Location(w, x + 0.5, y + 0.5, z + 0.5);
    }

    public double abstandQuadrat(Location l) {
        double dx = x + 0.5 - l.getX(), dy = y + 0.5 - l.getY(), dz = z + 0.5 - l.getZ();
        return dx * dx + dy * dy + dz * dz;
    }

    /** Verbindet Routenpunkte mit geraden Linien zu einer lueckenlosen Block-Liste. */
    public static List<BlockPos> route(List<BlockPos> punkte) {
        List<BlockPos> erg = new ArrayList<>();
        if (punkte.isEmpty()) return erg;
        erg.add(punkte.get(0));
        for (int i = 1; i < punkte.size(); i++) {
            BlockPos a = punkte.get(i - 1), b = punkte.get(i);
            int dx = b.x - a.x, dy = b.y - a.y, dz = b.z - a.z;
            int n = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
            for (int s = 1; s <= n; s++) {
                BlockPos p = new BlockPos(
                        a.x + (int) Math.round(dx * (double) s / n),
                        a.y + (int) Math.round(dy * (double) s / n),
                        a.z + (int) Math.round(dz * (double) s / n));
                if (!erg.contains(p)) erg.add(p);
            }
        }
        return erg;
    }
}
