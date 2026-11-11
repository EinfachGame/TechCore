package de.einfachgame.techcore.transport;

import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/**
 * Gemeinsame Hilfen für den Itemtransport zwischen Inventaren (Kisten, Maschinen).
 * Alles baut auf den Vanilla-Funktionen der Trichter auf, damit nichts verloren geht oder doppelt entsteht.
 */
public final class TransportUtil {

    private TransportUtil() {
    }

    /** Das Inventar an dieser Position (Kiste, Maschine, ...) oder null. */
    public static Container findInventory(Level world, BlockPos pos) {
        return HopperBlockEntity.getContainerAt(world, pos);
    }

    /** Was ein Transport zwischen zwei Inventaren gerade tun könnte (siehe probe). */
    public enum Probe {
        /** Im Quell-Inventar gibt es nichts, was man von dieser Seite nehmen dürfte. */
        NOTHING_TO_TAKE,
        /** Es gibt etwas zu nehmen, aber das Ziel nimmt davon nichts an (voll oder nicht erlaubt). */
        TARGET_REFUSES,
        /** Mindestens ein Gegenstand kann übertragen werden. */
        READY
    }

    /**
     * Kann von diesem Gegenstand mindestens 1 Stück in das Inventar gelegt werden? Prüft die erlaubten Plätze der
     * Seite und ob dort Platz ist, ohne etwas zu verändern.
     */
    public static boolean canInsertOne(Container target, ItemStack stack, Direction side) {
        if (stack.isEmpty()) {
            return false;
        }
        int[] slots = target instanceof WorldlyContainer sided
                ? sided.getSlotsForFace(side)
                : IntStream.range(0, target.getContainerSize()).toArray();
        for (int slot : slots) {
            if (!target.canPlaceItem(slot, stack)) {
                continue;
            }
            if (target instanceof WorldlyContainer sided && !sided.canPlaceItemThroughFace(slot, stack, side)) {
                continue;
            }
            ItemStack existing = target.getItem(slot);
            if (existing.isEmpty()) {
                return true;
            }
            int limit = Math.min(existing.getMaxStackSize(), target.getMaxStackSize());
            if (existing.getCount() < limit && ItemStack.isSameItemSameComponents(existing, stack)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Prüft, ob ein Gegenstand von "source" nach "target" übertragen werden kann, ohne etwas zu verändern.
     * "sourceSide" ist die Seite der Quelle, an der der Entnehmer steht, "targetSide" die Seite des Ziels,
     * an der der Einleger steht.
     */
    public static Probe probe(Container source, Direction sourceSide, Container target, Direction targetSide) {
        return probe(source, sourceSide, target, targetSide, stack -> true);
    }

    /** Wie probe, aber nur für Gegenstände, die der Filter erlaubt. */
    public static Probe probe(Container source, Direction sourceSide, Container target, Direction targetSide,
                              Predicate<ItemStack> filter) {
        int[] slots = source instanceof WorldlyContainer sided
                ? sided.getSlotsForFace(sourceSide)
                : IntStream.range(0, source.getContainerSize()).toArray();
        boolean anything = false;
        for (int slot : slots) {
            ItemStack stack = source.getItem(slot);
            if (stack.isEmpty() || !filter.test(stack)) {
                continue;
            }
            if (source instanceof WorldlyContainer sided && !sided.canTakeItemThroughFace(slot, stack, sourceSide)) {
                continue;
            }
            anything = true;
            if (canInsertOne(target, stack, targetSide)) {
                return Probe.READY;
            }
        }
        return anything ? Probe.TARGET_REFUSES : Probe.NOTHING_TO_TAKE;
    }

    /** Die Seite des Blocks bei "container", die zum Punkt "toward" zeigt (für verknüpfte Inventare). */
    public static Direction faceToward(BlockPos container, BlockPos toward) {
        return Direction.getApproximateNearest(toward.getX() - container.getX(), toward.getY() - container.getY(),
                toward.getZ() - container.getZ());
    }

    /** Legt den Stapel in das Inventar. Gibt den Rest zurück, der nicht gepasst hat (leer = alles untergebracht). */
    public static ItemStack insert(Container target, ItemStack stack, Direction side) {
        return HopperBlockEntity.addItem(null, target, stack, side);
    }

    /**
     * Nimmt genau 1 Gegenstand aus dem Inventar. "side" ist die Seite des Inventars, an der der
     * Entnehmer steht. Bei Inventaren mit festen Plätzen (zum Beispiel die Sortiermaschine)
     * bestimmt sie, welche Plätze erlaubt sind. Gibt einen leeren Stapel zurück, wenn nichts da ist.
     */
    public static ItemStack extractOne(Container source, Direction side, Predicate<ItemStack> filter) {
        int[] slots = source instanceof WorldlyContainer sided
                ? sided.getSlotsForFace(side)
                : IntStream.range(0, source.getContainerSize()).toArray();
        for (int slot : slots) {
            ItemStack stack = source.getItem(slot);
            if (stack.isEmpty() || !filter.test(stack)) {
                continue;
            }
            if (source instanceof WorldlyContainer sided && !sided.canTakeItemThroughFace(slot, stack, side)) {
                continue;
            }
            ItemStack taken = source.removeItem(slot, 1);
            if (!taken.isEmpty()) {
                source.setChanged();
                return taken;
            }
        }
        return ItemStack.EMPTY;
    }
}
