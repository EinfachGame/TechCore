package de.einfachgame.techcore.screen;

import de.einfachgame.techcore.block.entity.PoweredMachineBlockEntity;
import de.einfachgame.techcore.block.entity.RecipeMachineBlockEntity;
import de.einfachgame.techcore.crafting.RecipeBook;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Oberfläche für Maschinen mit einer Eingabe und einer Ausgabe (Elektroofen, Kompressor). Plätze:
 * 0 = Material (Eingabe), 1 = Ergebnis (Ausgabe), 2 bis 28 = Rucksack, 29 bis 37 = Schnellleiste.
 */
public class RecipeMachineScreenHandler extends AbstractContainerMenu {

    private static final int PLAYER_SLOTS_START = 2;
    private static final int HOTBAR_START = 29;
    private static final int PLAYER_SLOTS_END = 38;

    private final Container inventory;
    private final ContainerData properties;
    private final RecipeBook recipes;

    /** Wird vom Client benutzt (leere Platzhalter, der Server schickt die echten Werte). */
    public RecipeMachineScreenHandler(MenuType<?> type, int syncId, Inventory playerInventory,
                                      RecipeBook recipes) {
        this(type, syncId, playerInventory, new SimpleContainer(2),
                new SimpleContainerData(PoweredMachineBlockEntity.PROPERTY_COUNT), recipes);
    }

    public RecipeMachineScreenHandler(MenuType<?> type, int syncId, Inventory playerInventory,
                                      Container inventory, ContainerData properties, RecipeBook recipes) {
        super(type, syncId);
        checkContainerSize(inventory, 2);
        checkContainerDataCount(properties, PoweredMachineBlockEntity.PROPERTY_COUNT);
        this.inventory = inventory;
        this.properties = properties;
        this.recipes = recipes;

        // Eingabe: nur Material, für das es ein Rezept gibt
        this.addSlot(new Slot(inventory, RecipeMachineBlockEntity.INPUT_SLOT, 26, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return recipes.find(stack) != null;
            }
        });

        // Ausgabe: man kann nur herausnehmen, nichts hineinlegen
        this.addSlot(new Slot(inventory, RecipeMachineBlockEntity.OUTPUT_SLOT, 122, 34) {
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

    /** Shift-Klick: Gegenstände zwischen Maschine und Inventar verschieben. */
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
            } else if (recipes.find(original) != null) {
                // Material -> Eingabe
                if (!this.moveItemStackTo(original, RecipeMachineBlockEntity.INPUT_SLOT,
                        RecipeMachineBlockEntity.INPUT_SLOT + 1, false)) {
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
