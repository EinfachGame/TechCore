package de.einfachgame.techcore.oil;

import com.mojang.serialization.Codec;
import de.einfachgame.techcore.TechCore;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Ölvorkommen. Jeder Chunk der Oberwelt hat (oder hat nicht) eine feste Ölmenge, die sich aus dem Weltstartwert
 * ergibt: Ölfelder sind zusammenhängende Gebiete über mehrere Chunks, mal klein, mal groß, und es gibt weite
 * Gegenden ganz ohne Öl. Was abgepumpt wurde, merkt sich die Welt (Datei data/techcore_oil.dat), so ist jedes
 * Vorkommen irgendwann leer. Öl wird also nie aus dem Nichts erzeugt.
 */
public final class OilDeposits {

    /** Höchstmenge eines Chunks in mB (500 Eimer). */
    public static final int MAX_PER_CHUNK = 500_000;
    private static final int CELL = 6; // Größe der Ölfeld-Zellen in Chunks

    private OilDeposits() {
    }

    private static double hash(long seed, int x, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        h = (h ^ (h >>> 31)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }

    private static double smooth(long seed, double x, double z) {
        int x0 = (int) Math.floor(x);
        int z0 = (int) Math.floor(z);
        double fx = x - x0;
        double fz = z - z0;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = hash(seed, x0, z0);
        double b = hash(seed, x0 + 1, z0);
        double c = hash(seed, x0, z0 + 1);
        double d = hash(seed, x0 + 1, z0 + 1);
        return (a * (1 - fx) + b * fx) * (1 - fz) + (c * (1 - fx) + d * fx) * fz;
    }

    /** Ursprüngliche Ölmenge eines Chunks (mB), 0 = kein Öl. Nur in der Oberwelt. */
    public static int capacity(ServerLevel level, int cx, int cz) {
        if (level.dimension() != Level.OVERWORLD) {
            return 0;
        }
        long seed = level.getSeed() ^ 0x0151L;
        double v = 0.7 * smooth(seed, cx / (double) CELL, cz / (double) CELL)
                + 0.3 * smooth(seed + 7, cx / 2.5, cz / 2.5);
        double threshold = 0.6;
        if (v <= threshold) {
            return 0;
        }
        double rich = (v - threshold) / (1 - threshold);
        return (int) Math.round(MAX_PER_CHUNK * Math.min(1.0, rich * 1.6));
    }

    /** Was in diesem Chunk noch drin ist. */
    public static int remaining(ServerLevel level, int cx, int cz) {
        return Math.max(0, capacity(level, cx, cz) - Data.get(level).taken(cx, cz));
    }

    /** Nimmt bis zu "amount" mB aus dem Chunk; gibt zurück, wie viel es wirklich war. */
    public static int take(ServerLevel level, int cx, int cz, int amount) {
        int can = Math.min(amount, remaining(level, cx, cz));
        if (can > 0) {
            Data.get(level).add(cx, cz, can);
        }
        return can;
    }

    /** Gespeicherte Fördermengen je Chunk. */
    public static final class Data extends SavedData {
        public static final Codec<Data> CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT)
                .xmap(Data::new, d -> d.taken);
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(
                Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "oil"), Data::new, CODEC, null);

        private final Map<String, Integer> taken;

        public Data() {
            this(new HashMap<>());
        }

        private Data(Map<String, Integer> map) {
            this.taken = new HashMap<>(map);
        }

        static Data get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(TYPE);
        }

        int taken(int cx, int cz) {
            return taken.getOrDefault(cx + "," + cz, 0);
        }

        void add(int cx, int cz, int amount) {
            taken.merge(cx + "," + cz, amount, Integer::sum);
            setDirty();
        }
    }
}
