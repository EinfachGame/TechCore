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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Durchflussmesser: Flüssigkeit kommt von hinten/seitlich hinein und geht vorne hinaus (Vorderseite = Seite mit der
 * Anzeige). Er misst mB pro Sekunde und die Gesamtmenge. Ein Komparator liest den Durchfluss (1 Stufe je 100 mB/s).
 */
public class FlowMeterBlockEntity extends IndustrialMachineBlockEntity implements FluidHolder {

    private final FluidTank buffer = new FluidTank(1000);
    private int thisSecond;
    private int rate;
    private long total;

    public FlowMeterBlockEntity(BlockPos pos, BlockState state) {
        super(ModControl.FLOW_METER_ENTITY, pos, state, 0, 20);
    }

    public int rate() {
        return rate;
    }

    @Override
    protected void everyTick(ServerLevel world, BlockPos pos, BlockState state) {
        Direction front = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        int moved = FluidUtil.push(world, pos, buffer, front, 200);
        thisSecond += moved;
        total += moved;
        if (world.getGameTime() % 20 == 0) {
            if (rate != thisSecond) {
                rate = thisSecond;
                world.updateNeighbourForOutputSignal(pos, state.getBlock());
            }
            thisSecond = 0;
            setChanged();
        }
    }

    @Override
    protected MachineStatus work(ServerLevel world, BlockPos pos, BlockState state) {
        return rate > 0 ? MachineStatus.WORKING : MachineStatus.IDLE;
    }

    @Override
    public int acceptFluid(FluidType type, int amount, Direction from, boolean simulate) {
        if (getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING) == from) {
            return 0; // nicht von vorne zurück
        }
        int n = buffer.insert(type, amount, simulate);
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
        return new FluidTank[]{buffer};
    }

    @Override
    public void appendDiagnosis(List<Component> lines) {
        super.appendDiagnosis(lines);
        lines.add(Component.translatable("scanner.techcore.flow", rate));
        lines.add(Component.translatable("scanner.techcore.flow_total", total));
        lines.add(buffer.describe());
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        buffer.write(view, "Puffer");
        view.putLong("Gesamt", total);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        buffer.read(view, "Puffer");
        total = view.getLongOr("Gesamt", 0L);
    }
}
