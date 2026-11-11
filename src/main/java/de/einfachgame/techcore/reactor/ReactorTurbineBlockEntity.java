package de.einfachgame.techcore.reactor;

import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.energy.EnergyNetwork;
import de.einfachgame.techcore.energy.EnergyProducer;
import de.einfachgame.techcore.fluid.FluidHolder;
import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.fluid.FluidType;
import de.einfachgame.techcore.fluid.FluidUtil;
import de.einfachgame.techcore.oil.MonitorTerminalBlock;
import de.einfachgame.techcore.registry.ModReactor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Dampf -> Strom, Kondenswasser nach unten. */
public class ReactorTurbineBlockEntity extends BlockEntity implements EnergyProducer, FluidHolder,
        MonitorTerminalBlock.Reporter {

    public static final int MAX_STEAM_PER_TICK = 400;

    private final EnergyBuffer energy = new EnergyBuffer(200_000);
    private final EnergyMeter producedMeter = new EnergyMeter();
    private final FluidTank steam = new FluidTank(16_000, FluidType.STEAM);
    private final FluidTank condensate = new FluidTank(8_000, FluidType.WATER);
    private double partial;

    public ReactorTurbineBlockEntity(BlockPos pos, BlockState state) {
        super(ModReactor.TURBINE_ENTITY, pos, state);
    }

    public static void tick(Level world, BlockPos pos, BlockState state, ReactorTurbineBlockEntity be) {
        int made = 0;
        int use = Math.min(MAX_STEAM_PER_TICK, be.steam.amount());
        use = Math.min(use, (int) ((be.energy.getCapacity() - be.energy.getAmount()) / 2.5));
        if (use > 0) {
            be.steam.extract(FluidType.STEAM, use, false);
            be.partial += use * 2.5;
            made = (int) be.partial;
            be.partial -= made;
            be.energy.insert(made);
            be.condensate.insert(FluidType.WATER, use * 9 / 10 / 2, false); // 2 mB Dampf -> 1 mB Wasser, 90 %
            be.setChanged();
            if (world.getGameTime() % 30 == 0 && world instanceof ServerLevel server) {
                server.playSound(null, pos, ModReactor.TURBINE_SOUND, SoundSource.BLOCKS, 0.5f,
                        0.7f + use / (float) MAX_STEAM_PER_TICK * 0.6f);
            }
        }
        be.producedMeter.record(made);
        boolean run = use > 0;
        if (state.getValue(BlockStateProperties.POWERED) != run) {
            world.setBlock(pos, state.setValue(BlockStateProperties.POWERED, run), Block.UPDATE_CLIENTS);
        }
        EnergyNetwork.pushFrom(world, pos, be.energy, 2_000);
        if (be.condensate.amount() > 0) {
            FluidUtil.push(world, pos, be.condensate, Direction.DOWN, 400);
        }
    }

    public Component describe() {
        return Component.translatable("message.techcore.reactor_turbine.info", producedMeter.getPerSecond(),
                steam.amount(), energy.getAmount());
    }

    @Override
    public Component report(ServerLevel level) {
        return describe();
    }

    @Override
    public int acceptFluid(FluidType type, int amount, Direction from, boolean simulate) {
        if (from == Direction.DOWN) {
            return 0;
        }
        int n = steam.insert(type, amount, simulate);
        if (n > 0 && !simulate) {
            setChanged();
        }
        return n;
    }

    @Override
    public int drainFluid(FluidType type, int amount, Direction to, boolean simulate) {
        return condensate.extract(type, amount, simulate);
    }

    @Override
    public FluidTank[] fluidTanks() {
        return new FluidTank[]{steam, condensate};
    }

    @Override
    public EnergyBuffer getEnergyBuffer() {
        return energy;
    }

    @Override
    public int getProducedPerSecond() {
        return producedMeter.getPerSecond();
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Energie", energy.getAmount());
        steam.write(view, "Dampf");
        condensate.write(view, "Wasser");
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        energy.setAmount(view.getIntOr("Energie", 0));
        steam.read(view, "Dampf");
        condensate.read(view, "Wasser");
    }
}
