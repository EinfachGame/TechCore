package de.einfachgame.techcore.control;

import de.einfachgame.techcore.logistics.SimpleInventoryBlockEntity;
import de.einfachgame.techcore.registry.ModControl;
import de.einfachgame.techcore.transport.TransportUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Produktionszähler: Gegenstände gehen hinten hinein (von Arm, Förderband, Trichter) und kommen vorne heraus.
 * Er zählt alles, was durchläuft, und rechnet "Stück pro Minute" aus. Redstone-Stärke = Durchsatz (1 je 30/min).
 */
public class CounterBlockEntity extends SimpleInventoryBlockEntity {

    private final int[] perSecond = new int[60];
    private int index;
    private int thisSecond;
    private long total;
    private int signal;

    public CounterBlockEntity(BlockPos pos, BlockState state) {
        super(ModControl.COUNTER_ENTITY, pos, state, 1, "block.techcore.item_counter");
    }

    public long total() {
        return total;
    }

    public int perMinute() {
        int s = 0;
        for (int v : perSecond) {
            s += v;
        }
        return s;
    }

    public int signal() {
        return signal;
    }

    public static void tick(Level world, BlockPos pos, BlockState state, CounterBlockEntity be) {
        Direction front = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        Container target = TransportUtil.findInventory(world, pos.relative(front));
        if (target != null) {
            for (int i = 0; i < 8; i++) {
                ItemStack taken = TransportUtil.extractOne(be, front,
                        s -> TransportUtil.canInsertOne(target, s, front.getOpposite()));
                if (taken.isEmpty()) {
                    break;
                }
                ItemStack rest = TransportUtil.insert(target, taken, front.getOpposite());
                if (!rest.isEmpty()) {
                    TransportUtil.insert(be, rest, front);
                    break;
                }
                be.thisSecond++;
                be.total++;
            }
        }
        if (world.getGameTime() % 20 == 0) {
            be.perSecond[be.index] = be.thisSecond;
            be.index = (be.index + 1) % be.perSecond.length;
            be.thisSecond = 0;
            int sig = Math.min(15, (be.perMinute() + 29) / 30);
            if (sig != be.signal) {
                be.signal = sig;
                world.updateNeighborsAt(pos, state.getBlock());
            }
            be.setChanged();
        }
    }

    /** Nur von hinten hinein (nicht von vorne, damit nichts zurückläuft). */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return true;
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putLong("Gesamt", total);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        total = view.getLongOr("Gesamt", 0L);
    }
}
