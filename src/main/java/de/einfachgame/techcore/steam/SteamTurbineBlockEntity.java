package de.einfachgame.techcore.steam;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.energy.EnergyNetwork;
import de.einfachgame.techcore.energy.EnergyProducer;
import de.einfachgame.techcore.fluid.FluidHolder;
import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.fluid.FluidType;
import de.einfachgame.techcore.industry.Diagnosable;
import de.einfachgame.techcore.industry.MachineStatus;
import de.einfachgame.techcore.registry.ModSteam;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Dampfturbine: macht aus Dampf Strom. Bis zu 20 mB Dampf pro Tick, 2 mB ergeben 1 Strom (Wirkungsgrad 50 %),
 * also höchstens 10 Strom pro Tick (= 2 Generatoren). Läuft nur, wenn im Speicher Platz ist.
 */
public class SteamTurbineBlockEntity extends BlockEntity implements EnergyProducer, FluidHolder, Diagnosable {

    public static final int MAX_STEAM_PER_TICK = 20;
    private final FluidTank steam = new FluidTank(4000, FluidType.STEAM);
    private final EnergyBuffer energy = new EnergyBuffer(4000);
    private final EnergyMeter meter = new EnergyMeter();
    private int steamPerTick;
    private boolean leftover;

    public SteamTurbineBlockEntity(BlockPos pos, BlockState state) {
        super(ModSteam.STEAM_TURBINE_ENTITY, pos, state);
    }

    public static void tick(Level world, BlockPos pos, BlockState state, SteamTurbineBlockEntity be) {
        EnergyNetwork.pushFrom(world, pos, be.energy, TechCoreConfig.STRONG_CABLE_TRANSFER_PER_TICK);
        int produced = 0;
        be.steamPerTick = 0;
        if (!world.hasNeighborSignal(pos)) {
            int room = be.energy.getFreeSpace() * 2;
            int use = Math.min(MAX_STEAM_PER_TICK, Math.min(room, be.steam.amount()));
            if (use > 0) {
                be.steam.extract(FluidType.STEAM, use, false);
                int half = use + (be.leftover ? 1 : 0);
                be.leftover = half % 2 == 1;
                produced = be.energy.insert(half / 2);
                be.steamPerTick = use;
                be.setChanged();
            }
        }
        be.meter.record(produced);
    }

    @Override
    public EnergyBuffer getEnergyBuffer() {
        return energy;
    }

    @Override
    public int getProducedPerSecond() {
        return meter.getPerSecond();
    }

    @Override
    public int acceptFluid(FluidType type, int amount, Direction from, boolean simulate) {
        int n = steam.insert(type, amount, simulate);
        if (n > 0 && !simulate) {
            setChanged();
        }
        return n;
    }

    @Override
    public int drainFluid(FluidType type, int amount, Direction to, boolean simulate) {
        return 0;
    }

    @Override
    public FluidTank[] fluidTanks() {
        return new FluidTank[]{steam};
    }

    @Override
    public MachineStatus machineStatus() {
        if (level != null && level.hasNeighborSignal(worldPosition)) {
            return MachineStatus.OFF;
        }
        if (steam.amount() <= 0) {
            return MachineStatus.NO_STEAM;
        }
        return energy.getFreeSpace() <= 0 ? MachineStatus.OUTPUT_FULL : MachineStatus.WORKING;
    }

    @Override
    public void appendDiagnosis(List<Component> lines) {
        lines.add(steam.describe());
        lines.add(Component.translatable("scanner.techcore.turbine", steamPerTick * 20, meter.getPerSecond(), 50));
        lines.add(Component.translatable("scanner.techcore.energy_store", energy.getAmount(), energy.getCapacity()));
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        steam.write(view, "Dampf");
        view.putInt("Energie", energy.getAmount());
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        steam.read(view, "Dampf");
        energy.setAmount(view.getIntOr("Energie", 0));
    }
}
