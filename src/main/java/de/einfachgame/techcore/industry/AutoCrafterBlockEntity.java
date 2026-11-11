package de.einfachgame.techcore.industry;

import de.einfachgame.techcore.registry.ModIndustry;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Auto-Werkbank. Menü wie eine Kiste (3 Reihen):
 * - links 3x3 (Spalten 1-3): die Rezept-Vorlage. Je ein Gegenstand pro Feld, wie in der Werkbank. Wird NICHT verbraucht.
 * - Mitte (Spalten 4-8): Zutaten-Lager. Rohre, Trichter, Arme und Förderbänder füllen hier hinein (nur Zutaten,
 *   die in der Vorlage vorkommen).
 * - rechts (Spalte 9): Ergebnisse. Hier nehmen Rohre, Trichter und Arme heraus.
 * Funktioniert mit allen Werkbank-Rezepten, auch denen anderer Mods. Reste (z. B. leere Eimer) kommen zu den
 * Ergebnissen. 10 Strom je Herstellung.
 */
public class AutoCrafterBlockEntity extends IndustrialMachineBlockEntity {

    /** Plätze der Vorlage (3x3 links im Kistenmenü). */
    public static final int[] PATTERN = {0, 1, 2, 9, 10, 11, 18, 19, 20};
    public static final int[] INPUT = {3, 4, 5, 6, 7, 12, 13, 14, 15, 16, 21, 22, 23, 24, 25};
    public static final int[] OUTPUT = {8, 17, 26};

    private String cachedKey = "";
    private RecipeHolder<CraftingRecipe> cachedRecipe;
    private int crafted;
    private ItemStack lastResult = ItemStack.EMPTY;

    public AutoCrafterBlockEntity(BlockPos pos, BlockState state) {
        super(ModIndustry.AUTO_CRAFTER_ENTITY, pos, state, 2000, 10);
    }

    private static boolean contains(int[] arr, int v) {
        for (int a : arr) {
            if (a == v) {
                return true;
            }
        }
        return false;
    }

    private List<ItemStack> pattern() {
        List<ItemStack> p = new ArrayList<>(9);
        for (int i : PATTERN) {
            ItemStack s = items.get(i);
            p.add(s.isEmpty() ? ItemStack.EMPTY : s.copyWithCount(1));
        }
        return p;
    }

    private Optional<RecipeHolder<CraftingRecipe>> findRecipe(ServerLevel world, CraftingInput input, String key) {
        if (!key.equals(cachedKey)) {
            cachedKey = key;
            cachedRecipe = world.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, world).orElse(null);
        }
        return Optional.ofNullable(cachedRecipe);
    }

    @Override
    protected MachineStatus work(ServerLevel world, BlockPos pos, BlockState state) {
        List<ItemStack> pattern = pattern();
        StringBuilder key = new StringBuilder();
        boolean any = false;
        for (ItemStack s : pattern) {
            key.append(s.isEmpty() ? "-" : s.getItem().toString()).append('|');
            any |= !s.isEmpty();
        }
        if (!any) {
            return MachineStatus.NO_RECIPE;
        }
        CraftingInput patternInput = CraftingInput.of(3, 3, pattern);
        Optional<RecipeHolder<CraftingRecipe>> recipe = findRecipe(world, patternInput, key.toString());
        if (recipe.isEmpty()) {
            return MachineStatus.NO_RECIPE;
        }
        // Zutaten aus dem Lager suchen (gleiche Gegenstände wie in der Vorlage)
        int[] takeFrom = new int[9];
        int[] counts = new int[SLOTS];
        List<ItemStack> real = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) {
            ItemStack want = pattern.get(i);
            takeFrom[i] = -1;
            if (want.isEmpty()) {
                real.add(ItemStack.EMPTY);
                continue;
            }
            for (int slot : INPUT) {
                ItemStack have = items.get(slot);
                if (!have.isEmpty() && ItemStack.isSameItemSameComponents(have, want)
                        && have.getCount() - counts[slot] > 0) {
                    takeFrom[i] = slot;
                    counts[slot]++;
                    break;
                }
            }
            if (takeFrom[i] < 0) {
                return MachineStatus.NO_INPUT;
            }
            real.add(items.get(takeFrom[i]).copyWithCount(1));
        }
        CraftingInput input = CraftingInput.of(3, 3, real);
        CraftingRecipe r = recipe.get().value();
        if (!r.matches(input, world)) {
            cachedKey = "";
            return MachineStatus.NO_RECIPE;
        }
        ItemStack result = r.assemble(input);
        if (result.isEmpty()) {
            return MachineStatus.NO_RECIPE;
        }
        NonNullList<ItemStack> remainders = r.getRemainingItems(input);
        List<ItemStack> out = new ArrayList<>();
        out.add(result);
        for (ItemStack rem : remainders) {
            if (!rem.isEmpty()) {
                out.add(rem);
            }
        }
        if (!fitsOutput(out)) {
            return MachineStatus.OUTPUT_FULL;
        }
        if (!useEnergy(10)) {
            return MachineStatus.NO_POWER;
        }
        for (int i = 0; i < 9; i++) {
            if (takeFrom[i] >= 0) {
                items.get(takeFrom[i]).shrink(1);
            }
        }
        for (ItemStack o : out) {
            storeOutput(o);
        }
        lastResult = result.copy();
        crafted += result.getCount();
        setChanged();
        return MachineStatus.WORKING;
    }

    private boolean fitsOutput(List<ItemStack> stacks) {
        ItemStack[] copy = new ItemStack[OUTPUT.length];
        for (int i = 0; i < OUTPUT.length; i++) {
            copy[i] = items.get(OUTPUT[i]).copy();
        }
        for (ItemStack s : stacks) {
            ItemStack rest = s.copy();
            for (int i = 0; i < copy.length && !rest.isEmpty(); i++) {
                if (copy[i].isEmpty()) {
                    copy[i] = rest.copy();
                    rest.setCount(0);
                } else if (ItemStack.isSameItemSameComponents(copy[i], rest)) {
                    int move = Math.min(rest.getCount(), copy[i].getMaxStackSize() - copy[i].getCount());
                    copy[i].grow(move);
                    rest.shrink(move);
                }
            }
            if (!rest.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private void storeOutput(ItemStack s) {
        ItemStack rest = s.copy();
        for (int slot : OUTPUT) {
            ItemStack have = items.get(slot);
            if (!have.isEmpty() && ItemStack.isSameItemSameComponents(have, rest)) {
                int move = Math.min(rest.getCount(), have.getMaxStackSize() - have.getCount());
                have.grow(move);
                rest.shrink(move);
            }
        }
        for (int slot : OUTPUT) {
            if (!rest.isEmpty() && items.get(slot).isEmpty()) {
                items.set(slot, rest.copy());
                rest.setCount(0);
            }
        }
    }

    @Override
    public void appendDiagnosis(List<Component> lines) {
        super.appendDiagnosis(lines);
        if (!lastResult.isEmpty()) {
            lines.add(Component.translatable("scanner.techcore.crafter", lastResult.getHoverName(), crafted));
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return true;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        int[] all = new int[INPUT.length + OUTPUT.length];
        System.arraycopy(INPUT, 0, all, 0, INPUT.length);
        System.arraycopy(OUTPUT, 0, all, INPUT.length, OUTPUT.length);
        return all;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction dir) {
        if (!contains(INPUT, slot)) {
            return false;
        }
        for (int p : PATTERN) {
            if (ItemStack.isSameItemSameComponents(items.get(p), stack)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return contains(OUTPUT, slot);
    }
}
