package de.einfachgame.techcore.security;

import de.einfachgame.techcore.registry.ModSecurity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Schloss und Countdown der Atombombe. */
public class NukeBlockEntity extends BlockEntity implements LockedBlock {

    public static final int COUNTDOWN_TICKS = 15 * 20;

    private final CodeLock lock = new CodeLock();
    private int ticksLeft = -1;

    public NukeBlockEntity(BlockPos pos, BlockState state) {
        super(ModSecurity.NUKE_ENTITY, pos, state);
    }

    @Override
    public CodeLock lock() {
        return lock;
    }

    @Override
    public int lockKind() {
        return 2;
    }

    @Override
    public Component lockTitle() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public int countdown() {
        return ticksLeft < 0 ? -1 : (ticksLeft + 19) / 20;
    }

    @Override
    public void lockChanged() {
        setChanged();
    }

    @Override
    public void onUnlocked(ServerPlayer player) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (ticksLeft >= 0) {
            ticksLeft = -1;
            broadcast(server, Component.translatable("message.techcore.nuke.disarmed").withStyle(ChatFormatting.GREEN));
        } else if (!lock.hasCode()) {
            player.sendOverlayMessage(Component.translatable("gui.techcore.keypad.not_set"));
        } else if (!server.getGameRules().get(GameRules.TNT_EXPLODES)) {
            player.sendOverlayMessage(Component.translatable("message.techcore.nuke.gamerule")
                    .withStyle(ChatFormatting.RED));
        } else {
            ticksLeft = COUNTDOWN_TICKS;
            lock.lockAll();
            broadcast(server, Component.translatable("message.techcore.nuke.armed", COUNTDOWN_TICKS / 20)
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        }
        setChanged();
    }

    private void broadcast(ServerLevel server, Component text) {
        for (ServerPlayer p : server.players()) {
            if (p.distanceToSqr(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ()) < 200 * 200) {
                p.sendOverlayMessage(text);
            }
        }
    }

    public static void tick(Level world, BlockPos pos, BlockState state, NukeBlockEntity be) {
        if (be.ticksLeft < 0 || !(world instanceof ServerLevel server)) {
            return;
        }
        be.ticksLeft--;
        if (be.ticksLeft % 20 == 0 && be.ticksLeft > 0) {
            int s = be.ticksLeft / 20;
            server.playSound(null, pos, SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.BLOCKS, 3.0f,
                    s <= 5 ? 2.0f : 1.0f);
            be.broadcast(server, Component.translatable("message.techcore.nuke.countdown", s)
                    .withStyle(s <= 5 ? ChatFormatting.RED : ChatFormatting.GOLD));
        }
        if (be.ticksLeft % 4 == 0) {
            server.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 3,
                    0.2, 0.1, 0.2, 0.01);
        }
        if (be.ticksLeft <= 0) {
            be.ticksLeft = -1;
            world.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            NukeExplosion.start(server, pos);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        lock.save(view);
        view.putInt("Countdown", ticksLeft);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        lock.load(view);
        ticksLeft = view.getIntOr("Countdown", -1);
    }
}
