package de.einfachgame.kiezstory;

import de.einfachgame.techcoreplugin.Items;
import de.einfachgame.techcoreplugin.block.BlockDef;
import de.einfachgame.techcoreplugin.block.Blocks;
import de.einfachgame.techcoreplugin.energy.EnergyGrid;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Alles, was KiezStory vom TechCore-Plugin benutzt, steht hier an einer Stelle. */
public final class TechCoreBridge {

    private static final BlockFace[] FACES = {
            BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST, BlockFace.UP, BlockFace.DOWN
    };

    private TechCoreBridge() {
    }

    /** Erstellt einen Gegenstand: TechCore-ID (z. B. "generator") oder "minecraft:coal". */
    public static ItemStack item(String id, int amount) {
        if (id.startsWith("minecraft:")) {
            Material m = Material.matchMaterial(id);
            return m == null ? null : new ItemStack(m, amount);
        }
        try {
            return Items.create(id, amount);
        } catch (Exception e) {
            return null;
        }
    }

    /** TechCore-ID eines Gegenstands, oder null. */
    public static String idOf(ItemStack stack) {
        if (stack == null || stack.getType() == Material.AIR) {
            return null;
        }
        try {
            return Items.id(stack);
        } catch (Exception e) {
            return null;
        }
    }

    /** Setzt ein TechCore-Kabelstück (wird als Hausanschluss benutzt). */
    public static void placeCable(Block b) {
        try {
            Blocks.place(b, de.einfachgame.techcoreplugin.TechCorePlugin.block("cable"), BlockFace.NORTH);
        } catch (Exception e) {
            b.setType(Material.WAXED_CHISELED_COPPER, false);
        }
    }

    /** true, wenn an dieser Stelle ein TechCore-Block steht. */
    public static boolean isTechCore(Block b) {
        try {
            return Blocks.defOf(b) != null;
        } catch (Exception e) {
            return false;
        }
    }

    /** Alle TechCore-Maschinen (in geladenen Chunks) auf einem Grundstück. */
    public static List<Tile> tilesInPlot(World w, int plot) {
        List<Tile> list = new ArrayList<>();
        TileStore store = TileStore.get();
        if (store == null) {
            return list;
        }
        for (Tile t : store.all()) {
            if (t.world() == w) {
                Block b = t.block();
                if (Plots.inPlot(plot, b.getX(), b.getZ())) {
                    list.add(t);
                }
            }
        }
        return list;
    }

    public static String idOf(Tile t) {
        BlockDef def = t.def();
        return def == null ? "" : def.id();
    }

    /**
     * Versucht, ein Haus über seinen Hausanschluss mit Strom zu versorgen.
     * Liegt ein TechCore-Kabel (oder eine Maschine) direkt am Anschluss und hat das Netz
     * genug Strom in Akkus oder Generatoren, wird {@code need} Strom abgezogen und true geliefert.
     */
    public static boolean supply(Block anschluss, int need) {
        // Der Anschluss ist selbst ein TechCore-Kabel: dann direkt dessen Netz nehmen
        BlockDef own = Blocks.defOf(anschluss);
        if (own != null && own.kind().electric()) {
            return take(EnergyGrid.tilesFrom(anschluss), need);
        }
        for (BlockFace face : FACES) {
            Block n = anschluss.getRelative(face);
            BlockDef def = Blocks.defOf(n);
            if (def == null || !def.kind().electric()) {
                continue;
            }
            List<Tile> net = EnergyGrid.tilesFrom(n);
            if (take(net, need)) {
                return true;
            }
        }
        return false;
    }

    private static boolean take(List<Tile> net, int need) {
        long available = 0;
        for (Tile t : net) {
            if (t.role() == Tile.Role.STORAGE || t.role() == Tile.Role.PRODUCER) {
                available += t.energy();
            }
        }
        if (available < need || available <= 0) {
            return false;
        }
        int rest = need;
        // erst aus Akkus, dann aus Generatoren
        for (Tile.Role role : new Tile.Role[]{Tile.Role.STORAGE, Tile.Role.PRODUCER}) {
            for (Tile t : net) {
                if (rest <= 0) {
                    return true;
                }
                if (t.role() == role && t.energy() > 0) {
                    int part = Math.min(rest, t.energy());
                    t.addEnergy(-part);
                    rest -= part;
                }
            }
        }
        return true;
    }
}
