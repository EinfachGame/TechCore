package de.einfachgame.techcore.screen;

import de.einfachgame.techcore.block.entity.PoweredMachineBlockEntity;
import de.einfachgame.techcore.block.entity.SorterBlockEntity;
import de.einfachgame.techcore.registry.ModExtras;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Oberfläche der Sortiermaschine. Plätze: 0 = Filter, 1 bis 3 = Eingang, 4 bis 6 = Passend,
 * 7 bis 9 = Rest, 10 bis 36 = Rucksack, 37 bis 45 = Schnellleiste.
 */
public class SorterScreenHandler extends AbstractContainerMenu {

    private static final int INPUT_START = 1;
    private static final int INPUT_END = 4;
    private static final int PLAYER_SLOTS_START = 10;
    private static final int HOTBAR_START = 37;
    private static final int PLAYER_SLOTS_END = 46;

    private final Container inventory;
    private final ContainerData properties;

    /** Wird vom Client benutzt (leere Platzhalter, der Server schickt die echten Werte). */
    public SorterScreenHandler(int syncId, Inventory playerInventory) {
        this(syncId, playerInventory, new SimpleContainer(SorterBlockEntity.SLOT_COUNT),
                new SimpleContainerData(PoweredMachineBlockEntity.PROPERTY_COUNT));
    }

    public SorterScreenHandler(int syncId, Inventory playerInventory, Container inventory,
                               ContainerData properties) {
        super(ModExtras.SORTER_MENU, syncId);
        checkContainerSize(inventory, SorterBlockEntity.SLOT_COUNT);
        checkContainerDataCount(properties, PoweredMachineBlockEntity.PROPERTY_COUNT);
        this.inventory = inventory;
        this.properties = properties;

        // Filter: legt man einen Gegenstand hinein, wird nur ein Stück genommen
        this.addSlot(new Slot(inventory, SorterBlockEntity.FILTER_SLOT, 8, 42) {
            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Eingang
        for (int i = 0; i < 3; i++) {
            this.addSlot(new Slot(inventory, SorterBlockEntity.INPUT_START + i, 40 + i * 18, 42));
        }
        // Passend (oben) und Rest (unten): nur herausnehmen, nichts hineinlegen
        for (int i = 0; i < 3; i++) {
            this.addSlot(new OutputSlot(inventory, SorterBlockEntity.MATCH_START + i, 116 + i * 18, 42));
        }
        for (int i = 0; i < 3; i++) {
            this.addSlot(new OutputSlot(inventory, SorterBlockEntity.REST_START + i, 116 + i * 18, 72));
        }

        // Rucksack
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 134 + row * 18));
            }
        }
        // Schnellleiste
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 192));
        }

        this.addDataSlots(properties);
    }

    /** Ein Platz, aus dem man nur herausnehmen kann. */
    private static class OutputSlot extends Slot {
        OutputSlot(Container inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }

    public int getEnergy() {
        return properties.get(0);
    }

    public int getCapacity() {
        return properties.get(1);
    }

    public int getProgress() {
        return properties.get(2);
    }

    public int getProgressMax() {
        return properties.get(3);
    }

    public int getStatus() {
        return properties.get(4);
    }

    /** Shift-Klick: aus der Maschine ins Inventar, aus dem Inventar in den Eingang. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot != null && slot.hasItem()) {
            ItemStack original = slot.getItem();
            result = original.copy();

            if (slotIndex < PLAYER_SLOTS_START) {
                // Maschine -> Spieler
                if (!this.moveItemStackTo(original, PLAYER_SLOTS_START, PLAYER_SLOTS_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(original, INPUT_START, INPUT_END, false)) {
                // Eingang voll: innerhalb des Spieler-Inventars verschieben
                if (slotIndex < HOTBAR_START) {
                    if (!this.moveItemStackTo(original, HOTBAR_START, PLAYER_SLOTS_END, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!this.moveItemStackTo(original, PLAYER_SLOTS_START, HOTBAR_START, false)) {
                    return ItemStack.EMPTY;
                }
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
        return this.inventory.stillValid(player);
    }
}
