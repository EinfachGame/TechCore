package de.einfachgame.kiezstory;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class DataStore {
   private final Gson gson = (new GsonBuilder()).setPrettyPrinting().create();
   private final File folder;
   private final Logger log;
   private final Map<UUID, PlayerData> cache = new HashMap();

   public DataStore(File dataFolder, Logger log) {
      this.folder = new File(dataFolder, "spieler");
      this.log = log;
      this.folder.mkdirs();
   }

   /** Erst in eine Hilfsdatei schreiben, dann umbenennen: ein Absturz beim Schreiben hinterlässt keine halbe Datei. */
   private static void writeAtomic(File f, String text) throws IOException {
      File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
      Files.writeString(tmp.toPath(), text, StandardCharsets.UTF_8);
      Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING);
   }

   /** Unlesbare Datei beiseitelegen, bevor sie beim nächsten Speichern überschrieben wird. */
   private void keepBroken(File f) {
      try {
         File copy = new File(f.getParentFile(), f.getName() + ".kaputt-" + System.currentTimeMillis());
         Files.copy(f.toPath(), copy.toPath(), StandardCopyOption.REPLACE_EXISTING);
         this.log.severe("KiezStory: Kopie der kaputten Datei liegt unter " + copy.getName());
      } catch (IOException e) {
         this.log.severe("KiezStory: " + f.getName() + " konnte nicht gesichert werden: " + e.getMessage());
      }

   }

   public PlayerData get(Player p) {
      PlayerData d = this.get(p.getUniqueId());
      d.name = p.getName();
      return d;
   }

   public PlayerData get(UUID id) {
      return (PlayerData)this.cache.computeIfAbsent(id, this::load);
   }

   /** Nur schon geladene Daten, ohne von der Platte zu lesen. */
   public PlayerData cached(UUID id) {
      return (PlayerData)this.cache.get(id);
   }

   public PlayerData byName(String name) {
      for(PlayerData d : this.cache.values()) {
         if (name.equalsIgnoreCase(d.name)) {
            return d;
         }
      }

      File[] files = this.folder.listFiles((dir, n) -> n.endsWith(".json"));
      if (files != null) {
         for(File f : files) {
            try {
               UUID id = UUID.fromString(f.getName().replace(".json", ""));
               PlayerData d = this.get(id);
               if (name.equalsIgnoreCase(d.name)) {
                  return d;
               }
            } catch (IllegalArgumentException var9) {
            }
         }
      }

      return null;
   }

   private PlayerData load(UUID id) {
      File f = new File(this.folder, String.valueOf(id) + ".json");
      PlayerData d = null;
      if (f.exists()) {
         try {
            d = (PlayerData)this.gson.fromJson(Files.readString(f.toPath(), StandardCharsets.UTF_8), PlayerData.class);
         } catch (Exception e) {
            Logger var10000 = this.log;
            String var10001 = f.getName();
            var10000.severe("Spielerdaten " + var10001 + " konnten nicht gelesen werden: " + e.getMessage());
            this.keepBroken(f);
         }
      }

      if (d == null) {
         d = new PlayerData();
         d.uuid = id;
         d.fieldVersion = PlayerData.FIELD_VERSION;
         return d;
      } else {
         d.uuid = id;
         if (d.houses == null) {
            d.houses = new ArrayList();
         }

         if (d.cityNeon == null) {
            d.cityNeon = new ArrayList();
         }

         this.upgrade(d);
         return d;
      }
   }

   /** KiezCraft: alte Daten (256er-Raster, Kiezmark im Spielerstand) auf den neuen Stand bringen. */
   private void upgrade(PlayerData d) {
      boolean changed = false;
      if (d.fieldVersion != PlayerData.FIELD_VERSION) {
         // Früher lag die Stadt in einer gemeinsamen Welt. Jetzt bekommt jeder seine eigene Welt:
         // Kapitel, Aufträge und Kiezmark bleiben, die Stadt wird beim nächsten /techcore neu gebaut.
         if (d.plot >= 0) {
            this.log.info("KiezStory: " + d.name + " hatte eine Stadt in der gemeinsamen Welt, bekommt beim nächsten Betreten eine eigene Welt.");
            d.startPaid = true;
         }

         d.plot = -1;
         d.built = false;
         d.houses.clear();
         d.cityNeon.clear();
         d.lotsUsed = 0;
         d.neubauten = 0;
         d.hasLast = false;
         d.fieldVersion = PlayerData.FIELD_VERSION;
         changed = true;
      }

      if (d.kiezmark > 0L) {
         TechCoreBridge.credit(d.uuid, d.name, d.kiezmark, "Übertrag aus KiezStory");
         this.log.info("KiezStory: " + d.kiezmark + " Kiezmark von " + d.name + " aufs TechCore-Konto übertragen.");
         d.kiezmark = 0L;
         d.startPaid = true;
         changed = true;
      }

      if (changed) {
         this.save(d);
      }

   }

   public void save(PlayerData d) {
      try {
         writeAtomic(new File(this.folder, String.valueOf(d.uuid) + ".json"), this.gson.toJson(d));
      } catch (IOException e) {
         String var10001 = d.name;
         this.log.warning("Spielerdaten von " + var10001 + " konnten nicht gespeichert werden: " + e.getMessage());
      }

   }

   public void saveAll() {
      this.cache.values().forEach(this::save);
   }

   public Iterable<PlayerData> loaded() {
      return this.cache.values();
   }

}
