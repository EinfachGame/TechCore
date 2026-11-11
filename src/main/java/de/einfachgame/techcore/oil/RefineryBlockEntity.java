package de.einfachgame.techcore.oil;

import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.fluid.FluidHolder;
import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.fluid.FluidType;
import de.einfachgame.techcore.fluid.FluidUtil;
import de.einfachgame.techcore.logistics.SimpleInventoryBlockEntity;
import de.einfachgame.techcore.registry.ModOil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Raffinerie. Ein Durchgang dauert 5 Sekunden, braucht 1.000 mB Rohöl und 40 Energie je Tick und ergibt
 * 450 mB Benzin, 300 mB Diesel, 100 mB Schmieröl und 1 Kunststoff; jeder zweite Durchgang zusätzlich 1 Teer.
 * (Der Rest ist Verlust – aus 1 Eimer Öl wird nie mehr als 1 Eimer Produkt.) Sind Ausgänge voll, wartet sie.
 * Redstone hält sie an. Plätze 0 und 1: Kunststoff und Teer (zum Herausnehmen, auch mit Trichter).
 */
public class RefineryBlockEntity extends SimpleInventoryBlockEntity implements EnergyConsumer, FluidHolder {

    public static final int CYCLE = 100;
    public static final int OIL_PER_CYCLE = 1000;
    public static final int ENERGY_PER_TICK = 40;
    public static final int PROPERTY_COUNT = 11;
    /** Ausbeute je Durchgang (Benzin, Diesel, Schmieröl) für die Ziele Alles / Benzin / Diesel / Schmieröl. */
    private static final int[][] YIELD = {{450, 300, 100}, {700, 0, 0}, {0, 650, 0}, {0, 0, 400}};

    private final EnergyBuffer energy = new EnergyBuffer(40_000);
    private final EnergyMeter usedMeter = new EnergyMeter();
    private final FluidTank oil = new FluidTank(16_000, FluidType.OIL);
    private final FluidTank gasoline = new FluidTank(16_000, FluidType.GASOLINE);
    private final FluidTank diesel = new FluidTank(16_000, FluidType.DIESEL);
    private final FluidTank lubricant = new FluidTank(8_000, FluidType.LUBRICANT);
    private int progress;
    private int cycles;
    private int status; // 0 bereit, 1 läuft, 2 kein Öl, 3 kein Strom, 4 Ausgang voll, 5 Redstone
    private long produced;
    private int mode; // 0 alles, 1 nur Benzin, 2 nur Diesel, 3 nur Schmieröl

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> energy.getAmount() / 10;
                case 1 -> energy.getCapacity() / 10;
                case 2 -> oil.amount();
                case 3 -> gasoline.amount();
                case 4 -> diesel.amount();
                case 5 -> lubricant.amount();
                case 6 -> progress;
                case 7 -> status;
                case 8 -> (int) Math.min(30000, produced / 1000);
                case 9 -> usedMeter.getPerSecond();
                case 10 -> mode;
                default -> 0;
            };
        }

        @Override
        public void set(int i, int v) {
        }

        @Override
        public int getCount() {
            return PROPERTY_COUNT;
        }
    };

    public RefineryBlockEntity(BlockPos pos, BlockState state) {
        super(ModOil.REFINERY_ENTITY, pos, state, 2, "block.techcore.refinery");
    }

    public static void tick(Level world, BlockPos pos, BlockState state, RefineryBlockEntity be) {
        if (!(world instanceof ServerLevel server)) {
            return;
        }
        int used = 0;
        boolean run = false;
        if (world.hasNeighborSignal(pos)) {
            be.status = 5;
        } else if (be.oil.amount() < OIL_PER_CYCLE && be.progress == 0) {
            be.status = 2;
        } else if (!be.hasRoom()) {
            be.status = 4;
        } else if (be.energy.getAmount() < ENERGY_PER_TICK) {
            be.status = 3;
        } else {
            if (be.progress == 0) {
                be.oil.extract(FluidType.OIL, OIL_PER_CYCLE, false);
            }
            be.energy.extract(ENERGY_PER_TICK);
            used = ENERGY_PER_TICK;
            be.progress++;
            be.status = 1;
            run = true;
            if (be.progress >= CYCLE) {
                be.progress = 0;
                be.cycles++;
                int[] y = YIELD[be.mode];
                // was nicht mehr hineinpasst, geht verloren – die Raffinerie bleibt deshalb nicht stehen
                be.produced += be.gasoline.insert(FluidType.GASOLINE, y[0], false);
                be.produced += be.diesel.insert(FluidType.DIESEL, y[1], false);
                be.produced += be.lubricant.insert(FluidType.LUBRICANT, y[2], false);
                if (be.fits(ModOil.PLASTIC, 0)) {
                    be.add(ModOil.PLASTIC, 0);
                }
                if (be.cycles % 2 == 0 && be.fits(ModOil.TAR, 1)) {
                    be.add(ModOil.TAR, 1);
                }
            }
            if (world.getGameTime() % 10 == 0) {
                server.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5,
                        2, 0.15, 0.1, 0.15, 0.01);
            }
            be.setChanged();
        }
        be.usedMeter.record(used);
        if (state.getValue(BlockStateProperties.POWERED) != run) {
            world.setBlock(pos, state.setValue(BlockStateProperties.POWERED, run), Block.UPDATE_CLIENTS);
        }
        // Ausgänge: Benzin oben, Diesel links, Schmieröl rechts
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        FluidUtil.push(world, pos, be.gasoline, Direction.UP, 200);
        FluidUtil.push(world, pos, be.diesel, facing.getClockWise(), 200);
        FluidUtil.push(world, pos, be.lubricant, facing.getCounterClockWise(), 200);
    }

    /** Hält nur an, wenn für das gewählte Ziel kein Platz mehr ist (bei "Alles": wenn alle drei voll sind). */
    private boolean hasRoom() {
        int[] y = YIELD[mode];
        FluidTank[] t = {gasoline, diesel, lubricant};
        for (int i = 0; i < 3; i++) {
            if (y[i] > 0 && t[i].free() >= y[i]) {
                return true;
            }
        }
        return false;
    }

    public void cycleMode() {
        mode = (mode + 1) % YIELD.length;
        setChanged();
    }

    private boolean fits(Item item, int slot) {
        ItemStack s = items.get(slot);
        return s.isEmpty() || s.is(item) && s.getCount() < s.getMaxStackSize();
    }

    private void add(Item item, int slot) {
        ItemStack s = items.get(slot);
        if (s.isEmpty()) {
            items.set(slot, new ItemStack(item));
        } else {
            s.grow(1);
        }
    }

    /** Die Ausgabeplätze nehmen von außen nichts an (nur herausnehmen). */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return false;
    }

    // ---------- Flüssigkeiten ----------

    @Override
    public int acceptFluid(FluidType type, int amount, Direction from, boolean simulate) {
        int done = oil.insert(type, amount, simulate);
        if (done > 0 && !simulate) {
            setChanged();
        }
        return done;
    }

    @Override
    public int drainFluid(FluidType type, int amount, Direction to, boolean simulate) {
        for (FluidTank t : new FluidTank[]{gasoline, diesel, lubricant}) {
            if (t.type() == type && t.amount() > 0) {
                int done = t.extract(type, amount, simulate);
                if (done > 0 && !simulate) {
                    setChanged();
                }
                return done;
            }
        }
        return 0;
    }

    @Override
    public FluidTank[] fluidTanks() {
        return new FluidTank[]{gasoline, diesel, lubricant, oil};
    }

    // ---------- Energie ----------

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
        return status == 3;
    }

    /** Kurzer Zustand für das Terminal. */
    public net.minecraft.network.chat.Component describe() {
        return net.minecraft.network.chat.Component.translatable("message.techcore.refinery.info",
                net.minecraft.network.chat.Component.translatable("gui.techcore.refinery.status." + status),
                oil.amount(), gasoline.amount(), diesel.amount(), lubricant.amount());
    }

    // ---------- Speichern / Oberfläche ----------

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Energie", energy.getAmount());
        oil.write(view, "Oel");
        gasoline.write(view, "Benzin");
        diesel.write(view, "Diesel");
        lubricant.write(view, "Schmieroel");
        view.putInt("Fortschritt", progress);
        view.putInt("Durchgaenge", cycles);
        view.putLong("Erzeugt", produced);
        view.putInt("Ziel", mode);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        energy.setAmount(view.getIntOr("Energie", 0));
        oil.read(view, "Oel");
        gasoline.read(view, "Benzin");
        diesel.read(view, "Diesel");
        lubricant.read(view, "Schmieroel");
        progress = view.getIntOr("Fortschritt", 0);
        cycles = view.getIntOr("Durchgaenge", 0);
        produced = view.getLongOr("Erzeugt", 0L);
        mode = Math.floorMod(view.getIntOr("Ziel", 0), YIELD.length);
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory inv, Player player) {
        return new RefineryMenu(syncId, inv, this, data);
    }
}
