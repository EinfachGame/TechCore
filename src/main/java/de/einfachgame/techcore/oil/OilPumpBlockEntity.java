package de.einfachgame.techcore.oil;

import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.fluid.FluidHolder;
import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.fluid.FluidType;
import de.einfachgame.techcore.fluid.FluidUtil;
import de.einfachgame.techcore.registry.ModOil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Öl-Pumpe (klein) bzw. Ölbohrturm (groß): fördert Rohöl aus dem Vorkommen des Chunks, in dem sie steht, und gibt es
 * an Rohre, Tanks oder die Raffinerie daneben weiter. Je reicher das Vorkommen, desto mehr kommt heraus; leer ist
 * leer. Braucht Strom. Redstone hält sie an.
 */
public class OilPumpBlockEntity extends BlockEntity implements EnergyConsumer, FluidHolder {

    private final EnergyBuffer energy = new EnergyBuffer(20_000);
    private final EnergyMeter usedMeter = new EnergyMeter();
    private final FluidTank tank = new FluidTank(8_000, FluidType.OIL);
    private int lastRate;
    private boolean running;

    public OilPumpBlockEntity(BlockPos pos, BlockState state) {
        super(ModOil.PUMP_ENTITY, pos, state);
    }

    private boolean big() {
        return getBlockState().getBlock() instanceof OilPumpBlock b && b.big;
    }

    public static void tick(Level world, BlockPos pos, BlockState state, OilPumpBlockEntity be) {
        if (!(world instanceof ServerLevel server)) {
            return;
        }
        int used = 0;
        boolean run = false;
        if (world.getGameTime() % 10 == 0 && !world.hasNeighborSignal(pos)) {
            int costPerTick = be.big() ? 60 : 20;
            int cost = costPerTick * 10;
            int base = be.big() ? 400 : 150; // mB je halbe Sekunde bei vollem Vorkommen
            int cx = pos.getX() >> 4;
            int cz = pos.getZ() >> 4;
            int cap = OilDeposits.capacity(server, cx, cz);
            if (cap > 0 && be.energy.getAmount() >= cost && be.tank.free() > 0) {
                double richness = 0.3 + 0.7 * cap / (double) OilDeposits.MAX_PER_CHUNK;
                int want = Math.min(be.tank.free(), (int) Math.round(base * richness));
                int got = OilDeposits.take(server, cx, cz, want);
                if (got > 0) {
                    be.tank.insert(FluidType.OIL, got, false);
                    be.energy.extract(cost);
                    used = cost;
                    run = true;
                    be.lastRate = got * 2;
                    be.setChanged();
                    if (world.getGameTime() % 40 == 0) {
                        server.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.35f, 0.6f);
                        server.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.6,
                                pos.getZ() + 0.5, 2, 0.1, 0.1, 0.1, 0.01);
                    }
                }
            }
            if (!run) {
                be.lastRate = 0;
            }
            if (run != be.running) {
                be.running = run;
                if (state.hasProperty(BlockStateProperties.POWERED)) {
                    world.setBlock(pos, state.setValue(BlockStateProperties.POWERED, run), Block.UPDATE_CLIENTS);
                }
            }
        }
        be.usedMeter.record(used);
        if (be.tank.amount() > 0) {
            FluidUtil.pushAround(world, pos, be.tank, 200);
        }
    }

    /** Text für Terminal und Rechtsklick. */
    public Component describe(ServerLevel level) {
        int cx = worldPosition.getX() >> 4;
        int cz = worldPosition.getZ() >> 4;
        return Component.translatable("message.techcore.oil_pump.info", OilDeposits.remaining(level, cx, cz) / 1000,
                OilDeposits.capacity(level, cx, cz) / 1000, lastRate, tank.amount(), energy.getAmount());
    }

    @Override
    public int acceptFluid(FluidType type, int amount, Direction from, boolean simulate) {
        return 0;
    }

    @Override
    public int drainFluid(FluidType type, int amount, Direction to, boolean simulate) {
        int out = tank.extract(type, amount, simulate);
        if (out > 0 && !simulate) {
            setChanged();
        }
        return out;
    }

    @Override
    public FluidTank[] fluidTanks() {
        return new FluidTank[]{tank};
    }

    @Override
    public EnergyBuffer getEnergyBuffer() {
        return energy;
    }

    @Override
    public int getUsedPerSecond() {
        return usedMeter.getPerSecond();
    }

    @Override
    public boolean isStarved() {
        return energy.getAmount() < 200;
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Energie", energy.getAmount());
        tank.write(view, "Oel");
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        energy.setAmount(view.getIntOr("Energie", 0));
        tank.read(view, "Oel");
    }
}
