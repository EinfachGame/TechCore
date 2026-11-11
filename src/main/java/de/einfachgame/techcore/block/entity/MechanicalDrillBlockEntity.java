package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.block.MechanicalDrillBlock;
import de.einfachgame.techcore.group.BlockGroup;
import de.einfachgame.techcore.mover.MovableData;
import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.mechanical.MechanicalConsumer;
import de.einfachgame.techcore.registry.ModMachines;
import de.einfachgame.techcore.screen.DrillScreenHandler;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Die Bohrmaschine. Sie bohrt in Pfeilrichtung (die Bohrfläche) Block für Block den ersten festen Block, der in
 * Reichweite liegt. Luft und Wasser sind frei, sie wird dadurch nicht aufgehalten. Die abgebauten Gegenstände
 * landen im Lager der Maschine (9 Plätze). Trichter und Arm dürfen daraus nehmen, aber nichts hineinlegen.
 *
 * <p>Regeln: Ist das Lager voll, hält sie an. Sie bohrt nie durch Behälter, Maschinen oder TechCore-Blöcke
 * (Hindernis) und nie durch unzerstörbare Blöcke wie Grundgestein. Die Arbeit je Block wächst mit der Härte des
 * Blocks (Stein dauert kurz, Obsidian lange). Es entsteht nichts aus dem Nichts: Es fällt genau das, was beim Abbauen
 * von Hand ohne Werkzeug-Verzauberung herausfiele, und der Block ist danach weg.
 */
public class MechanicalDrillBlockEntity extends BlockEntity
        implements WorldlyContainer, MenuProvider, MechanicalConsumer, MovableData {

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_DRIVE = 2;
    public static final int STATUS_TOO_SLOW = 3;
    public static final int STATUS_OVERLOADED = 4;
    public static final int STATUS_JAMMED = 5;
    public static final int STATUS_FULL = 6;
    public static final int STATUS_END = 7;
    public static final int STATUS_BLOCKED = 8;
    public static final int STATUS_UNBREAKABLE = 9;
    public static final int STATUS_UNLOADED = 10;

    /** Namen der Zustände für die Sprachdatei (gui.techcore.drill.status.<name>). */
    private static final String[] STATUS_KEYS = {
            "idle", "running", "no_drive", "too_slow", "overloaded", "jammed", "full", "end", "blocked",
            "unbreakable", "unloaded"
    };

    /** Zahlen für die Anzeige: 0 Drehzahl, 1 Mindestdrehzahl, 2 Fortschritt, 3 Arbeit je Block, 4 Zustand, 5 Leistungsbedarf, 6 Abstand zum Ziel. */
    public static final int PROPERTY_COUNT = 7;

    /** Ergebnis der letzten Suche: bereit zum Bohren oder der Grund, warum nicht. */
    private static final int SCAN_READY = -1;

    private final NonNullList<ItemStack> items = NonNullList.withSize(TechCoreConfig.DRILL_SLOTS, ItemStack.EMPTY);
    private final int[] allSlots = new int[TechCoreConfig.DRILL_SLOTS];

    private int status = STATUS_IDLE;
    private int scanResult = STATUS_IDLE;
    private int progress = 0;
    private int work = TechCoreConfig.DRILL_WORK_BASE;
    private int distance = 0;
    private long targetKey = Long.MIN_VALUE;
    private int demand = 0;
    private double speed = 0.0;
    private boolean jammed = false;
    private boolean overloaded = false;
    private long lastUpdate = Long.MIN_VALUE / 2;
    private long nextScan = 0;

    private final ContainerData properties = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> (int) Math.round(speed);
                case 1 -> TechCoreConfig.DRILL_MIN_SPEED;
                case 2 -> progress;
                case 3 -> work;
                case 4 -> status;
                case 5 -> demand;
                case 6 -> distance;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // Wird nur auf dem Client benutzt. Der Server bestimmt alle Werte selbst.
        }

        @Override
        public int getCount() {
            return PROPERTY_COUNT;
        }
    };

    public MechanicalDrillBlockEntity(BlockPos pos, BlockState state) {
        super(ModMachines.DRILL_ENTITY, pos, state);
        for (int i = 0; i < allSlots.length; i++) {
            allSlots[i] = i;
        }
    }

    // ---------- Anzeige-Hilfen (auch für die Oberfläche) ----------

    /** Name des Zustands für die Sprachdatei. */
    public static String statusKey(int status) {
        return STATUS_KEYS[Math.max(0, Math.min(status, STATUS_KEYS.length - 1))];
    }

    /** Farbe des Zustands: 0 grau, 1 grün, 2 orange, 3 rot. */
    public static int statusTone(int status) {
        return switch (status) {
            case STATUS_RUNNING -> 1;
            case STATUS_TOO_SLOW, STATUS_FULL, STATUS_END, STATUS_UNLOADED -> 2;
            case STATUS_NO_DRIVE, STATUS_OVERLOADED, STATUS_JAMMED, STATUS_BLOCKED, STATUS_UNBREAKABLE -> 3;
            default -> 0;
        };
    }

    // ---------- Meldung des Antriebsnetzes ----------

    @Override
    public int getDemand() {
        return demand;
    }

    @Override
    public void onNetworkUpdate(long time, double newSpeed, int direction, boolean isJammed, boolean isOverloaded) {
        this.speed = newSpeed;
        this.jammed = isJammed;
        this.overloaded = isOverloaded;
        this.lastUpdate = time;
    }

    // ---------- Arbeit ----------

    /** Wird jeden Tick auf dem Server aufgerufen. */
    public static void tick(Level world, BlockPos pos, BlockState state, MechanicalDrillBlockEntity be) {
        be.work(world, pos, state);
        // Animation: Der Bohrkopf dreht sich nur, solange wirklich gebohrt wird.
        boolean running = be.status == STATUS_RUNNING;
        if (state.getValue(MechanicalDrillBlock.RUNNING) != running) {
            world.setBlock(pos, state.setValue(MechanicalDrillBlock.RUNNING, running), Block.UPDATE_CLIENTS);
        }
    }

    private void work(Level world, BlockPos pos, BlockState state) {
        // 1. Lager voll (auch bei allen Nachbar-Bohrmaschinen des Bohrkopfs): nichts tun und nichts verlangen
        Direction facing = state.getValue(BlockStateProperties.FACING);
        if (!hasFreeSlot() && !groupHasFreeSlot(world, pos, facing)) {
            demand = 0;
            status = STATUS_FULL;
            return;
        }

        // 2. Ziel suchen (alle paar Ticks)
        if (world.getGameTime() >= nextScan) {
            nextScan = world.getGameTime() + TechCoreConfig.DRILL_SCAN_INTERVAL_TICKS;
            long before = targetKey;
            scanResult = scan(world, pos, facing);
            if (targetKey != before) {
                progress = 0; // anderes Ziel: von vorn anfangen
            }
        }
        if (scanResult != SCAN_READY) {
            demand = 0;
            progress = 0;
            status = scanResult;
            return;
        }

        // 3. Antrieb prüfen und bohren
        demand = TechCoreConfig.DRILL_DEMAND;
        boolean alive = world.getGameTime() - lastUpdate <= 3L * TechCoreConfig.MECH_UPDATE_INTERVAL_TICKS;
        if (!alive) {
            status = STATUS_NO_DRIVE;
        } else if (jammed) {
            status = STATUS_JAMMED;
        } else if (overloaded) {
            status = STATUS_OVERLOADED;
        } else if (speed <= 0.01) {
            status = STATUS_NO_DRIVE;
        } else if (speed < TechCoreConfig.DRILL_MIN_SPEED) {
            status = STATUS_TOO_SLOW;
        } else {
            status = STATUS_RUNNING;
            progress += (int) (speed * 10 / TechCoreConfig.MACHINE_REF_SPEED);
            if (progress >= work) {
                progress = 0;
                mine(world, pos);
                nextScan = 0; // gleich das nächste Ziel suchen
                setChanged();
            }
        }
    }

    /** Sucht entlang der Bohrrichtung den ersten festen Block. Gibt SCAN_READY oder einen Zustand zurück. */
    private int scan(Level world, BlockPos pos, Direction facing) {
        targetKey = Long.MIN_VALUE;
        distance = 0;
        for (int i = 1; i <= TechCoreConfig.DRILL_REACH; i++) {
            BlockPos p = pos.relative(facing, i);
            if (!world.getChunkSource().hasChunk(p.getX() >> 4, p.getZ() >> 4)) {
                return STATUS_UNLOADED;
            }
            if (world.isOutsideBuildHeight(p)) {
                return STATUS_END;
            }
            BlockState target = world.getBlockState(p);
            if (target.isAir() || target.getBlock() instanceof LiquidBlock) {
                continue; // Luft und Wasser sind frei
            }
            targetKey = p.asLong();
            distance = i;
            float hardness = target.getDestroySpeed(world, p);
            if (hardness < 0) {
                return STATUS_UNBREAKABLE;
            }
            if (world.getBlockEntity(p) != null
                    || TechCore.MOD_ID.equals(BuiltInRegistries.BLOCK.getKey(target.getBlock()).getNamespace())) {
                return STATUS_BLOCKED;
            }
            work = (int) Math.min(TechCoreConfig.DRILL_WORK_MAX,
                    TechCoreConfig.DRILL_WORK_BASE + Math.ceil(hardness * TechCoreConfig.DRILL_WORK_PER_HARDNESS));
            return SCAN_READY;
        }
        return STATUS_END;
    }

    /** Baut das Zielblock ab und legt die Gegenstände ins Lager. Was nicht hineinpasst, fällt zu Boden. */
    private void mine(Level world, BlockPos pos) {
        if (!(world instanceof ServerLevel serverWorld) || targetKey == Long.MIN_VALUE) {
            return;
        }
        BlockPos target = BlockPos.of(targetKey);
        BlockState state = world.getBlockState(target);
        // Noch einmal prüfen: In den letzten Ticks kann sich das Ziel geändert haben.
        if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.getDestroySpeed(world, target) < 0
                || world.getBlockEntity(target) != null) {
            return;
        }
        List<ItemStack> drops = Block.getDrops(state, serverWorld, target, null);
        world.destroyBlock(target, false);
        Direction facing = world.getBlockState(pos).getValue(BlockStateProperties.FACING);
        List<MechanicalDrillBlockEntity> group = null;
        for (ItemStack drop : drops) {
            ItemStack rest = store(drop);
            if (!rest.isEmpty()) {
                // Passt nicht mehr: in die Nachbar-Bohrmaschinen des Bohrkopfs
                if (group == null) {
                    group = groupMembers(world, pos, facing);
                }
                for (MechanicalDrillBlockEntity other : group) {
                    if (rest.isEmpty()) {
                        break;
                    }
                    if (other != this) {
                        rest = other.store(rest);
                        other.setChanged();
                    }
                }
            }
            if (!rest.isEmpty()) {
                Containers.dropItemStack(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, rest);
            }
        }
    }

    /** Legt den Stapel ins Lager (erst auffüllen, dann leere Plätze). Gibt den Rest zurück. */
    private ItemStack store(ItemStack stack) {
        ItemStack rest = stack.copy();
        for (int i = 0; i < items.size() && !rest.isEmpty(); i++) {
            ItemStack in = items.get(i);
            if (!in.isEmpty() && ItemStack.isSameItemSameComponents(in, rest)) {
                int space = Math.min(in.getMaxStackSize(), getMaxStackSize()) - in.getCount();
                int moved = Math.min(space, rest.getCount());
                if (moved > 0) {
                    in.grow(moved);
                    rest.shrink(moved);
                }
            }
        }
        for (int i = 0; i < items.size() && !rest.isEmpty(); i++) {
            if (items.get(i).isEmpty()) {
                int moved = Math.min(rest.getMaxStackSize(), rest.getCount());
                items.set(i, rest.split(moved));
            }
        }
        return rest;
    }

    /** Alle Bohrmaschinen, die sich berühren und in dieselbe Richtung bohren (ein Bohrkopf). */
    private static List<MechanicalDrillBlockEntity> groupMembers(Level world, BlockPos pos, Direction facing) {
        List<MechanicalDrillBlockEntity> members = new java.util.ArrayList<>();
        for (BlockPos p : BlockGroup.collect(world, pos, (q, s) -> s.getBlock() instanceof MechanicalDrillBlock
                && s.getValue(BlockStateProperties.FACING) == facing)) {
            if (world.getBlockEntity(p) instanceof MechanicalDrillBlockEntity drill) {
                members.add(drill);
            }
        }
        return members;
    }

    private static boolean groupHasFreeSlot(Level world, BlockPos pos, Direction facing) {
        for (MechanicalDrillBlockEntity drill : groupMembers(world, pos, facing)) {
            if (drill.hasFreeSlot()) {
                return true;
            }
        }
        return false;
    }

    /** Fährt mit (Bohrvortrieb): Lager und Fortschritt wandern mit, das alte Lager ist danach leer. */
    @Override
    public void takeOver(MovableData from) {
        if (from instanceof MechanicalDrillBlockEntity other) {
            for (int i = 0; i < items.size(); i++) {
                items.set(i, other.items.get(i));
                other.items.set(i, ItemStack.EMPTY);
            }
            this.progress = other.progress;
            setChanged();
        }
    }

    private boolean hasFreeSlot() {
        for (ItemStack stack : items) {
            if (stack.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    // ---------- Speichern und Laden ----------

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        ContainerHelper.saveAllItems(view, items);
        view.putInt("Fortschritt", progress);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        for (int i = 0; i < items.size(); i++) {
            items.set(i, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(view, items);
        progress = Math.max(0, view.getIntOr("Fortschritt", 0));
    }

    /** Beim Abbauen fallen die Gegenstände heraus. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        if (level != null && !level.isClientSide()) {
            Containers.dropContents(level, pos, this);
        }
    }

    // ---------- Inventar (nur Entnehmen) ----------

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack result = ContainerHelper.removeItem(items, slot, amount);
        if (!result.isEmpty()) {
            setChanged();
        }
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        stack.limitSize(Math.min(stack.getMaxStackSize(), getMaxStackSize()));
        setChanged();
    }

    /** Von außen darf nichts hinein: Die Bohrmaschine bekommt ihre Gegenstände nur vom Bohren. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    // ---------- Trichter und Förderbänder ----------

    @Override
    public int[] getSlotsForFace(Direction side) {
        return allSlots;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return false;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return true;
    }

    // ---------- Oberfläche ----------

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.techcore.mechanical_drill");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new DrillScreenHandler(syncId, playerInventory, this, properties);
    }
}
