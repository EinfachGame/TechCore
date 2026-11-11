package de.einfachgame.techcore.steam;

import de.einfachgame.techcore.fluid.FluidHolder;
import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.fluid.FluidType;
import de.einfachgame.techcore.fluid.FluidUtil;
import de.einfachgame.techcore.industry.IndustrialMachineBlockEntity;
import de.einfachgame.techcore.industry.MachineStatus;
import de.einfachgame.techcore.registry.ModSteam;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Pumpe: steht auf (oder in) Wasser oder Lava und pumpt sie in Rohre, Tanks und Maschinen daneben.
 * Wasser: 250 mB je Schritt, die Quelle bleibt (wie eine Endlosquelle). Lava: 1000 mB, die Quelle wird verbraucht.
 * Strom: 10 je Schritt.
 */
public class PumpBlockEntity extends IndustrialMachineBlockEntity implements FluidHolder {

    private static final int BASE_TANK = 4000;
    private final FluidTank tank = new FluidTank(BASE_TANK);

    public PumpBlockEntity(BlockPos pos, BlockState state) {
        super(ModSteam.PUMP_ENTITY, pos, state, 400, 10);
    }

    @Override
    protected void everyTick(ServerLevel world, BlockPos pos, BlockState state) {
        if (tank.amount() > 0 && FluidUtil.pushAround(world, pos, tank, 200) > 0) {
            setChanged();
        }
    }

    @Override
    protected MachineStatus work(ServerLevel world, BlockPos pos, BlockState state) {
        BlockPos src = pos.below();
        FluidState fluid = world.getFluidState(src);
        if (fluid.isEmpty() || !fluid.isSource()) {
            return MachineStatus.NO_SOURCE;
        }
        boolean lava = fluid.is(FluidTags.LAVA);
        FluidType type = lava ? FluidType.LAVA : FluidType.WATER;
        int amount = lava ? 1000 : 250;
        if (tank.insert(type, amount, true) < amount) {
            return MachineStatus.OUTPUT_FULL;
        }
        if (!useEnergy(10)) {
            return MachineStatus.NO_POWER;
        }
        tank.insert(type, amount, false);
        if (lava && world.getBlockState(src).is(Blocks.LAVA)) {
            world.setBlockAndUpdate(src, Blocks.AIR.defaultBlockState());
        }
        setChanged();
        return MachineStatus.WORKING;
    }

    @Override
    public void onUpgradesChanged() {
        super.onUpgradesChanged();
        tank.setCapacity(upgrades.capacity(BASE_TANK));
    }

    @Override
    public int acceptFluid(FluidType type, int amount, Direction from, boolean simulate) {
        return 0;
    }

    @Override
    public int drainFluid(FluidType type, int amount, Direction to, boolean simulate) {
        int n = tank.extract(type, amount, simulate);
        if (n > 0 && !simulate) {
            setChanged();
        }
        return n;
    }

    @Override
    public FluidTank[] fluidTanks() {
        return new FluidTank[]{tank};
    }

    @Override
    public void appendDiagnosis(List<Component> lines) {
        super.appendDiagnosis(lines);
        lines.add(tank.describe());
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return false;
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        tank.write(view, "Tank");
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        tank.setCapacity(upgrades.capacity(BASE_TANK));
        tank.read(view, "Tank");
    }
}
