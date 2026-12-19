package de.einfachgame.techcoreplugin.dev;

import de.einfachgame.techcoreplugin.econ.Bank;
import de.einfachgame.techcoreplugin.econ.Inbox;
import java.util.Arrays;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;

/**
 * KiezCraft: Team-Werkzeuge für Texte von Spielern (Webseiten, Gästebücher, Posteingang). Vorher gab es keine; die
 * JSON-Dateien von Hand zu ändern geht im Betrieb nicht, der Server schreibt sie alle 10 Sekunden neu.
 * Aufruf über /techcoreadmin (Recht techcore.admin). Apps und Abos sind ausgebaut (Christoph 13.12.2026).
 */
public final class Moderation {
   private Moderation() {
   }

   /** true = Befehl gehört hierher (erledigt), false = nicht unserer. */
   public static boolean handle(CommandSender sender, String[] args) {
      String cmd = args[0].toLowerCase();
      switch (cmd) {
         case "webseiten":
            listSites(sender);
            return true;
         case "webseite":
            site(sender, args);
            return true;
         case "posteingang":
            inbox(sender, args);
            return true;
         default:
            return false;
      }
   }

   private static void say(CommandSender s, String text) {
      s.sendMessage(Component.text(text, NamedTextColor.AQUA));
   }

   private static void usage(CommandSender s, String text) {
      s.sendMessage(Component.text(text, NamedTextColor.GRAY));
   }

   private static boolean is(String arg, String... words) {
      for(String w : words) {
         if (arg.equalsIgnoreCase(w)) {
            return true;
         }
      }

      return false;
   }

   private static void listSites(CommandSender s) {
      if (Sites.all().isEmpty()) {
         say(s, "Noch keine Webseiten.");
      }

      for(Sites.Site site : Sites.all()) {
         String var10001 = site.domain;
         say(s, var10001 + " · " + site.title + " · von " + site.ownerName + " · " + site.pages.size() + " Seiten · Gästebuch " + site.guestbook.size() + " · " + site.visits + " Besuche");
      }

   }

   private static void site(CommandSender s, String[] a) {
      if (a.length < 3) {
         usage(s, "/techcoreadmin webseite <adresse> loeschen | seite <seite> loeschen | gaestebuch leeren | titel <neuer Titel>");
      } else {
         String domain = a[1];
         if (Sites.get(domain) == null) {
            say(s, "Webseite " + domain + " gibt es nicht.");
         } else if (is(a[2], "loeschen", "löschen")) {
            Sites.adminDelete(domain);
            say(s, domain + " gelöscht.");
         } else if (is(a[2], "seite") && a.length >= 5 && is(a[4], "loeschen", "löschen")) {
            String err = Sites.adminDeletePage(domain, a[3].toLowerCase());
            say(s, err == null ? "Seite " + a[3] + " auf " + domain + (a[3].equalsIgnoreCase("start") ? " geleert." : " gelöscht.") : err);
         } else if (is(a[2], "gaestebuch", "gästebuch") && a.length >= 4 && is(a[3], "leeren")) {
            Sites.adminClearGuestbook(domain);
            say(s, "Gästebuch von " + domain + " geleert.");
         } else if (is(a[2], "titel") && a.length >= 4) {
            String title = String.join(" ", (CharSequence[])Arrays.copyOfRange(a, 3, a.length));
            say(s, Sites.adminTitle(domain, title) ? "Titel von " + domain + " geändert." : "Titel nicht geändert.");
         } else {
            usage(s, "/techcoreadmin webseite <adresse> loeschen | seite <seite> loeschen | gaestebuch leeren | titel <neuer Titel>");
         }

      }
   }

   private static void inbox(CommandSender s, String[] a) {
      if (a.length >= 3 && is(a[2], "leeren")) {
         UUID id = Bank.byName(a[1]);
         if (id == null) {
            say(s, "Spieler " + a[1] + " ist TechCore nicht bekannt.");
         } else {
            Inbox.clear(id);
            say(s, "Posteingang von " + Bank.nameOf(id) + " geleert.");
         }
      } else {
         usage(s, "/techcoreadmin posteingang <spieler> leeren");
      }

   }
}
