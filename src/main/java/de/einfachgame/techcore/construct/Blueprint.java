package de.einfachgame.techcore.construct;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Inhalt einer Blaupause: Größe, Palette (Blockzustände) und für jede Zelle ein Paletten-Index (-1 = Luft).
 * Liegt dauerhaft im Item (Daten-Komponente), überlebt also Neustarts und lässt sich weitergeben.
 * Inhalte von Kisten usw. werden NICHT kopiert (sonst könnte man Gegenstände verdoppeln).
 */
public final class Blueprint {

    public static final int MAX_SIZE = 16;

    public final Vec3i size;
    public final List<BlockState> palette;
    public final int[] cells;

    private Blueprint(Vec3i size, List<BlockState> palette, int[] cells) {
        this.size = size;
        this.palette = palette;
        this.cells = cells;
    }

    public int index(int x, int y, int z) {
        return (y * size.getZ() + z) * size.getX() + x;
    }

    /** Liest das Bauwerk zwischen zwei Ecken aus der Welt. */
    public static Blueprint capture(Level world, BlockPos a, BlockPos b) {
        BlockPos min = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
        Vec3i size = new Vec3i(Math.abs(a.getX() - b.getX()) + 1, Math.abs(a.getY() - b.getY()) + 1,
                Math.abs(a.getZ() - b.getZ()) + 1);
        List<BlockState> palette = new ArrayList<>();
        Map<BlockState, Integer> ids = new LinkedHashMap<>();
        int[] cells = new int[size.getX() * size.getY() * size.getZ()];
        Blueprint bp = new Blueprint(size, palette, cells);
        for (int y = 0; y < size.getY(); y++) {
            for (int z = 0; z < size.getZ(); z++) {
                for (int x = 0; x < size.getX(); x++) {
                    BlockState s = world.getBlockState(min.offset(x, y, z));
                    int id = -1;
                    if (!s.isAir() && itemFor(s) != Items.AIR) {
                        id = ids.computeIfAbsent(s, k -> {
                            palette.add(k);
                            return palette.size() - 1;
                        });
                    }
                    cells[bp.index(x, y, z)] = id;
                }
            }
        }
        return bp;
    }

    /** Welcher Gegenstand wird für diesen Block verbraucht? AIR = Block wird ausgelassen. */
    public static Item itemFor(BlockState s) {
        if (s.is(Blocks.WATER) || s.is(Blocks.LAVA) || s.is(Blocks.FIRE)) {
            return Items.AIR;
        }
        return s.getBlock().asItem();
    }

    /** Obere Türhälften und Bettköpfe kosten nichts extra (die untere Hälfte bzw. das Fußende bezahlt). */
    public static boolean isFreeHalf(BlockState s) {
        if (s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && s.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
            return true;
        }
        return s.hasProperty(BlockStateProperties.BED_PART) && s.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD;
    }

    /** Materialliste: Gegenstand -> Anzahl. */
    public Map<Item, Integer> materials() {
        Map<Item, Integer> m = new LinkedHashMap<>();
        for (int c : cells) {
            if (c >= 0) {
                BlockState s = palette.get(c);
                if (!isFreeHalf(s)) {
                    m.merge(itemFor(s), 1, Integer::sum);
                }
            }
        }
        return m;
    }

    public int blockCount() {
        int n = 0;
        for (int c : cells) {
            if (c >= 0) {
                n++;
            }
        }
        return n;
    }

    public void write(ItemStack stack) {
        CompoundTag root = new CompoundTag();
        root.putInt("X", size.getX());
        root.putInt("Y", size.getY());
        root.putInt("Z", size.getZ());
        ListTag pal = new ListTag();
        for (BlockState s : palette) {
            pal.add(NbtUtils.writeBlockState(s));
        }
        root.put("Palette", pal);
        root.putIntArray("Zellen", cells);
        CompoundTag all = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        all.put("Blaupause", root);
        all.remove("Ecke");
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(all));
    }

    public static Blueprint read(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }
        CompoundTag all = data.copyTag();
        if (!all.contains("Blaupause")) {
            return null;
        }
        CompoundTag root = all.getCompoundOrEmpty("Blaupause");
        Vec3i size = new Vec3i(root.getIntOr("X", 1), root.getIntOr("Y", 1), root.getIntOr("Z", 1));
        List<BlockState> palette = new ArrayList<>();
        ListTag pal = root.getListOrEmpty("Palette");
        for (Tag e : pal) {
            if (e instanceof CompoundTag c) {
                palette.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK, c));
            }
        }
        int[] cells = root.getIntArray("Zellen").orElse(new int[0]);
        if (cells.length != size.getX() * size.getY() * size.getZ()) {
            return null;
        }
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] >= palette.size()) {
                cells[i] = -1;
            }
        }
        return new Blueprint(size, palette, cells);
    }

    /** Eine Kennzahl, um zu merken, welche Blaupause gerade gebaut wird. */
    public int fingerprint() {
        int h = size.hashCode();
        for (int c : cells) {
            h = h * 31 + c;
        }
        for (BlockState s : palette) {
            h = h * 31 + s.hashCode();
        }
        return h;
    }
}
