package de.einfachgame.techcore.screen;

import de.einfachgame.techcore.registry.ModLifts;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Oberfläche von Motorwinde und Laufwagen (beide werden gleich bedient). Sie zeigt Zahlen an und hat Tasten:
 * Bewegen (zwei Richtungen und Stopp), vier Haltepunkte, Haltepunkt speichern und alle löschen. Ein Tastendruck
 * geht zum Server und ruft dort handleButton des Geräts auf. Plätze: 0 bis 26 = Rucksack, 27 bis 35 = Schnellleiste.
 *
 * <p>Die Zahlen (PropertyDelegate) haben für beide Geräte dieselbe Bedeutung. Alle Werte passen in 16 Bit.
 */
public class LiftScreenHandler extends AbstractContainerMenu {

    /** 0 = Motorwinde, 1 = Laufwagen. */
    public static final int P_KIND = 0;
    /** Zustand, siehe LiftStatus. */
    public static final int P_STATUS = 1;
    /** Blöcke der Last. */
    public static final int P_BLOCKS = 2;
    /** Seillänge bzw. Stelle am Kranarm. */
    public static final int P_POSITION = 3;
    /** Größte Seillänge bzw. letzte Stelle am Kranarm. */
    public static final int P_RANGE = 4;
    public static final int P_ENERGY = 5;
    public static final int P_CAPACITY = 6;
    /** Befehl, siehe LiftController.CMD_*. */
    public static final int P_COMMAND = 7;
    /** Ziel der Fahrt zum Haltepunkt oder -1. */
    public static final int P_TARGET = 8;
    /** Vier Haltepunkte (P_STOP0 bis P_STOP0 + 3), -1 = nicht belegt. */
    public static final int P_STOP0 = 9;
    /** Größte erlaubte Last in Blöcken. */
    public static final int P_LOAD_MAX = 13;
    /** Richtung (Ordinal von Direction): Seilrichtung bzw. "Vor" des Wagens. */
    public static final int P_DIRECTION = 14;
    public static final int PROPERTY_COUNT = 15;

    private static final int HOTBAR_START = 27;
    private static final int SLOTS_END = 36;

    /** Das Gerät hinter der Oberfläche (nur auf dem Server vorhanden). */
    public interface Target {
        void handleButton(Player player, int id);
    }

    private final ContainerData properties;
    private final ContainerLevelAccess context;
    private final Target target;

    /** Wird vom Client benutzt (leere Platzhalter, der Server schickt die echten Werte). */
    public LiftScreenHandler(int syncId, Inventory playerInventory) {
        this(syncId, playerInventory, new SimpleContainerData(PROPERTY_COUNT), ContainerLevelAccess.NULL, null);
    }

    public LiftScreenHandler(int syncId, Inventory playerInventory, ContainerData properties,
                             ContainerLevelAccess context, Target target) {
        super(ModLifts.LIFT_MENU, syncId);
        this.properties = properties;
        this.context = context;
        this.target = target;

        // Rucksack
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 164 + row * 18));
            }
        }
        // Schnellleiste
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 222));
        }

        this.addDataSlots(properties);
    }

    /** Liest eine Anzeige-Zahl (die Bedeutung steht oben bei den Konstanten). */
    public int value(int index) {
        return properties.get(index);
    }

    /** Ein Tastendruck vom Client. Nur der Server mit echtem Gerät führt ihn aus. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (target == null) {
            return false;
        }
        target.handleButton(player, id);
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
        return stillValid(this.context, player, ModLifts.MOTOR_WINCH) || stillValid(this.context, player, ModLifts.TROLLEY);
    }
}
