package de.einfachgame.techcoreplugin.dev;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.einfachgame.techcoreplugin.econ.JsonStore;
import de.einfachgame.techcoreplugin.tile.Tile;
import de.einfachgame.techcoreplugin.tile.TileStore;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class Sites {
   public static final int SITES_PER_SERVER = 3;
   public static final int MAX_PAGES = 20;
   public static final int MAX_PAGE = 6000;
   static final Map<String, Site> SITES = new LinkedHashMap();
   private static File file;
   private static boolean dirty;

   private Sites() {
   }

   public static String domain(String raw) {
      String s = raw.trim().toLowerCase().replace("tech://", "");
      int slash = s.indexOf(47);
      if (slash >= 0) {
         s = s.substring(0, slash);
      }

      if (s.endsWith(".tc")) {
         s = s.substring(0, s.length() - 3);
      }

      return !s.matches("[a-z0-9-]{2,20}") ? null : s + ".tc";
   }

   public static String page(String raw) {
      String s = raw.trim().toLowerCase().replace("tech://", "");
      int slash = s.indexOf(47);
      String p = slash < 0 ? "start" : s.substring(slash + 1);
      if (p.isEmpty()) {
         p = "start";
      }

      return p.matches("[a-z0-9_-]{1,20}") ? p : null;
   }

   public static Site get(String domain) {
      String d = domain(domain);
      return d == null ? null : (Site)SITES.get(d);
   }

   public static List<Site> all() {
      return new ArrayList(SITES.values());
   }

   public static List<Site> of(UUID owner) {
      List<Site> l = new ArrayList();

      for(Site s : SITES.values()) {
         if (s.owner.equals(owner)) {
            l.add(s);
         }
      }

      return l;
   }

   public static int servers(UUID owner) {
      int n = 0;

      for(Tile t : TileStore.get().all()) {
         if (t instanceof ComputerTile c) {
            if (c.model() == ComputerTile.Model.SERVER && c.running() && owner.equals(c.owner())) {
               ++n;
            }
         }
      }

      return n;
   }

   public static boolean online(Site s) {
      return servers(s.owner) > 0;
   }

   public static boolean isOnline(String address) {
      Site s = get(address);
      return s != null && online(s);
   }

   public static String plainText(String address) {
      Site s = get(address);
      String p = page(address);
      if (s != null && p != null && online(s) && s.pages.containsKey(p)) {
         StringBuilder out = new StringBuilder();
         String content = (String)s.pages.get(p);

         for(String line : content.split("\n")) {
            String l = line.trim();
            if (!l.startsWith("[") && !l.equals("---")) {
               l = l.replaceAll("^#+\\s*", "").replace("**", "").replaceAll("^[-*>]\\s*", "");
               if (!l.isEmpty()) {
                  out.append(out.isEmpty() ? "" : " ").append(l);
               }

               if (out.length() >= 200) {
                  break;
               }
            }
         }

         return out.length() > 200 ? out.substring(0, 200) : out.toString();
      } else {
         return null;
      }
   }

   public static String create(UUID owner, String ownerName, String address, String title) {
      String d = domain(address);
      if (d == null) {
         return "Ungültige Adresse: 2 bis 20 Zeichen, nur a-z, 0-9 und -";
      } else {
         Site s = (Site)SITES.get(d);
         if (s != null) {
            if (!s.owner.equals(owner)) {
               return d + " gehört schon " + s.ownerName + ".";
            } else {
               if (!title.isBlank()) {
                  s.title = cutTitle(title);
                  dirty = true;
               }

               return null;
            }
         } else {
            int servers = servers(owner);
            if (of(owner).size() >= servers * 3) {
               return servers == 0 ? "Du brauchst einen Server (Block) mit Strom." : "Deine Server sind voll: 3 Webseiten je Server.";
            } else {
               s = new Site();
               s.domain = d;
               s.owner = owner;
               s.ownerName = ownerName;
               s.title = title.isBlank() ? d : cutTitle(title);
               s.pages.put("start", "# " + s.title + "\nWillkommen auf " + d + "!\n\n[knopf:Über mich](ueber)\n\n[gaestebuch]");
               s.pages.put("ueber", "# Über mich\nHier kannst du etwas über dich schreiben.\n\n[knopf:Zurück](start)");
               SITES.put(d, s);
               dirty = true;
               return null;
            }
         }
      }
   }

   public static String savePage(UUID owner, String domain, String page, String text) {
      Site s = get(domain);
      String p = page(domain + "/" + page);
      if (s != null && s.owner.equals(owner) && p != null) {
         if (!s.pages.containsKey(p) && s.pages.size() >= 20) {
            return "Höchstens 20 Seiten.";
         } else {
            s.pages.put(p, text.length() > 6000 ? text.substring(0, 6000) : text);
            dirty = true;
            return null;
         }
      } else {
         return "Speichern nicht möglich.";
      }
   }

   public static void deletePage(UUID owner, String domain, String page) {
      Site s = get(domain);
      if (s != null && s.owner.equals(owner) && !page.equals("start")) {
         s.pages.remove(page);
         dirty = true;
      }

   }

   public static void deleteSite(UUID owner, String domain) {
      Site s = get(domain);
      if (s != null && s.owner.equals(owner)) {
         SITES.remove(s.domain);
         dirty = true;
      }

   }

   static void changed() {
      dirty = true;
   }

   private static String cutTitle(String title) {
      String t = title.trim().replace('\n', ' ');
      return t.length() > 40 ? t.substring(0, 40) : t;
   }

   /** KiezCraft: Der Besitzer löscht einen Gästebucheintrag (Index in {@link Site#guestbook}); vorher ging das gar nicht. */
   public static boolean removeGuestbookEntry(UUID owner, String domain, int index) {
      Site s = get(domain);
      if (s != null && s.owner.equals(owner) && index >= 0 && index < s.guestbook.size()) {
         s.guestbook.remove(index);
         dirty = true;
         return true;
      } else {
         return false;
      }
   }

   // KiezCraft: Werkzeuge für das Team (/techcoreadmin webseite …), unabhängig vom Besitzer.

   public static boolean adminDelete(String domain) {
      Site s = get(domain);
      if (s == null) {
         return false;
      } else {
         deleteSite(s.owner, s.domain);
         return true;
      }
   }

   public static String adminDeletePage(String domain, String page) {
      Site s = get(domain);
      if (s == null) {
         return "Webseite nicht gefunden.";
      } else if (!s.pages.containsKey(page)) {
         return "Seite nicht gefunden.";
      } else {
         if (page.equals("start")) {
            s.pages.put("start", "# " + s.title + "\nDiese Seite wurde vom Team geleert.");
         } else {
            s.pages.remove(page);
         }

         dirty = true;
         return null;
      }
   }

   public static boolean adminClearGuestbook(String domain) {
      Site s = get(domain);
      if (s == null) {
         return false;
      } else {
         s.guestbook.clear();
         dirty = true;
         return true;
      }
   }

   public static boolean adminTitle(String domain, String title) {
      Site s = get(domain);
      if (s != null && !title.isBlank()) {
         s.title = cutTitle(title);
         dirty = true;
         return true;
      } else {
         return false;
      }
   }

   public static void load(File folder) {
      file = new File(folder, "webseiten.json");
      SITES.clear();
      JsonObject o = JsonStore.read(file);
      if (o.has("sites")) {
         // KiezCraft: Ein kaputter Eintrag hielt vorher das ganze Plugin an (Abos und App Store luden nicht mehr).
         try {
            for(JsonElement e : o.getAsJsonArray("sites")) {
               JsonObject j = e.getAsJsonObject();
               Site s = new Site();
               s.domain = j.get("domain").getAsString();
               s.owner = UUID.fromString(j.get("owner").getAsString());
               s.ownerName = j.get("ownerName").getAsString();
               s.title = j.get("title").getAsString();
               j.getAsJsonObject("pages").entrySet().forEach((p) -> s.pages.put((String)p.getKey(), ((JsonElement)p.getValue()).getAsString()));
               j.getAsJsonArray("guestbook").forEach((g) -> s.guestbook.add(g.getAsString()));
               s.visits = j.get("visits").getAsLong();
               s.income = j.get("income").getAsLong();
               SITES.put(s.domain, s);
            }
         } catch (RuntimeException ex) {
            JsonStore.broken(file, ex);
         }

      }
   }

   public static void saveIfDirty() {
      if (dirty && file != null) {
         JsonArray a = new JsonArray();

         for(Site s : SITES.values()) {
            JsonObject j = new JsonObject();
            j.addProperty("domain", s.domain);
            j.addProperty("owner", s.owner.toString());
            j.addProperty("ownerName", s.ownerName);
            j.addProperty("title", s.title);
            JsonObject p = new JsonObject();
            s.pages.forEach(p::addProperty);
            j.add("pages", p);
            JsonArray g = new JsonArray();
            s.guestbook.forEach(g::add);
            j.add("guestbook", g);
            j.addProperty("visits", s.visits);
            j.addProperty("income", s.income);
            a.add(j);
         }

         JsonObject o = new JsonObject();
         o.add("sites", a);
         JsonStore.write(file, o);
         dirty = false;
      }
   }

   public static final class Site {
      public String domain;
      public UUID owner;
      public String ownerName;
      public String title;
      public final Map<String, String> pages = new LinkedHashMap();
      public final List<String> guestbook = new ArrayList();
      public long visits;
      public long income;
   }
}
