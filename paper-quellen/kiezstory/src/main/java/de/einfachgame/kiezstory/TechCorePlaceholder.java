package de.einfachgame.kiezstory;

import java.util.Locale;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

/**
 * KiezCraft: Platzhalter für das TAB-Scoreboard in der TechCore-Welt (wie %prison_...% bei Prison).
 * %techcore_kiezmark%, %techcore_kapitel%, %techcore_kapitelname%, %techcore_auftrag%, %techcore_fortschritt%,
 * %techcore_einwohner%, %techcore_haeuser%, %techcore_steuern_in%, %techcore_feld%, %techcore_besuch%
 * Liest nur Daten, die schon im Speicher sind (keine Plattenzugriffe, kein Durchsuchen der Maschinen).
 */
final class TechCorePlaceholder extends PlaceholderExpansion {
   private final KiezStoryPlugin plugin;

   TechCorePlaceholder(KiezStoryPlugin plugin) {
      this.plugin = plugin;
   }

   public String getIdentifier() {
      return "techcore";
   }

   public String getAuthor() {
      return "KiezCraft";
   }

   public String getVersion() {
      return this.plugin.getPluginMeta().getVersion();
   }

   public boolean persist() {
      return true;
   }

   public String onRequest(OfflinePlayer player, String params) {
      if (player == null) {
         return null;
      } else if (params.equals("kiezmark")) {
         return number(TechCoreBridge.kiezmark(player.getUniqueId()));
      } else {
         PlayerData d = this.plugin.store().cached(player.getUniqueId());
         if (d == null) {
            return "-";
         } else {
            QuestManager.Quest q;
            switch (params) {
               case "kapitel":
                  return String.valueOf(d.chapter);
               case "kapitelname":
                  return this.plugin.quests().chapterName(d);
               case "auftrag":
                  q = this.plugin.quests().current(d);
                  return q == null ? "Fortsetzung folgt ..." : q.title;
               case "fortschritt":
                  q = this.plugin.quests().current(d);
                  return q != null && d.lastProgress >= 0 ? Math.min(q.target, d.lastProgress) + "/" + q.target : "-";
               case "einwohner":
                  return number((long)d.residents);
               case "haeuser":
                  return d.powered + "/" + d.houses.size();
               case "steuern_in":
                  int s = Math.max(0, d.taxSeconds);
                  return s / 60 + ":" + String.format(Locale.ROOT, "%02d", s % 60);
               case "feld":
                  return d.plot < 0 ? "-" : Plots.name(d.plot);
               case "besuch":
                  return d.visitsOff ? "abgelehnt" : "erlaubt";
               default:
                  return null;
            }
         }
      }
   }

   private static String number(long v) {
      return String.format(Locale.GERMANY, "%,d", v);
   }
}
