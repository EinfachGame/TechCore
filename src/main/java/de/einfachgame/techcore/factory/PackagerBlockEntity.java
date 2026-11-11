package de.einfachgame.techcore.factory;

import de.einfachgame.techcore.industry.IndustrialMachineBlockEntity;
import de.einfachgame.techcore.industry.MachineStatus;
import de.einfachgame.techcore.registry.ModFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Verpackungsmaschine: packt den Inhalt der Plätze 0-8 in ein Paket (Plätze 18-26). Sie packt, sobald alle 9
 * Plätze belegt sind oder ein Platz einen vollen Stapel hat. Pakete in den Plätzen 0-8 werden wieder ausgepackt
 * (in die Plätze 9-17). Braucht 50 Strom pro Paket.
 */
public class PackagerBlockEntity extends IndustrialMachineBlockEntity {

    private static final int[] OUTPUTS = IntStream.range(9, SLOTS).toArray();

    public PackagerBlockEntity(BlockPos pos, BlockState state) {
        super(ModFactory.PACKAGER_ENTITY, pos, state, 2000, 20);
    }

    @Override
    protected int[] outputSlots() {
        return OUTPUTS;
    }

    @Override
    protected MachineStatus work(ServerLevel world, BlockPos pos, BlockState state) {
        // Erst auspacken
        for (int i = 0; i < 9; i++) {
            ItemStack s = items.get(i);
            if (s.is(ModFactory.PACKAGE)) {
                List<ItemStack> content = s.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                        .nonEmptyItemCopyStream().toList();
                if (!fits(content, 9, 17)) {
                    return MachineStatus.OUTPUT_FULL;
                }
                if (!useEnergy(50)) {
                    return MachineStatus.NO_POWER;
                }
                s.shrink(1);
                for (ItemStack c : content) {
                    store(c, 9, 17);
                }
                return MachineStatus.WORKING;
            }
        }
        int used = 0;
        boolean full = false;
        for (int i = 0; i < 9; i++) {
            ItemStack s = items.get(i);
            if (!s.isEmpty()) {
                used++;
                full |= s.getCount() >= s.getMaxStackSize();
            }
        }
        if (used == 0) {
            return MachineStatus.IDLE;
        }
        if (used < 9 && !full) {
            return MachineStatus.NO_INPUT;
        }
        List<ItemStack> content = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            if (!items.get(i).isEmpty()) {
                content.add(items.get(i).copy());
            }
        }
        ItemStack pack = new ItemStack(ModFactory.PACKAGE);
        pack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(content));
        if (!fits(List.of(pack), 18, SLOTS - 1)) {
            return MachineStatus.OUTPUT_FULL;
        }
        if (!useEnergy(50)) {
            return MachineStatus.NO_POWER;
        }
        for (int i = 0; i < 9; i++) {
            items.set(i, ItemStack.EMPTY);
        }
        store(pack, 18, SLOTS - 1);
        return MachineStatus.WORKING;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot < 9;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return slot < 9;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return slot >= 9;
    }
}
