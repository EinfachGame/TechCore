package de.einfachgame.techcore.screen;

import de.einfachgame.techcore.block.entity.GeneratorBlockEntity;
import de.einfachgame.techcore.registry.ModScreenHandlers;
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
 * Verbindet die Oberfläche mit dem Generator. Plätze:
 * 0 = Brennstoff, 1 bis 27 = Rucksack, 28 bis 36 = Schnellleiste.
 */
public class GeneratorScreenHandler extends AbstractContainerMenu {

    private static final int PLAYER_SLOTS_START = 1;
    private static final int PLAYER_SLOTS_END = 37;
    private static final int HOTBAR_START = 28;

    private final Container inventory;
    private final ContainerData properties;

    /** Wird vom Client benutzt (leere Platzhalter, der Server schickt die echten Werte). */
    public GeneratorScreenHandler(int syncId, Inventory playerInventory) {
        this(syncId, playerInventory, new SimpleContainer(1),
                new SimpleContainerData(GeneratorBlockEntity.PROPERTY_COUNT));
    }

    public GeneratorScreenHandler(int syncId, Inventory playerInventory, Container inventory,
                                  ContainerData properties) {
        super(ModScreenHandlers.GENERATOR, syncId);
        checkContainerSize(inventory, 1);
        checkContainerDataCount(properties, GeneratorBlockEntity.PROPERTY_COUNT);
        this.inventory = inventory;
        this.properties = properties;

        // Brennstoff-Platz: nur Kohle und Holzkohle
        this.addSlot(new Slot(inventory, GeneratorBlockEntity.FUEL_SLOT, 8, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return GeneratorBlockEntity.isFuel(stack);
            }
        });

        // Rucksack
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 94 + row * 18));
            }
        }
        // Schnellleiste
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 152));
        }

        this.addDataSlots(properties);
    }

    public int getEnergy() {
        return properties.get(0);
    }

    public int getCapacity() {
        return properties.get(1);
    }

    public int getBurnTime() {
        return properties.get(2);
    }

    public int getBurnTotal() {
        return properties.get(3);
    }

    public int getStatus() {
        return properties.get(4);
    }

    /** Shift-Klick: Gegenstände zwischen Generator und Inventar verschieben. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot != null && slot.hasItem()) {
            ItemStack original = slot.getItem();
            result = original.copy();

            if (slotIndex == GeneratorBlockEntity.FUEL_SLOT) {
                // Generator -> Spieler
                if (!this.moveItemStackTo(original, PLAYER_SLOTS_START, PLAYER_SLOTS_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (GeneratorBlockEntity.isFuel(original)) {
                // Kohle -> Generator
                if (!this.moveItemStackTo(original, 0, 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (slotIndex < HOTBAR_START) {
                // Rucksack -> Schnellleiste
                if (!this.moveItemStackTo(original, HOTBAR_START, PLAYER_SLOTS_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(original, PLAYER_SLOTS_START, HOTBAR_START, false)) {
                // Schnellleiste -> Rucksack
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
        return this.inventory.stillValid(player);
    }
}
