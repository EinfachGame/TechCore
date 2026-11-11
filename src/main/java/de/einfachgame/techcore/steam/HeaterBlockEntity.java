package de.einfachgame.techcore.steam;

import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.industry.Diagnosable;
import de.einfachgame.techcore.industry.MachineStatus;
import de.einfachgame.techcore.registry.ModSteam;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Elektro-Heizung: liegt an einem Dampfkessel und heizt ihn mit Strom. 16 Strom pro Tick ergeben 8 Wärme
 * (so viel wie ein halbes Kohlefeuer). Ohne Kessel verbraucht sie nichts.
 */
public class HeaterBlockEntity extends BlockEntity implements EnergyConsumer, Diagnosable {

    public static final int ENERGY_PER_TICK = 16;
    public static final int HEAT = 8;
    private final EnergyBuffer energy = new EnergyBuffer(800);
    private final EnergyMeter meter = new EnergyMeter();
    private long lastAsked = -100;
    private int usedThisTick;
    private boolean starved;

    public HeaterBlockEntity(BlockPos pos, BlockState state) {
        super(ModSteam.HEATER_ENTITY, pos, state);
    }

    public static void tick(Level world, BlockPos pos, BlockState state, HeaterBlockEntity be) {
        be.meter.record(be.usedThisTick);
        be.usedThisTick = 0;
    }

    /** Vom Kessel aufgerufen (einmal pro Tick): gibt Wärme ab, wenn Strom da ist. */
    public int takeHeat(Level world) {
        lastAsked = world.getGameTime();
        if (world.hasNeighborSignal(worldPosition)) {
            starved = false;
            return 0;
        }
        if (energy.getAmount() < ENERGY_PER_TICK) {
            starved = true;
            return 0;
        }
        energy.extract(ENERGY_PER_TICK);
        usedThisTick += ENERGY_PER_TICK;
        starved = false;
        setChanged();
        return HEAT;
    }

    @Override
    public EnergyBuffer getEnergyBuffer() {
        return energy;
    }

    @Override
    public int getUsedPerSecond() {
        return meter.getPerSecond();
    }

    @Override
    public boolean isStarved() {
        return starved && level != null && level.getGameTime() - lastAsked < 40;
    }

    @Override
    public MachineStatus machineStatus() {
        if (level == null || level.getGameTime() - lastAsked > 40) {
            return MachineStatus.NO_TARGET;
        }
        return starved ? MachineStatus.NO_POWER : MachineStatus.WORKING;
    }

    @Override
    public void appendDiagnosis(List<Component> lines) {
        lines.add(Component.translatable("scanner.techcore.energy", energy.getAmount(), energy.getCapacity(), meter.getPerSecond()));
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Energie", energy.getAmount());
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        energy.setAmount(view.getIntOr("Energie", 0));
    }
}
