package de.einfachgame.techcore.construct;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.industry.Diagnosable;
import de.einfachgame.techcore.industry.MachineStatus;
import de.einfachgame.techcore.mechanical.MechanicalConsumer;
import de.einfachgame.techcore.mover.MovableBlock;
import de.einfachgame.techcore.mover.StructureMover;
import de.einfachgame.techcore.mover.StructurePlan;
import de.einfachgame.techcore.registry.ModConstruct;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Mechanischer Kolben. Braucht Drehung von hinten (mind. 16 U/min). Mit Redstone fährt er Block für Block aus (bis 16)
 * und schiebt die Reihe vor sich mit (bis 16 Blöcke, mit Inhalt). Steht vor dem Kopf ein Konstruktionsrahmen, schiebt
 * er stattdessen das ganze Rahmen-Bauwerk (bis 256 Blöcke) – für Tore, Brücken und Plattformen. Ohne Redstone fährt er
 * wieder ein und zieht die Reihe bzw. das Bauwerk mit zurück. Je schneller die Welle, desto schneller der Kolben.
 */
public class MechanicalPistonBlockEntity extends BlockEntity implements MechanicalConsumer, Diagnosable {

    public static final int MAX_EXTENSION = 16;
    public static final int MAX_LINE = 16;
    public static final int MIN_SPEED = 16;
    private static final int DEMAND = 8;

    private int extension;
    private double speed;
    private boolean jammed;
    private boolean overloaded;
    private long lastUpdate = Long.MIN_VALUE / 2;
    private int progress;
    private MachineStatus status = MachineStatus.IDLE;

    public MechanicalPistonBlockEntity(BlockPos pos, BlockState state) {
        super(ModConstruct.PISTON_ENTITY, pos, state);
    }

    @Override
    public int getDemand() {
        return wantsToMove() ? DEMAND : 0;
    }

    private boolean wantsToMove() {
        if (level == null) {
            return false;
        }
        boolean powered = level.hasNeighborSignal(worldPosition);
        return powered ? extension < MAX_EXTENSION && status != MachineStatus.BLOCKED : extension > 0;
    }

    @Override
    public void onNetworkUpdate(long time, double newSpeed, int direction, boolean isJammed, boolean isOverloaded) {
        speed = newSpeed;
        jammed = isJammed;
        overloaded = isOverloaded;
        lastUpdate = time;
    }

    public static void tick(Level world, BlockPos pos, BlockState state, MechanicalPistonBlockEntity be) {
        if (!(world instanceof ServerLevel server)) {
            return;
        }
        Direction facing = state.getValue(BlockStateProperties.FACING);
        be.extension = be.countPoles(world, pos, facing);
        boolean powered = world.hasNeighborSignal(pos);
        boolean extend = powered && be.extension < MAX_EXTENSION;
        boolean retract = !powered && be.extension > 0;
        if (!extend && !retract) {
            be.progress = 0;
            if (be.status != MachineStatus.BLOCKED || !powered) {
                be.status = MachineStatus.IDLE;
            }
            return;
        }
        double s = world.getGameTime() - be.lastUpdate <= 20 ? be.speed : 0;
        if (be.jammed || be.overloaded || s <= 0.01) {
            be.status = MachineStatus.NO_DRIVE;
            return;
        }
        if (s < MIN_SPEED) {
            be.status = MachineStatus.NO_DRIVE;
            return;
        }
        // 64 U/min = 1 Block pro halbe Sekunde
        be.progress += (int) Math.round(s);
        if (be.progress < 640) {
            be.status = MachineStatus.WORKING;
            return;
        }
        be.progress = 0;
        boolean ok = extend ? be.extend(server, pos, facing) : be.retract(server, pos, facing);
        be.status = ok ? MachineStatus.WORKING : MachineStatus.BLOCKED;
        be.setChanged();
    }

    private int countPoles(Level world, BlockPos pos, Direction facing) {
        int n = 0;
        BlockPos p = pos.relative(facing);
        while (n < MAX_EXTENSION) {
            BlockState s = world.getBlockState(p);
            if (!s.is(ModConstruct.PISTON_POLE) || s.getValue(BlockStateProperties.FACING) != facing) {
                break;
            }
            n++;
            p = p.relative(facing);
        }
        return n;
    }

    private static boolean free(Level world, BlockPos p) {
        BlockState s = world.getBlockState(p);
        return !world.isOutsideBuildHeight(p) && world.getWorldBorder().isWithinBounds(p) && (s.isAir() || s.canBeReplaced());
    }

    private StructurePlan.Plan framePlan(Level world, BlockPos start, Direction dir) {
        return StructurePlan.plan(start, dir, TechCoreConfig.MOVER_MAX_BLOCKS,
                p -> world.getBlockState(p).getBlock() instanceof MovableBlock,
                p -> world.getBlockState(p).isAir() && !world.isOutsideBuildHeight(p) && world.getWorldBorder().isWithinBounds(p),
                p -> world.getChunkSource().hasChunk(p.getX() >> 4, p.getZ() >> 4),
                p -> false);
    }

    private boolean extend(ServerLevel world, BlockPos pos, Direction f) {
        BlockPos front = pos.relative(f, extension + 1);
        BlockState frontState = world.getBlockState(front);
        if (frontState.getBlock() instanceof MovableBlock) {
            StructurePlan.Plan plan = framePlan(world, front, f);
            if (plan.status() != StructurePlan.Status.OK) {
                return false;
            }
            List<Entity> riders = StructureMover.collectRiders(world, plan.order());
            if (StructureMover.blockedByLiving(world, plan, f, riders)
                    || !StructureMover.apply(world, plan.order(), f, riders)) {
                return false;
            }
        } else if (!free(world, front)) {
            // Reihe vor dem Kopf schieben
            List<BlockPos> line = new ArrayList<>();
            BlockPos p = front;
            while (true) {
                BlockState s = world.getBlockState(p);
                if (s.isAir()) {
                    break;
                }
                if (BlockMoving.breaksWhenPushed(s)) {
                    // Blumen, Fackeln usw. werden abgebaut (mit Drops), danach ist hier frei
                    world.destroyBlock(p, true);
                    break;
                }
                if (!BlockMoving.canMove(world, p, s) || line.size() >= MAX_LINE || s.is(ModConstruct.PISTON_POLE)
                        || s.is(ModConstruct.MECHANICAL_PISTON)) {
                    return false;
                }
                line.add(p);
                p = p.relative(f);
            }
            if (!free(world, p)) {
                return false;
            }
            List<Entity> riders = StructureMover.collectRiders(world, line);
            for (int i = line.size() - 1; i >= 0; i--) {
                BlockMoving.move(world, line.get(i), line.get(i).relative(f));
            }
            for (Entity rider : riders) {
                rider.teleportTo(rider.getX() + f.getStepX(), rider.getY() + f.getStepY(),
                        rider.getZ() + f.getStepZ());
            }
            for (BlockPos q : line) {
                BlockMoving.update(world, q.relative(f));
            }
        } else if (!world.getBlockState(front).isAir()) {
            world.destroyBlock(front, true); // Gras, Schnee usw.
        }
        // neue Stange setzen
        if (extension > 0) {
            BlockPos oldHead = pos.relative(f, extension);
            BlockState hs = world.getBlockState(oldHead);
            if (hs.is(ModConstruct.PISTON_POLE)) {
                world.setBlock(oldHead, hs.setValue(PistonPoleBlock.HEAD, false), Block.UPDATE_CLIENTS);
            }
        }
        world.setBlock(front, ModConstruct.PISTON_POLE.defaultBlockState().setValue(BlockStateProperties.FACING, f)
                .setValue(PistonPoleBlock.HEAD, true), Block.UPDATE_ALL);
        extension++;
        return true;
    }

    private boolean retract(ServerLevel world, BlockPos pos, Direction f) {
        BlockPos head = pos.relative(f, extension);
        BlockPos attached = head.relative(f);
        Direction back = f.getOpposite();
        // Kopf entfernen (ohne Drop, die Stange hat kein Item)
        world.setBlock(head, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        BlockState as = world.getBlockState(attached);
        if (as.getBlock() instanceof MovableBlock) {
            StructurePlan.Plan plan = framePlan(world, attached, back);
            if (plan.status() == StructurePlan.Status.OK) {
                List<Entity> riders = StructureMover.collectRiders(world, plan.order());
                if (!StructureMover.blockedByLiving(world, plan, back, riders)) {
                    StructureMover.apply(world, plan.order(), back, riders);
                }
            }
        } else if (!as.isAir() && BlockMoving.canMove(world, attached, as) && !BlockMoving.breaksWhenPushed(as)) {
            List<BlockPos> line = new ArrayList<>();
            BlockPos p = attached;
            while (line.size() < MAX_LINE) {
                BlockState s = world.getBlockState(p);
                if (s.isAir() || !BlockMoving.canMove(world, p, s) || BlockMoving.breaksWhenPushed(s)
                        || s.is(ModConstruct.PISTON_POLE) || s.is(ModConstruct.MECHANICAL_PISTON)) {
                    break;
                }
                line.add(p);
                p = p.relative(f);
            }
            List<Entity> riders = StructureMover.collectRiders(world, line);
            for (BlockPos q : line) {
                BlockMoving.move(world, q, q.relative(back));
            }
            for (Entity rider : riders) {
                rider.teleportTo(rider.getX() + back.getStepX(), rider.getY() + back.getStepY(),
                        rider.getZ() + back.getStepZ());
            }
            for (BlockPos q : line) {
                BlockMoving.update(world, q.relative(back));
                BlockMoving.update(world, q);
            }
        }
        extension--;
        if (extension > 0) {
            BlockPos newHead = pos.relative(f, extension);
            BlockState hs = world.getBlockState(newHead);
            if (hs.is(ModConstruct.PISTON_POLE)) {
                world.setBlock(newHead, hs.setValue(PistonPoleBlock.HEAD, true), Block.UPDATE_CLIENTS);
            }
        }
        return true;
    }

    @Override
    public MachineStatus machineStatus() {
        return status;
    }

    @Override
    public void appendDiagnosis(List<Component> lines) {
        lines.add(Component.translatable("scanner.techcore.piston", extension, MAX_EXTENSION, (int) Math.round(speed),
                MIN_SPEED));
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Fortschritt", progress);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        progress = view.getIntOr("Fortschritt", 0);
    }
}
