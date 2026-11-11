package de.einfachgame.techcore.oil;

import de.einfachgame.techcore.fluid.FluidHolder;
import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.fluid.FluidType;
import de.einfachgame.techcore.registry.ModOil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Inhalt des großen Speichers. */
public class OilStorageBlockEntity extends BlockEntity implements FluidHolder {

    private final FluidTank tank;

    public OilStorageBlockEntity(BlockPos pos, BlockState state) {
        super(ModOil.STORAGE_ENTITY, pos, state);
        this.tank = new FluidTank(state.getBlock() instanceof OilStorageBlock b ? b.capacity : 128_000);
    }

    private void changed() {
        setChanged();
        if (level != null) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    public int acceptFluid(FluidType type, int amount, Direction from, boolean simulate) {
        int done = tank.insert(type, amount, simulate);
        if (done > 0 && !simulate) {
            changed();
        }
        return done;
    }

    @Override
    public int drainFluid(FluidType type, int amount, Direction to, boolean simulate) {
        int done = tank.extract(type, amount, simulate);
        if (done > 0 && !simulate) {
            changed();
        }
        return done;
    }

    @Override
    public FluidTank[] fluidTanks() {
        return new FluidTank[]{tank};
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        tank.write(view, "Inhalt");
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        tank.read(view, "Inhalt");
    }
}
