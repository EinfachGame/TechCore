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
   private final File fieldFile;
   private final Logger log;
   private final Map<UUID, PlayerData> cache = new HashMap();
   /** KiezCraft: vergebene Felder, Feldnummer -> Besitzer (felder.yml). */
   private final Map<Integer, UUID> fields = new HashMap<>();

   public DataStore(File dataFolder, Logger log) {
      this.folder = new File(dataFolder, "spieler");
      this.fieldFile = new File(dataFolder, "felder.yml");
      this.log = log;
      this.folder.mkdirs();
      this.loadFields();
      this.rebuildFields();
   }

   /**
    * KiezCraft: Felder aus den Spielerdateien nachtragen, die in felder.yml fehlen (z. B. wenn die Datei
    * kaputt war). Sonst könnte ein neuer Spieler das Feld eines anderen bekommen, der lange offline ist.
    */
   private void rebuildFields() {
      File[] files = this.folder.listFiles((dir, n) -> n.endsWith(".json"));
      if (files == null) {
         return;
      }

      int added = 0;
      for(File f : files) {
         try {
            PlayerData d = (PlayerData)this.gson.fromJson(Files.readString(f.toPath(), StandardCharsets.UTF_8), PlayerData.class);
            UUID id = UUID.fromString(f.getName().replace(".json", ""));
            if (d != null && d.fieldVersion == PlayerData.FIELD_VERSION && d.plot >= 0 && !this.fields.containsKey(d.plot)) {
               this.fields.put(d.plot, id);
               ++added;
            }
         } catch (Exception ignored) {
            // unlesbare Datei: wird beim Laden des Spielers gemeldet und gesichert
         }
      }

      if (added > 0) {
         this.log.warning("KiezStory: " + added + " Feld(er) fehlten in felder.yml und wurden aus den Spielerdateien nachgetragen.");
         this.saveFields();
      }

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

   private void loadFields() {
      YamlConfiguration y = new YamlConfiguration();
      if (this.fieldFile.exists()) {
         try {
            y.load(this.fieldFile);
         } catch (Exception e) {
            this.log.severe("KiezStory: felder.yml ist unlesbar: " + e.getMessage());
            this.keepBroken(this.fieldFile);
         }
      }

      ConfigurationSection s = y.getConfigurationSection("felder");
      if (s != null) {
         for(String key : s.getKeys(false)) {
            try {
               String[] xz = key.split(",");
               this.fields.put(Plots.index(Integer.parseInt(xz[0].trim()), Integer.parseInt(xz[1].trim())), UUID.fromString(s.getString(key, "")));
            } catch (RuntimeException ex) {
               this.log.warning("felder.yml: Eintrag " + key + " ist unlesbar und wird übersprungen.");
            }
         }
      }

   }

   private void saveFields() {
      YamlConfiguration y = new YamlConfiguration();
      y.options().setHeader(List.of("Vergebene TechCore-Felder (je 512 x 512 Blöcke): \"feldX,feldZ\": Spieler-UUID", "Von Hand nur bei gestopptem Server ändern."));

      for(Map.Entry<Integer, UUID> e : this.fields.entrySet()) {
         y.set("felder." + Plots.name(e.getKey()), e.getValue().toString());
      }

      try {
         writeAtomic(this.fieldFile, y.saveToString());
      } catch (IOException e) {
         this.log.warning("felder.yml konnte nicht gespeichert werden: " + e.getMessage());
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
         if (d.plot >= 0) {
            this.log.info("KiezStory: " + d.name + " hatte ein Grundstück im alten Raster, bekommt beim nächsten Betreten ein neues 512er-Feld.");
            d.startPaid = true;
         }

         d.plot = -1;
         d.built = false;
         d.houses.clear();
         d.cityNeon.clear();
         d.lotsUsed = 0;
         d.hasLast = false;
         d.fieldVersion = PlayerData.FIELD_VERSION;
         changed = true;
      } else if (d.plot >= 0 && !d.uuid.equals(this.fields.get(d.plot))) {
         UUID other = (UUID)this.fields.get(d.plot);
         if (other == null) {
            this.fields.put(d.plot, d.uuid);
            this.saveFields();
            this.log.info("KiezStory: Feld " + Plots.name(d.plot) + " von " + d.name + " wieder eingetragen.");
         } else {
            this.log.warning("KiezStory: Feld " + Plots.name(d.plot) + " gehört laut felder.yml " + other + ", nicht " + d.name + ". " + d.name + " bekommt ein neues Feld.");
            d.plot = -1;
            d.built = false;
            d.houses.clear();
            d.cityNeon.clear();
            d.lotsUsed = 0;
            d.hasLast = false;
            changed = true;
         }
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

   /**
    * KiezCraft: freies Feld wie bei Prison, zufällig aus dem innersten Ring mit freien Feldern.
    * Die vier Spawnfelder um den Nullpunkt bleiben frei.
    */
   public int takeField(UUID owner) {
      for(int ring = 1; ring < 1023; ++ring) {
         List<Integer> free = new ArrayList<>();

         for(int fx = -ring - 1; fx <= ring; ++fx) {
            for(int fz = -ring - 1; fz <= ring; ++fz) {
               int n = Plots.index(fx, fz);
               if (!Plots.reserved(fx, fz) && !this.fields.containsKey(n)) {
                  free.add(n);
               }
            }
         }

         if (!free.isEmpty()) {
            int n = (Integer)free.get(ThreadLocalRandom.current().nextInt(free.size()));
            this.fields.put(n, owner);
            this.saveFields();
            return n;
         }
      }

      throw new IllegalStateException("Kein freies TechCore-Feld mehr");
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

   /** Besitzer des Feldes (UUID) oder null, auch wenn er offline ist. */
   public UUID ownerId(int plot) {
      return plot < 0 ? null : (UUID)this.fields.get(plot);
   }

   /** Daten des Feldbesitzers (lädt sie bei Bedarf von der Platte) oder null. */
   public PlayerData ownerOf(int plot) {
      UUID id = this.ownerId(plot);
      return id == null ? null : this.get(id);
   }
}
