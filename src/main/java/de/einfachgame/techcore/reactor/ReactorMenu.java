package de.einfachgame.techcore.reactor;

import de.einfachgame.techcore.registry.ModReactor;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Reaktorsteuerung: 4 Brennelement-Plätze, Werte und Tasten. */
public class ReactorMenu extends AbstractContainerMenu {

    public static final int SLOT_Y = 128;
    private final Container fuel;
    private final ContainerData data;
    private final ReactorControllerBlockEntity reactor;

    public ReactorMenu(int syncId, Inventory inv) {
        this(syncId, inv, new SimpleContainer(4), new SimpleContainerData(ReactorControllerBlockEntity.PROPERTY_COUNT),
                null);
    }

    public ReactorMenu(int syncId, Inventory inv, Container fuel, ContainerData data,
                       ReactorControllerBlockEntity reactor) {
        super(ModReactor.REACTOR_MENU, syncId);
        this.fuel = fuel;
        this.data = data;
        this.reactor = reactor;
        checkContainerSize(fuel, 4);
        for (int i = 0; i < 4; i++) {
            this.addSlot(new Slot(fuel, i, 98 + i * 18, SLOT_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(ModReactor.FUEL_CELL);
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, SLOT_Y + 32 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inv, col, 8 + col * 18, SLOT_Y + 90));
        }
        this.addDataSlots(data);
    }

    public int value(int i) {
        return data.get(i);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (reactor != null) {
            reactor.handleButton(player, id);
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
        if (index < 4) {
            if (!this.moveItemStackTo(original, 4, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!original.is(ModReactor.FUEL_CELL) || !this.moveItemStackTo(original, 0, 4, false)) {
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
        return fuel.stillValid(player);
    }
}
