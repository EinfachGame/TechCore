package de.einfachgame.techcoreplugin.econ;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

public final class Bank {
   public static final int MAX_HISTORY = 30;
   private static final Gson GSON = (new GsonBuilder()).create();
   private static final Map<UUID, Long> BALANCE = new HashMap();
   private static final Map<UUID, String> NAMES = new HashMap();
   private static final Map<UUID, List<String>> HISTORY = new HashMap();
   public static final Map<Material, Integer> VALUES = new LinkedHashMap();
   private static File file;
   private static boolean dirty;

   private Bank() {
   }

   public static long balance(UUID p) {
      return (Long)BALANCE.getOrDefault(p, 0L);
   }

   public static void rememberName(UUID p, String name) {
      // KiezCraft: Ein Name gehört nur einem Konto. Hat jemand seinen Namen geändert und ein anderer heißt jetzt so,
      // landeten Überweisungen und Programm-Nachrichten sonst womöglich beim alten Namensträger.
      if (NAMES.entrySet().removeIf((e) -> !((UUID)e.getKey()).equals(p) && ((String)e.getValue()).equalsIgnoreCase(name))) {
         dirty = true;
      }

      if (!name.equals(NAMES.put(p, name))) {
         dirty = true;
      }

   }

   public static String nameOf(UUID p) {
      String n = (String)NAMES.get(p);
      if (n != null) {
         return n;
      } else {
         OfflinePlayer op = Bukkit.getOfflinePlayer(p);
         return op.getName() == null ? "?" : op.getName();
      }
   }

   public static UUID byName(String name) {
      Player online = Bukkit.getPlayerExact(name);
      if (online != null) {
         rememberName(online.getUniqueId(), online.getName());
         return online.getUniqueId();
      }

      for(Map.Entry<UUID, String> e : NAMES.entrySet()) {
         if (((String)e.getValue()).equalsIgnoreCase(name)) {
            return (UUID)e.getKey();
         }
      }

      return null;
   }

   public static boolean add(UUID p, long amount, String text) {
      long now = balance(p);
      if (now + amount < 0L) {
         return false;
      } else {
         BALANCE.put(p, now + amount);
         List<String> h = (List)HISTORY.computeIfAbsent(p, (k) -> new ArrayList());
         h.add((amount >= 0L ? "+" : "") + amount + " Kiezmark  " + text);

         while(h.size() > 30) {
            h.remove(0);
         }

         dirty = true;
         return true;
      }
   }

   /**
    * KiezCraft: Gutschrift, die sich mit der letzten Buchung zusammenfasst, wenn diese denselben Text hat
    * (z. B. Steuern alle paar Minuten). So bleibt der Kontoauszug (30 Einträge) lesbar.
    */
   public static boolean addMerged(UUID p, long amount, String text) {
      List<String> h = (List)HISTORY.get(p);
      String suffix = " Kiezmark  " + text;
      if (amount > 0L && h != null && !h.isEmpty()) {
         String last = (String)h.get(h.size() - 1);
         if (last.startsWith("+") && last.endsWith(suffix)) {
            try {
               long before = Long.parseLong(last.substring(1, last.length() - suffix.length()));
               BALANCE.put(p, balance(p) + amount);
               h.set(h.size() - 1, "+" + (before + amount) + suffix);
               dirty = true;
               return true;
            } catch (NumberFormatException var9) {
            }
         }
      }

      return add(p, amount, text);
   }

   public static boolean transfer(UUID from, UUID to, long amount, String textFrom, String textTo) {
      if (amount > 0L && !from.equals(to) && balance(from) >= amount) {
         add(from, -amount, textFrom);
         add(to, amount, textTo);
         return true;
      } else {
         return false;
      }
   }

   public static List<String> history(UUID p) {
      return (List)HISTORY.getOrDefault(p, List.of());
   }

   public static void load(File dataFolder) {
      file = new File(dataFolder, "bank.json");
      BALANCE.clear();
      NAMES.clear();
      HISTORY.clear();
      if (file.exists()) {
         try {
            JsonObject o = JsonParser.parseString(Files.readString(file.toPath(), StandardCharsets.UTF_8)).getAsJsonObject();

            for(JsonElement e : o.getAsJsonArray("accounts")) {
               JsonObject a = e.getAsJsonObject();
               UUID id = UUID.fromString(a.get("uuid").getAsString());
               BALANCE.put(id, a.get("balance").getAsLong());
               NAMES.put(id, a.get("name").getAsString());
               List<String> h = new ArrayList();
               a.getAsJsonArray("history").forEach((x) -> h.add(x.getAsString()));
               HISTORY.put(id, h);
            }
         } catch (RuntimeException | IOException ex) {
            // KiezCraft: Teilweise gelesen? Dann die Datei nicht mit dem Rest überschreiben (Kontostände weg).
            JsonStore.broken(file, ex);
         }

      }
   }

   public static void saveIfDirty() {
      if (dirty) {
         save();
      }

   }

   public static void save() {
      if (file != null) {
         JsonArray accounts = new JsonArray();
         Set<UUID> ids = new HashSet(BALANCE.keySet());
         ids.addAll(NAMES.keySet());

         for(UUID id : ids) {
            JsonObject a = new JsonObject();
            a.addProperty("uuid", id.toString());
            a.addProperty("name", (String)NAMES.getOrDefault(id, "?"));
            a.addProperty("balance", (Number)BALANCE.getOrDefault(id, 0L));
            JsonArray h = new JsonArray();
            HISTORY.getOrDefault(id, List.of()).forEach(h::add);
            a.add("history", h);
            accounts.add(a);
         }

         JsonObject o = new JsonObject();
         o.add("accounts", accounts);
         JsonStore.write(file, o);
         dirty = false;
      }
   }

   static Gson gson() {
      return GSON;
   }

   static {
      String[][] table = new String[][]{{"coal", "1"}, {"charcoal", "1"}, {"redstone", "1"}, {"quartz", "2"}, {"amethyst_shard", "2"}, {"lapis_lazuli", "2"}, {"raw_copper", "2"}, {"copper_ingot", "2"}, {"raw_iron", "5"}, {"iron_ingot", "5"}, {"raw_gold", "10"}, {"gold_ingot", "10"}, {"emerald", "25"}, {"diamond", "40"}, {"netherite_scrap", "60"}, {"ancient_debris", "60"}, {"netherite_ingot", "250"}, {"coal_ore", "1"}, {"deepslate_coal_ore", "1"}, {"copper_ore", "4"}, {"deepslate_copper_ore", "4"}, {"iron_ore", "5"}, {"deepslate_iron_ore", "5"}, {"gold_ore", "10"}, {"deepslate_gold_ore", "10"}, {"nether_gold_ore", "3"}, {"nether_quartz_ore", "2"}, {"redstone_ore", "4"}, {"deepslate_redstone_ore", "4"}, {"lapis_ore", "8"}, {"deepslate_lapis_ore", "8"}, {"emerald_ore", "25"}, {"deepslate_emerald_ore", "25"}, {"diamond_ore", "40"}, {"deepslate_diamond_ore", "40"}, {"coal_block", "9"}, {"iron_block", "45"}, {"gold_block", "90"}, {"diamond_block", "360"}, {"emerald_block", "225"}, {"lapis_block", "18"}, {"redstone_block", "9"}, {"raw_iron_block", "45"}, {"raw_gold_block", "90"}, {"raw_copper_block", "18"}, {"netherite_block", "2250"}};

      for(String[] row : table) {
         Material m = Material.matchMaterial(row[0]);
         if (m != null) {
            VALUES.put(m, Integer.parseInt(row[1]));
         }
      }

   }
}
