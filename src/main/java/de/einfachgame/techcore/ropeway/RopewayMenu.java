package de.einfachgame.techcore.ropeway;

import de.einfachgame.techcore.registry.ModRopeways;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Oberfläche der Seilbahnstation: Zahlen und Tasten oben, darunter das Stationslager (18 Plätze, für Frachtkörbe),
 * dann das Spieler-Inventar. Plätze: 0-17 Lager, 18-44 Rucksack, 45-53 Schnellleiste.
 */
public class RopewayMenu extends AbstractContainerMenu {

    public static final int STORE_Y = 156;
    private static final int STORE = 18;

    private final Container store;
    private final ContainerData properties;
    private final ContainerLevelAccess access;
    private final RopewayStationBlockEntity station;

    public RopewayMenu(int syncId, Inventory playerInventory) {
        this(syncId, playerInventory, new SimpleContainer(STORE),
                new SimpleContainerData(RopewayStationBlockEntity.PROPERTY_COUNT), ContainerLevelAccess.NULL, null);
    }

    public RopewayMenu(int syncId, Inventory playerInventory, Container store, ContainerData properties,
                       ContainerLevelAccess access, RopewayStationBlockEntity station) {
        super(ModRopeways.STATION_MENU, syncId);
        this.store = store;
        this.properties = properties;
        this.access = access;
        this.station = station;
        checkContainerSize(store, STORE);
        store.startOpen(playerInventory.player);
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(store, col + row * 9, 8 + col * 18, STORE_Y + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, STORE_Y + 50 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, STORE_Y + 108));
        }
        this.addDataSlots(properties);
    }

    public int value(int index) {
        return properties.get(index);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (station == null) {
            return false;
        }
        station.handleButton(player, id);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack original = slot.getItem();
            result = original.copy();
            if (index < STORE) {
                if (!this.moveItemStackTo(original, STORE, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(original, 0, STORE, false)) {
                return ItemStack.EMPTY;
            }
            if (original.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModRopeways.STATION);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        store.stopOpen(player);
    }
}
