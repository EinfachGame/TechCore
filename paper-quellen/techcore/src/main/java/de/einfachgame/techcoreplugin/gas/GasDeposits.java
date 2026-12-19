package de.einfachgame.techcoreplugin.gas;

import java.util.HashMap;
import java.util.Map;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public final class GasDeposits {
   public static final int MAX_PER_CHUNK = 300000;
   private static final int CELL = 5;
   private static final NamespacedKey K_KEYS = new NamespacedKey("techcore", "gas_chunks");
   private static final NamespacedKey K_TAKEN = new NamespacedKey("techcore", "gas_entnommen");
   private static final Map<World, Map<Long, Integer>> TAKEN = new HashMap();

   private GasDeposits() {
   }

   public static int capacity(World w, int cx, int cz) {
      if (w.getEnvironment() != Environment.NORMAL) {
         return 0;
      } else {
         double fx = (double)cx / (double)5.0F;
         double fz = (double)cz / (double)5.0F;
         int x0 = (int)Math.floor(fx);
         int z0 = (int)Math.floor(fz);
         double tx = smooth(fx - (double)x0);
         double tz = smooth(fz - (double)z0);
         long seed = w.getSeed();
         double a = rand(seed, x0, z0);
         double b = rand(seed, x0 + 1, z0);
         double c = rand(seed, x0, z0 + 1);
         double d = rand(seed, x0 + 1, z0 + 1);
         double n = (a * ((double)1.0F - tx) + b * tx) * ((double)1.0F - tz) + (c * ((double)1.0F - tx) + d * tx) * tz;
         return n < 0.66 ? 0 : (int)Math.round((n - 0.66) / 0.34 * (double)300000.0F);
      }
   }

   public static int remaining(World w, int cx, int cz) {
      return Math.max(0, capacity(w, cx, cz) - (Integer)taken(w).getOrDefault(key(cx, cz), 0));
   }

   public static int take(World w, int cx, int cz, int want) {
      int got = Math.min(want, remaining(w, cx, cz));
      if (got > 0) {
         taken(w).merge(key(cx, cz), got, Integer::sum);
      }

      return got;
   }

   private static Map<Long, Integer> taken(World w) {
      return (Map)TAKEN.computeIfAbsent(w, GasDeposits::load);
   }

   private static Map<Long, Integer> load(World w) {
      Map<Long, Integer> m = new HashMap();
      PersistentDataContainer c = w.getPersistentDataContainer();
      long[] keys = (long[])c.get(K_KEYS, PersistentDataType.LONG_ARRAY);
      int[] vals = (int[])c.get(K_TAKEN, PersistentDataType.INTEGER_ARRAY);
      if (keys != null && vals != null) {
         for(int i = 0; i < Math.min(keys.length, vals.length); ++i) {
            m.put(keys[i], vals[i]);
         }
      }

      return m;
   }

   public static void saveAll() {
      for(Map.Entry<World, Map<Long, Integer>> e : TAKEN.entrySet()) {
         long[] keys = new long[((Map)e.getValue()).size()];
         int[] vals = new int[keys.length];
         int i = 0;

         for(Map.Entry<Long, Integer> k : e.getValue().entrySet()) {
            keys[i] = (Long)k.getKey();
            vals[i++] = (Integer)k.getValue();
         }

         PersistentDataContainer c = ((World)e.getKey()).getPersistentDataContainer();
         c.set(K_KEYS, PersistentDataType.LONG_ARRAY, keys);
         c.set(K_TAKEN, PersistentDataType.INTEGER_ARRAY, vals);
      }

   }

   private static long key(int cx, int cz) {
      return (long)cx & 4294967295L | ((long)cz & 4294967295L) << 32;
   }

   private static double smooth(double t) {
      return t * t * ((double)3.0F - (double)2.0F * t);
   }

   private static double rand(long seed, int x, int z) {
      long h = seed ^ 1783677150L ^ (long)x * -7046029254386353131L ^ (long)z * -4417276706812531889L;
      h ^= h >>> 33;
      h *= -49064778989728563L;
      h ^= h >>> 33;
      h *= -4265267296055464877L;
      h ^= h >>> 33;
      return (double)(h >>> 11) / (double)9.007199E15F;
   }
}
