package de.einfachgame.techcore.factory;

import de.einfachgame.techcore.fluid.FluidHolder;
import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.fluid.FluidType;
import de.einfachgame.techcore.fluid.FluidUtil;
import de.einfachgame.techcore.industry.IndustrialMachineBlockEntity;
import de.einfachgame.techcore.industry.MachineStatus;
import de.einfachgame.techcore.registry.ModControl;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Kondensator (Kühler): kühlt Dampf wieder zu Wasser ab (1:1, bis 40 mB pro Tick) und gibt das Wasser an Rohre
 * und Tanks daneben weiter. So entsteht ein geschlossener Dampfkreislauf: Kessel -> Turbine -> Kondensator -> Kessel.
 */
public class CondenserBlockEntity extends IndustrialMachineBlockEntity implements FluidHolder {

    private final FluidTank steam = new FluidTank(4000, FluidType.STEAM);
    private final FluidTank water = new FluidTank(4000, FluidType.WATER);
    private int lastRate;

    public CondenserBlockEntity(BlockPos pos, BlockState state) {
        super(ModControl.CONDENSER_ENTITY, pos, state, 0, 20);
    }

    @Override
    protected void everyTick(ServerLevel world, BlockPos pos, BlockState state) {
        int n = Math.min(40, Math.min(steam.amount(), water.free()));
        if (n > 0 && !world.hasNeighborSignal(pos)) {
            steam.extract(FluidType.STEAM, n, false);
            water.insert(FluidType.WATER, n, false);
            setChanged();
        }
        lastRate = n * 20;
        FluidUtil.pushAround(world, pos, water, 100);
    }

    @Override
    protected MachineStatus work(ServerLevel world, BlockPos pos, BlockState state) {
        return lastRate > 0 ? MachineStatus.WORKING : steam.amount() > 0 ? MachineStatus.OUTPUT_FULL
                : MachineStatus.NO_STEAM;
    }

    @Override
    public int acceptFluid(FluidType type, int amount, Direction from, boolean simulate) {
        int n = type == FluidType.STEAM ? steam.insert(type, amount, simulate) : 0;
        if (n > 0 && !simulate) {
            setChanged();
        }
        return n;
    }

    @Override
    public int drainFluid(FluidType type, int amount, Direction to, boolean simulate) {
        int n = type == FluidType.WATER ? water.extract(type, amount, simulate) : 0;
        if (n > 0 && !simulate) {
            setChanged();
        }
        return n;
    }

    @Override
    public FluidTank[] fluidTanks() {
        return new FluidTank[]{steam, water};
    }

    @Override
    public void appendDiagnosis(List<Component> lines) {
        super.appendDiagnosis(lines);
        lines.add(steam.describe());
        lines.add(water.describe());
        lines.add(Component.translatable("scanner.techcore.flow", lastRate));
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        steam.write(view, "Dampf");
        water.write(view, "Wasser");
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        steam.read(view, "Dampf");
        water.read(view, "Wasser");
    }
}
