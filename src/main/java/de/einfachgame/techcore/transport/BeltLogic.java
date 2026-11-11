package de.einfachgame.techcore.transport;

import de.einfachgame.techcore.TechCoreConfig;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Gemeinsame Bewegungs-Regeln aller Förder-Bausteine.
 * Wichtig: Jeder Gegenstand gehört immer genau dem Block, in dessen Zelle er liegt.
 * So schieben nie zwei Bausteine gleichzeitig an demselben Gegenstand.
 */
public final class BeltLogic {

    private BeltLogic() {
    }

    /** Alle Gegenstände, die genau in dieser Block-Zelle liegen. */
    public static List<ItemEntity> itemsIn(Level world, BlockPos pos) {
        AABB area = new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0, pos.getY() + 1.0, pos.getZ() + 1.0);
        return world.getEntitiesOfClass(ItemEntity.class, area, item -> item.blockPosition().equals(pos));
    }

    /** Schiebt einen Gegenstand in eine Richtung und hält ihn mittig auf der Spur. */
    public static void push(ItemEntity item, BlockPos pos, Direction dir, double speed) {
        double sideX = dir.getStepX() == 0 ? (pos.getX() + 0.5 - item.getX()) * 0.25 : dir.getStepX() * speed;
        double sideZ = dir.getStepZ() == 0 ? (pos.getZ() + 0.5 - item.getZ()) * 0.25 : dir.getStepZ() * speed;
        item.setDeltaMovement(sideX, item.getDeltaMovement().y, sideZ);
        item.setUnlimitedLifetime();
    }

    /** Hält einen Gegenstand an (er bleibt liegen, nichts geht verloren). */
    public static void hold(ItemEntity item) {
        Vec3 v = item.getDeltaMovement();
        item.setDeltaMovement(0.0, v.y, 0.0);
        item.setUnlimitedLifetime();
    }

    /** Hebt oder senkt einen Gegenstand in einem Schacht und zieht ihn zur Mitte. */
    public static void lift(ItemEntity item, BlockPos pos, double verticalSpeed) {
        item.setDeltaMovement((pos.getX() + 0.5 - item.getX()) * 0.3, verticalSpeed, (pos.getZ() + 0.5 - item.getZ()) * 0.3);
        item.setUnlimitedLifetime();
    }

    /** Wie weit der Gegenstand in Flussrichtung hinter der Mitte der Zelle ist (0 = Mitte, 0.5 = Rand). */
    public static double along(ItemEntity item, BlockPos pos, Direction dir) {
        return (item.getX() - (pos.getX() + 0.5)) * dir.getStepX()
                + (item.getZ() - (pos.getZ() + 0.5)) * dir.getStepZ();
    }

    /** Nimmt der Block in dieser Richtung Gegenstände an (weiteres Band oder Inventar)? */
    public static boolean accepts(Level world, BlockPos pos, Direction dir) {
        BlockPos next = pos.relative(dir);
        BlockState state = world.getBlockState(next);
        if (state.getBlock() instanceof BeltSegment segment) {
            return segment.getFlow(state) != dir.getOpposite();
        }
        return TransportUtil.findInventory(world, next) != null;
    }

    /**
     * Kurz vor dem Rand der Zelle: Gegenstand in das Inventar vor dem Band legen. Was nicht passt,
     * bleibt auf dem Gegenstand liegen. Das ist dieselbe Funktion wie bei einem Trichter.
     */
    public static void deliver(Level world, BlockPos pos, ItemEntity item, Direction dir) {
        if (along(item, pos, dir) <= 0.3) {
            return;
        }
        Container target = TransportUtil.findInventory(world, pos.relative(dir));
        if (target != null) {
            handOff(target, item);
        }
    }

    /** Legt den Gegenstand in das Inventar. Gibt true zurück, wenn alles untergebracht wurde. */
    public static boolean handOff(Container target, ItemEntity item) {
        return net.minecraft.world.level.block.entity.HopperBlockEntity.addItem(target, item);
    }

    /** Geschwindigkeit des normalen Förderbandes. */
    public static double baseSpeed() {
        return TechCoreConfig.CONVEYOR_SPEED;
    }
}
