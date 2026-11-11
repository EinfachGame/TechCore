package de.einfachgame.techcore.screen;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Oberfläche ohne eigene Plätze, nur mit Anzeige-Zahlen (Solargenerator, Akku, Kontrollterminal).
 * Es gibt nur das Spieler-Inventar: 0 bis 26 = Rucksack, 27 bis 35 = Schnellleiste.
 */
public class InfoScreenHandler extends AbstractContainerMenu {

    private static final int HOTBAR_START = 27;
    private static final int SLOTS_END = 36;

    private final ContainerData properties;
    private final ContainerLevelAccess context;
    private final Block block;

    public InfoScreenHandler(MenuType<?> type, int syncId, Inventory playerInventory,
                             ContainerData properties, ContainerLevelAccess context, Block block) {
        super(type, syncId);
        this.properties = properties;
        this.context = context;
        this.block = block;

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

    /** Der Ort des Blocks, damit die Oberfläche sich schließt, wenn der Block verschwindet oder man zu weit weg ist. */
    public static ContainerLevelAccess contextFor(BlockEntity blockEntity) {
        Level world = blockEntity.getLevel();
        return world == null ? ContainerLevelAccess.NULL : ContainerLevelAccess.create(world, blockEntity.getBlockPos());
    }

    /** Liest eine Anzeige-Zahl (die Bedeutung steht beim jeweiligen Block-Speicher). */
    public int value(int index) {
        return properties.get(index);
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
        return stillValid(this.context, player, this.block);
    }
}
