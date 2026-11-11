package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.block.PipeBlock;
import de.einfachgame.techcore.registry.ModPipes;
import de.einfachgame.techcore.transport.TransportUtil;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Ein Rohrstück. Es hat einen Platz, in den Trichter und andere Geräte Gegenstände hineinlegen können
 * (herausnehmen kann man nichts). Liegt etwas darin, sucht das Rohr im ganzen verbundenen Rohrnetz die Ausgänge
 * (Inventare, die an Rohren hängen) und legt den Stapel in den nächsten Ausgang mit Platz. Die Ausgänge werden
 * reihum benutzt, damit sich alles verteilt. Trichter, die in das Rohr hineinzeigen, sind Eingänge, keine Ausgänge.
 */
public class PipeBlockEntity extends BlockEntity implements WorldlyContainer {

    private static final int MAX_PIPES = 512;
    private static final int[] SLOTS = {0};

    private final NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
    private int nextExit = 0;
    private int cooldown = 0;

    public PipeBlockEntity(BlockPos pos, BlockState state) {
        super(ModPipes.PIPE_ENTITY, pos, state);
    }

    private record Exit(BlockPos pipe, Direction side, BlockPos target) {
    }

    /** Wird jeden Tick auf dem Server aufgerufen. */
    public static void tick(Level world, BlockPos pos, BlockState state, PipeBlockEntity be) {
        if (be.items.get(0).isEmpty()) {
            return;
        }
        if (be.cooldown > 0) {
            be.cooldown--;
            return;
        }
        be.cooldown = 1; // höchstens 10 Stapel pro Sekunde je Eingang: schnell, aber nicht unendlich
        List<Exit> exits = findExits(world, pos);
        if (exits.isEmpty()) {
            be.cooldown = 20; // Leistung: kein Ausgang -> erst in einer Sekunde wieder suchen
            return;
        }
        ItemStack stack = be.items.get(0);
        int startCount = stack.getCount();
        for (int i = 0; i < exits.size() && !stack.isEmpty(); i++) {
            Exit exit = exits.get((be.nextExit + i) % exits.size());
            Container target = TransportUtil.findInventory(world, exit.target());
            if (target == null || target instanceof PipeBlockEntity) {
                continue;
            }
            int before = stack.getCount();
            stack = TransportUtil.insert(target, stack, exit.side().getOpposite());
            if (stack.getCount() != before) {
                target.setChanged();
                be.nextExit = (be.nextExit + i + 1) % exits.size();
            }
        }
        be.items.set(0, stack);
        if (stack.getCount() == startCount) {
            be.cooldown = 20; // alles voll: nicht ständig das ganze Rohrnetz absuchen
        } else {
            be.setChanged();
        }
    }

    /** Alle Ausgänge des Rohrnetzes, die nahen zuerst. */
    private static List<Exit> findExits(Level world, BlockPos start) {
        List<Exit> exits = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty() && seen.size() < MAX_PIPES) {
            BlockPos pipe = queue.poll();
            BlockState pipeState = world.getBlockState(pipe);
            if (!(pipeState.getBlock() instanceof PipeBlock)) {
                continue;
            }
            for (Direction dir : Direction.values()) {
                if (!pipeState.getValue(PipeBlock.propertyOf(dir))) {
                    continue;
                }
                BlockPos next = pipe.relative(dir);
                if (!world.getChunkSource().hasChunk(next.getX() >> 4, next.getZ() >> 4)) {
                    continue;
                }
                BlockState nextState = world.getBlockState(next);
                if (nextState.getBlock() instanceof PipeBlock) {
                    if (seen.add(next.immutable())) {
                        queue.add(next.immutable());
                    }
                } else if (!isFeedingHopper(nextState, dir)) {
                    exits.add(new Exit(pipe, dir, next.immutable()));
                }
            }
        }
        return exits;
    }

    /** Ein Trichter, dessen Ausgang in dieses Rohr zeigt, ist ein Eingang. */
    private static boolean isFeedingHopper(BlockState state, Direction fromPipe) {
        return state.getBlock() instanceof HopperBlock && state.hasProperty(HopperBlock.FACING)
                && state.getValue(HopperBlock.FACING) == fromPipe.getOpposite();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        if (level != null && !level.isClientSide()) {
            Containers.dropContents(level, pos, this);
        }
    }

    // ---------- Inventar: ein Platz, nur hineinlegen ----------

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return true;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return false;
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return items.get(0).isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(0);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack result = ContainerHelper.removeItem(items, 0, amount);
        setChanged();
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, 0);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(0, stack);
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return false;
    }

    @Override
    public void clearContent() {
        items.set(0, ItemStack.EMPTY);
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        ContainerHelper.saveAllItems(view, items);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        items.set(0, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(view, items);
    }
}
