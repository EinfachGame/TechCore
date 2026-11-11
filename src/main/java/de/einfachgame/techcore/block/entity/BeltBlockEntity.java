package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.block.BeltBlock;
import de.einfachgame.techcore.block.ControlConveyorBlock;
import de.einfachgame.techcore.block.ItemShaftBlock;
import de.einfachgame.techcore.registry.ModTransport;
import de.einfachgame.techcore.transport.BeltLogic;
import de.einfachgame.techcore.transport.TransportUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Gemeinsamer Block-Speicher für Steuerband, Verteiler, Filterweiche, Itemschacht, Einlass und Auslass.
 * Welche Aufgabe er hat, bestimmt die Art (BeltKind) des Blocks. Gespeichert wird nur der Filter.
 */
public class BeltBlockEntity extends BlockEntity {

    private Item filter = null;
    private int cooldown = 0;
    private int rotation = 0;
    /** Für den Verteiler: welche Richtung ein Gegenstand gewählt hat (wird nicht gespeichert). */
    private final Map<UUID, Direction> chosen = new HashMap<>();

    public BeltBlockEntity(BlockPos pos, BlockState state) {
        super(ModTransport.BELT_ENTITY, pos, state);
    }

    public Item getFilter() {
        return filter;
    }

    public void setFilter(Item newFilter) {
        this.filter = newFilter;
        setChanged();
    }

    /** Wird jeden Tick auf dem Server aufgerufen. */
    public static void tick(Level world, BlockPos pos, BlockState state, BeltBlockEntity be) {
        if (!(state.getBlock() instanceof BeltBlock block)) {
            return;
        }
        switch (block.getKind()) {
            case CONTROL -> be.tickControl(world, pos, state);
            case SPLITTER -> be.tickSplitter(world, pos, state);
            case FILTER -> be.tickFilter(world, pos, state);
            case SHAFT -> be.tickShaft(world, pos, state);
            case INLET -> be.tickInlet(world, pos, state);
            case OUTLET -> be.tickOutlet(world, pos, state);
        }
    }

    /** Steuerband: Geschwindigkeit 1 bis 3, bei Redstone-Signal stehen die Gegenstände still. */
    private void tickControl(Level world, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        boolean stopped = world.hasNeighborSignal(pos);
        double speed = BeltLogic.baseSpeed() * state.getValue(ControlConveyorBlock.SPEED);
        for (ItemEntity item : BeltLogic.itemsIn(world, pos)) {
            if (stopped) {
                BeltLogic.hold(item);
            } else {
                BeltLogic.push(item, pos, facing, speed);
                BeltLogic.deliver(world, pos, item, facing);
            }
        }
    }

    /** Verteiler: Jeder Gegenstand bekommt abwechselnd vorne, rechts oder links als Ziel. */
    private void tickSplitter(Level world, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        List<Direction> valid = new ArrayList<>();
        for (Direction dir : new Direction[]{facing, facing.getClockWise(), facing.getCounterClockWise()}) {
            if (BeltLogic.accepts(world, pos, dir)) {
                valid.add(dir);
            }
        }

        List<ItemEntity> items = BeltLogic.itemsIn(world, pos);
        chosen.keySet().removeIf(id -> items.stream().noneMatch(item -> item.getUUID().equals(id)));

        for (ItemEntity item : items) {
            Direction out = chosen.get(item.getUUID());
            if (out == null || !valid.contains(out)) {
                if (valid.isEmpty()) {
                    BeltLogic.hold(item); // nirgendwo hin: Gegenstand bleibt liegen
                    continue;
                }
                out = valid.get(Math.floorMod(rotation++, valid.size()));
                chosen.put(item.getUUID(), out);
            }
            BeltLogic.push(item, pos, out, BeltLogic.baseSpeed());
            BeltLogic.deliver(world, pos, item, out);
        }
    }

    /** Filterweiche: Gegenstände wie der Filter gehen nach rechts, alle anderen geradeaus. */
    private void tickFilter(Level world, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        Direction side = facing.getClockWise();
        for (ItemEntity item : BeltLogic.itemsIn(world, pos)) {
            boolean matches = filter != null && item.getItem().is(filter);
            Direction out = matches ? side : facing;
            if (!BeltLogic.accepts(world, pos, out)) {
                BeltLogic.hold(item);
                continue;
            }
            BeltLogic.push(item, pos, out, BeltLogic.baseSpeed());
            BeltLogic.deliver(world, pos, item, out);
        }
    }

    /** Itemschacht: hebt (oder senkt) Gegenstände. Am Ende des Schachts geht es in Pfeilrichtung weiter. */
    private void tickShaft(Level world, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        boolean up = state.getValue(BlockStateProperties.UP);
        BlockPos next = up ? pos.above() : pos.below();
        boolean last = !(world.getBlockState(next).getBlock() instanceof ItemShaftBlock);

        for (ItemEntity item : BeltLogic.itemsIn(world, pos)) {
            double height = item.getY() - pos.getY();
            boolean atEnd = last && (up ? height > 0.7 : height < 0.3);
            if (atEnd) {
                BeltLogic.push(item, pos, facing, BeltLogic.baseSpeed());
                BeltLogic.deliver(world, pos, item, facing);
            } else {
                BeltLogic.lift(item, pos, up ? TechCoreConfig.SHAFT_SPEED : -TechCoreConfig.SHAFT_SPEED);
            }
        }
    }

    /** Einlass: holt alle paar Ticks 1 Gegenstand hinter oder über sich und legt ihn aufs Band davor. */
    private void tickInlet(Level world, BlockPos pos, BlockState state) {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (world.hasNeighborSignal(pos)) {
            return;
        }
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        BlockPos front = pos.relative(facing);
        if (world.getBlockState(front).isRedstoneConductor(world, front) || !BeltLogic.itemsIn(world, front).isEmpty()) {
            return; // vorne ist kein Platz: nichts holen
        }

        Container source = TransportUtil.findInventory(world, pos.relative(facing.getOpposite()));
        Direction side = facing;
        ItemStack taken = source == null ? ItemStack.EMPTY : TransportUtil.extractOne(source, side, s -> true);
        if (taken.isEmpty()) {
            source = TransportUtil.findInventory(world, pos.above());
            side = Direction.DOWN;
            taken = source == null ? ItemStack.EMPTY : TransportUtil.extractOne(source, side, s -> true);
        }
        if (taken.isEmpty()) {
            return;
        }

        ItemEntity entity = new ItemEntity(world, front.getX() + 0.5, front.getY() + 0.3, front.getZ() + 0.5, taken);
        entity.setDeltaMovement(0.0, 0.0, 0.0);
        entity.setUnlimitedLifetime();
        if (world.addFreshEntity(entity)) {
            cooldown = TechCoreConfig.INLET_INTERVAL_TICKS;
        } else {
            // Sicherheitsnetz: Gegenstand zurück ins Inventar, sonst vor den Block legen. Nichts geht verloren.
            ItemStack rest = TransportUtil.insert(source, taken, null);
            if (!rest.isEmpty()) {
                Containers.dropItemStack(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, rest);
            }
        }
    }

    /** Auslass: legt alles, was in seine Zelle kommt, in das Inventar davor oder darunter. */
    private void tickOutlet(Level world, BlockPos pos, BlockState state) {
        List<ItemEntity> items = BeltLogic.itemsIn(world, pos);
        if (items.isEmpty()) {
            return;
        }
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        Container front = TransportUtil.findInventory(world, pos.relative(facing));
        Container below = TransportUtil.findInventory(world, pos.below());
        for (ItemEntity item : items) {
            BeltLogic.hold(item);
            if (front != null) {
                BeltLogic.handOff(front, item);
            }
            if (below != null && !item.isRemoved()) {
                BeltLogic.handOff(below, item);
            }
        }
    }

    // ---------- Speichern und Laden (nur der Filter) ----------

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putString("Filter", filter == null ? "" : BuiltInRegistries.ITEM.getKey(filter).toString());
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        String id = view.getStringOr("Filter", "");
        Identifier parsed = id.isEmpty() ? null : Identifier.tryParse(id);
        Item item = parsed == null ? null : BuiltInRegistries.ITEM.getValue(parsed);
        filter = item == Items.AIR ? null : item;
    }
}
