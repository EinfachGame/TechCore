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
 * Item-Sammler: saugt herumliegende Gegenstände im Umkreis von 5 Blöcken ein (9 Plätze) und gibt sie nach unten
 * in eine Kiste, ein Förderband-Inventar oder eine Maschine weiter. Mit Redstone-Signal ist er aus.
 */
public class ItemCollectorBlockEntity extends SimpleInventoryBlockEntity {

    public static final int RANGE = 5;

    public ItemCollectorBlockEntity(BlockPos pos, BlockState state) {
        super(ModLogistics.COLLECTOR_ENTITY, pos, state, 9, "block.techcore.item_collector");
    }

    public static void tick(Level world, BlockPos pos, BlockState state, ItemCollectorBlockEntity be) {
        if (world.hasNeighborSignal(pos)) {
            return;
        }
        long t = world.getGameTime();
        if (t % 4 == 0) {
            be.pushDown(world, pos);
        }
        if (t % 10 == 0) {
            be.collect(world, pos);
        }
    }

    private void collect(Level world, BlockPos pos) {
        List<ItemEntity> list = world.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(RANGE),
                e -> e.isAlive() && !e.hasPickUpDelay() && !e.getItem().isEmpty());
        for (ItemEntity e : list) {
            ItemStack stack = e.getItem().copy();
            ItemStack rest = TransportUtil.insert(this, stack, Direction.UP);
            if (rest.getCount() != stack.getCount()) {
                if (rest.isEmpty()) {
                    e.discard();
                } else {
                    e.setItem(rest);
                }
                setChanged();
            }
        }
    }

    private void pushDown(Level world, BlockPos pos) {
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
}
