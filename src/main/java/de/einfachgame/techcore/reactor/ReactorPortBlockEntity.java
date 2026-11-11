package de.einfachgame.techcore.reactor;

import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.fluid.FluidHolder;
import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.fluid.FluidType;
import de.einfachgame.techcore.fluid.FluidUtil;
import de.einfachgame.techcore.registry.ModReactor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Einlass/Auslass: leitet Wasser in den Reaktor bzw. Dampf heraus (über den verbundenen Kontrollblock). */
public class ReactorPortBlockEntity extends BlockEntity implements FluidHolder, EnergyConsumer {

    private final EnergyBuffer energy = new EnergyBuffer(4_000);
    private BlockPos controller;
    private int moved;

    public ReactorPortBlockEntity(BlockPos pos, BlockState state) {
        super(ModReactor.PORT_ENTITY, pos, state);
    }

    private boolean inlet() {
        return getBlockState().getBlock() instanceof ReactorPortBlock b && b.inlet;
    }

    void link(BlockPos pos) {
        if (!pos.equals(controller)) {
            controller = pos.immutable();
            setChanged();
        }
    }

    private ReactorControllerBlockEntity ctrl() {
        if (controller == null || level == null || !level.hasChunkAt(controller)) {
            return null;
        }
        return level.getBlockEntity(controller) instanceof ReactorControllerBlockEntity c ? c : null;
    }

    public Component describe() {
        ReactorControllerBlockEntity c = ctrl();
        if (c == null) {
            return Component.translatable("message.techcore.reactor_port.unlinked");
        }
        return Component.translatable(inlet() ? "message.techcore.reactor_port.inlet" : "message.techcore.reactor_port.outlet",
                inlet() ? c.water().describe() : c.steam().describe(), energy.getAmount());
    }

    public static void tick(Level world, BlockPos pos, BlockState state, ReactorPortBlockEntity be) {
        if (!be.inlet()) {
            ReactorControllerBlockEntity c = be.ctrl();
            if (c != null && c.steam().amount() > 0) {
                FluidUtil.pushAround(world, pos, c.steam(), 400);
            }
        }
    }

    @Override
    public int acceptFluid(FluidType type, int amount, Direction from, boolean simulate) {
        ReactorControllerBlockEntity c = ctrl();
        if (!inlet() || c == null || type != FluidType.WATER) {
            return 0;
        }
        // Kein Strom nötig: in der Wand ist nur eine Seite frei, und die braucht das Rohr.
        int n = c.water().insert(type, amount, simulate);
        if (n > 0 && !simulate) {
            moved += n;
            c.setChanged();
        }
        return n;
    }

    @Override
    public int drainFluid(FluidType type, int amount, Direction to, boolean simulate) {
        ReactorControllerBlockEntity c = ctrl();
        if (inlet() || c == null) {
            return 0;
        }
        return c.steam().extract(type, amount, simulate);
    }

    @Override
    public FluidTank[] fluidTanks() {
        ReactorControllerBlockEntity c = ctrl();
        if (c == null) {
            return new FluidTank[0];
        }
        return new FluidTank[]{inlet() ? c.water() : c.steam()};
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
        return false;
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Energie", energy.getAmount());
        view.putLong("Regler", controller == null ? Long.MIN_VALUE : controller.asLong());
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        energy.setAmount(view.getIntOr("Energie", 0));
        long c = view.getLongOr("Regler", Long.MIN_VALUE);
        controller = c == Long.MIN_VALUE ? null : BlockPos.of(c);
    }
}
