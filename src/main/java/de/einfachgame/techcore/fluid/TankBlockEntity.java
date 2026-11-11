package de.einfachgame.techcore.fluid;

import de.einfachgame.techcore.registry.ModSteam;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Tank: 16 Eimer einer Sorte. Läuft in einen Tank darunter und füllt Maschinen daneben. */
public class TankBlockEntity extends BlockEntity implements FluidHolder {

    public static final int CAPACITY = 16000;
    private final FluidTank tank = new FluidTank(CAPACITY);
    private int lastLevel = -1;

    public TankBlockEntity(BlockPos pos, BlockState state) {
        super(ModSteam.TANK_ENTITY, pos, state);
    }

    public static void tick(Level world, BlockPos pos, BlockState state, TankBlockEntity be) {
        if (be.tank.amount() > 0) {
            int before = be.tank.amount();
            // erst nach unten in einen weiteren Tank
            FluidHolder below = FluidUtil.holderAt(world, pos.below());
            if (below instanceof TankBlockEntity) {
                FluidUtil.push(world, pos, be.tank, Direction.DOWN, 1000);
            }
            // mit Rohren und Tanks daneben ausgleichen, Maschinen daneben füllen
            FluidPipeBlockEntity.flow(world, pos, be.tank, true);
            if (be.tank.amount() != before) {
                be.setChanged();
            }
        }
        // Füllstand am Block anzeigen (0..8)
        int level = be.tank.amount() <= 0 ? 0 : Math.max(1, Math.round(be.tank.fill() * 8));
        int fluid = be.tank.type().ordinal();
        int code = level * 8 + fluid;
        if (code != be.lastLevel && state.hasProperty(TankBlock.LEVEL)) {
            be.lastLevel = code;
            if (state.getValue(TankBlock.LEVEL) != level || state.getValue(TankBlock.FLUID) != fluid) {
                world.setBlock(pos, state.setValue(TankBlock.LEVEL, level).setValue(TankBlock.FLUID, fluid), 2);
            }
        }
    }

    public FluidTank tank() {
        return tank;
    }

    @Override
    public int acceptFluid(FluidType type, int amount, Direction from, boolean simulate) {
        int n = tank.insert(type, amount, simulate);
        if (n > 0 && !simulate) {
            setChanged();
        }
        return n;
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
    public boolean isPassiveStorage() {
        return true;
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        tank.write(view, "Fluessigkeit");
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        tank.read(view, "Fluessigkeit");
    }
}
