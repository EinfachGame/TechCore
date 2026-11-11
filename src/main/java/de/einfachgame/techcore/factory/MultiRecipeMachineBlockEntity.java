package de.einfachgame.techcore.factory;

import de.einfachgame.techcore.industry.IndustrialMachineBlockEntity;
import de.einfachgame.techcore.industry.MachineStatus;
import de.einfachgame.techcore.industry.UpgradeType;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Maschine mit Rezepten aus mehreren Zutaten. Plätze 0-17 = Zutaten, 18-26 = Ergebnisse. Trichter, Arme und
 * Förderbänder legen in die Zutaten und nehmen aus den Ergebnissen. Jeder Durchgang braucht Strom.
 * Produktions-Upgrade: je Stück 15 % Chance auf ein Ergebnis mehr.
 */
public abstract class MultiRecipeMachineBlockEntity extends IndustrialMachineBlockEntity {

    public static final int OUTPUT_START = 18;
    private static final int[] OUTPUTS = IntStream.range(OUTPUT_START, SLOTS).toArray();
    private long made;
    private FactoryRecipes.Recipe last;

    protected MultiRecipeMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 4000, 20);
    }

    protected abstract List<FactoryRecipes.Recipe> recipes();

    @Override
    protected boolean usesProduction() {
        return true;
    }

    @Override
    protected int[] outputSlots() {
        return OUTPUTS;
    }

    private int countInputs(Item item) {
        int n = 0;
        for (int i = 0; i < OUTPUT_START; i++) {
            if (items.get(i).is(item)) {
                n += items.get(i).getCount();
            }
        }
        return n;
    }

    private boolean available(FactoryRecipes.Recipe r) {
        for (Map.Entry<Item, Integer> e : r.inputs().entrySet()) {
            if (countInputs(e.getKey()) < e.getValue()) {
                return false;
            }
        }
        return true;
    }

    private void consume(FactoryRecipes.Recipe r) {
        for (Map.Entry<Item, Integer> e : r.inputs().entrySet()) {
            int need = e.getValue();
            for (int i = 0; i < OUTPUT_START && need > 0; i++) {
                ItemStack s = items.get(i);
                if (s.is(e.getKey())) {
                    int take = Math.min(need, s.getCount());
                    // Eimer (z. B. Milch) geben den leeren Eimer zurück
                    ItemStack remainder = s.getItem() instanceof net.minecraft.world.item.BucketItem
                            || s.is(net.minecraft.world.item.Items.MILK_BUCKET)
                            ? new ItemStack(net.minecraft.world.item.Items.BUCKET, take) : ItemStack.EMPTY;
                    s.shrink(take);
                    need -= take;
                    if (!remainder.isEmpty()) {
                        ItemStack rest = store(remainder, OUTPUT_START, SLOTS - 1);
                        if (!rest.isEmpty() && level != null) {
                            net.minecraft.world.Containers.dropItemStack(level, worldPosition.getX() + 0.5,
                                    worldPosition.getY() + 1, worldPosition.getZ() + 0.5, rest);
                        }
                    }
                }
            }
        }
        setChanged();
    }

    @Override
    protected MachineStatus work(ServerLevel world, BlockPos pos, BlockState state) {
        boolean anyInput = false;
        for (int i = 0; i < OUTPUT_START; i++) {
            if (!items.get(i).isEmpty()) {
                anyInput = true;
                break;
            }
        }
        if (!anyInput) {
            return MachineStatus.IDLE;
        }
        for (FactoryRecipes.Recipe r : recipes()) {
            if (!available(r)) {
                continue;
            }
            ItemStack result = r.result();
            int extra = 0;
            for (int k = 0; k < upgrades.get(UpgradeType.PRODUCTION); k++) {
                if (world.getRandom().nextFloat() < 0.15f) {
                    extra++;
                }
            }
            result.grow(extra);
            if (!fits(List.of(result), OUTPUT_START, SLOTS - 1)) {
                return MachineStatus.OUTPUT_FULL;
            }
            if (!useEnergy(r.energy())) {
                return MachineStatus.NO_POWER;
            }
            consume(r);
            store(result, OUTPUT_START, SLOTS - 1);
            made += result.getCount();
            last = r;
            return MachineStatus.WORKING;
        }
        return MachineStatus.NO_RECIPE;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot < OUTPUT_START;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return slot < OUTPUT_START;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return slot >= OUTPUT_START;
    }

    @Override
    public void appendDiagnosis(List<Component> lines) {
        super.appendDiagnosis(lines);
        lines.add(Component.translatable("scanner.techcore.factory.made", made,
                last == null ? "-" : new ItemStack(last.output()).getHoverName()));
        lines.add(Component.translatable("scanner.techcore.factory.recipes", recipes().size()));
    }
}
