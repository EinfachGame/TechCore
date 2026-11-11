package de.einfachgame.techcore.steam;

import de.einfachgame.techcore.fluid.FluidHolder;
import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.fluid.FluidType;
import de.einfachgame.techcore.fluid.FluidUtil;
import de.einfachgame.techcore.industry.IndustrialMachineBlockEntity;
import de.einfachgame.techcore.industry.MachineStatus;
import de.einfachgame.techcore.industry.UpgradeType;
import de.einfachgame.techcore.registry.ModSteam;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Dampfkessel. Wasser kommt über Rohre/Pumpe (oder Tank daneben), Wärme kommt aus Brennstoff im Inventar, aus Lava
 * (über Rohre) oder aus Elektro-Heizungen daneben. Ab 100 °C wird Wasser zu Dampf; je heißer, desto mehr.
 * Der Dampf geht von selbst in Dampfmaschinen, Turbinen, Rohre und Tanks daneben.
 *
 * Werte: Brennstoff = 10 Wärme, Lava = 12 Wärme (1 mB pro Tick), Heizung = 8 Wärme. Zieltemperatur = 20 + 14 je
 * Wärme (höchstens 250 °C). Dampf pro Tick = (Temperatur - 100) / 4. Druck = 1 + 14 * Dampffüllung (bar).
 */
public class BoilerBlockEntity extends IndustrialMachineBlockEntity implements FluidHolder {

    private static final int BASE_TANK = 4000;
    private final FluidTank water = new FluidTank(BASE_TANK, FluidType.WATER);
    private final FluidTank steam = new FluidTank(BASE_TANK, FluidType.STEAM);
    private final FluidTank lava = new FluidTank(2000, FluidType.LAVA);
    private double temperature = 20;
    private int burnTicks;
    private int heat;
    private int steamPerTick;
    private long steamTotal;
    private long heatTotal;

    public BoilerBlockEntity(BlockPos pos, BlockState state) {
        super(ModSteam.BOILER_ENTITY, pos, state, 0, 20);
    }

    @Override
    protected void everyTick(ServerLevel world, BlockPos pos, BlockState state) {
        boolean off = world.hasNeighborSignal(pos);
        boolean wantHeat = !off && water.amount() > 0 && steam.free() > 0;
        heat = 0;
        if (wantHeat) {
            // 1) Brennstoff
            if (burnTicks <= 0) {
                for (int i = 0; i < SLOTS; i++) {
                    ItemStack s = items.get(i);
                    int ticks = fuelTicks(world, s);
                    if (ticks > 0) {
                        s.shrink(1);
                        // Effizienz: Brennstoff hält länger
                        burnTicks = ticks / 2 * (4 + upgrades.get(UpgradeType.EFFICIENCY)) / 4;
                        setChanged();
                        break;
                    }
                }
            }
            if (burnTicks > 0) {
                burnTicks--;
                heat += 10;
            }
            // 2) Lava
            if (lava.extract(FluidType.LAVA, 1, false) > 0) {
                heat += 12;
            }
            // 3) Elektro-Heizungen daneben
            for (Direction d : Direction.values()) {
                if (world.getBlockEntity(pos.relative(d)) instanceof HeaterBlockEntity heater) {
                    heat += heater.takeHeat(world);
                }
            }
        } else if (burnTicks > 0 && !off) {
            burnTicks--; // Feuer brennt aus, auch wenn gerade nichts gebraucht wird
            heat += 10;
        }
        heatTotal += heat;
        double target = Math.min(250, 20 + heat * 14);
        temperature += (target - temperature) * (target > temperature ? 0.01 : 0.004);

        steamPerTick = 0;
        if (temperature > 100 && water.amount() > 0 && steam.free() > 0) {
            int make = (int) Math.max(1, (temperature - 100) / 4);
            make = Math.min(make, Math.min(water.amount(), steam.free()));
            water.extract(FluidType.WATER, make, false);
            steam.insert(FluidType.STEAM, make, false);
            steamPerTick = make;
            steamTotal += make;
        }
        // Dampf weitergeben (nur an Abnehmer, nicht zurück ins Wasser)
        if (steam.amount() > 0) {
            FluidUtil.pushAround(world, pos, steam, 100);
        }
        // Wasser aus einem Tank direkt daneben holen
        if (water.free() >= 100) {
            for (Direction d : Direction.values()) {
                FluidHolder h = FluidUtil.holderAt(world, pos.relative(d));
                if (h != null && h.isPassiveStorage()) {
                    int got = h.drainFluid(FluidType.WATER, Math.min(100, water.free()), d.getOpposite(), false);
                    water.insert(FluidType.WATER, got, false);
                }
                if (lava.free() >= 100 && h != null && h.isPassiveStorage()) {
                    int got = h.drainFluid(FluidType.LAVA, Math.min(100, lava.free()), d.getOpposite(), false);
                    lava.insert(FluidType.LAVA, got, false);
                }
            }
        }
        boolean lit = heat > 0;
        if (state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT) != lit) {
            world.setBlock(pos, state.setValue(BlockStateProperties.LIT, lit), 3);
        }
        if (world.getGameTime() % 20 == 0) {
            setChanged();
        }
    }

    private static int fuelTicks(ServerLevel world, ItemStack s) {
        if (s.isEmpty() || s.is(Items.LAVA_BUCKET) || s.is(Items.BUCKET)) {
            return 0;
        }
        if (!s.has(net.minecraft.core.component.DataComponents.COOKING_FUEL)) {
            return 0;
        }
        // Brenndauer wie im Ofen (Ticks), für die üblichen Brennstoffe
        if (s.is(Items.COAL) || s.is(Items.CHARCOAL)) {
            return 1600;
        }
        if (s.is(Items.COAL_BLOCK)) {
            return 16000;
        }
        if (s.is(Items.BLAZE_ROD)) {
            return 2400;
        }
        if (s.is(Items.DRIED_KELP_BLOCK)) {
            return 4000;
        }
        return 300;
    }

    @Override
    protected MachineStatus work(ServerLevel world, BlockPos pos, BlockState state) {
        if (water.amount() <= 0) {
            return MachineStatus.NO_WATER;
        }
        if (steam.free() <= 0) {
            return MachineStatus.OUTPUT_FULL;
        }
        if (heat <= 0) {
            return temperature > 100 ? MachineStatus.WORKING : MachineStatus.NO_FUEL;
        }
        return temperature < 100 ? MachineStatus.HEATING : MachineStatus.WORKING;
    }

    public double temperature() {
        return temperature;
    }

    public double pressure() {
        return 1 + 14.0 * steam.fill();
    }

    @Override
    public void onUpgradesChanged() {
        super.onUpgradesChanged();
        water.setCapacity(upgrades.capacity(BASE_TANK));
        steam.setCapacity(upgrades.capacity(BASE_TANK));
    }

    @Override
    public void appendDiagnosis(List<Component> lines) {
        super.appendDiagnosis(lines);
        lines.add(Component.translatable("scanner.techcore.boiler", Math.round(temperature),
                String.format("%.1f", pressure()), steamPerTick * 20, heat));
        lines.add(water.describe());
        lines.add(steam.describe());
        if (lava.amount() > 0) {
            lines.add(lava.describe());
        }
        if (heatTotal > 0) {
            lines.add(Component.translatable("scanner.techcore.boiler_efficiency",
                    String.format("%.2f", steamTotal / (double) heatTotal)));
        }
    }

    // ---------- Flüssigkeiten ----------

    @Override
    public int acceptFluid(FluidType type, int amount, Direction from, boolean simulate) {
        int n = type == FluidType.WATER ? water.insert(type, amount, simulate)
                : type == FluidType.LAVA ? lava.insert(type, amount, simulate) : 0;
        if (n > 0 && !simulate) {
            setChanged();
        }
        return n;
    }

    @Override
    public int drainFluid(FluidType type, int amount, Direction to, boolean simulate) {
        int n = type == FluidType.STEAM ? steam.extract(type, amount, simulate) : 0;
        if (n > 0 && !simulate) {
            setChanged();
        }
        return n;
    }

    @Override
    public FluidTank[] fluidTanks() {
        return new FluidTank[]{water, steam, lava};
    }

    // ---------- Inventar: nur Brennstoff ----------

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return level instanceof ServerLevel sw ? fuelTicks(sw, stack) > 0
                : !stack.is(Items.LAVA_BUCKET) && !stack.is(Items.BUCKET);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        return false;
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        water.write(view, "Wasser");
        steam.write(view, "Dampf");
        lava.write(view, "Lava");
        view.putInt("Temperatur", (int) Math.round(temperature * 10));
        view.putInt("Brennzeit", burnTicks);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        water.setCapacity(upgrades.capacity(BASE_TANK));
        steam.setCapacity(upgrades.capacity(BASE_TANK));
        water.read(view, "Wasser");
        steam.read(view, "Dampf");
        lava.read(view, "Lava");
        temperature = view.getIntOr("Temperatur", 200) / 10.0;
        burnTicks = view.getIntOr("Brennzeit", 0);
    }
}
