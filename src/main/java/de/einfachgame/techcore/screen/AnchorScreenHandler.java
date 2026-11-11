package de.einfachgame.techcore.screen;

import de.einfachgame.techcore.block.entity.AnchorBlockEntity;
import de.einfachgame.techcore.registry.ModMovers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Oberfläche des Bauwerksankers. Sie zeigt Zahlen an und hat vier Tasten (Start/Stopp, Richtung, Strecke, Modus).
 * Ein Tastendruck geht zum Server und ruft dort handleButton des Ankers auf. Die Anzeige hat nur das
 * Spieler-Inventar: 0 bis 26 = Rucksack, 27 bis 35 = Schnellleiste.
 */
public class AnchorScreenHandler extends AbstractContainerMenu {

    private static final int HOTBAR_START = 27;
    private static final int SLOTS_END = 36;

    private final ContainerData properties;
    private final ContainerLevelAccess context;
    /** Nur auf dem Server gesetzt. */
    private final AnchorBlockEntity anchor;

    /** Wird vom Client benutzt (leere Platzhalter, der Server schickt die echten Werte). */
    public AnchorScreenHandler(int syncId, Inventory playerInventory) {
        this(syncId, playerInventory, new SimpleContainerData(AnchorBlockEntity.PROPERTY_COUNT),
                ContainerLevelAccess.NULL, null);
    }

    public AnchorScreenHandler(int syncId, Inventory playerInventory, ContainerData properties,
                               ContainerLevelAccess context, AnchorBlockEntity anchor) {
        super(ModMovers.ANCHOR_MENU, syncId);
        this.properties = properties;
        this.context = context;
        this.anchor = anchor;

        // Rucksack
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 154 + row * 18));
            }
        }
        // Schnellleiste
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 212));
        }

        this.addDataSlots(properties);
    }

    /** Liest eine Anzeige-Zahl (die Bedeutung steht beim Anker). */
    public int value(int index) {
        return properties.get(index);
    }

    /** Ein Tastendruck vom Client. Nur der Server mit echtem Anker führt ihn aus. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (anchor == null) {
            return false;
        }
        anchor.handleButton(player, id);
        return true;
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
        return stillValid(this.context, player, ModMovers.ANCHOR);
    }
}
