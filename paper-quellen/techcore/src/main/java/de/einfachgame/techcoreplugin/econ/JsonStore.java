package de.einfachgame.techcoreplugin.econ;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.Bukkit;

public final class JsonStore {
   /** KiezCraft: Dateien, die beim Laden fehlerhaft waren. Sie werden bis zum Neustart nicht überschrieben. */
   private static final Set<String> BLOCKED = new HashSet<>();

   private JsonStore() {
   }

   public static JsonObject read(File f) {
      if (!f.exists()) {
         return new JsonObject();
      } else {
         try {
            return JsonParser.parseString(Files.readString(f.toPath(), StandardCharsets.UTF_8)).getAsJsonObject();
         } catch (RuntimeException | IOException e) {
            broken(f, e);
            return new JsonObject();
         }
      }
   }

   /**
    * KiezCraft: Eine Datei ließ sich nicht (ganz) lesen. Kopie beiseitelegen und die Datei bis zum Neustart nicht mehr
    * schreiben: sonst ersetzt der nächste Speichervorgang den guten Rest der Datei durch das, was gelesen wurde
    * (z. B. alle App-Käufe weg, weil ein App-Eintrag kaputt war). Das Team repariert die Datei und startet neu.
    */
   public static void broken(File f, Exception e) {
      Bukkit.getLogger().severe("TechCore: " + f.getName() + " fehlerhaft: " + String.valueOf(e));
      if (BLOCKED.add(f.getAbsolutePath())) {
         keepBroken(f);
         Bukkit.getLogger().severe("TechCore: " + f.getName() + " wird bis zum nächsten Neustart nicht überschrieben. Änderungen aus dieser Laufzeit gehen beim Neustart verloren. Bitte die Datei prüfen und reparieren.");
      }

   }

   /** Legt eine unlesbare Datei als Kopie beiseite, bevor sie beim nächsten Speichern überschrieben wird. */
   public static void keepBroken(File f) {
      try {
         File copy = new File(f.getParentFile(), f.getName() + ".kaputt-" + System.currentTimeMillis());
         Files.copy(f.toPath(), copy.toPath(), StandardCopyOption.REPLACE_EXISTING);
         Bukkit.getLogger().severe("TechCore: Kopie der kaputten Datei liegt unter " + copy.getName());
      } catch (IOException e) {
         Bukkit.getLogger().severe("TechCore: " + f.getName() + " konnte nicht gesichert werden: " + String.valueOf(e));
      }

   }

   public static void write(File f, JsonObject o) {
      if (BLOCKED.contains(f.getAbsolutePath())) {
         return;
      }

      try {
         f.getParentFile().mkdirs();
         File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
         Files.writeString(tmp.toPath(), o.toString(), StandardCharsets.UTF_8);
         Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING);
      } catch (IOException e) {
         Logger var10000 = Bukkit.getLogger();
         String var10001 = f.getName();
         var10000.severe("TechCore: " + var10001 + " konnte nicht gespeichert werden: " + String.valueOf(e));
      }

   }
}
