package de.einfachgame.techcore.industry;

import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyMeter;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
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
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Grundlage der Industriemaschinen (Landwirtschaft, Auto-Werkbank, Pumpe ...): 27 Plätze Inventar (Menü wie eine
 * Kiste), Stromspeicher, Upgrades, Fehleranzeige. Die Maschine arbeitet in Schritten; zwischen zwei Schritten
 * liegt eine Pause, die das Tempo-Upgrade verkürzt.
 */
public abstract class IndustrialMachineBlockEntity extends BlockEntity
        implements WorldlyContainer, MenuProvider, EnergyConsumer, Diagnosable {

    public static final int SLOTS = 27;

    protected final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    protected final EnergyBuffer energy;
    protected final Upgrades upgrades = new Upgrades();
    private final EnergyMeter usedMeter = new EnergyMeter();
    private final int baseEnergyCapacity;
    private final int baseInterval;
    private int usedThisTick;
    private int cooldown;
    protected MachineStatus status = MachineStatus.IDLE;
    private final int[] allSlots = IntStream.range(0, SLOTS).toArray();

    protected IndustrialMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
                                           int baseEnergyCapacity, int baseInterval) {
        super(type, pos, state);
        this.baseEnergyCapacity = baseEnergyCapacity;
        this.baseInterval = baseInterval;
        this.energy = new EnergyBuffer(Math.max(1, baseEnergyCapacity));
    }

    /** Ein Arbeitsschritt. Gibt den neuen Zustand zurück. */
    protected abstract MachineStatus work(ServerLevel world, BlockPos pos, BlockState state);

    /** Wird jeden Tick aufgerufen (vor dem Arbeitsschritt), z. B. für Flüssigkeiten. */
    protected void everyTick(ServerLevel world, BlockPos pos, BlockState state) {
    }

    /** Braucht die Maschine Strom? (sonst wird die Energiezeile im Scanner weggelassen) */
    protected boolean usesEnergy() {
        return baseEnergyCapacity > 0;
    }

    /** Nimmt diese Maschine diese Upgrade-Art? */
    public boolean acceptsUpgrade(UpgradeType type) {
        return switch (type) {
            case RANGE -> usesRange();
            case PRODUCTION -> usesProduction();
            case AUTOMATION -> outputSlots().length > 0;
            default -> true;
        };
    }

    /** Wirkt das Produktions-Upgrade bei dieser Maschine? */
    protected boolean usesProduction() {
        return false;
    }

    /** Plätze mit fertigen Ergebnissen (für das Automatisierungs-Upgrade). Leer = keine. */
    protected int[] outputSlots() {
        return new int[0];
    }

    /** Automatisierung: Ergebnisse an Behälter ringsum weitergeben (nicht an andere Industriemaschinen zurück). */
    private void autoOutput(ServerLevel world, BlockPos pos) {
        int[] out = outputSlots();
        if (out.length == 0 || upgrades.get(UpgradeType.AUTOMATION) <= 0) {
            return;
        }
        int budget = 16 * upgrades.get(UpgradeType.AUTOMATION);
        for (Direction d : Direction.values()) {
            net.minecraft.world.Container target = de.einfachgame.techcore.transport.TransportUtil
                    .findInventory(world, pos.relative(d));
            if (target == null || target == this) {
                continue;
            }
            for (int slot : out) {
                ItemStack stack = items.get(slot);
                while (!stack.isEmpty() && budget > 0
                        && de.einfachgame.techcore.transport.TransportUtil.canInsertOne(target, stack, d.getOpposite())) {
                    ItemStack one = stack.split(1);
                    ItemStack rest = de.einfachgame.techcore.transport.TransportUtil.insert(target, one, d.getOpposite());
                    if (!rest.isEmpty()) {
                        stack.grow(rest.getCount());
                        break;
                    }
                    budget--;
                }
            }
            if (budget <= 0) {
                break;
            }
        }
        setChanged();
    }

    protected boolean usesRange() {
        return false;
    }

    public static void tick(Level world, BlockPos pos, BlockState state, IndustrialMachineBlockEntity be) {
        if (!(world instanceof ServerLevel server)) {
            return;
        }
        be.usedThisTick = 0;
        be.everyTick(server, pos, state);
        if (--be.cooldown <= 0) {
            be.cooldown = be.upgrades.interval(be.baseInterval);
            boolean signal = world.hasNeighborSignal(pos);
            boolean inverted = be.upgrades.get(UpgradeType.CONTROL) > 0;
            if (signal != inverted) {
                be.status = MachineStatus.OFF;
            } else {
                MachineStatus before = be.status;
                be.status = be.work(server, pos, state);
                if (before != be.status) {
                    be.setChanged();
                }
                be.autoOutput(server, pos);
            }
        }
        be.usedMeter.record(be.usedThisTick);
    }

    /** Verbraucht Strom (mit Effizienz-Upgrade). false = nicht genug da, dann wird nichts abgezogen. */
    protected boolean useEnergy(int base) {
        int cost = upgrades.cost(base);
        if (energy.getAmount() < cost) {
            return false;
        }
        energy.extract(cost);
        usedThisTick += cost;
        setChanged();
        return true;
    }

    protected boolean hasEnergy(int base) {
        return energy.getAmount() >= upgrades.cost(base);
    }

    public Upgrades upgrades() {
        return upgrades;
    }

    /** Nach dem Einbau eines Upgrades: Speichergrößen anpassen. */
    public void onUpgradesChanged() {
        if (baseEnergyCapacity > 0) {
            int amount = energy.getAmount();
            energy.setCapacity(upgrades.capacity(baseEnergyCapacity));
            energy.setAmount(amount);
        }
        setChanged();
    }

    // ---------- Inventar-Hilfen ----------

    /** Legt einen Stapel in die Plätze from..to (einschließlich). Gibt zurück, was nicht passte. */
    protected ItemStack store(ItemStack stack, int from, int to) {
        ItemStack rest = stack.copy();
        for (int i = from; i <= to && !rest.isEmpty(); i++) {
            ItemStack slot = items.get(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, rest)) {
                int move = Math.min(rest.getCount(), slot.getMaxStackSize() - slot.getCount());
                slot.grow(move);
                rest.shrink(move);
            }
        }
        for (int i = from; i <= to && !rest.isEmpty(); i++) {
            if (items.get(i).isEmpty()) {
                items.set(i, rest.copy());
                rest.setCount(0);
            }
        }
        setChanged();
        return rest;
    }

    /** Passen alle diese Stapel zusammen in die Plätze from..to? (ohne etwas zu verändern) */
    protected boolean fits(List<ItemStack> stacks, int from, int to) {
        NonNullList<ItemStack> copy = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        for (int i = 0; i < SLOTS; i++) {
            copy.set(i, items.get(i).copy());
        }
        for (ItemStack s : stacks) {
            ItemStack rest = s.copy();
            for (int i = from; i <= to && !rest.isEmpty(); i++) {
                ItemStack slot = copy.get(i);
                if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, rest)) {
                    int move = Math.min(rest.getCount(), slot.getMaxStackSize() - slot.getCount());
                    slot.grow(move);
                    rest.shrink(move);
                }
            }
            for (int i = from; i <= to && !rest.isEmpty(); i++) {
                if (copy.get(i).isEmpty()) {
                    copy.set(i, rest.copy());
                    rest.setCount(0);
                }
            }
            if (!rest.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    protected boolean hasFreeSlot(int from, int to) {
        for (int i = from; i <= to; i++) {
            if (items.get(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** Legt Funde ab; was nicht passt, fällt neben die Maschine (nichts geht verloren). */
    protected void storeOrDrop(ServerLevel world, BlockPos pos, List<ItemStack> drops) {
        for (ItemStack d : drops) {
            ItemStack rest = store(d, 0, SLOTS - 1);
            if (!rest.isEmpty()) {
                Containers.dropItemStack(world, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, rest);
            }
        }
    }

    // ---------- Fehleranzeige ----------

    @Override
    public MachineStatus machineStatus() {
        return status;
    }

    @Override
    public void appendDiagnosis(List<Component> lines) {
        if (usesEnergy()) {
            lines.add(Component.translatable("scanner.techcore.energy", energy.getAmount(), energy.getCapacity(),
                    usedMeter.getPerSecond()));
        }
        if (upgrades.total() > 0) {
            lines.add(Component.translatable("scanner.techcore.upgrades", upgrades.get(UpgradeType.SPEED),
                    upgrades.get(UpgradeType.EFFICIENCY), upgrades.get(UpgradeType.CAPACITY),
                    upgrades.get(UpgradeType.RANGE)));
            if (upgrades.get(UpgradeType.PRODUCTION) + upgrades.get(UpgradeType.AUTOMATION)
                    + upgrades.get(UpgradeType.CONTROL) > 0) {
                lines.add(Component.translatable("scanner.techcore.upgrades2", upgrades.get(UpgradeType.PRODUCTION),
                        upgrades.get(UpgradeType.AUTOMATION), upgrades.get(UpgradeType.CONTROL)));
            }
        }
    }

    // ---------- Strom ----------

    @Override
    public EnergyBuffer getEnergyBuffer() {
        return energy;
    }

    @Override
    public int getUsedPerSecond() {
        return usedMeter.getPerSecond();
    }

    @Override
    public boolean isStarved() {
        return status == MachineStatus.NO_POWER;
    }

    // ---------- Speichern ----------

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        ContainerHelper.saveAllItems(view, items);
        upgrades.write(view);
        view.putInt("Energie", energy.getAmount());
        view.putInt("Status", status.ordinal());
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        for (int i = 0; i < items.size(); i++) {
            items.set(i, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(view, items);
        upgrades.read(view);
        if (baseEnergyCapacity > 0) {
            energy.setCapacity(upgrades.capacity(baseEnergyCapacity));
        }
        energy.setAmount(view.getIntOr("Energie", 0));
        int s = view.getIntOr("Status", 0);
        status = MachineStatus.values()[Math.max(0, Math.min(MachineStatus.values().length - 1, s))];
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        if (level != null && !level.isClientSide()) {
            Containers.dropContents(level, pos, this);
            upgrades.drop(level, pos);
        }
    }

    // ---------- Inventar ----------

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack s : items) {
            if (!s.isEmpty()) {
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
        ItemStack r = ContainerHelper.removeItem(items, slot, amount);
        if (!r.isEmpty()) {
            setChanged();
        }
        return r;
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

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return allSlots;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return true;
    }

    // ---------- Menü ----------

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return ChestMenu.threeRows(syncId, playerInventory, this);
    }
}
