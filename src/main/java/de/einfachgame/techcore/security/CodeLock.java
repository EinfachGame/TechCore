package de.einfachgame.techcore.security;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Ein Zahlenschloss: Besitzer, Code (3 bis 8 Ziffern), freigegebene Spieler, Autosperre und Fehlversuche.
 *
 * <p>Der Code verlässt nie den Server (er wird nicht an Clients geschickt). Nach 5 falschen Versuchen in Folge ist
 * das Schloss 30 Sekunden gesperrt (gegen Durchprobieren). Entsperrt wird je Spieler: Wer den richtigen Code
 * eingibt (oder Besitzer bzw. freigegeben ist und "Öffnen" drückt), darf öffnen und abbauen, bis die Autosperre
 * greift oder jemand "Sperren" drückt.
 */
public final class CodeLock {

    public static final int MIN_DIGITS = 3;
    public static final int MAX_DIGITS = 8;
    private static final int MAX_TRIES = 5;
    private static final int BLOCK_TICKS = 30 * 20;

    public enum Result { OK, WRONG, BLOCKED, NOT_SET }

    private UUID owner;
    private String ownerName = "";
    private String code = "";
    private final Map<UUID, String> authorized = new LinkedHashMap<>();
    private int autoLockSeconds = 30;
    private boolean redstone;
    private int failedInRow;
    private int failedTotal;
    private long blockedUntil;
    private final Map<UUID, Long> unlocked = new HashMap<>();

    public void claim(Player player) {
        if (owner == null && player != null) {
            owner = player.getUUID();
            ownerName = player.getName().getString();
        }
    }

    public boolean hasOwner() {
        return owner != null;
    }

    public boolean isOwner(Player player) {
        return owner != null && owner.equals(player.getUUID());
    }

    public boolean trusted(Player player) {
        return isOwner(player) || authorized.containsKey(player.getUUID());
    }

    public boolean hasCode() {
        return !code.isEmpty();
    }

    public String ownerName() {
        return ownerName;
    }

    public int autoLockSeconds() {
        return autoLockSeconds;
    }

    public boolean redstoneAllowed() {
        return redstone;
    }

    public int failedTotal() {
        return failedTotal;
    }

    public String authorizedNames() {
        return String.join(", ", authorized.values());
    }

    /** Darf dieser Spieler gerade öffnen und abbauen? */
    public boolean isUnlockedFor(Player player, long now) {
        if (!hasCode()) {
            return owner == null || isOwner(player);
        }
        Long until = unlocked.get(player.getUUID());
        return until != null && now < until;
    }

    public void unlock(Player player, long now) {
        unlocked.put(player.getUUID(), autoLockSeconds <= 0 ? Long.MAX_VALUE : now + autoLockSeconds * 20L);
    }

    public void lockAll() {
        unlocked.clear();
    }

    public Result tryCode(Player player, String entered, long now) {
        if (!hasCode()) {
            return Result.NOT_SET;
        }
        if (now < blockedUntil) {
            return Result.BLOCKED;
        }
        if (code.equals(entered)) {
            failedInRow = 0;
            unlock(player, now);
            return Result.OK;
        }
        failedInRow++;
        failedTotal++;
        if (failedInRow >= MAX_TRIES) {
            failedInRow = 0;
            blockedUntil = now + BLOCK_TICKS;
        }
        return Result.WRONG;
    }

    public static boolean validCode(String c) {
        return c != null && c.length() >= MIN_DIGITS && c.length() <= MAX_DIGITS && c.chars().allMatch(Character::isDigit);
    }

    public boolean setCode(String c) {
        if (!validCode(c)) {
            return false;
        }
        code = c;
        unlocked.clear();
        return true;
    }

    public void setAutoLock(int seconds) {
        autoLockSeconds = Math.max(0, Math.min(600, seconds));
    }

    public void setRedstone(boolean allowed) {
        redstone = allowed;
    }

    public void authorize(UUID id, String name) {
        authorized.put(id, name);
    }

    public boolean deauthorize(String name) {
        return authorized.values().removeIf(n -> n.equalsIgnoreCase(name));
    }

    public void save(ValueOutput view) {
        ValueOutput v = view.child("Schloss");
        v.putString("Besitzer", owner == null ? "" : owner.toString());
        v.putString("BesitzerName", ownerName);
        v.putString("Code", code);
        v.putInt("Autosperre", autoLockSeconds);
        v.putInt("Redstone", redstone ? 1 : 0);
        v.putInt("Fehlversuche", failedTotal);
        StringBuilder b = new StringBuilder();
        for (Map.Entry<UUID, String> e : authorized.entrySet()) {
            if (!b.isEmpty()) {
                b.append(';');
            }
            b.append(e.getKey()).append('=').append(e.getValue().replace(";", "").replace("=", ""));
        }
        v.putString("Freigegeben", b.toString());
    }

    public void load(ValueInput view) {
        view.child("Schloss").ifPresent(v -> {
            String o = v.getStringOr("Besitzer", "");
            try {
                owner = o.isEmpty() ? null : UUID.fromString(o);
            } catch (IllegalArgumentException e) {
                owner = null;
            }
            ownerName = v.getStringOr("BesitzerName", "");
            String c = v.getStringOr("Code", "");
            code = validCode(c) ? c : "";
            autoLockSeconds = Math.max(0, Math.min(600, v.getIntOr("Autosperre", 30)));
            redstone = v.getIntOr("Redstone", 0) == 1;
            failedTotal = v.getIntOr("Fehlversuche", 0);
            authorized.clear();
            for (String part : v.getStringOr("Freigegeben", "").split(";")) {
                int eq = part.indexOf('=');
                if (eq > 0) {
                    try {
                        authorized.put(UUID.fromString(part.substring(0, eq)), part.substring(eq + 1));
                    } catch (IllegalArgumentException ignored) {
                        // kaputter Eintrag
                    }
                }
            }
        });
    }
}
