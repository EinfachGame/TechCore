package de.einfachgame.techcore.screen;

import de.einfachgame.techcore.block.entity.ControlPanelBlockEntity;
import de.einfachgame.techcore.registry.ModBlocks;
import de.einfachgame.techcore.registry.ModScreenHandlers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Verbindet die Oberfläche mit dem Kontrollpult. Das Pult hat keine eigenen Plätze,
 * es gibt nur das Spieler-Inventar: 0 bis 26 = Rucksack, 27 bis 35 = Schnellleiste.
 */
public class ControlPanelScreenHandler extends AbstractContainerMenu {

    private static final int HOTBAR_START = 27;
    private static final int SLOTS_END = 36;

    private final ContainerData properties;
    private final ContainerLevelAccess context;

    /** Wird vom Client benutzt (leere Platzhalter, der Server schickt die echten Werte). */
    public ControlPanelScreenHandler(int syncId, Inventory playerInventory) {
        this(syncId, playerInventory,
                new SimpleContainerData(ControlPanelBlockEntity.PROPERTY_COUNT),
                ContainerLevelAccess.NULL);
    }

    public ControlPanelScreenHandler(int syncId, Inventory playerInventory,
                                     ContainerData properties, ContainerLevelAccess context) {
        super(ModScreenHandlers.CONTROL_PANEL, syncId);
        checkContainerDataCount(properties, ControlPanelBlockEntity.PROPERTY_COUNT);
        this.properties = properties;
        this.context = context;

        // Rucksack
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 114 + row * 18));
            }
        }
        // Schnellleiste
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 172));
        }

        this.addDataSlots(properties);
    }

    public int getProduced() {
        return properties.get(0);
    }

    public int getUsed() {
        return properties.get(1);
    }

    public int getGenerators() {
        return properties.get(2);
    }

    public int getMachines() {
        return properties.get(3);
    }

    public int getStatus() {
        return properties.get(4);
    }

    public int getStored() {
        return properties.get(5);
    }

    public int getCapacity() {
        return properties.get(6);
    }

    /** Shift-Klick: nur zwischen Rucksack und Schnellleiste verschieben. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot != null && slot.hasItem()) {
            ItemStack original = slot.getItem();
            result = original.copy();

            if (slotIndex < HOTBAR_START) {
                if (!this.moveItemStackTo(original, HOTBAR_START, SLOTS_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(original, 0, HOTBAR_START, false)) {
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
        return stillValid(this.context, player, ModBlocks.CONTROL_PANEL);
    }
}
