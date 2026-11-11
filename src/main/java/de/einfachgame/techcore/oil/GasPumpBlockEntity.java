package de.einfachgame.techcore.oil;

import de.einfachgame.techcore.entity.SportsCarEntity;
import de.einfachgame.techcore.fluid.FluidHolder;
import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.fluid.FluidType;
import de.einfachgame.techcore.logistics.SimpleInventoryBlockEntity;
import de.einfachgame.techcore.registry.ModOil;
import de.einfachgame.techcore.train.LocoKind;
import de.einfachgame.techcore.train.LocomotiveEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * Zapfsäule: Vorrat (4 Eimer), nachgefüllt aus einem Tank daneben/darunter. Tankt 50 mB je Tick in das nächste
 * passende Fahrzeug (bis 4 Blöcke) oder in den Kanister im Platz, solange "Tanken" läuft. Abbrechen jederzeit.
 */
public class GasPumpBlockEntity extends SimpleInventoryBlockEntity implements FluidHolder {

    public static final int RATE = 50;
    public static final int PROPERTY_COUNT = 9;
    public static final int BUTTON_START = 0;
    public static final int BUTTON_CANISTER = 1;

    private FluidTank tank;
    private boolean filling;
    private boolean fillCanister;
    private int vehicleFuel = -1;
    private int vehicleCap;
    private int session;
    private long total;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> tank().amount();
                case 1 -> tank().capacity();
                case 2 -> vehicleFuel;
                case 3 -> vehicleCap;
                case 4 -> filling ? (fillCanister ? 2 : 1) : 0;
                case 5 -> session;
                case 6 -> (int) Math.min(30000, total / 1000);
                case 7 -> diesel() ? 1 : 0;
                case 8 -> CanisterItem.amount(items.get(0));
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

    public GasPumpBlockEntity(BlockPos pos, BlockState state) {
        super(ModOil.GAS_PUMP_ENTITY, pos, state, 1, "block.techcore.gas_pump");
    }

    private boolean diesel() {
        return getBlockState().getBlock() instanceof GasPumpBlock b && b.diesel;
    }

    private FluidType fuel() {
        return diesel() ? FluidType.DIESEL : FluidType.GASOLINE;
    }

    private FluidTank tank() {
        if (tank == null) {
            tank = new FluidTank(4_000, fuel());
        }
        return tank;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.getItem() instanceof CanisterItem;
    }

    /** Nächstes passendes Fahrzeug in Reichweite. */
    private Entity vehicle(Level world) {
        AABB box = new AABB(worldPosition).inflate(4.0);
        List<Entity> found = world.getEntitiesOfClass(Entity.class, box, e -> e.isAlive()
                && (diesel() ? e instanceof LocomotiveEntity l && l.kind() == LocoKind.DIESEL
                : e instanceof SportsCarEntity));
        Entity best = null;
        double bestD = Double.MAX_VALUE;
        for (Entity e : found) {
            double d = e.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(worldPosition));
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    public void handleButton(int id) {
        if (id == BUTTON_START) {
            filling = !filling;
            fillCanister = false;
            session = 0;
        } else if (id == BUTTON_CANISTER) {
            filling = !filling;
            fillCanister = true;
            session = 0;
        }
        setChanged();
    }

    public static void tick(Level world, BlockPos pos, BlockState state, GasPumpBlockEntity be) {
        if (!(world instanceof ServerLevel server)) {
            return;
        }
        FluidTank t = be.tank();
        // Nachfüllen aus Tanks daneben oder darunter
        if (t.free() > 0 && world.getGameTime() % 5 == 0) {
            for (Direction d : Direction.values()) {
                if (d == Direction.UP) {
                    continue;
                }
                if (world.getBlockEntity(pos.relative(d)) instanceof FluidHolder h && !(h instanceof GasPumpBlockEntity)) {
                    int got = h.drainFluid(be.fuel(), Math.min(250, t.free()), d.getOpposite(), false);
                    if (got > 0) {
                        t.insert(be.fuel(), got, false);
                        be.setChanged();
                        break;
                    }
                }
            }
        }
        Entity v = world.getGameTime() % 5 == 0 || be.filling ? be.vehicle(world) : null;
        if (world.getGameTime() % 5 == 0) {
            if (v instanceof SportsCarEntity car) {
                be.vehicleFuel = car.getEnergy();
                be.vehicleCap = car.tankSize();
            } else if (v instanceof LocomotiveEntity loco) {
                be.vehicleFuel = loco.dieselEquivalent();
                be.vehicleCap = LocomotiveEntity.DIESEL_TANK;
            } else {
                be.vehicleFuel = -1;
                be.vehicleCap = 0;
            }
        }
        boolean active = false;
        if (be.filling && t.amount() > 0) {
            int moved = 0;
            if (be.fillCanister) {
                ItemStack can = be.items.get(0);
                if (can.getItem() instanceof CanisterItem) {
                    int n = CanisterItem.fill(can, be.fuel(), Math.min(RATE, t.amount()));
                    t.extract(be.fuel(), n, false);
                    moved = n;
                }
            } else if (v instanceof SportsCarEntity car) {
                moved = car.refuel(Math.min(RATE, t.amount()));
                t.extract(be.fuel(), moved, false);
            } else if (v instanceof LocomotiveEntity loco) {
                moved = loco.refuelDiesel(Math.min(RATE, t.amount()));
                t.extract(be.fuel(), moved, false);
            }
            if (moved > 0) {
                active = true;
                be.session += moved;
                be.total += moved;
                be.setChanged();
                if (world.getGameTime() % 10 == 0) {
                    server.playSound(null, pos, ModOil.PUMP_SOUND, SoundSource.BLOCKS, 0.5f, 1.0f);
                    if (v != null) {
                        server.sendParticles(ParticleTypes.FALLING_DRIPSTONE_WATER, v.getX(), v.getY() + 1.0, v.getZ(),
                                2, 0.2, 0.1, 0.2, 0);
                    }
                }
            } else {
                be.filling = false; // voll oder kein Fahrzeug: fertig
            }
        } else if (be.filling) {
            be.filling = false; // Zapfsäule leer
        }
        if (state.getValue(BlockStateProperties.POWERED) != active) {
            world.setBlock(pos, state.setValue(BlockStateProperties.POWERED, active), Block.UPDATE_CLIENTS);
        }
    }

    // ---------- Flüssigkeit (Rohre können auch direkt einfüllen) ----------

    @Override
    public int acceptFluid(FluidType type, int amount, Direction from, boolean simulate) {
        int done = tank().insert(type, amount, simulate);
        if (done > 0 && !simulate) {
            setChanged();
        }
        return done;
    }

    @Override
    public int drainFluid(FluidType type, int amount, Direction to, boolean simulate) {
        return 0;
    }

    @Override
    public FluidTank[] fluidTanks() {
        return new FluidTank[]{tank()};
    }

    public long dispensed() {
        return total;
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        tank().write(view, "Vorrat");
        view.putLong("Gesamt", total);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        tank().read(view, "Vorrat");
        total = view.getLongOr("Gesamt", 0L);
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory inv, Player player) {
        return new GasPumpMenu(syncId, inv, this, data, this);
    }
}
