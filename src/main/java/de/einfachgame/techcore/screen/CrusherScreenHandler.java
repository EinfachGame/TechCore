package de.einfachgame.techcore.screen;

import de.einfachgame.techcore.block.entity.CrusherBlockEntity;
import de.einfachgame.techcore.crafting.CrusherRecipes;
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
 * Verbindet die Oberfläche mit dem Crusher. Plätze:
 * 0 = Erz (Eingabe), 1 = Ergebnis (Ausgabe), 2 bis 28 = Rucksack, 29 bis 37 = Schnellleiste.
 */
public class CrusherScreenHandler extends AbstractContainerMenu {

    private static final int PLAYER_SLOTS_START = 2;
    private static final int HOTBAR_START = 29;
    private static final int PLAYER_SLOTS_END = 38;

    private final Container inventory;
    private final ContainerData properties;

    /** Wird vom Client benutzt (leere Platzhalter, der Server schickt die echten Werte). */
    public CrusherScreenHandler(int syncId, Inventory playerInventory) {
        this(syncId, playerInventory, new SimpleContainer(2),
                new SimpleContainerData(CrusherBlockEntity.PROPERTY_COUNT));
    }

    public CrusherScreenHandler(int syncId, Inventory playerInventory, Container inventory,
                                ContainerData properties) {
        super(ModScreenHandlers.CRUSHER, syncId);
        checkContainerSize(inventory, 2);
        checkContainerDataCount(properties, CrusherBlockEntity.PROPERTY_COUNT);
        this.inventory = inventory;
        this.properties = properties;

        // Eingabe: nur Erze, für die es ein Rezept gibt
        this.addSlot(new Slot(inventory, CrusherBlockEntity.INPUT_SLOT, 26, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return CrusherRecipes.isInput(stack);
            }
        });

        // Ausgabe: man kann nur herausnehmen, nichts hineinlegen
        this.addSlot(new Slot(inventory, CrusherBlockEntity.OUTPUT_SLOT, 122, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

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

    public int getUsedPerTick() {
        return properties.get(5);
    }

    /** Shift-Klick: Gegenstände zwischen Crusher und Inventar verschieben. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot != null && slot.hasItem()) {
            ItemStack original = slot.getItem();
            result = original.copy();

            if (slotIndex == CrusherBlockEntity.INPUT_SLOT || slotIndex == CrusherBlockEntity.OUTPUT_SLOT) {
                // Crusher -> Spieler
                if (!this.moveItemStackTo(original, PLAYER_SLOTS_START, PLAYER_SLOTS_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (CrusherRecipes.isInput(original)) {
                // Erz -> Eingabe
                if (!this.moveItemStackTo(original, CrusherBlockEntity.INPUT_SLOT,
                        CrusherBlockEntity.INPUT_SLOT + 1, false)) {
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
