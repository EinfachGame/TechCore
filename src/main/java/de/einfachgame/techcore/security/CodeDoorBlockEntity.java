package de.einfachgame.techcore.security;

import de.einfachgame.techcore.registry.ModSecurity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Schloss einer Code-Tür (sitzt im Unterteil) und die automatische Schließzeit. */
public class CodeDoorBlockEntity extends BlockEntity implements LockedBlock {

    private final CodeLock lock = new CodeLock();
    private long closeAt = -1;

    public CodeDoorBlockEntity(BlockPos pos, BlockState state) {
        super(ModSecurity.CODE_DOOR_ENTITY, pos, state);
    }

    @Override
    public CodeLock lock() {
        return lock;
    }

    @Override
    public int lockKind() {
        return 1;
    }

    @Override
    public Component lockTitle() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public void lockChanged() {
        setChanged();
    }

    void scheduleClose(long now, int seconds) {
        closeAt = seconds <= 0 ? -1 : now + seconds * 20L;
    }

    @Override
    public void onUnlocked(ServerPlayer player) {
        if (level != null && getBlockState().getBlock() instanceof CodeDoorBlock door) {
            door.openAll(level, worldPosition, player);
            scheduleClose(level.getGameTime(), Math.max(lock.autoLockSeconds(), lock.autoLockSeconds() == 0 ? 0 : 3));
        }
    }

    public static void tick(Level world, BlockPos pos, BlockState state, CodeDoorBlockEntity be) {
        if (be.closeAt > 0 && world.getGameTime() >= be.closeAt) {
            be.closeAt = -1;
            if (state.getBlock() instanceof CodeDoorBlock door && door.isOpen(state)) {
                door.setOpen(null, world, state, pos, false);
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        lock.save(view);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        lock.load(view);
    }
}
