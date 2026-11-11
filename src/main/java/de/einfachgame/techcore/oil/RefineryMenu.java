package de.einfachgame.techcore.oil;

import de.einfachgame.techcore.registry.ModOil;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Anzeige der Raffinerie: zwei Ausgabeplätze (Kunststoff, Teer) und die Werte für Balken. */
public class RefineryMenu extends AbstractContainerMenu {

    private final Container out;
    private final ContainerData data;

    public RefineryMenu(int syncId, Inventory inv) {
        this(syncId, inv, new SimpleContainer(2), new SimpleContainerData(RefineryBlockEntity.PROPERTY_COUNT));
    }

    public RefineryMenu(int syncId, Inventory inv, Container out, ContainerData data) {
        super(ModOil.REFINERY_MENU, syncId);
        this.out = out;
        this.data = data;
        checkContainerSize(out, 2);
        for (int i = 0; i < 2; i++) {
            this.addSlot(new Slot(out, i, 134 + i * 18, 102) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 124 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inv, col, 8 + col * 18, 182));
        }
        this.addDataSlots(data);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == 0 && out instanceof RefineryBlockEntity r) {
            r.cycleMode();
        }
        return true;
    }

    public int value(int i) {
        return data.get(i);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem() || index >= 2) {
            return ItemStack.EMPTY;
        }
        ItemStack original = slot.getItem();
        ItemStack copy = original.copy();
        if (!this.moveItemStackTo(original, 2, this.slots.size(), true)) {
            return ItemStack.EMPTY;
        }
        if (original.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return out.stillValid(player);
    }
}
