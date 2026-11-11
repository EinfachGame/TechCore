package de.einfachgame.techcore.factory;

import de.einfachgame.techcore.fluid.FluidConnectable;
import de.einfachgame.techcore.industry.IndustrialMachineBlockEntity;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Maschinenblock, an den sich Flüssigkeitsrohre anschließen (Kondensator, Durchflussmesser). */
public class FluidMachineBlock extends FactoryMachineBlock implements FluidConnectable {

    public FluidMachineBlock(Properties settings, BiFunction<BlockPos, BlockState, BlockEntity> factory,
                             Supplier<BlockEntityType<? extends IndustrialMachineBlockEntity>> type) {
        super(settings, factory, type);
    }

    @Override
    protected boolean hasMenu() {
        return false;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** Komparator: Durchflussmesser 1 Stufe je 100 mB/s; sonst Füllstand der Tanks. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, net.minecraft.world.level.Level world, BlockPos pos,
                                        net.minecraft.core.Direction direction) {
        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof FlowMeterBlockEntity meter) {
            return Math.min(15, (meter.rate() + 99) / 100);
        }
        if (be instanceof de.einfachgame.techcore.fluid.FluidHolder h && h.fluidTanks().length > 0) {
            de.einfachgame.techcore.fluid.FluidTank t = h.fluidTanks()[h.fluidTanks().length - 1];
            return Math.round(15 * t.fill());
        }
        return 0;
    }
}
