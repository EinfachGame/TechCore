package de.einfachgame.techcore.fluid;

import de.einfachgame.techcore.registry.ModSteam;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Flüssigkeitsrohr: kleiner Speicher (500 mB). Gleicht sich mit Rohren und Tanks daneben aus (vom Volleren zum
 * Leereren) und füllt Maschinen, die die Sorte annehmen. So fließt alles von selbst von der Pumpe oder dem Kessel
 * zu den Verbrauchern.
 */
public class FluidPipeBlockEntity extends BlockEntity implements FluidHolder {

    public static final int CAPACITY = 500;
    public static final int FLOW = 100;
    private final FluidTank tank = new FluidTank(CAPACITY);

    public FluidPipeBlockEntity(BlockPos pos, BlockState state) {
        super(ModSteam.FLUID_PIPE_ENTITY, pos, state);
    }

    public static void tick(Level world, BlockPos pos, BlockState state, FluidPipeBlockEntity be) {
        if (be.tank.amount() <= 0) {
            return;
        }
        int before = be.tank.amount();
        flow(world, pos, be.tank, false);
        if (be.tank.amount() != before) {
            be.setChanged();
        }
    }

    /** Gemeinsame Fließregel für Rohre (und Tanks): ausgleichen mit Speichern, füllen von Maschinen. */
    static void flow(Level world, BlockPos pos, FluidTank tank, boolean fromTank) {
        int start = (int) ((world.getGameTime() + pos.asLong()) % 6 + 6) % 6;
        for (int i = 0; i < 6 && tank.amount() > 0; i++) {
            Direction dir = Direction.values()[(start + i) % 6];
            FluidHolder other = FluidUtil.holderAt(world, pos.relative(dir));
            if (other == null || (fromTank && other instanceof TankBlockEntity && dir.getAxis() == Direction.Axis.Y)) {
                continue; // Tanks übereinander: nur die Schwerkraft zählt
            }
            FluidType type = tank.type();
            if (other.isPassiveStorage()) {
                // Ausgleichen: Ziel ist gleicher Füllstand (in Prozent)
                FluidTank[] t = other.fluidTanks();
                if (t.length == 0) {
                    continue;
                }
                FluidTank o = t[0];
                if (o.amount() > 0 && o.type() != type) {
                    continue;
                }
                long total = (long) tank.amount() + o.amount();
                long myTarget = total * tank.capacity() / ((long) tank.capacity() + o.capacity());
                int move = (int) Math.min(FLOW, tank.amount() - myTarget);
                if (move <= 0) {
                    continue;
                }
                int can = other.acceptFluid(type, move, dir.getOpposite(), true);
                if (can > 0) {
                    int taken = tank.extract(type, can, false);
                    int put = other.acceptFluid(type, taken, dir.getOpposite(), false);
                    if (put < taken) {
                        tank.insert(type, taken - put, false);
                    }
                }
            } else {
                FluidUtil.push(world, pos, tank, dir, FLOW);
            }
        }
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
