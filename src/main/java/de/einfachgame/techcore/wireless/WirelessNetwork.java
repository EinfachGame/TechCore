package de.einfachgame.techcore.wireless;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Funknetz (nur auf dem Server). Funksender melden sich hier mit Kanal und Zustand an; Funkempfänger fragen, ob auf
 * ihrem Kanal ein eingeschalteter Sender in Reichweite ist (256 Blöcke, gleiche Dimension). Fernbedienungen schalten
 * einen Kanal in der ganzen Dimension. Die Fernbedienungs-Zustände gelten bis zum Neustart des Servers.
 */
public final class WirelessNetwork {

    public static final int CHANNELS = 64;
    public static final int RANGE = 256;

    private record Sender(int channel, boolean on) {
    }

    private static final Map<ResourceKey<Level>, Map<BlockPos, Sender>> SENDERS = new HashMap<>();
    private static final Map<ResourceKey<Level>, Set<Integer>> REMOTE = new HashMap<>();

    private WirelessNetwork() {
    }

    public static void updateSender(Level world, BlockPos pos, int channel, boolean on) {
        SENDERS.computeIfAbsent(world.dimension(), k -> new HashMap<>()).put(pos.immutable(), new Sender(channel, on));
    }

    public static void removeSender(Level world, BlockPos pos) {
        Map<BlockPos, Sender> m = SENDERS.get(world.dimension());
        if (m != null) {
            m.remove(pos);
        }
    }

    /** Ist der Kanal am Ort des Empfängers eingeschaltet? */
    public static boolean isOn(Level world, BlockPos receiver, int channel) {
        Set<Integer> remote = REMOTE.get(world.dimension());
        if (remote != null && remote.contains(channel)) {
            return true;
        }
        Map<BlockPos, Sender> m = SENDERS.get(world.dimension());
        if (m == null) {
            return false;
        }
        long r2 = (long) RANGE * RANGE;
        for (Map.Entry<BlockPos, Sender> e : m.entrySet()) {
            if (e.getValue().on() && e.getValue().channel() == channel && e.getKey().distSqr(receiver) <= r2) {
                return true;
            }
        }
        return false;
    }

    /** Fernbedienung: Kanal umschalten. Gibt den neuen Zustand zurück. */
    public static boolean toggleRemote(Level world, int channel) {
        Set<Integer> set = REMOTE.computeIfAbsent(world.dimension(), k -> new HashSet<>());
        if (!set.remove(channel)) {
            set.add(channel);
            return true;
        }
        return false;
    }

    public static boolean remoteOn(Level world, int channel) {
        Set<Integer> set = REMOTE.get(world.dimension());
        return set != null && set.contains(channel);
    }

    /** Zahl der Sender auf einem Kanal (für die Anzeige). */
    public static int senderCount(Level world, int channel) {
        Map<BlockPos, Sender> m = SENDERS.get(world.dimension());
        if (m == null) {
            return 0;
        }
        int n = 0;
        for (Sender s : m.values()) {
            if (s.channel() == channel) {
                n++;
            }
        }
        return n;
    }

    /** Beim Server-Stopp alles vergessen (keine Speicherlecks zwischen Welten). */
    public static void clear() {
        SENDERS.clear();
        REMOTE.clear();
    }
}
