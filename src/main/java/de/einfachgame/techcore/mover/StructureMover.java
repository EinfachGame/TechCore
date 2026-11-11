package de.einfachgame.techcore.mover;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Führt einen geplanten Bewegungsschritt aus. Reihenfolge je Block: Erst entsteht der Block am Ziel und
 * bekommt seine Daten (Inhalt, Einstellungen), danach wird der alte entfernt. Geht dabei etwas schief,
 * werden alle schon bewegten Blöcke zurückgesetzt. Mitfahrer (Spieler, Tiere, Gegenstände) wandern mit.
 */
public final class StructureMover {

    /** Meldet Clients den Wechsel, löst aber keine Nachbar-Updates aus (die kommen gesammelt am Ende). */
    private static final int MOVE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private StructureMover() {
    }

    /** Alle Lebewesen und Gegenstände, die auf oder in dem Bauwerk stehen (die Zelle darüber zählt mit). */
    public static List<Entity> collectRiders(Level world, List<BlockPos> order) {
        Set<Entity> riders = new LinkedHashSet<>();
        for (BlockPos pos : order) {
            AABB box = new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0, pos.getY() + 2.0, pos.getZ() + 1.0);
            for (Entity entity : world.getEntitiesOfClass(Entity.class, box, e -> e.isAlive() && !e.isPassenger())) {
                riders.add(entity);
            }
        }
        return new ArrayList<>(riders);
    }

    /** Steht ein Lebewesen (das nicht mitfährt) in einer Zielzelle? Dann wartet das Bauwerk. */
    public static boolean blockedByLiving(Level world, StructurePlan.Plan plan, Direction dir, List<Entity> riders) {
        for (BlockPos pos : plan.positions()) {
            BlockPos target = pos.relative(dir);
            if (plan.positions().contains(target)) {
                continue;
            }
            for (LivingEntity entity : world.getEntitiesOfClass(LivingEntity.class, new AABB(target), e -> true)) {
                if (!riders.contains(entity)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Bewegt alle Blöcke um einen Schritt. Gibt false zurück, wenn nichts bewegt wurde (alles zurückgesetzt). */
    public static boolean apply(Level world, List<BlockPos> order, Direction dir, List<Entity> riders) {
        List<BlockPos> done = new ArrayList<>();
        for (BlockPos from : order) {
            if (!moveOne(world, from, from.relative(dir))) {
                for (int i = done.size() - 1; i >= 0; i--) {
                    BlockPos back = done.get(i);
                    moveOne(world, back.relative(dir), back);
                }
                return false;
            }
            done.add(from);
        }

        for (Entity rider : riders) {
            rider.teleportTo(rider.getX() + dir.getStepX(), rider.getY() + dir.getStepY(),
                    rider.getZ() + dir.getStepZ());
        }

        // Jetzt erst Nachbarn informieren (Kabel, Trichter, Zäune ...), damit sich alles neu verbindet.
        for (BlockPos from : order) {
            BlockPos to = from.relative(dir);
            updateAround(world, from);
            updateAround(world, to);
        }
        return true;
    }

    private static void updateAround(Level world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        world.updateNeighborsAt(pos, state.getBlock());
        state.updateNeighbourShapes(world, pos, Block.UPDATE_ALL);
    }

    private static boolean moveOne(Level world, BlockPos from, BlockPos to) {
        BlockState state = world.getBlockState(from);
        BlockEntity oldEntity = world.getBlockEntity(from);
        if (!world.setBlock(to, state, MOVE_FLAGS)) {
            return false;
        }
        BlockEntity newEntity = world.getBlockEntity(to);
        if (oldEntity instanceof MovableData source && newEntity instanceof MovableData target) {
            target.takeOver(source);
        } else if (oldEntity != null) {
            // Ein Block-Speicher mit Daten, die nicht ausdrücklich behandelt werden: nicht bewegen.
            world.setBlock(to, Blocks.AIR.defaultBlockState(), MOVE_FLAGS);
            return false;
        }
        world.setBlock(from, Blocks.AIR.defaultBlockState(), MOVE_FLAGS);
        return true;
    }
}
