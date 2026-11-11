package de.einfachgame.techcore.logistics;

import de.einfachgame.techcore.registry.ModLogistics;
import de.einfachgame.techcore.transport.TransportUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Daten der Steuerblöcke. Redstone-Taktgeber: gibt alle "setting" Ticks einen kurzen Impuls (0,2 s).
 * Füllstandsschalter: misst den Behälter vor sich und gibt volles Signal, sobald er mindestens "setting" Prozent
 * voll ist (umkehrbar: Signal solange darunter).
 */
public class ControlBlockEntity extends BlockEntity {

    public static final int PULSE = 4;

    private int setting;
    private boolean inverted;
    private int counter;
    private int lastFill = -1;

    public ControlBlockEntity(BlockPos pos, BlockState state) {
        super(ModLogistics.CONTROL_ENTITY, pos, state);
        this.setting = state.getBlock() instanceof RedstoneTimerBlock ? 40 : 50;
    }

    public int setting() {
        return setting;
    }

    public boolean inverted() {
        return inverted;
    }

    public int lastFill() {
        return lastFill;
    }

    /** Taktgeber: Ticks (10..1200). Füllstand: Prozent (5..100). */
    public void change(int delta) {
        if (getBlockState().getBlock() instanceof RedstoneTimerBlock) {
            setting = Math.max(10, Math.min(1200, setting + delta));
        } else {
            setting = Math.max(5, Math.min(100, setting + delta));
        }
        setChanged();
    }

    public void toggleInverted() {
        inverted = !inverted;
        setChanged();
    }

    public static void tick(Level world, BlockPos pos, BlockState state, ControlBlockEntity be) {
        boolean powered = state.getValue(BlockStateProperties.POWERED);
        boolean want = powered;
        if (state.getBlock() instanceof RedstoneTimerBlock) {
            be.counter++;
            if (be.counter >= be.setting) {
                be.counter = 0;
                want = true;
            } else if (be.counter >= PULSE) {
                want = false;
            }
        } else {
            if (world.getGameTime() % 10 != 0) {
                return;
            }
            Direction front = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            Container c = TransportUtil.findInventory(world, pos.relative(front));
            be.lastFill = c == null ? -1 : fill(c);
            boolean reached = be.lastFill >= be.setting;
            want = c != null && (reached != be.inverted);
        }
        if (want != powered) {
            world.setBlock(pos, state.setValue(BlockStateProperties.POWERED, want), 3);
        }
    }

    /** Füllstand in Prozent (wie beim Komparator: jeder Platz zählt gleich). */
    public static int fill(Container c) {
        int size = c.getContainerSize();
        if (size == 0) {
            return 0;
        }
        double sum = 0;
        for (int i = 0; i < size; i++) {
            ItemStack s = c.getItem(i);
            if (!s.isEmpty()) {
                sum += s.getCount() / (double) Math.min(c.getMaxStackSize(), s.getMaxStackSize());
            }
        }
        return (int) Math.round(100 * sum / size);
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Wert", setting);
        view.putBoolean("Umgekehrt", inverted);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        setting = view.getIntOr("Wert", setting);
        inverted = view.getBooleanOr("Umgekehrt", false);
    }
}
