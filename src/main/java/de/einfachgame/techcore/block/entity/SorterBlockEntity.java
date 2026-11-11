package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.registry.ModExtras;
import de.einfachgame.techcore.screen.SorterScreenHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Die Sortiermaschine. Plätze: 0 = Filter, 1 bis 3 = Eingang, 4 bis 6 = Passend, 7 bis 9 = Rest.
 * Gegenstände, die so aussehen wie der Gegenstand im Filter, kommen nach "Passend",
 * alle anderen nach "Rest". Ohne Filter arbeitet die Maschine nicht.
 */
public class SorterBlockEntity extends PoweredMachineBlockEntity implements WorldlyContainer {

    public static final int FILTER_SLOT = 0;
    public static final int INPUT_START = 1;
    public static final int MATCH_START = 4;
    public static final int REST_START = 7;
    public static final int SLOT_COUNT = 10;

    private static final int[] INPUT_SLOTS = {1, 2, 3};
    private static final int[] OUTPUT_SLOTS = {4, 5, 6, 7, 8, 9};

    public SorterBlockEntity(BlockPos pos, BlockState state) {
        super(ModExtras.SORTER_ENTITY, pos, state, SLOT_COUNT, TechCoreConfig.SORTER_CAPACITY,
                TechCoreConfig.SORTER_TICKS_PER_ITEM);
    }

    @Override
    protected boolean work() {
        ItemStack filter = items.get(FILTER_SLOT);
        if (filter.isEmpty()) {
            status = STATUS_NO_FILTER;
            return resetProgress();
        }

        int inputSlot = -1;
        for (int i = INPUT_START; i < MATCH_START; i++) {
            if (!items.get(i).isEmpty()) {
                inputSlot = i;
                break;
            }
        }
        if (inputSlot < 0) {
            status = STATUS_IDLE;
            return resetProgress();
        }

        ItemStack stack = items.get(inputSlot);
        int from = stack.is(filter.getItem()) ? MATCH_START : REST_START;
        int target = findSpace(from, from + 3, stack);
        if (target < 0) {
            // Der Ausgabebereich ist voll: Die Maschine wartet, nichts geht verloren.
            status = STATUS_OUTPUT_FULL;
            return false;
        }
        if (!useEnergy(TechCoreConfig.SORTER_ENERGY_PER_TICK)) {
            status = STATUS_NO_POWER;
            return false;
        }

        status = STATUS_RUNNING;
        progress++;
        if (progress >= progressMax) {
            ItemStack moved = stack.copyWithCount(1);
            stack.shrink(1);
            if (stack.isEmpty()) {
                items.set(inputSlot, ItemStack.EMPTY);
            }
            ItemStack out = items.get(target);
            if (out.isEmpty()) {
                items.set(target, moved);
            } else {
                out.grow(1);
            }
            progress = 0;
        }
        return true;
    }

    /** Sucht einen Platz im Bereich [from, to), auf den ein Gegenstand passt. Gibt -1 zurück, wenn keiner frei ist. */
    private int findSpace(int from, int to, ItemStack stack) {
        for (int i = from; i < to; i++) {
            ItemStack out = items.get(i);
            if (!out.isEmpty() && ItemStack.isSameItemSameComponents(out, stack)
                    && out.getCount() < out.getMaxStackSize()) {
                return i;
            }
        }
        for (int i = from; i < to; i++) {
            if (items.get(i).isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    /** In den Eingang darf alles, in Filter und Ausgabe darf nichts von außen (zum Beispiel von Trichtern). */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot >= INPUT_START && slot < MATCH_START;
    }

    // ---------- Trichter und Förderbänder ----------

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? OUTPUT_SLOTS : INPUT_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return slot >= MATCH_START;
    }

    @Override
    protected AbstractContainerMenu createHandler(int syncId, Inventory playerInventory) {
        return new SorterScreenHandler(syncId, playerInventory, this, properties);
    }
}
