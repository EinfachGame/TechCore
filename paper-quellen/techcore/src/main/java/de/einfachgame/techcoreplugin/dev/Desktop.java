package de.einfachgame.techcoreplugin.dev;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.einfachgame.techcoreplugin.econ.Bank;
import de.einfachgame.techcoreplugin.econ.Inbox;
import de.einfachgame.techcoreplugin.econ.Steuer;
import de.einfachgame.techcoreplugin.ui.Ask;
import de.einfachgame.techcoreplugin.ui.Menu;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

public class Desktop extends Menu {
   private final ComputerTile pc;
   static final Map<String, Info> INFO = new LinkedHashMap();

   public Desktop(Player p, ComputerTile pc) {
      super(p, "TechOS – " + pc.def().name());
      this.pc = pc;
   }

   protected void draw() {
      boolean kiosk = this.pc.model() == ComputerTile.Model.INTERNET_TERMINAL;
      Material var10002 = Material.LIGHT_BLUE_STAINED_GLASS;
      String[] var10005 = new String[]{"Rechner: " + this.pc.def().name(), null, null, null};
      String var10008 = this.pc.owner() == null ? "-" : Bank.nameOf(this.pc.owner());
      var10005[1] = "Besitzer: " + var10008;
      long var3 = Bank.balance(this.player.getUniqueId());
      var10005[2] = "Kontostand: " + var3 + " Kiezmark";
      var10005[3] = "Netz: " + (DevNet.routerFor(this.pc) == null ? "kein Router" : "Router verbunden");
      this.button(4, var10002, "TechOS", (Consumer)null, var10005);
      // KiezCraft (Christoph 13.12.2026): "Apps und Websiten sind für RP gedacht, das haben wir nicht und können das bei
      // uns weglassen. Dafür setzen wir Statistiken ein", dann "Websiten beibehalten, abos entfernen." App-Baukasten,
      // Meine Apps, App Store und Abos sind ausgebaut; neu ist die Statistik.
      if (!kiosk) {
         this.button(20, Material.COMMAND_BLOCK, "Programmieren", (c) -> (new ProgramEditor(this.player, this.pc)).open(), new String[]{"Block-Programme bauen und auf diesem Rechner laufen lassen"});
      }

      this.button(21, Material.SPYGLASS, "Statistik", (c) -> (new Statistik(this.player, this.pc)).open(), new String[]{"Einwohner, Strom, Öl, Gas und Wasser", "deiner Stadt und dieses Feldes"});
      this.button(22, Material.COMPASS, "Browser", (c) -> (new SiteList(this.player, this.pc)).open(), new String[]{"Webseiten im TechNet besuchen"});
      if (!kiosk) {
         this.button(23, Material.WRITABLE_BOOK, "Web-Baukasten", (c) -> (new WebEditor(this.player, this.pc)).open(), new String[]{"Eigene Webseiten bauen (braucht einen Server mit Strom)"});
      }

      this.button(30, Material.GOLD_INGOT, "Bank", (c) -> (new BankMenu(this.player, this.pc)).open(), new String[]{"Kontostand, Auszug, Überweisung"});
      this.button(31, Material.PAPER, "Posteingang (" + Inbox.of(this.player.getUniqueId()).size() + ")", (c) -> {
         if (c.isRightClick()) {
            Inbox.clear(this.player.getUniqueId());
         } else {
            this.player.closeInventory();
            List<String> box = Inbox.of(this.player.getUniqueId());
            this.player.sendMessage(Component.text("=== Posteingang (" + box.size() + ") ===", NamedTextColor.AQUA));
            box.forEach((l) -> this.player.sendMessage(Component.text(l, NamedTextColor.GRAY)));
         }
      }, new String[]{"Hinweise zu Geld, deinen Webseiten und Programmen", "Rechtsklick: leeren"});
      if (!kiosk) {
         NetDeviceTile r = DevNet.routerFor(this.pc);
         this.button(32, Material.LIGHTNING_ROD, "Netzwerk", (Consumer)null, new String[]{r == null ? "Kein Router mit Strom in 48 Blöcken" : "Router bei " + r.block().getX() + " " + r.block().getY() + " " + r.block().getZ(), r == null ? "" : "Bandbreite: " + DevNet.used(r) + " / " + DevNet.bandwidth(r) + " Anfragen/s"});
      }

      this.button(49, Material.BARRIER, "Schließen", (c) -> this.player.closeInventory(), new String[0]);
   }

   private static void i(String t, String label, int cat, Material m, String help, String... d) {
      INFO.put(t, new Info(label, cat, m, help, d));
   }

   static String[] newBlock(String type) {
      Info in = (Info)INFO.get(type);
      String[] d = in == null ? new String[0] : in.defaults();
      String[] b = new String[d.length + 1];
      b[0] = type;
      System.arraycopy(d, 0, b, 1, d.length);
      return b;
   }

   static long num(String s) {
      try {
         return Long.parseLong(s.trim());
      } catch (NumberFormatException var2) {
         return 0L;
      }
   }

   static {
      i("start", "Start", 0, Material.LIME_CONCRETE, "Hier beginnt das Programm (ganz oben).");
      i("stop", "Stopp", 0, Material.RED_CONCRETE, "Beendet das Programm.");
      i("wait", "Warten", 0, Material.CLOCK, "Wartet so viele Ticks (20 = 1 Sekunde).", "20");
      i("repeat", "Wiederhole", 0, Material.REPEATER, "Wiederholt alles bis Ende. 0 = endlos (ohne Lag).", "10");
      i("if", "Wenn", 0, Material.COMPARATOR, "Nur wenn der Vergleich stimmt (= != < > <= >= enthält).", "$x", ">", "0");
      i("else", "Sonst", 0, Material.OBSERVER, "Wenn das Wenn davor nicht stimmte.");
      i("end", "Ende", 0, Material.POLISHED_BLACKSTONE_BUTTON, "Schließt Wenn oder Wiederhole.");
      i("set", "Variable", 0, Material.NAME_TAG, "= setzen, + - * / % rechnen, & Text anhängen.", "x", "+", "1");
      i("number", "Zahl", 0, Material.GOLD_NUGGET, "Variable auf eine Zahl setzen.", "x", "0");
      i("text", "Text", 0, Material.PAPER, "Variable auf einen Text setzen ({name} setzt ein).", "t", "Hallo");
      i("bool", "Wahr/Falsch", 0, Material.LEVER, "Variable auf wahr oder falsch.", "an", "wahr");
      i("random", "Zufall", 0, Material.RABBIT_FOOT, "Zufallszahl von bis.", "z", "1", "6");
      i("print", "Ausgeben", 0, Material.OAK_SIGN, "Text in die Konsole schreiben.", "x = {x}");
      i("machine", "Maschine an/aus", 1, Material.FURNACE, "Schaltet eine TechCore-Maschine bei X Y Z (~ = relativ).", "~1", "~0", "~0", "an");
      i("read_energy", "Energie lesen", 1, Material.REDSTONE, "Strom im Speicher einer Maschine.", "~1", "~0", "~0", "wert");
      i("transfer_energy", "Energie übertragen", 1, Material.LIGHTNING_ROD, "Abgabe eines eigenen Stromzählers.", "~1", "~0", "~0", "100");
      i("read_tank", "Tankfüllstand", 1, Material.BUCKET, "mB in einem Tank (Sorte in Variable_art).", "~1", "~0", "~0", "wert");
      i("transfer_fluid", "Flüssigkeit pumpen", 1, Material.WATER_BUCKET, "Bis 1000 mB zwischen Tanks neben dem Rechner.", "west", "ost", "500");
      i("detect_item", "Item erkennen", 1, Material.HOPPER, "Zählt einen Gegenstand in einer Kiste.", "~1", "~0", "~0", "iron_ingot", "anzahl");
      i("read_inventory", "Inventar lesen", 1, Material.CHEST, "Anzahl Gegenstände (Plätze in Variable_plaetze).", "~1", "~0", "~0", "wert");
      i("conveyor", "Förderung an/aus", 1, Material.RAIL, "Wie Maschine an/aus, für Pumpen und Förderanlagen.", "~1", "~0", "~0", "an");
      i("redstone_out", "Redstone senden", 1, Material.LEVER, "Legt einen Hebel bei X Y Z um.", "~0", "~1", "~0", "an");
      i("redstone_in", "Redstone empfangen", 1, Material.REDSTONE_TORCH, "Hat der Block Redstone-Strom? -> wahr/falsch", "~0", "~-1", "~0", "signal");
      i("monitor", "Auf Monitor", 1, Material.BLACK_STAINED_GLASS, "Text auf einem Monitor im Netz (Kanal per Klick).", "0", "Wert: {wert}");
      i("send", "Daten senden", 2, Material.ENDER_PEARL, "Wert auf einem Netz-Kanal senden.", "daten", "{wert}");
      i("receive", "Daten empfangen", 2, Material.ENDER_EYE, "Nächsten Wert vom Kanal holen.", "daten", "empfangen");
      i("connect", "Server verbinden", 2, Material.BEACON, "Ist die Webseite online? -> wahr/falsch", "name.tc", "online");
      i("site", "Webseite öffnen", 2, Material.MAP, "Text einer Seite holen.", "name.tc/start", "seite");
      i("db_get", "Datenbank lesen", 2, Material.BOOKSHELF, "Wert aus einer Datenbank im Netz.", "db", "schluessel", "wert");
      i("db_set", "Datenbank schreiben", 2, Material.LECTERN, "Wert in eine eigene Datenbank (leer = löschen).", "db", "schluessel", "{wert}");
      i("user", "Benutzer erkennen", 2, Material.PLAYER_HEAD, "Nächster Spieler in 8 Blöcken.", "spieler");
      i("message", "Nachricht senden", 2, Material.WRITABLE_BOOK, "Nachricht in einen Posteingang.", "Name", "Hallo!");
   }

   static record Info(String label, int cat, Material icon, String help, String[] defaults) {
   }

   static final class ProgramEditor extends Menu {
      private final ComputerTile pc;
      private final List<String[]> code = new ArrayList();
      private String name = "programm";
      private int selected = -1;
      private int page;
      private int cat;
      private int palettePage;

      ProgramEditor(Player p, ComputerTile pc) {
         super(p, "Programmieren");
         this.pc = pc;
         this.code.add(new String[]{"start"});
         this.code.add(Desktop.newBlock("number"));
         this.code.add(Desktop.newBlock("repeat"));
         this.code.add(Desktop.newBlock("set"));
         this.code.add(Desktop.newBlock("print"));
         this.code.add(Desktop.newBlock("wait"));
         this.code.add(new String[]{"end"});
      }

      private int[] depths() {
         int[] d = new int[this.code.size()];
         int depth = 0;

         for(int k = 0; k < this.code.size(); ++k) {
            String t = ((String[])this.code.get(k))[0];
            if (t.equals("end") || t.equals("else")) {
               depth = Math.max(0, depth - 1);
            }

            d[k] = depth;
            if (t.equals("if") || t.equals("repeat") || t.equals("else")) {
               ++depth;
            }
         }

         return d;
      }

      protected void draw() {
         int[] depth = this.depths();

         for(int s = 0; s < 36; ++s) {
            int k = this.page * 36 + s;
            if (k >= this.code.size()) {
               break;
            }

            String[] b = (String[])this.code.get(k);
            Info in = (Info)Desktop.INFO.get(b[0]);
            List<String> lore = new ArrayList();
            String[] fields = (String[])ProgramVm.Blocks.ALL.getOrDefault(b[0], new String[0]);

            for(int f = 0; f < fields.length; ++f) {
               String var10001 = fields[f].replace("*", "");
               lore.add(var10001 + ": " + (f + 1 < b.length ? b[f + 1] : ""));
            }

            lore.add("Ebene " + depth[k] + (in == null ? "" : " · " + in.help()));
            lore.add("Links: wählen · Rechts: Felder bearbeiten");
            lore.add("Umschalt+Links: nach oben · Umschalt+Rechts: löschen");
            ItemStack it = item(in == null ? Material.STONE : in.icon(), k + 1 + ". " + "  ".repeat(depth[k]) + (in == null ? b[0] : in.label()), (String[])lore.toArray(new String[0]));
            if (k == this.selected) {
               it.editMeta((m) -> m.setEnchantmentGlintOverride(true));
            }

            this.set(s, it, (c) -> this.clickBlock(k, c));
         }

         List<String> types = new ArrayList();
         Desktop.INFO.forEach((tx, inx) -> {
            if (inx.cat() == this.cat && !tx.equals("start")) {
               types.add(tx);
            }

         });
         int pages = Math.max(1, (types.size() + 8) / 9);
         this.palettePage = Math.floorMod(this.palettePage, pages);

         for(int s = 0; s < 9; ++s) {
            int k = this.palettePage * 9 + s;
            if (k >= types.size()) {
               break;
            }

            String t = (String)types.get(k);
            Info in = (Info)Desktop.INFO.get(t);
            this.button(36 + s, in.icon(), "+ " + in.label(), (c) -> this.insert(t), new String[]{in.help(), "Klicken: hinter dem gewählten Baustein einfügen"});
         }

         boolean run = this.pc.vm() != null && this.pc.vm().running();
         this.button(45, Material.ARROW, "◀ Seite " + (this.page + 1), (c) -> this.page = Math.max(0, this.page - 1), new String[]{"Programm zurückblättern"});
         this.button(46, Material.ARROW, "Seite " + (this.page + 2) + " ▶", (c) -> {
            if ((this.page + 1) * 36 < this.code.size() + 1) {
               ++this.page;
            }

         }, new String[]{"Programm weiterblättern"});
         String[] cats = new String[]{"Basis", "Welt", "Netz"};
         Material var10002 = this.cat == 0 ? Material.PURPLE_CONCRETE : (this.cat == 1 ? Material.GREEN_CONCRETE : Material.BLUE_CONCRETE);
         String var10003 = cats[this.cat];
         this.button(47, var10002, "Bausteine: " + var10003, (c) -> {
            this.cat = (this.cat + 1) % 3;
            this.palettePage = 0;
         }, new String[]{"Klicken: Basis / Welt (Minecraft) / Netz"});
         int var20 = this.palettePage + 1;
         this.button(48, Material.BOOK, "Palette Seite " + var20 + "/" + pages, (c) -> ++this.palettePage, new String[]{"Weitere Bausteine dieser Art"});
         this.button(49, Material.WRITABLE_BOOK, "Speichern: " + this.name, (c) -> Ask.open(this.player, "Programm speichern", (String)null, List.of(new Ask.Field("n", "Name", this.name, 24)), (v) -> {
               this.name = ((String)v.get("n")).trim().replaceAll("[^A-Za-z0-9 _äöüÄÖÜß-]", "");
               if (this.name.isEmpty()) {
                  this.name = "programm";
               }

               this.save();
               this.open();
            }), new String[]{"Auf diesem Rechner speichern (höchstens 8 Programme)"});
         this.button(50, Material.LIME_DYE, "▶ Start", (c) -> {
            if (this.save()) {
               String err = this.pc.startProgram(this.name);
               this.player.sendActionBar(Component.text(err == null ? "Läuft: " + this.name : err));
            }

         }, new String[]{"Speichern und auf dem Server starten (sichere Umgebung, Schritt-Grenze)"});
         // KiezCraft: Stoppen, Konsole und Variablen nur für den Besitzer (und Admins). Vorher konnte jeder, der den
         // Rechner öffnen durfte (z. B. das Team beim Besuch), fremde Programme anhalten und mitlesen.
         boolean control = this.pc.mayControl(this.player);
         this.button(51, Material.RED_DYE, "■ Stopp", (c) -> {
            if (this.pc.mayControl(this.player)) {
               this.pc.stopProgram();
            } else {
               this.player.sendActionBar(Component.text("Nur der Besitzer kann das Programm anhalten."));
            }

         }, new String[]{run && control ? "Läuft: " + this.pc.vm().name() : (run ? "Läuft" : "Läuft nicht")});
         this.button(52, Material.CHEST, "Programme", (c) -> (new ProgramList(this.player, this.pc, this)).open(), new String[]{"Gespeicherte Programme, Programmspeicher im Netz"});
         List<String> con = new ArrayList();
         if (!control) {
            con.add("Nur für den Besitzer dieses Rechners.");
         } else if (this.pc.vm() != null) {
            con.addAll(this.pc.vm().console());
            this.pc.vm().vars().forEach((kx, v) -> con.add(kx + " = " + v));
         }

         if (con.isEmpty()) {
            con.add("Noch keine Ausgabe.");
         }

         this.button(53, Material.SPYGLASS, "Konsole" + (run ? " (läuft)" : ""), (c) -> {
         }, (String[])con.toArray(new String[0]));
      }

      private boolean save() {
         if (!this.pc.mayProgram(this.player)) {
            this.player.sendMessage(Component.text("Nur der Besitzer dieses Rechners darf hier programmieren.", NamedTextColor.RED));
            return false;
         } else if (!this.pc.programs().containsKey(this.name) && this.pc.programs().size() >= 8) {
            this.player.sendMessage(Component.text("Höchstens 8 Programme je Rechner.", NamedTextColor.RED));
            return false;
         } else {
            String json = this.json();
            if (json.length() > 12000) {
               // KiezCraft: wie der Programmspeicher im Netz; vorher ohne Grenze im Chunk gespeichert.
               this.player.sendMessage(Component.text("Programm zu groß (höchstens 12000 Zeichen, jetzt " + json.length() + ").", NamedTextColor.RED));
               return false;
            }

            try {
               ProgramVm.compile(this.name, json);
            } catch (RuntimeException e) {
               this.player.sendMessage(Component.text("Nicht gespeichert: " + e.getMessage(), NamedTextColor.RED));
               return false;
            }

            this.pc.programs().put(this.name, json);
            this.player.sendActionBar(Component.text("Gespeichert: " + this.name));
            return true;
         }
      }

      String json() {
         JsonArray arr = new JsonArray();

         for(String[] b : this.code) {
            JsonArray a = new JsonArray();

            for(String s : b) {
               a.add(s);
            }

            arr.add(a);
         }

         JsonObject o = new JsonObject();
         o.add("b", arr);
         return o.toString();
      }

      void load(String n, String json) {
         try {
            JsonArray b = JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("b");
            this.code.clear();

            for(JsonElement e : b) {
               JsonArray a = e.getAsJsonArray();
               String[] s = new String[a.size()];

               for(int k = 0; k < s.length; ++k) {
                  s[k] = a.get(k).getAsString();
               }

               this.code.add(s);
            }

            this.name = n;
            this.selected = -1;
            this.page = 0;
         } catch (RuntimeException var9) {
            this.player.sendMessage(Component.text("Programm beschädigt.", NamedTextColor.RED));
         }

      }

      private void insert(String type) {
         if (this.code.size() < 300) {
            int at = this.selected < 0 ? this.code.size() : this.selected + 1;
            this.code.add(Math.max(1, at), Desktop.newBlock(type));
            this.selected = Math.max(1, at);
            this.page = this.selected / 36;
         }
      }

      private void clickBlock(int k, ClickType c) {
         if (c.isShiftClick() && c.isRightClick()) {
            if (k > 0) {
               this.code.remove(k);
               this.selected = -1;
            }
         } else if (c.isShiftClick()) {
            if (k > 1) {
               String[] b = (String[])this.code.remove(k);
               this.code.add(k - 1, b);
               this.selected = k - 1;
            }
         } else if (c.isRightClick()) {
            String[] b = (String[])this.code.get(k);
            String[] fields = (String[])ProgramVm.Blocks.ALL.getOrDefault(b[0], new String[0]);
            if (fields.length == 0) {
               return;
            }

            List<Ask.Field> fs = new ArrayList();

            for(int f = 0; f < fields.length; ++f) {
               fs.add(new Ask.Field("f" + f, fields[f].replace("*", ""), f + 1 < b.length ? b[f + 1] : "", 120));
            }

            Info in = (Info)Desktop.INFO.get(b[0]);
            Ask.open(this.player, in == null ? b[0] : in.label(), in == null ? "" : in.help() + " Variablen: $name, im Text {name}.", fs, (v) -> {
               String[] n = new String[fields.length + 1];
               n[0] = b[0];

               for(int f = 0; f < fields.length; ++f) {
                  n[f + 1] = (String)v.getOrDefault("f" + f, "");
               }

               if (k < this.code.size()) {
                  this.code.set(k, n);
               }

               this.open();
            });
         } else {
            this.selected = this.selected == k ? -1 : k;
         }

      }
   }

   static final class ProgramList extends Menu {
      private final ComputerTile pc;
      private final ProgramEditor editor;

      ProgramList(Player p, ComputerTile pc, ProgramEditor editor) {
         super(p, "Programme");
         this.pc = pc;
         this.editor = editor;
      }

      protected void draw() {
         int s = 0;

         for(String n : new ArrayList<>(this.pc.programs().keySet())) {
            this.button(s++, Material.COMMAND_BLOCK, n, (c) -> {
               if (c.isShiftClick() && c.isRightClick()) {
                  if (this.pc.mayProgram(this.player)) {
                     this.pc.programs().remove(n);
                  }
               } else if (!this.pc.mayControl(this.player)) {
                  // KiezCraft: fremde Programme weder öffnen noch kopieren.
                  this.player.sendActionBar(Component.text("Nur der Besitzer dieses Rechners."));
               } else if (c.isRightClick()) {
                  NetDeviceTile r = DevNet.routerFor(this.pc);
                  NetDeviceTile st = r == null ? null : DevNet.find(r, NetDeviceTile.Type.PROGRAM_STORAGE, (String)null, -1);
                  if (st == null) {
                     this.player.sendMessage(Component.text("Kein Programmspeicher im Netz.", NamedTextColor.RED));
                  } else if (st.owner() != null && !st.owner().equals(this.player.getUniqueId())) {
                     this.player.sendMessage(Component.text("Der Programmspeicher gehört jemand anderem.", NamedTextColor.RED));
                  } else {
                     this.player.sendActionBar(Component.text(st.putProgram(n, (String)this.pc.programs().get(n)) ? "Im Programmspeicher " + st.name() + " abgelegt." : "Programmspeicher voll."));
                  }
               } else {
                  this.editor.load(n, (String)this.pc.programs().get(n));
                  this.editor.open();
               }

            }, new String[]{"Links: öffnen", "Rechts: in den Programmspeicher im Netz", "Umschalt+Rechts: löschen"});
         }

         NetDeviceTile r = DevNet.routerFor(this.pc);
         NetDeviceTile st = r == null ? null : DevNet.find(r, NetDeviceTile.Type.PROGRAM_STORAGE, (String)null, -1);
         if (st != null) {
            int k = 27;

            for(String n : st.programs().keySet()) {
               if (k >= 45) {
                  break;
               }

               this.button(k++, Material.CHAIN_COMMAND_BLOCK, n + " (Netz)", (c) -> {
                  if (this.pc.mayProgram(this.player)) {
                     if (!this.pc.programs().containsKey(n) && this.pc.programs().size() >= 8) {
                        this.player.sendMessage(Component.text("Dieser Rechner ist voll.", NamedTextColor.RED));
                     } else {
                        this.pc.programs().put(n, (String)st.programs().get(n));
                        this.player.sendActionBar(Component.text("Geladen: " + n));
                     }
                  }
               }, new String[]{"Aus Programmspeicher \"" + st.name() + "\"", "Klicken: auf diesen Rechner kopieren"});
            }
         }

         this.button(18, Material.LIGHT_GRAY_STAINED_GLASS, st == null ? "Kein Programmspeicher im Netz" : "Unten: Programmspeicher \"" + st.name() + "\"", (Consumer)null, new String[0]);
         this.button(45, Material.ARROW, "Zurück", (c) -> this.editor.open(), new String[0]);
      }
   }

   static final class SiteList extends Menu {
      private final ComputerTile pc;

      SiteList(Player p, ComputerTile pc) {
         super(p, "TechSuche");
         this.pc = pc;
      }

      protected void draw() {
         List<Sites.Site> list = Sites.all();
         list.sort((a, b) -> Long.compare(b.visits, a.visits));
         int s = 0;

         for(Sites.Site site : list) {
            if (s >= 45) {
               break;
            }

            boolean on = Sites.online(site);
            int var10001 = s++;
            Material var10002 = on ? Material.FILLED_MAP : Material.MAP;
            String var10003 = site.domain;
            Consumer<ClickType> var10004 = (c) -> {
               this.player.closeInventory();
               Browser.open(this.player, site.domain);
            };
            String[] var10005 = new String[]{site.title, null, null, null};
            String var10008 = site.ownerName;
            var10005[1] = "von " + var10008;
            long var6 = site.visits;
            var10005[2] = var6 + " Besuche";
            var10005[3] = on ? "online" : "offline";
            this.button(var10001, var10002, var10003, var10004, var10005);
         }

         this.button(45, Material.ARROW, "Zurück", (c) -> (new Desktop(this.player, this.pc)).open(), new String[0]);
         this.button(49, Material.COMPASS, "Adresse eingeben", (c) -> Ask.open(this.player, "Browser", (String)null, List.of(new Ask.Field("a", "Adresse", "name.tc", 40)), (v) -> Browser.open(this.player, (String)v.get("a"))), new String[0]);
      }
   }

   static final class WebEditor extends Menu {
      private final ComputerTile pc;
      private String site;

      WebEditor(Player p, ComputerTile pc) {
         super(p, "Web-Baukasten");
         this.pc = pc;
      }

      protected void draw() {
         UUID me = this.player.getUniqueId();
         int s = 0;

         for(Sites.Site st : Sites.of(me)) {
            this.button(s++, st.domain.equals(this.site) ? Material.FILLED_MAP : Material.MAP, st.domain, (c) -> this.site = st.domain, new String[]{st.title, st.visits + " Besuche · Einnahmen " + st.income + " Kiezmark", "Klicken: bearbeiten"});
         }

         this.button(8, Material.LIME_CONCRETE, "Neue Webseite", (c) -> Ask.open(this.player, "Neue Webseite", "Braucht einen Server (Block) mit Strom; 3 Webseiten je Server.", List.of(new Ask.Field("d", "Adresse (z. B. mein-shop.tc)", "", 24), new Ask.Field("t", "Titel", "", 40)), (v) -> {
               String err = Sites.create(me, this.player.getName(), (String)v.get("d"), (String)v.get("t"));
               this.player.sendMessage(Component.text(err == null ? "Webseite erstellt!" : err, NamedTextColor.AQUA));
               this.site = Sites.domain((String)v.get("d"));
               this.open();
            }), new String[]{"Server mit Strom: " + Sites.servers(me)});
         Sites.Site cur = this.site == null ? null : Sites.get(this.site);
         if (cur != null && cur.owner.equals(me)) {
            int k = 18;

            for(String page : new ArrayList<>(cur.pages.keySet())) {
               if (k >= 40) {
                  break;
               }

               this.button(k++, Material.PAPER, page, (c) -> {
                  if (c.isShiftClick() && c.isRightClick()) {
                     Sites.deletePage(me, cur.domain, page);
                  } else if (c.isRightClick()) {
                     this.player.closeInventory();
                     Browser.open(this.player, cur.domain + "/" + page);
                  } else {
                     this.editPage(cur, page);
                  }

               }, new String[]{"Links: bearbeiten · Rechts: ansehen · Umschalt+Rechts: löschen"});
            }

            this.button(40, Material.WRITABLE_BOOK, "Neue Seite", (c) -> Ask.open(this.player, "Neue Seite", "Name: a-z, 0-9, _ -", List.of(new Ask.Field("p", "Seitenname", "", 20)), (v) -> this.editPage(cur, ((String)v.get("p")).trim().toLowerCase())), new String[0]);
            this.button(42, Material.BOOK, "Hilfe zu TechML", (c) -> {
               this.player.closeInventory();
               this.player.sendMessage(Component.text("TechML: # Titel · ## Überschrift · - Liste · > Hinweis · --- · [Link](seite) · [knopf:Text](seite) · [bezahlen:10:Spenden] · [produkt:Name:Preis:Text] · [formular:Kontakt] · [gaestebuch] · | a | b | · [statistik]", NamedTextColor.AQUA));
               this.player.sendMessage(Component.text("Bei Bezahl- und Kaufknöpfen gehen " + Steuer.prozent() + " % Steuer ab, wie bei der Shopkiste auf dem Server.", NamedTextColor.GRAY));
            }, new String[0]);
            this.button(43, Material.WRITABLE_BOOK, "Gästebuch (" + cur.guestbook.size() + ")", (c) -> (new GuestbookMenu(this.player, this, cur.domain)).open(), new String[]{"Einträge ansehen und löschen"});
            this.button(44, Material.TNT, "Webseite löschen", (c) -> {
               if (c.isShiftClick()) {
                  Sites.deleteSite(me, cur.domain);
                  this.site = null;
               } else {
                  this.player.sendActionBar(Component.text("Umschalt+Klick zum Löschen von " + cur.domain));
               }

            }, new String[0]);
         }

         this.button(45, Material.ARROW, "Zurück", (c) -> (new Desktop(this.player, this.pc)).open(), new String[0]);
      }

      private void editPage(Sites.Site s, String page) {
         Ask.open(this.player, s.domain + "/" + page, "TechML-Text der Seite (bis 6000 Zeichen).", List.of(new Ask.Field("t", "Inhalt", (String)s.pages.getOrDefault(page, "# " + page), 6000, true)), (v) -> {
            String err = Sites.savePage(this.player.getUniqueId(), s.domain, page, (String)v.get("t"));
            this.player.sendActionBar(Component.text(err == null ? "Gespeichert: " + s.domain + "/" + page : err));
            this.open();
         });
      }
   }

   /** KiezCraft: Der Besitzer einer Webseite löscht Gästebucheinträge (vorher ging das nicht, auch nicht bei Beleidigungen). */
   static final class GuestbookMenu extends Menu {
      private final WebEditor back;
      private final String domain;

      GuestbookMenu(Player p, WebEditor back, String domain) {
         super(p, "Gästebuch");
         this.back = back;
         this.domain = domain;
      }

      protected void draw() {
         Sites.Site s = Sites.get(this.domain);
         if (s != null && s.owner.equals(this.player.getUniqueId())) {
            List<String> book = new ArrayList(s.guestbook);

            for(int i = book.size() - 1, slot = 0; i >= 0 && slot < 45; --i, ++slot) {
               final int index = i;
               final String entry = (String)book.get(i);
               this.button(slot, Material.PAPER, entry, (c) -> {
                  if (c.isShiftClick() && c.isRightClick()) {
                     // Nur löschen, wenn an dieser Stelle noch derselbe Eintrag steht.
                     Sites.Site now = Sites.get(this.domain);
                     if (now != null && index < now.guestbook.size() && entry.equals(now.guestbook.get(index))) {
                        Sites.removeGuestbookEntry(this.player.getUniqueId(), this.domain, index);
                        this.player.sendActionBar(Component.text("Eintrag gelöscht."));
                     }
                  }

               }, new String[]{entry, "Umschalt+Rechts: löschen"});
            }

            if (book.isEmpty()) {
               this.button(22, Material.LIGHT_GRAY_STAINED_GLASS, "Noch keine Einträge", (Consumer)null, new String[0]);
            }
         } else {
            this.button(22, Material.BARRIER, "Nicht deine Webseite", (Consumer)null, new String[0]);
         }

         this.button(45, Material.ARROW, "Zurück", (c) -> this.back.open(), new String[0]);
      }
   }

   static final class BankMenu extends Menu {
      private final ComputerTile pc;

      BankMenu(Player p, ComputerTile pc) {
         super(p, "Bank");
         this.pc = pc;
      }

      protected void draw() {
         UUID me = this.player.getUniqueId();
         List<String> h = new ArrayList(Bank.history(me));
         Collections.reverse(h);
         this.button(13, Material.GOLD_BLOCK, "Kontostand: " + Bank.balance(me) + " Kiezmark", (Consumer)null, new String[]{"Kiezmark: Spielgeld, gilt nur im TechCore-Modus", "Kein echtes Geld"});
         this.button(21, Material.BOOK, "Kontoauszug", (Consumer)null, h.isEmpty() ? new String[]{"Noch keine Buchungen"} : (String[])h.subList(0, Math.min(14, h.size())).toArray(new String[0]));
         this.button(23, Material.PAPER, "Überweisen", (c) -> Ask.open(this.player, "Überweisung", (String)null, List.of(new Ask.Field("n", "An (Spielername)", "", 16), new Ask.Field("b", "Betrag", "", 7)), (v) -> {
               UUID to = Bank.byName(((String)v.get("n")).trim());
               long amount = Desktop.num((String)v.get("b"));
               if (to != null && amount > 0L) {
                  if (Bank.transfer(me, to, amount, "Überweisung an " + Bank.nameOf(to), "Überweisung von " + this.player.getName())) {
                     this.player.sendMessage(Component.text(amount + " Kiezmark an " + Bank.nameOf(to) + " überwiesen.", NamedTextColor.GREEN));
                     // KiezCraft: Hinweis nur innerhalb der Nachrichtengrenze (1-Kiezmark-Überweisungen fluteten sonst
                     // den Posteingang); die Buchung steht immer im Kontoauszug.
                     if (Inbox.allow(me, to)) {
                        String var10001 = this.player.getName();
                        Inbox.deliver(to, "[Bank] " + var10001 + " hat dir " + amount + " Kiezmark überwiesen.");
                     }
                  } else {
                     this.player.sendMessage(Component.text("Nicht genug Geld.", NamedTextColor.RED));
                  }
               } else {
                  this.player.sendMessage(Component.text("Ungültiger Empfänger oder Betrag.", NamedTextColor.RED));
               }

            }), new String[0]);
         this.button(45, Material.ARROW, "Zurück", (c) -> (new Desktop(this.player, this.pc)).open(), new String[0]);
      }
   }
}
