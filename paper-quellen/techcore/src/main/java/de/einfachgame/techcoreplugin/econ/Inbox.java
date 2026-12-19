package de.einfachgame.techcoreplugin.econ;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class Inbox {
   public static final int MAX = 30;
   /** KiezCraft: höchstens so viele Nachrichten je Absender an denselben Empfänger pro Minute. */
   public static final int PER_SENDER = 5;
   /** KiezCraft: höchstens so viele Nachrichten von Spielern an einen Empfänger pro Minute (alle Absender zusammen). */
   public static final int PER_RECIPIENT = 20;
   private static final long WINDOW = 60000L;
   private static final Map<UUID, List<String>> BOX = new HashMap();
   private static final Map<String, Deque<Long>> SENT = new HashMap();
   private static File file;
   private static boolean dirty;

   private Inbox() {
   }

   /**
    * KiezCraft: Darf {@code from} jetzt eine Nachricht an {@code to} schicken? Zählt die Nachricht mit. Ohne Grenze
    * ließ sich der Posteingang in Sekunden fluten (Programme, Formulare, 1-Kiezmark-Überweisungen) und echte Post
    * (Zahlungen, Abo-Hinweise) fiel aus den 30 Plätzen.
    */
   public static boolean allow(UUID from, UUID to) {
      if (from == null || from.equals(to)) {
         return true;
      } else {
         long now = System.currentTimeMillis();
         if (SENT.size() > 4096) {
            SENT.values().removeIf((q) -> q.isEmpty() || now - (Long)q.peekLast() > WINDOW);
         }

         Deque<Long> pair = recent(from + ">" + to, now);
         Deque<Long> all = recent("*>" + to, now);
         if (pair.size() < PER_SENDER && all.size() < PER_RECIPIENT) {
            pair.addLast(now);
            all.addLast(now);
            return true;
         } else {
            return false;
         }
      }
   }

   private static Deque<Long> recent(String key, long now) {
      Deque<Long> q = (Deque)SENT.computeIfAbsent(key, (k) -> new ArrayDeque());

      while(!q.isEmpty() && now - (Long)q.peekFirst() > WINDOW) {
         q.removeFirst();
      }

      return q;
   }

   public static void deliver(UUID to, String line) {
      String cut = line.length() > 240 ? line.substring(0, 240) : line;
      List<String> l = (List)BOX.computeIfAbsent(to, (k) -> new ArrayList());
      l.add(cut);

      while(l.size() > 30) {
         l.remove(0);
      }

      dirty = true;
      Player p = Bukkit.getPlayer(to);
      if (p != null) {
         // KiezCraft: auch im Chat gekürzt (vorher bis zu 16.000 Zeichen je Zeile über Programmnamen).
         p.sendMessage(Component.text("✉ " + cut, NamedTextColor.AQUA));
      }

   }

   public static List<String> of(UUID p) {
      return (List)BOX.getOrDefault(p, List.of());
   }

   public static void clear(UUID p) {
      BOX.remove(p);
      dirty = true;
   }

   public static void load(File folder) {
      file = new File(folder, "posteingang.json");
      BOX.clear();
      JsonObject o = JsonStore.read(file);

      try {
         o.entrySet().forEach((e) -> {
            List<String> l = new ArrayList();
            ((JsonElement)e.getValue()).getAsJsonArray().forEach((x) -> l.add(x.getAsString()));
            BOX.put(UUID.fromString((String)e.getKey()), l);
         });
      } catch (RuntimeException ex) {
         JsonStore.broken(file, ex);
      }

   }

   public static void saveIfDirty() {
      if (dirty && file != null) {
         JsonObject o = new JsonObject();
         BOX.forEach((k, v) -> {
            JsonArray a = new JsonArray();
            Objects.requireNonNull(a);
            v.forEach(a::add);
            o.add(k.toString(), a);
         });
         JsonStore.write(file, o);
         dirty = false;
      }
   }
}
