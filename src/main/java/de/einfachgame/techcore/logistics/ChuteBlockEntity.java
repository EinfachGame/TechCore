package de.einfachgame.techcore.logistics;

import de.einfachgame.techcore.registry.ModLogistics;
import de.einfachgame.techcore.transport.TransportUtil;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Rutsche: senkrechter, schneller Itemweg. Zieht Gegenstände aus dem Behälter darüber (oder aus der Rutsche darüber)
 * und lässt sie nach unten in den nächsten Behälter fallen. Oben offen: hineinfallende Gegenstände werden
 * aufgenommen. Bis zu 8 Gegenstände alle 4 Ticks. Mit Redstone-Signal gesperrt.
 */
public class ChuteBlockEntity extends SimpleInventoryBlockEntity {

    public ChuteBlockEntity(BlockPos pos, BlockState state) {
        super(ModLogistics.CHUTE_ENTITY, pos, state, 1, "block.techcore.chute");
    }

    public static void tick(Level world, BlockPos pos, BlockState state, ChuteBlockEntity be) {
        if (world.getGameTime() % 4 != 0 || world.hasNeighborSignal(pos)) {
            return;
        }
        be.down(world, pos);
        be.pull(world, pos);
    }

    private void down(Level world, BlockPos pos) {
        Container target = TransportUtil.findInventory(world, pos.below());
        if (target == null) {
            return;
        }
        for (int i = 0; i < 8; i++) {
            ItemStack taken = TransportUtil.extractOne(this, Direction.DOWN,
                    s -> TransportUtil.canInsertOne(target, s, Direction.UP));
            if (taken.isEmpty()) {
                return;
            }
            ItemStack rest = TransportUtil.insert(target, taken, Direction.UP);
            if (!rest.isEmpty()) {
                TransportUtil.insert(this, rest, Direction.UP);
                return;
            }
        }
    }

    private void pull(Level world, BlockPos pos) {
        Container above = TransportUtil.findInventory(world, pos.above());
        if (above != null) {
            if (above instanceof ChuteBlockEntity) {
                return; // die Rutsche darüber schiebt selbst nach unten
            }
            for (int i = 0; i < 8; i++) {
                ItemStack taken = TransportUtil.extractOne(above, Direction.DOWN,
                        s -> TransportUtil.canInsertOne(this, s, Direction.UP));
                if (taken.isEmpty()) {
                    return;
                }
                ItemStack rest = TransportUtil.insert(this, taken, Direction.UP);
                if (!rest.isEmpty()) {
                    TransportUtil.insert(above, rest, Direction.DOWN);
                    return;
                }
            }
            return;
        }
        // oben offen: hineinfallende Gegenstände aufnehmen
        List<ItemEntity> list = world.getEntitiesOfClass(ItemEntity.class,
                new AABB(pos.getX(), pos.getY() + 0.5, pos.getZ(), pos.getX() + 1, pos.getY() + 1.6, pos.getZ() + 1),
                e -> e.isAlive() && !e.getItem().isEmpty());
        for (ItemEntity e : list) {
            ItemStack stack = e.getItem().copy();
            ItemStack rest = TransportUtil.insert(this, stack, Direction.UP);
            if (rest.isEmpty()) {
                e.discard();
            } else {
                e.setItem(rest);
            }
        }
    }
}
