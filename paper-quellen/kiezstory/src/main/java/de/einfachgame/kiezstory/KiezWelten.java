package de.einfachgame.kiezstory;

import de.einfachgame.kiezstory.map.KiezWorld;
import de.einfachgame.techcoreplugin.Worlds;
import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.World;

/**
 * Jeder Spieler hat seine eigene Welt mit seiner Stadt (statt einer großen gemeinsamen Flachwelt).
 *
 * Name der Welt: Präfix + Spieler-UUID ohne Striche, z. B. "kiez_0f3c...". Der Präfix steht in der
 * config.yml (welt-praefix) und wird bei TechCore angemeldet, damit Maschinen in allen diesen Welten gehen.
 *
 * Leere Welten werden nach einigen Minuten entladen (welt-entladen-minuten), damit der Server bei vielen
 * Spielern nicht alle Städte gleichzeitig im Speicher hält.
 */
public final class KiezWelten {
   private final KiezStoryPlugin plugin;
   private final String prefix;
   /** Seit wann ist eine geladene Welt leer? (Welt-UUID -> Zeit in ms) */
   private final Map<UUID, Long> emptySince = new HashMap<>();

   KiezWelten(KiezStoryPlugin plugin) {
      this.plugin = plugin;
      String p = plugin.getConfig().getString("welt-praefix", "kiez_");
      if (p == null || !p.matches("[a-z0-9_\\-]{1,16}")) {
         plugin.getLogger().warning("welt-praefix '" + p + "' ist ungültig (nur a-z, 0-9, _ und -), nehme kiez_");
         p = "kiez_";
      }

      this.prefix = p;
      // Alle Spielerwelten sind TechCore-Welten (Maschinen, Strom, Reaktorkristall-Erz ...).
      Worlds.registerPrefix(this.prefix);
   }

   public String prefix() {
      return this.prefix;
   }

   /** Name der Welt eines Spielers. */
   public String name(UUID owner) {
      return this.prefix + owner.toString().replace("-", "");
   }

   /** Ist das die Welt eines Spielers (Stadt-Welt)? */
   public boolean isCityWorld(World w) {
      return w != null && this.owner(w) != null;
   }

   /** Besitzer einer Spielerwelt oder null. */
   public UUID owner(World w) {
      return w == null ? null : this.ownerOf(w.getName());
   }

   public UUID ownerOf(String worldName) {
      if (worldName == null) {
         return null;
      }

      String n = worldName.toLowerCase(Locale.ROOT);
      if (!n.startsWith(this.prefix) || n.length() != this.prefix.length() + 32) {
         return null;
      }

      String hex = n.substring(this.prefix.length());
      try {
         return new UUID(Long.parseUnsignedLong(hex.substring(0, 16), 16), Long.parseUnsignedLong(hex.substring(16), 16));
      } catch (NumberFormatException e) {
         return null;
      }
   }

   /** Die Welt, wenn sie gerade geladen ist, sonst null. */
   public World loaded(UUID owner) {
      return Bukkit.getWorld(this.name(owner));
   }

   /** Gibt es die Welt schon (geladen oder als Ordner auf der Festplatte)? */
   public boolean exists(UUID owner) {
      return this.loaded(owner) != null || new File(Bukkit.getWorldContainer(), this.name(owner)).isDirectory();
   }

   /** Lädt die Welt des Spielers oder legt sie an (flaches Ödland, die Stadt baut KiezMap darauf). */
   public World load(UUID owner) {
      World w = this.loaded(owner);
      if (w == null) {
         String name = this.name(owner);
         boolean neu = !this.exists(owner);
         this.plugin.getLogger().info((neu ? "Lege Welt an: " : "Lade Welt: ") + name);
         w = KiezWorld.loadOrCreate(name);
         if (w != null) {
            this.plugin.map().applyMood(w);
            w.setAutoSave(true);
         }
      }

      if (w != null) {
         this.emptySince.remove(w.getUID());
      }

      return w;
   }

   /** Einmal pro Minute: Spielerwelten, in denen länger niemand war, entladen. */
   void unloadEmpty() {
      int minutes = this.plugin.getConfig().getInt("welt-entladen-minuten", 5);
      if (minutes <= 0) {
         return;
      }

      long now = System.currentTimeMillis();
      for (World w : Bukkit.getWorlds()) {
         if (!this.isCityWorld(w)) {
            continue;
         }

         if (!w.getPlayers().isEmpty() || this.plugin.map().busy(w.getName()) || this.plugin.isBuilding(this.owner(w))) {
            this.emptySince.remove(w.getUID());
            continue;
         }

         long since = this.emptySince.computeIfAbsent(w.getUID(), k -> now);
         if (now - since >= minutes * 60_000L) {
            this.emptySince.remove(w.getUID());
            this.plugin.beforeUnload(w);
            if (Bukkit.unloadWorld(w, true)) {
               this.plugin.getLogger().info("Leere Spielerwelt entladen: " + w.getName());
            }
         }
      }
   }
}
