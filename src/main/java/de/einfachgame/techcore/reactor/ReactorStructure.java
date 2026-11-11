package de.einfachgame.techcore.reactor;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Prüft den Aufbau eines Reaktors. Regeln:
 * <ul>
 *   <li>Ein Quader: Hülle aus Reaktor-Gehäuse/Verstärkung (außen höchstens 7 x 7 x 7, innen mindestens 1 Block).</li>
 *   <li>Der Kontrollblock sitzt in einer Wand (nicht an einer Kante) und schaut nach außen.</li>
 *   <li>In den Wänden: mindestens ein Kühlwasser-Einlass und ein Dampf-Auslass; Not-Aus erlaubt.</li>
 *   <li>Innen nur: Luft, Reaktorkerne (mindestens einer), Steuerstäbe (mindestens einer), Kühlrohre,
 *   Wärmetauscher.</li>
 * </ul>
 */
public final class ReactorStructure {

    public static final int MAX_INNER = 5;

    public static final int OK = 0;
    public static final int ERR_NOT_CLOSED = 1;
    public static final int ERR_HOLE = 2;
    public static final int ERR_INNER_BLOCK = 3;
    public static final int ERR_NO_CORE = 4;
    public static final int ERR_NO_INLET = 5;
    public static final int ERR_NO_OUTLET = 6;
    public static final int ERR_NO_ROD = 7;
    public static final int ERR_SHAPE = 8;
    public static final int ERR_CONTROLLER = 9;

    public int error = ERR_NOT_CLOSED;
    public BlockPos errorAt = BlockPos.ZERO;
    public int cores;
    public int rods;
    public int tubes;
    public int exchangers;
    public int reinforced;
    public int volume;
    public final List<BlockPos> inlets = new ArrayList<>();
    public final List<BlockPos> outlets = new ArrayList<>();
    public final List<BlockPos> interior = new ArrayList<>();
    public final List<BlockPos> shell = new ArrayList<>();

    public boolean valid() {
        return error == OK;
    }

    private static boolean shellBlock(BlockState s) {
        Block b = s.getBlock();
        return b instanceof ReactorControllerBlock || b instanceof ReactorPortBlock
                || b instanceof ReactorPartBlock p && p.isShell();
    }

    private static boolean edgeBlock(BlockState s) {
        return s.getBlock() instanceof ReactorPartBlock p
                && (p.role == ReactorPartBlock.Role.CASING || p.role == ReactorPartBlock.Role.REINFORCED);
    }

    public static ReactorStructure check(Level level, BlockPos controller, Direction facing) {
        ReactorStructure r = new ReactorStructure();
        BlockPos seed = controller.relative(facing.getOpposite());
        if (shellBlock(level.getBlockState(seed))) {
            r.error = ERR_NOT_CLOSED;
            r.errorAt = seed;
            return r;
        }
        // Inneres absuchen (alles, was kein Hüllenblock ist)
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(seed);
        queue.add(seed);
        int minX = seed.getX(), maxX = minX, minY = seed.getY(), maxY = minY, minZ = seed.getZ(), maxZ = minZ;
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            minX = Math.min(minX, p.getX());
            maxX = Math.max(maxX, p.getX());
            minY = Math.min(minY, p.getY());
            maxY = Math.max(maxY, p.getY());
            minZ = Math.min(minZ, p.getZ());
            maxZ = Math.max(maxZ, p.getZ());
            if (maxX - minX >= MAX_INNER || maxY - minY >= MAX_INNER || maxZ - minZ >= MAX_INNER
                    || seen.size() > MAX_INNER * MAX_INNER * MAX_INNER) {
                r.error = ERR_NOT_CLOSED;
                r.errorAt = p;
                return r;
            }
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (!seen.contains(n) && !shellBlock(level.getBlockState(n))) {
                    seen.add(n);
                    queue.add(n);
                }
            }
        }
        // Inneres muss ein voller Quader sein
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!seen.contains(p)) {
                        r.error = ERR_SHAPE;
                        r.errorAt = p;
                        return r;
                    }
                    r.interior.add(p);
                    BlockState s = level.getBlockState(p);
                    if (s.isAir()) {
                        continue;
                    }
                    if (s.getBlock() instanceof ReactorPartBlock part) {
                        switch (part.role) {
                            case CORE -> r.cores++;
                            case ROD -> r.rods++;
                            case TUBE -> r.tubes++;
                            case EXCHANGER -> r.exchangers++;
                            default -> {
                                r.error = ERR_INNER_BLOCK;
                                r.errorAt = p;
                                return r;
                            }
                        }
                    } else {
                        r.error = ERR_INNER_BLOCK;
                        r.errorAt = p;
                        return r;
                    }
                }
            }
        }
        r.volume = r.interior.size();
        // Hülle prüfen
        for (int x = minX - 1; x <= maxX + 1; x++) {
            for (int y = minY - 1; y <= maxY + 1; y++) {
                for (int z = minZ - 1; z <= maxZ + 1; z++) {
                    boolean bx = x == minX - 1 || x == maxX + 1;
                    boolean by = y == minY - 1 || y == maxY + 1;
                    boolean bz = z == minZ - 1 || z == maxZ + 1;
                    int faces = (bx ? 1 : 0) + (by ? 1 : 0) + (bz ? 1 : 0);
                    if (faces == 0) {
                        continue;
                    }
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState s = level.getBlockState(p);
                    if (faces >= 2 ? !edgeBlock(s) : !shellBlock(s)) {
                        r.error = faces >= 2 && s.getBlock() instanceof ReactorControllerBlock ? ERR_CONTROLLER : ERR_HOLE;
                        r.errorAt = p;
                        return r;
                    }
                    r.shell.add(p);
                    if (s.getBlock() instanceof ReactorPortBlock port) {
                        (port.inlet ? r.inlets : r.outlets).add(p);
                    } else if (s.getBlock() instanceof ReactorPartBlock part
                            && part.role == ReactorPartBlock.Role.REINFORCED) {
                        r.reinforced++;
                    }
                }
            }
        }
        if (r.cores == 0) {
            r.error = ERR_NO_CORE;
        } else if (r.rods == 0) {
            r.error = ERR_NO_ROD;
        } else if (r.inlets.isEmpty()) {
            r.error = ERR_NO_INLET;
        } else if (r.outlets.isEmpty()) {
            r.error = ERR_NO_OUTLET;
        } else {
            r.error = OK;
        }
        return r;
    }
}
