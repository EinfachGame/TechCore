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

/** Anzeige der Zapfsäule: Kanister-Platz, Werte, Tasten (Tanken starten/stoppen, Kanister füllen). */
public class GasPumpMenu extends AbstractContainerMenu {

    private final Container slot;
    private final ContainerData data;
    private final GasPumpBlockEntity pump;

    public GasPumpMenu(int syncId, Inventory inv) {
        this(syncId, inv, new SimpleContainer(1), new SimpleContainerData(GasPumpBlockEntity.PROPERTY_COUNT), null);
    }

    public GasPumpMenu(int syncId, Inventory inv, Container slot, ContainerData data, GasPumpBlockEntity pump) {
        super(ModOil.GAS_PUMP_MENU, syncId);
        this.slot = slot;
        this.data = data;
        this.pump = pump;
        checkContainerSize(slot, 1);
        this.addSlot(new Slot(slot, 0, 152, 70) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof CanisterItem;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 104 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inv, col, 8 + col * 18, 162));
        }
        this.addDataSlots(data);
    }

    public int value(int i) {
        return data.get(i);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (pump != null) {
            pump.handleButton(id);
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot s = this.slots.get(index);
        if (s == null || !s.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack original = s.getItem();
        ItemStack copy = original.copy();
        if (index == 0) {
            if (!this.moveItemStackTo(original, 1, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!(original.getItem() instanceof CanisterItem) || !this.moveItemStackTo(original, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (original.isEmpty()) {
            s.setByPlayer(ItemStack.EMPTY);
        } else {
            s.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return slot.stillValid(player);
    }
}
