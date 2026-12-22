package de.einfachgame.techcoreplugin;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * KiezCraft: TechCore wirkt nur in eigenen Welten (Liste "welten" in config.yml).
 * Ein Spielmodus (KiezStory) kann zusätzlich eine Welt anmelden und einen Schutz setzen,
 * damit Atombombe, Kernschmelze und Autos das eigene Feld nicht verlassen.
 */
public final class Worlds {
   public interface Guard {
      /** Darf eine Wirkung, die bei origin beginnt (Atombombe, Kernschmelze), den Block target verändern? */
      default boolean canAffect(Location origin, Block target) {
         return true;
      }

      /** Darf ein Auto von from nach to fahren? */
      default boolean canDrive(Location from, Location to) {
         return true;
      }
   }

   /** Hinweis, wenn jemand TechCore-Teile außerhalb der TechCore-Welt benutzen will. */
   public static final String HINT = "TechCore-Teile funktionieren nur in der TechCore-Welt. Hin kommst du mit /techcore.";
   private static final Guard OPEN = new Guard() {
   };
   private static final Set<String> NAMES = new HashSet<>();
   /** Welten, deren Name so anfängt, sind ebenfalls TechCore-Welten (z. B. die Spielerwelten "kiez_..." von KiezStory). */
   private static final Set<String> PREFIXES = new HashSet<>();
   /** Wird bei jedem Block-Ereignis gefragt, darum je Welt zwischengespeichert. */
   private static final Map<UUID, Boolean> CACHE = new ConcurrentHashMap<>();
   private static boolean everywhere;
   private static Guard guard = OPEN;

   private Worlds() {
   }

   static void load(FileConfiguration config) {
      NAMES.clear();
      PREFIXES.clear();
      CACHE.clear();
      everywhere = false;
      List<String> list = config.getStringList("welten");
      if (list.isEmpty()) {
         list = List.of("techcore");
      }

      for (String name : list) {
         if (name.equals("*")) {
            everywhere = true;
         } else {
            NAMES.add(name.toLowerCase(Locale.ROOT));
         }
      }
   }

   /** Meldet eine Welt als TechCore-Welt an (vor dem Erstellen aufrufen, damit Erze mit generiert werden). */
   public static void register(String worldName) {
      NAMES.add(worldName.toLowerCase(Locale.ROOT));
      CACHE.clear();
   }

   /** Meldet alle Welten an, deren Name mit prefix beginnt (vor dem Erstellen aufrufen). */
   public static void registerPrefix(String prefix) {
      if (prefix != null && !prefix.isEmpty()) {
         PREFIXES.add(prefix.toLowerCase(Locale.ROOT));
         CACHE.clear();
      }
   }

   private static boolean matches(String worldName) {
      String n = worldName.toLowerCase(Locale.ROOT);
      if (NAMES.contains(n)) {
         return true;
      }

      for (String p : PREFIXES) {
         if (n.startsWith(p)) {
            return true;
         }
      }

      return false;
   }

   public static boolean active(World w) {
      if (w == null) {
         return false;
      } else if (everywhere) {
         return true;
      } else {
         Boolean known = CACHE.get(w.getUID());
         if (known == null) {
            known = matches(w.getName());
            CACHE.put(w.getUID(), known);
         }

         return known;
      }
   }

   public static boolean active(Block b) {
      return b != null && active(b.getWorld());
   }

   public static boolean active(Location l) {
      return l != null && active(l.getWorld());
   }

   public static Set<String> names() {
      return Set.copyOf(NAMES);
   }

   public static void setGuard(Guard g) {
      guard = g == null ? OPEN : g;
   }

   public static Guard guard() {
      return guard;
   }
}
