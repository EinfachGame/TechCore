package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.computer.PcNetwork;
import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.registry.ModComputers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Funkmast: verbraucht 2 Strom pro Tick (40 pro Sekunde) und gibt PCs in 200 Blöcken Netz. */
public class RadioTowerBlockEntity extends BlockEntity implements EnergyConsumer {

    public static final int USE_PER_TICK = 2;

    private final EnergyBuffer energy = new EnergyBuffer(200);
    private final EnergyMeter usedMeter = new EnergyMeter();
    private boolean running = false;

    public RadioTowerBlockEntity(BlockPos pos, BlockState state) {
        super(ModComputers.TOWER_ENTITY, pos, state);
    }

    public static void tick(Level world, BlockPos pos, BlockState state, RadioTowerBlockEntity be) {
        boolean ok = be.energy.getAmount() >= USE_PER_TICK;
        if (ok) {
            be.energy.extract(USE_PER_TICK);
            if (world.getGameTime() % 20 == 0) {
                PcNetwork.towerActive(GlobalPos.of(world.dimension(), pos), world.getGameTime());
            }
        }
        be.usedMeter.record(ok ? USE_PER_TICK : 0);
        be.running = ok;
    }

    public boolean isRunning() {
        return running;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide()) {
            PcNetwork.towerRemoved(GlobalPos.of(level.dimension(), worldPosition));
        }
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
        return !running;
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
