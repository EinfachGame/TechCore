package de.einfachgame.techcore.steam;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.fluid.FluidHolder;
import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.fluid.FluidType;
import de.einfachgame.techcore.industry.Diagnosable;
import de.einfachgame.techcore.industry.MachineStatus;
import de.einfachgame.techcore.mechanical.MechanicalNetwork;
import de.einfachgame.techcore.mechanical.MechanicalSource;
import de.einfachgame.techcore.registry.ModSteam;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Dampfmaschine: macht aus Dampf Drehung (wie ein Elektromotor, aber stärker). Leistung 48, 64 U/min.
 * Verbrauch nur unter Last: 1 mB Dampf je 4 Leistungseinheiten pro Tick (volle Last = 12 mB pro Tick).
 */
public class SteamEngineBlockEntity extends BlockEntity implements MechanicalSource, FluidHolder, Diagnosable {

    public static final int POWER = 48;
    public static final int SPEED = 64;
    private final FluidTank steam = new FluidTank(2000, FluidType.STEAM);
    private final Set<BlockPos> lastNodes = new HashSet<>();
    private boolean active;
    private int share;
    private int cooldown;
    private int usedPerTick;
    private double steamDebt;

    public SteamEngineBlockEntity(BlockPos pos, BlockState state) {
        super(ModSteam.STEAM_ENGINE_ENTITY, pos, state);
    }

    public static void tick(Level world, BlockPos pos, BlockState state, SteamEngineBlockEntity be) {
        boolean enabled = !world.hasNeighborSignal(pos);
        be.usedPerTick = 0;
        if (enabled && be.steam.amount() > 0) {
            be.active = true;
            be.steamDebt += be.share / 4.0;
            int use = (int) be.steamDebt;
            if (use > 0) {
                int got = be.steam.extract(FluidType.STEAM, use, false);
                be.steamDebt -= use;
                be.usedPerTick = got;
                if (got < use) {
                    be.active = false;
                }
                be.setChanged();
            }
        } else {
            be.active = false;
        }
        if (--be.cooldown <= 0) {
            be.cooldown = TechCoreConfig.MECH_UPDATE_INTERVAL_TICKS;
            MechanicalNetwork.Result result = MechanicalNetwork.solve(world, pos);
            be.share = MechanicalNetwork.loadShare(be, result);
            MechanicalNetwork.publish(world, result, be.lastNodes);
        }
    }

    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public int getCapacity() {
        return POWER;
    }

    @Override
    public double getSpeed() {
        return SPEED;
    }

    @Override
    public int getDirection() {
        return 1;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide()) {
            MechanicalNetwork.stop(level, lastNodes);
        }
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
        return share > 0 ? MachineStatus.WORKING : MachineStatus.IDLE;
    }

    @Override
    public void appendDiagnosis(List<Component> lines) {
        lines.add(steam.describe());
        lines.add(Component.translatable("scanner.techcore.engine", share, POWER, SPEED, usedPerTick * 20));
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        steam.write(view, "Dampf");
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        steam.read(view, "Dampf");
    }
}
