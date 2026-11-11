package de.einfachgame.techcore.economy;

import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyNetwork;
import de.einfachgame.techcore.energy.EnergyProducer;
import de.einfachgame.techcore.fluid.FluidHolder;
import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.fluid.FluidType;
import de.einfachgame.techcore.fluid.FluidUtil;
import de.einfachgame.techcore.industry.Diagnosable;
import de.einfachgame.techcore.industry.MachineStatus;
import de.einfachgame.techcore.registry.ModEconomy;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Strom- oder Wasserzähler zum Verkaufen. Der Besitzer (wer ihn gesetzt hat) liefert von hinten, der Kunde bekommt
 * vorne. Für je 100 Strom bzw. 1000 mB Wasser (1 Eimer) wird der eingestellte Preis vom Konto des Kunden auf das
 * Konto des Besitzers gebucht. Ist kein Geld mehr da, stoppt die Lieferung, bis wieder bezahlt werden kann.
 */
public class UtilityMeterBlockEntity extends BlockEntity implements Diagnosable {

    public static final int ENERGY_UNIT = 100;
    public static final int WATER_UNIT = 1000;
    private static final int ENERGY_RATE = 200;
    private static final int WATER_RATE = 100;

    private final boolean water;
    private final EnergyBuffer energy = new EnergyBuffer(400);
    private final FluidTank tank = new FluidTank(2000, FluidType.WATER);
    private UUID owner;
    private UUID customer;
    private int price = 5;
    private long owed;
    private long used;
    private long paid;
    private MachineStatus status = MachineStatus.IDLE;

    public UtilityMeterBlockEntity(BlockPos pos, BlockState state) {
        super(ModEconomy.METER_ENTITY, pos, state);
        this.water = state.getBlock() == ModEconomy.WATER_METER;
    }

    public boolean isWater() {
        return water;
    }

    public String key() {
        return (level == null ? "?" : level.dimension().identifier().toString()) + "|" + worldPosition.getX() + "|"
                + worldPosition.getY() + "|" + worldPosition.getZ();
    }

    public static void tick(Level world, BlockPos pos, BlockState state, UtilityMeterBlockEntity be) {
        if (!(world instanceof ServerLevel server)) {
            return;
        }
        Direction front = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        Direction back = front.getOpposite();
        int unit = be.water ? WATER_UNIT : ENERGY_UNIT;
        if (be.owner == null || be.customer == null) {
            be.status = MachineStatus.NO_TARGET;
        } else if (world.hasNeighborSignal(pos)) {
            be.status = MachineStatus.OFF;
        } else if (be.owed >= unit && !be.charge(unit)) {
            be.status = MachineStatus.NO_MONEY;
        } else {
            int moved = be.water ? be.moveWater(server, pos, front, back) : be.moveEnergy(server, pos, front, back);
            if (moved > 0) {
                be.used += moved;
                be.owed += moved;
                while (be.owed >= unit && be.charge(unit)) {
                    // weiter abrechnen
                }
                be.setChanged();
                be.status = MachineStatus.WORKING;
            } else {
                be.status = MachineStatus.IDLE;
            }
        }
        if ((world.getGameTime() + pos.asLong()) % 20 == 0) {
            be.report(server);
        }
    }

    /** Bucht eine Einheit ab. false = Kunde hat nicht genug Geld. */
    private boolean charge(int unit) {
        if (price <= 0) {
            owed -= unit;
            return true;
        }
        String what = water ? "Wasser" : "Strom";
        if (!Economy.transfer(customer, owner, price,
                what + " von " + Economy.nameOf(owner), what + " an " + Economy.nameOf(customer))) {
            return false;
        }
        owed -= unit;
        paid += price;
        return true;
    }

    private int moveEnergy(ServerLevel world, BlockPos pos, Direction front, Direction back) {
        // aus dem Netz des Besitzers (hinten) holen
        if (energy.getFreeSpace() > 0) {
            EnergyNetwork.Scan scan = EnergyNetwork.scan(world, pos.relative(back));
            for (EnergyProducer p : scan.producers()) {
                if (p instanceof BlockEntity pb && pb.getBlockPos().equals(pos)) {
                    continue;
                }
                int want = Math.min(ENERGY_RATE, energy.getFreeSpace());
                if (want <= 0) {
                    break;
                }
                int got = p.getEnergyBuffer().extract(Math.min(want, p.getEnergyBuffer().getAmount()));
                energy.insert(got);
            }
        }
        // ins Netz des Kunden (vorne) geben; gezählt wird, was wirklich ankommt
        int before = energy.getAmount();
        EnergyNetwork.pushFrom(world, pos.relative(front), energy, ENERGY_RATE);
        return before - energy.getAmount();
    }

    private int moveWater(ServerLevel world, BlockPos pos, Direction front, Direction back) {
        if (tank.free() > 0) {
            FluidHolder in = FluidUtil.holderAt(world, pos.relative(back));
            if (in != null) {
                int got = in.drainFluid(FluidType.WATER, Math.min(WATER_RATE, tank.free()), front, false);
                tank.insert(FluidType.WATER, got, false);
            }
        }
        return FluidUtil.push(world, pos, tank, front, WATER_RATE);
    }

    private void report(ServerLevel world) {
        if (owner == null) {
            return;
        }
        Economy.reportContract(new Economy.Contract(key(), water, owner, Economy.nameOf(owner), customer,
                customer == null ? "" : Economy.nameOf(customer), price, used, paid,
                Component.translatable(statusKey()).getString()), world.getServer().getTickCount());
    }

    private String statusKey() {
        return switch (status) {
            case WORKING -> "status.techcore.working";
            case NO_MONEY -> "status.techcore.no_money";
            case NO_TARGET -> "status.techcore.no_contract";
            case OFF -> "status.techcore.off";
            default -> "status.techcore.idle";
        };
    }

    // ---------- Bedienung (vom Block aufgerufen) ----------

    public void setOwner(UUID id) {
        owner = id;
        setChanged();
    }

    public UUID owner() {
        return owner;
    }

    public UUID customer() {
        return customer;
    }

    public int price() {
        return price;
    }

    public void setPrice(int p) {
        price = Math.max(0, Math.min(100, p));
        setChanged();
    }

    public void setCustomer(UUID id) {
        customer = id;
        owed = 0;
        setChanged();
        if (level instanceof ServerLevel s) {
            report(s);
            if (id == null) {
                Economy.removeContract(key());
                report(s);
            }
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide()) {
            Economy.removeContract(key());
        }
    }

    @Override
    public MachineStatus machineStatus() {
        return status;
    }

    @Override
    public void appendDiagnosis(List<Component> lines) {
        lines.add(Component.translatable("scanner.techcore.meter", owner == null ? "-" : Economy.nameOf(owner),
                customer == null ? "-" : Economy.nameOf(customer), price,
                Component.translatable(water ? "unit.techcore.water" : "unit.techcore.energy"), used, paid));
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        if (owner != null) {
            view.putString("Besitzer", owner.toString());
        }
        if (customer != null) {
            view.putString("Kunde", customer.toString());
        }
        view.putInt("Preis", price);
        view.putLong("Offen", owed);
        view.putLong("Geliefert", used);
        view.putLong("Bezahlt", paid);
        view.putInt("Energie", energy.getAmount());
        tank.write(view, "Wasser");
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        String o = view.getStringOr("Besitzer", "");
        owner = o.isEmpty() ? null : UUID.fromString(o);
        String c = view.getStringOr("Kunde", "");
        customer = c.isEmpty() ? null : UUID.fromString(c);
        price = view.getIntOr("Preis", 5);
        owed = view.getLongOr("Offen", 0);
        used = view.getLongOr("Geliefert", 0);
        paid = view.getLongOr("Bezahlt", 0);
        energy.setAmount(view.getIntOr("Energie", 0));
        tank.read(view, "Wasser");
    }
}
