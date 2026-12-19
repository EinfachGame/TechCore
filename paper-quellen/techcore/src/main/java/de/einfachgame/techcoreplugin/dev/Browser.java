package de.einfachgame.techcoreplugin.dev;

import de.einfachgame.techcoreplugin.econ.Bank;
import de.einfachgame.techcoreplugin.econ.Inbox;
import de.einfachgame.techcoreplugin.econ.Steuer;
import de.einfachgame.techcoreplugin.ui.Ask;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.event.ClickCallback.Options;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class Browser {
   private static final int LINES = 13;
   private static final int WIDTH = 19;
   /** KiezCraft: höchstens eine Seite je Sekunde und Spieler (jede Anzeige baut das ganze Buch neu). */
   private static final long COOLDOWN = 1000L;
   private static final Map<UUID, Long> LAST_OPEN = new HashMap();
   /** KiezCraft: Besuche zählen je Spieler und Seite einmal am Tag (vorher jeder Aufruf, die TechSuche sortiert danach). */
   private static final Map<String, Set<UUID>> VISITED = new HashMap();
   private static LocalDate visitDay = LocalDate.now();

   private Browser() {
   }

   private static ClickEvent click(Consumer<Player> action) {
      // KiezCraft: Paper hält jeden Klick bis zum Ablauf im Speicher. 15 Minuten je Link waren bei schnellem Klicken
      // zu viel; jetzt 10 Minuten, aber nie kürzer als die Preisgarantie (Bezahlknöpfe sollen so lange gehen).
      long minutes = Math.max(10L, (long)Preisgarantie.minuten() + 1L);
      return ClickEvent.callback((a) -> {
         if (a instanceof Player p) {
            action.accept(p);
         }

      }, (ClickCallback.Options)Options.builder().uses(-1).lifetime(Duration.ofMinutes(minutes)).build());
   }

   private static boolean tooFast(Player p) {
      long now = System.currentTimeMillis();
      Long last = (Long)LAST_OPEN.get(p.getUniqueId());
      if (last != null && now - last < COOLDOWN) {
         return true;
      } else {
         if (LAST_OPEN.size() > 512) {
            LAST_OPEN.values().removeIf((t) -> now - t > 60000L);
         }

         LAST_OPEN.put(p.getUniqueId(), now);
         return false;
      }
   }

   private static boolean firstVisitToday(String domain, UUID who) {
      LocalDate today = LocalDate.now();
      if (!today.equals(visitDay)) {
         VISITED.clear();
         visitDay = today;
      }

      return ((Set)VISITED.computeIfAbsent(domain, (k) -> new HashSet())).add(who);
   }

   private static String cut(String s, int max) {
      return s.length() > max ? s.substring(0, max - 1) + "…" : s;
   }

   public static void open(Player player, String address) {
      if (tooFast(player)) {
         player.sendActionBar(Component.text("Einen Moment …"));
         return;
      }

      String addr = address.trim().toLowerCase().replace("tech://", "");
      Sites.Site site = Sites.get(addr);
      String page = Sites.page(addr);
      List<Component> pages = new ArrayList();
      Pager pg = new Pager(pages);
      if (site != null && page != null) {
         UUID me = player.getUniqueId();
         // KiezCraft: Preise auf dieser Seite gelten ab jetzt (Preisgarantie, siehe Preisgarantie).
         long shownAt = System.currentTimeMillis();
         boolean mine = site.owner.equals(me);
         if (!Sites.online(site) && !mine) {
            pg.add(Component.text(site.domain + " ist offline (der Server hat keinen Strom).", NamedTextColor.DARK_RED), 3);
            pg.finish();
            show(player, site.domain, site.ownerName, pages);
         } else {
            String content = (String)site.pages.get(page);
            if (content == null) {
               pg.add(Component.text("Seite nicht gefunden: " + page, NamedTextColor.DARK_RED), 2);
               content = "";
            }

            if (!mine && firstVisitToday(site.domain, me)) {
               ++site.visits;
               Sites.changed();
            }

            pg.add(Component.text(site.domain + "/" + page, NamedTextColor.DARK_GRAY), 1);

            for(String raw : content.split("\n", -1)) {
               if (pg.full()) {
                  break;
               }

               String line = raw.strip();
               String low = line.toLowerCase();
               if (line.isEmpty()) {
                  pg.add(Component.empty(), 1);
               } else if (line.startsWith("# ")) {
                  pg.para(line.substring(2), Style.style(NamedTextColor.DARK_BLUE, new TextDecoration[]{TextDecoration.BOLD}), 1.4);
               } else if (!line.startsWith("## ") && !line.startsWith("### ")) {
                  if (line.equals("---")) {
                     pg.add(Component.text("───────────", NamedTextColor.GRAY), 1);
                  } else if (line.startsWith("- ")) {
                     String var10001 = line.substring(2);
                     pg.para("• " + var10001.replace("**", ""), Style.empty(), (double)1.0F);
                  } else if (line.startsWith("> ")) {
                     pg.para(line.substring(2), Style.style(NamedTextColor.DARK_GRAY, new TextDecoration[]{TextDecoration.ITALIC}), (double)1.0F);
                  } else if (line.startsWith("|") && line.endsWith("|")) {
                     pg.para(line.replace("|", " | ").trim(), Style.style(NamedTextColor.BLACK), 1.2);
                  } else if (low.startsWith("[knopf:") && line.contains("](") && line.endsWith(")")) {
                     int mid = line.indexOf("](");
                     String text = cut(line.substring(7, mid), 40);
                     String target = resolve(site.domain, line.substring(mid + 2, line.length() - 1));
                     Component c = Component.text("[ " + text + " ]", NamedTextColor.BLUE, new TextDecoration[]{TextDecoration.BOLD});
                     pg.add(pg.link() ? ((TextComponent)c.clickEvent(click((px) -> open(px, target)))).hoverEvent(HoverEvent.showText(Component.text(cut(target, 60)))) : c.color(NamedTextColor.GRAY), lines(text, 1.4));
                  } else if (line.startsWith("[") && line.contains("](") && line.endsWith(")")) {
                     int mid = line.indexOf("](");
                     String text = cut(line.substring(1, mid), 120);
                     String target = resolve(site.domain, line.substring(mid + 2, line.length() - 1));
                     Component c = Component.text(text, NamedTextColor.BLUE, new TextDecoration[]{TextDecoration.UNDERLINED});
                     pg.add(pg.link() ? c.clickEvent(click((px) -> open(px, target))) : c.color(NamedTextColor.GRAY), lines(text, (double)1.0F));
                  } else if (low.startsWith("[bezahlen:") && line.endsWith("]")) {
                     String[] parts = line.substring(10, line.length() - 1).split(":", 2);
                     long amount = Desktop.num(parts[0]);
                     String label = cut(parts.length > 1 ? parts[1] : "Bezahlen", 40);
                     if (pg.link()) {
                        pg.add(payButton(site, label + " (" + amount + " Kiezmark)", amount, label, shownAt), 2);
                     }
                  } else if (low.startsWith("[produkt:") && line.endsWith("]")) {
                     String[] p = line.substring(9, line.length() - 1).split(":", 3);
                     long amount = p.length > 1 ? Desktop.num(p[1].replaceAll("[^0-9]", "")) : 0L;
                     String product = cut(p[0], 40);
                     pg.add(Component.text(product, NamedTextColor.DARK_BLUE, new TextDecoration[]{TextDecoration.BOLD}), lines(product, 1.4));
                     if (p.length > 2) {
                        pg.para(p[2], Style.style(NamedTextColor.DARK_GRAY), (double)1.0F);
                     }

                     if (pg.link()) {
                        pg.add(payButton(site, "Kaufen: " + amount + " Kiezmark", amount, product, shownAt), 1);
                     }
                  } else if (low.startsWith("[formular:") && line.endsWith("]")) {
                     String title = cut(line.substring(10, line.length() - 1).trim(), 40);
                     if (pg.link()) {
                        pg.add(Component.text("✉ " + title + " (ausfüllen)", NamedTextColor.BLUE, new TextDecoration[]{TextDecoration.UNDERLINED}).clickEvent(click((px) -> Ask.open(px, title, "Geht an den Betreiber von " + site.domain, List.of(new Ask.Field("t", "Nachricht", "", 200)), (v) -> {
                              if (!((String)v.get("t")).isBlank()) {
                                 // KiezCraft: Formulare zählen zur Nachrichtengrenze (sonst Posteingang des Betreibers flutbar).
                                 if (!Inbox.allow(px.getUniqueId(), site.owner)) {
                                    px.sendActionBar(Component.text("Zu viele Nachrichten an diesen Betreiber. Versuch es in einer Minute noch einmal."));
                                    return;
                                 }

                                 String var10001 = site.domain;
                                 Inbox.deliver(site.owner, "[Formular " + var10001 + "/" + title + "] " + px.getName() + ": " + ((String)v.get("t")).trim());
                                 px.sendActionBar(Component.text("Gesendet an den Betreiber."));
                              }

                           }))), 2);
                     }
                  } else if (!low.equals("[gaestebuch]") && !low.equals("[gästebuch]")) {
                     // KiezCraft: [abo] und [nur:Stufe] gibt es nicht mehr (Abos ausgebaut, Christoph 13.12.2026); solche
                     // Zeilen sind wie jede unbekannte [Marke] unsichtbar, der Text dazwischen ist für alle zu sehen.
                     if (low.equals("[statistik]")) {
                        pg.add(Component.text(site.visits + " Besuche · von " + site.ownerName, NamedTextColor.DARK_GRAY), 2);
                     } else if (!line.startsWith("[") || !line.endsWith("]")) {
                        pg.para(line.replace("**", ""), Style.empty(), (double)1.0F);
                     }
                  } else {
                     if (pg.link()) {
                        pg.add(Component.text("✎ Ins Gästebuch schreiben", NamedTextColor.BLUE, new TextDecoration[]{TextDecoration.UNDERLINED}).clickEvent(click((px) -> Ask.open(px, "Gästebuch", (String)null, List.of(new Ask.Field("t", "Eintrag", "", 120)), (v) -> {
                              if (!((String)v.get("t")).isBlank()) {
                                 if (!Inbox.allow(px.getUniqueId(), site.owner)) {
                                    px.sendActionBar(Component.text("Zu viele Einträge gerade. Versuch es in einer Minute noch einmal."));
                                    return;
                                 }

                                 List var10000 = site.guestbook;
                                 String var10001 = px.getName();
                                 var10000.add(var10001 + ": " + ((String)v.get("t")).replace('\n', ' ').trim());

                                 while(site.guestbook.size() > 40) {
                                    site.guestbook.remove(0);
                                 }

                                 Sites.changed();
                                 open(px, site.domain + "/" + page);
                              }

                           }))), 1);
                     }

                     for(int g = site.guestbook.size() - 1; g >= Math.max(0, site.guestbook.size() - 8); --g) {
                        pg.para((String)site.guestbook.get(g), Style.style(NamedTextColor.DARK_GRAY), (double)1.0F);
                     }
                  }
               } else {
                  pg.para(line.replaceFirst("^#+ ", ""), Style.style(NamedTextColor.DARK_AQUA, new TextDecoration[]{TextDecoration.BOLD}), 1.2);
               }
            }

            pg.finish();
            show(player, site.title, site.ownerName, pages);
         }
      } else {
         pg.add(Component.text("Nicht gefunden: " + cut(addr, 60), NamedTextColor.DARK_RED), 2);
         pg.finish();
         show(player, "TechNet", "TechCore", pages);
      }
   }

   /** KiezCraft: Buch zeigen; lässt Paper es nicht zu (zu groß), eine Meldung statt eines Fehlers im Log je Klick. */
   private static void show(Player player, String title, String author, List<Component> pages) {
      try {
         player.openBook(Book.book(Component.text(title), Component.text(author), pages));
      } catch (RuntimeException ex) {
         player.sendMessage(Component.text("Diese Seite lässt sich nicht anzeigen (zu groß oder fehlerhaft).", NamedTextColor.RED));
         Bukkit.getLogger().warning("TechCore: Webseite ließ sich nicht anzeigen: " + String.valueOf(ex));
      }

   }

   private static Component payButton(Sites.Site site, String label, long amount, String what, long shownAt) {
      return Component.text("[ " + label + " ]", TextColor.color(12092939), new TextDecoration[]{TextDecoration.BOLD}).clickEvent(click((p) -> Ask.open(p, "Bezahlen", amount + " Kiezmark an " + site.ownerName + " für \"" + what + "\" zahlen? Tippe JA.", List.of(new Ask.Field("ok", "Bestätigen", "", 3)), (v) -> {
            if (((String)v.get("ok")).trim().equalsIgnoreCase("ja")) {
               if (!Preisgarantie.gilt(shownAt)) {
                  p.sendActionBar(Component.text("Das Angebot ist abgelaufen. Öffne die Seite neu, um den aktuellen Preis zu sehen."));
               } else if (Sites.get(site.domain) != site) {
                  p.sendActionBar(Component.text("Diese Webseite gibt es nicht mehr."));
               } else if (amount > 0L && amount <= 100000L && !site.owner.equals(p.getUniqueId())) {
                  // KiezCraft: Verkauf über eine Webseite trägt Steuer wie die Shopkiste (Christoph 13.12.2026: 2 %).
                  long tax = Steuer.verkauf(p.getUniqueId(), site.owner, amount, "Zahlung an " + site.domain + ": " + what, "Zahlung über " + site.domain + " von " + p.getName() + ": " + what);
                  if (tax >= 0L) {
                     site.income += amount - tax;
                     Sites.changed();
                     // KiezCraft: Hinweis nur innerhalb der Nachrichtengrenze; die Buchung steht immer im Kontoauszug.
                     if (Inbox.allow(p.getUniqueId(), site.owner)) {
                        String var6 = site.domain;
                        Inbox.deliver(site.owner, "[" + var6 + "] " + p.getName() + " hat " + amount + " Kiezmark bezahlt: " + what + (tax > 0L ? " (du bekommst " + (amount - tax) + ", " + tax + " Steuer)" : ""));
                     }

                     p.sendActionBar(Component.text(amount + " Kiezmark bezahlt."));
                  } else {
                     p.sendActionBar(Component.text("Nicht genug Geld."));
                  }
               } else {
                  p.sendActionBar(Component.text("Nicht möglich."));
               }

            }
         })));
   }

   private static String resolve(String domain, String target) {
      String t = target.trim().toLowerCase();
      return t.contains(".tc") ? t : domain + "/" + t;
   }

   private static int lines(String s, double factor) {
      return Math.max(1, (int)Math.ceil((double)s.length() * factor / (double)19.0F));
   }

   private static final class Pager {
      /** KiezCraft: höchstens 50 Buchseiten und 60 anklickbare Stellen je Anzeige. */
      private static final int MAX_PAGES = 50;
      private static final int MAX_LINKS = 60;
      private final List<Component> pages;
      private TextComponent.Builder cur = Component.text();
      private int used;
      private boolean full;
      private boolean dropped;
      private int links;

      Pager(List<Component> pages) {
         this.pages = pages;
      }

      boolean full() {
         return this.full;
      }

      boolean link() {
         return ++this.links <= MAX_LINKS;
      }

      void add(Component c, int lines) {
         if (this.used + lines > 13 && this.used > 0) {
            this.flush();
         }

         if (this.full) {
            this.dropped = true;
         } else {
            ((TextComponent.Builder)this.cur.append(c)).append(Component.newline());
            this.used += lines;
         }
      }

      /** KiezCraft: lange Absätze auf mehrere Stücke verteilen; sonst schnitt die Buchseite alles nach etwa 260 Zeichen ab. */
      void para(String text, Style style, double factor) {
         int max = Math.max(40, (int)(190.0 / factor));
         String rest = text;

         while(!rest.isEmpty()) {
            if (rest.length() <= max) {
               this.add(Component.text(rest, style), Browser.lines(rest, factor));
               return;
            }

            int cut = rest.lastIndexOf(32, max);
            if (cut < max / 2) {
               cut = max;
            }

            String part = rest.substring(0, cut);
            this.add(Component.text(part, style), Browser.lines(part, factor));
            if (this.full) {
               return;
            }

            rest = rest.substring(cut).stripLeading();
         }

      }

      void flush() {
         // KiezCraft: Ab Seite 50 wurde der Puffer nie geleert, jede weitere Seite enthielt alles davor (Hunderte Seiten,
         // Server-Ruckler, "Fehler ab Seite 50"). Jetzt ist bei 50 Seiten Schluss.
         if (this.used > 0 && !this.full) {
            this.pages.add(this.cur.build());
            if (this.pages.size() >= MAX_PAGES) {
               this.full = true;
            }
         }

         this.cur = Component.text();
         this.used = 0;
      }

      void finish() {
         this.flush();
         if (this.dropped && !this.pages.isEmpty()) {
            this.pages.set(this.pages.size() - 1, Component.text("Diese Webseite ist zu lang. Ab hier gekürzt (höchstens " + MAX_PAGES + " Buchseiten).", NamedTextColor.DARK_RED));
         }

      }
   }
}
