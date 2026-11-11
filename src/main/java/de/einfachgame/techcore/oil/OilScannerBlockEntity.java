package de.einfachgame.techcore.oil;

import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.registry.ModOil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Energiespeicher und letzter Messwert der Öl-Erkennungsmaschine. */
public class OilScannerBlockEntity extends BlockEntity implements EnergyConsumer {

    private final EnergyBuffer energy = new EnergyBuffer(10_000);
    private int reading;

    public OilScannerBlockEntity(BlockPos pos, BlockState state) {
        super(ModOil.SCANNER_ENTITY, pos, state);
    }

    public int reading() {
        return reading;
    }

    void setReading(int value) {
        reading = value;
        setChanged();
        if (level != null) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    public EnergyBuffer getEnergyBuffer() {
        return energy;
    }

    @Override
    public int getUsedPerSecond() {
        return 0;
    }

    @Override
    public boolean isStarved() {
        return energy.getAmount() < OilScannerBlock.COST;
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Energie", energy.getAmount());
        view.putInt("Messung", reading);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        energy.setAmount(view.getIntOr("Energie", 0));
        reading = view.getIntOr("Messung", 0);
    }
}
