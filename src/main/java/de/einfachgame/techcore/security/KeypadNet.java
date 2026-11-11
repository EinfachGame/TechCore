package de.einfachgame.techcore.security;

import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Server-Seite des Zahlenschlosses: Oberfläche schicken und Eingaben prüfen. */
public final class KeypadNet {

    private KeypadNet() {
    }

    /** Zahlenschloss beim Spieler öffnen (bzw. Anzeige erneuern). */
    public static void open(ServerPlayer player, BlockPos pos, String message) {
        if (!(player.level().getBlockEntity(pos) instanceof LockedBlock locked)) {
            return;
        }
        CodeLock lock = locked.lock();
        int flags = (lock.isOwner(player) ? 1 : 0) | (lock.hasCode() ? 2 : 0) | (lock.trusted(player) ? 4 : 0)
                | (lock.redstoneAllowed() ? 8 : 0);
        boolean owner = lock.isOwner(player);
        ServerPlayNetworking.send(player, new KeypadPayloads.Open(pos, locked.lockKind(),
                locked.lockTitle().getString(), flags, lock.failedTotal(), lock.autoLockSeconds(), lock.ownerName(),
                owner ? lock.authorizedNames() : "", locked.countdown(), message));
    }

    public static void handle(ServerPlayer player, KeypadPayloads.Action a) {
        BlockPos pos = a.pos();
        if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64
                || !(player.level() instanceof ServerLevel level)
                || !(level.getBlockEntity(pos) instanceof LockedBlock locked)) {
            return;
        }
        CodeLock lock = locked.lock();
        long now = level.getGameTime();
        boolean owner = lock.isOwner(player);
        String msg = "";
        switch (a.action()) {
            case KeypadPayloads.ENTER -> {
                CodeLock.Result r = lock.tryCode(player, a.text(), now);
                switch (r) {
                    case OK -> {
                        level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.8f, 1.4f);
                        locked.lockChanged();
                        locked.onUnlocked(player);
                        if (locked.lockKind() == 2) {
                            open(player, pos, Component.translatable("gui.techcore.keypad.ok").getString());
                        } else if (locked.lockKind() == 1) {
                            open(player, pos, "#close"); // Tür ist auf: Zahlenschloss schließen
                        }
                        return;
                    }
                    case WRONG -> {
                        level.playSound(null, pos, SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 0.7f, 1.0f);
                        msg = Component.translatable("gui.techcore.keypad.wrong").getString();
                    }
                    case BLOCKED -> msg = Component.translatable("gui.techcore.keypad.blocked").getString();
                    case NOT_SET -> msg = Component.translatable("gui.techcore.keypad.not_set").getString();
                }
                locked.lockChanged();
            }
            case KeypadPayloads.OPEN_TRUSTED -> {
                if (lock.trusted(player) || !lock.hasCode() && (owner || !lock.hasOwner())) {
                    lock.unlock(player, now);
                    level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.8f, 1.4f);
                    locked.onUnlocked(player);
                    if (locked.lockKind() == 2) {
                        open(player, pos, "");
                    } else if (locked.lockKind() == 1) {
                        open(player, pos, "#close");
                    }
                    return;
                }
            }
            case KeypadPayloads.SET_CODE -> {
                if (owner || !lock.hasOwner()) {
                    lock.claim(player);
                    msg = Component.translatable(lock.setCode(a.text()) ? "gui.techcore.keypad.code_set"
                            : "gui.techcore.keypad.code_invalid", CodeLock.MIN_DIGITS, CodeLock.MAX_DIGITS).getString();
                    locked.lockChanged();
                }
            }
            case KeypadPayloads.LOCK -> {
                if (lock.trusted(player) || lock.isUnlockedFor(player, now)) {
                    lock.lockAll();
                    level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.8f, 0.8f);
                    msg = Component.translatable("gui.techcore.keypad.locked").getString();
                }
            }
            case KeypadPayloads.AUTOLOCK -> {
                if (owner) {
                    int[] steps = {0, 10, 30, 60, 120, 300};
                    int next = 0;
                    for (int i = 0; i < steps.length; i++) {
                        if (steps[i] == lock.autoLockSeconds()) {
                            next = (i + 1) % steps.length;
                        }
                    }
                    lock.setAutoLock(steps[next]);
                    locked.lockChanged();
                }
            }
            case KeypadPayloads.REDSTONE -> {
                if (owner) {
                    lock.setRedstone(!lock.redstoneAllowed());
                    locked.lockChanged();
                }
            }
            case KeypadPayloads.AUTHORIZE -> {
                if (owner && !a.text().isBlank()) {
                    Optional<ServerPlayer> online = Optional.ofNullable(
                            level.getServer().getPlayerList().getPlayerByName(a.text().trim()));
                    if (online.isPresent()) {
                        String name = online.get().getName().getString();
                        lock.authorize(online.get().getUUID(), name);
                        msg = Component.translatable("gui.techcore.keypad.authorized", name).getString();
                        locked.lockChanged();
                    } else {
                        msg = Component.translatable("gui.techcore.keypad.not_online").getString();
                    }
                }
            }
            case KeypadPayloads.DEAUTHORIZE -> {
                if (owner && lock.deauthorize(a.text().trim())) {
                    msg = Component.translatable("gui.techcore.keypad.deauthorized").getString();
                    locked.lockChanged();
                }
            }
            default -> {
            }
        }
        open(player, pos, msg);
    }
}
