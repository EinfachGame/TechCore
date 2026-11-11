package de.einfachgame.techcore.screen;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.block.entity.MechanicalDrillBlockEntity;
import de.einfachgame.techcore.registry.ModMachines;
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
 * Oberfläche der Bohrmaschine: neun Lagerplätze, aus denen man nur nehmen kann, dazu Zahlen und Zustand.
 * Plätze: 0 bis 8 = Lager, 9 bis 35 = Rucksack, 36 bis 44 = Schnellleiste.
 *
 * <p>Die Zahlen (PropertyDelegate) sind: 0 Drehzahl, 1 Mindestdrehzahl, 2 Fortschritt, 3 Arbeit je Block,
 * 4 Zustand, 5 Leistungsbedarf, 6 Abstand zum Ziel. Alle Werte passen in 16 Bit.
 */
public class DrillScreenHandler extends AbstractContainerMenu {

    private static final int STORAGE_SLOTS = TechCoreConfig.DRILL_SLOTS;
    private static final int PLAYER_SLOTS_START = STORAGE_SLOTS;
    private static final int HOTBAR_START = STORAGE_SLOTS + 27;
    private static final int PLAYER_SLOTS_END = STORAGE_SLOTS + 36;

    private final Container inventory;
    private final ContainerData properties;

    /** Wird vom Client benutzt (leere Platzhalter, der Server schickt die echten Werte). */
    public DrillScreenHandler(int syncId, Inventory playerInventory) {
        this(syncId, playerInventory, new SimpleContainer(STORAGE_SLOTS),
                new SimpleContainerData(MechanicalDrillBlockEntity.PROPERTY_COUNT));
    }

    public DrillScreenHandler(int syncId, Inventory playerInventory, Container inventory,
                              ContainerData properties) {
        super(ModMachines.DRILL_MENU, syncId);
        checkContainerSize(inventory, STORAGE_SLOTS);
        checkContainerDataCount(properties, MechanicalDrillBlockEntity.PROPERTY_COUNT);
        this.inventory = inventory;
        this.properties = properties;

        // Lager: man kann nur herausnehmen, nichts hineinlegen
        for (int i = 0; i < STORAGE_SLOTS; i++) {
            this.addSlot(new Slot(inventory, i, 8 + i * 18, 34) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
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

    public int getSpeed() {
        return properties.get(0);
    }

    public int getMinSpeed() {
        return properties.get(1);
    }

    public int getProgress() {
        return properties.get(2);
    }

    public int getWork() {
        return properties.get(3);
    }

    public int getStatus() {
        return properties.get(4);
    }

    public int getDemand() {
        return properties.get(5);
    }

    public int getDistance() {
        return properties.get(6);
    }

    /** Shift-Klick: aus dem Lager in den Rucksack, sonst zwischen Rucksack und Schnellleiste. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot != null && slot.hasItem()) {
            ItemStack original = slot.getItem();
            result = original.copy();

            if (slotIndex < PLAYER_SLOTS_START) {
                // Lager -> Spieler
                if (!this.moveItemStackTo(original, PLAYER_SLOTS_START, PLAYER_SLOTS_END, true)) {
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
