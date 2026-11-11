package de.einfachgame.techcore.farm;

import de.einfachgame.techcore.industry.IndustrialMachineBlockEntity;
import de.einfachgame.techcore.industry.MachineStatus;
import de.einfachgame.techcore.registry.ModIndustry;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Holzfäller: Steht vor einem Baumstamm (Vorderseite zum Stamm). Ist dort ein Stamm, fällt er den ganzen Baum
 * (bis 256 Stämme und das natürliche Laub drumherum), von oben nach unten, 4 Blöcke je Schritt. Danach pflanzt er
 * einen Setzling aus seinem Inventar (oder aus der Ernte) neu. Mit Reichweiten-Upgrade prüft er auch weitere Felder
 * in einer Reihe vor sich. 4 Strom je Block.
 */
public class TreeCutterBlockEntity extends IndustrialMachineBlockEntity {

    private static final int MAX_LOGS = 256;
    private final List<BlockPos> pending = new ArrayList<>();
    private BlockPos replantAt;
    private int felled;

    public TreeCutterBlockEntity(BlockPos pos, BlockState state) {
        super(ModIndustry.TREE_CUTTER_ENTITY, pos, state, 2000, 5);
    }

    @Override
    protected boolean usesRange() {
        return true;
    }

    @Override
    protected MachineStatus work(ServerLevel world, BlockPos pos, BlockState state) {
        if (!hasFreeSlot(0, SLOTS - 1)) {
            return MachineStatus.OUTPUT_FULL;
        }
        if (pending.isEmpty()) {
            if (replantAt != null) {
                replant(world, replantAt);
                replantAt = null;
            }
            Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            int reach = upgrades.range(1);
            for (int d = 1; d <= reach && pending.isEmpty(); d++) {
                BlockPos base = pos.relative(facing, d);
                if (world.getBlockState(base).is(BlockTags.LOGS)) {
                    collectTree(world, base);
                    replantAt = base;
                }
            }
            if (pending.isEmpty()) {
                return MachineStatus.NO_TARGET;
            }
        }
        int done = 0;
        while (!pending.isEmpty() && done < 4) {
            BlockPos p = pending.get(0);
            BlockState s = world.getBlockState(p);
            boolean log = s.is(BlockTags.LOGS);
            boolean leaf = s.getBlock() instanceof LeavesBlock && !s.getValue(LeavesBlock.PERSISTENT);
            if (!log && !leaf) {
                pending.remove(0);
                continue;
            }
            if (!useEnergy(4)) {
                return MachineStatus.NO_POWER;
            }
            pending.remove(0);
            List<ItemStack> drops = Block.getDrops(s, world, p, world.getBlockEntity(p));
            world.destroyBlock(p, false);
            storeOrDrop(world, pos, drops);
            if (log) {
                felled++;
            }
            done++;
        }
        return MachineStatus.WORKING;
    }

    /** Sucht alle zusammenhängenden Stämme (auch schräg) und das natürliche Laub (bis 5 Blöcke vom Stamm). */
    private void collectTree(ServerLevel world, BlockPos base) {
        Set<BlockPos> logs = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(base);
        logs.add(base);
        while (!queue.isEmpty() && logs.size() < MAX_LOGS) {
            BlockPos c = queue.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = 0; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos n = c.offset(dx, dy, dz);
                        if (!logs.contains(n) && n.getY() >= base.getY() && world.hasChunkAt(n)
                                && world.getBlockState(n).is(BlockTags.LOGS) && logs.size() < MAX_LOGS) {
                            logs.add(n);
                            queue.add(n);
                        }
                    }
                }
            }
        }
        Set<BlockPos> leaves = new HashSet<>();
        ArrayDeque<BlockPos> lq = new ArrayDeque<>();
        java.util.Map<BlockPos, Integer> dist = new java.util.HashMap<>();
        for (BlockPos l : logs) {
            lq.add(l);
            dist.put(l, 0);
        }
        while (!lq.isEmpty() && leaves.size() < 1024) {
            BlockPos c = lq.poll();
            int d = dist.get(c);
            if (d >= 5) {
                continue;
            }
            for (Direction dir : Direction.values()) {
                BlockPos n = c.relative(dir);
                if (dist.containsKey(n) || !world.hasChunkAt(n)) {
                    continue;
                }
                BlockState s = world.getBlockState(n);
                if (s.getBlock() instanceof LeavesBlock && !s.getValue(LeavesBlock.PERSISTENT)) {
                    dist.put(n, d + 1);
                    leaves.add(n);
                    lq.add(n);
                }
            }
        }
        pending.clear();
        pending.addAll(logs);
        pending.addAll(leaves);
        // von oben nach unten
        pending.sort((a, b) -> Integer.compare(b.getY(), a.getY()));
    }

    private void replant(ServerLevel world, BlockPos p) {
        if (!world.getBlockState(p).isAir()) {
            return;
        }
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack s = items.get(slot);
            if (s.getItem() instanceof BlockItem bi && bi.getBlock() instanceof SaplingBlock) {
                BlockState sapling = bi.getBlock().defaultBlockState();
                if (sapling.canSurvive(world, p)) {
                    world.setBlock(p, sapling, Block.UPDATE_ALL);
                    s.shrink(1);
                    setChanged();
                    return;
                }
            }
        }
    }

    @Override
    public void appendDiagnosis(List<Component> lines) {
        super.appendDiagnosis(lines);
        lines.add(Component.translatable("scanner.techcore.felled", felled, pending.size()));
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return true;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof SaplingBlock;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return !(stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof SaplingBlock)
                || stack.getCount() > 8;
    }

    /** Automatisierungs-Upgrade: die Ernte wird selbst in Kisten daneben gelegt. */
    @Override
    protected int[] outputSlots() {
        return java.util.stream.IntStream.range(0, SLOTS).toArray();
    }
}
