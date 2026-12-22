package de.einfachgame.kiezstory;

import de.einfachgame.kiezstory.dashboard.Dashboard;
import de.einfachgame.kiezstory.dashboard.DashboardDaten;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

/**
 * Anzeige in der Stadt: entweder das Dashboard (Kasten oben in der Mitte, braucht das Kiez-Ressourcenpaket)
 * oder die Seitenleiste. Die Seitenleiste gibt es nur, wenn KiezStory sie zeigen soll
 * (config.yml: seitenleiste, bei "auto" nur ohne das Plugin TAB).
 */
public class Sidebar {
   private final KiezStoryPlugin plugin;
   private final Dashboard dashboard;

   public Sidebar(KiezStoryPlugin plugin) {
      this.plugin = plugin;
      this.dashboard = new Dashboard(plugin, this::umschalten);
   }

   public Dashboard dashboard() {
      return this.dashboard;
   }

   /** Wird vom Dashboard aufgerufen, wenn ein Spieler wechseln soll (Paket geladen, /kiezhud ...). */
   private void umschalten(Player p) {
      if (this.plugin.welten() != null && this.plugin.welten().isCityWorld(p.getWorld())) {
         this.show(p);
      } else {
         this.dashboard.verstecke(p);
      }
   }

   private boolean wantSidebar(Player p, boolean useDashboard) {
      return this.plugin.sidebarOn() && (!useDashboard || this.dashboard.seitenleisteDazu());
   }

   public void show(Player p) {
      boolean useDashboard = this.dashboard.nutzt(p);
      if (!useDashboard) {
         this.dashboard.verstecke(p);
      }

      if (this.wantSidebar(p, useDashboard)) {
         this.showSidebar(p);
      } else {
         this.hideSidebar(p);
      }

      this.update(p);
   }

   public void hide(Player p) {
      this.dashboard.verstecke(p);
      this.hideSidebar(p);
   }

   public void update(Player p) {
      PlayerData d = this.plugin.store().get(p);
      QuestManager.Quest q = this.plugin.quests().current(d);
      // Letzter gemessener Fortschritt (die Aufträge werden alle 2 Sekunden gezählt, hier nicht noch einmal)
      int progress = q == null ? 0 : Math.min(q.target, Math.max(0, d.lastProgress));
      boolean useDashboard = this.dashboard.nutzt(p);
      boolean hasSidebar = p.getScoreboard().getObjective("kiez") != null;
      boolean wantSidebar = this.wantSidebar(p, useDashboard);
      if (!useDashboard && this.dashboard.sichtbar(p)) {
         this.dashboard.verstecke(p);
      }

      if (wantSidebar != hasSidebar) {
         if (wantSidebar) {
            this.showSidebar(p);
         } else {
            this.hideSidebar(p);
         }
      }

      if (useDashboard) {
         this.dashboard.zeige(p, new DashboardDaten(TechCoreBridge.kiezmark(d.uuid), d.residents, d.powered, d.houses.size(), d.taxSeconds, d.chapter,
            this.plugin.quests().chapterName(d), q == null ? null : q.title, progress, q == null ? 1 : q.target));
      }

      if (wantSidebar) {
         this.updateSidebar(p, d, q, progress);
      }
   }

   // ---------------------------------------------------------------- Seitenleiste

   private void showSidebar(Player p) {
      Scoreboard board = p.getScoreboard();
      if (board == Bukkit.getScoreboardManager().getMainScoreboard() || board.getObjective("kiez") == null) {
         board = Bukkit.getScoreboardManager().getNewScoreboard();
         Objective o = board.registerNewObjective("kiez", Criteria.DUMMY, Msg.c("<gold><bold>KIEZ-STORY"));
         o.setDisplaySlot(DisplaySlot.SIDEBAR);
         o.numberFormat(NumberFormat.blank());
         p.setScoreboard(board);
      }
   }

   private void hideSidebar(Player p) {
      if (p.getScoreboard().getObjective("kiez") != null) {
         p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
      }
   }

   private void updateSidebar(Player p, PlayerData d, QuestManager.Quest q, int progress) {
      Scoreboard board = p.getScoreboard();
      Objective o = board.getObjective("kiez");
      if (o != null) {
         List<String> lines = new ArrayList<>();
         lines.add("§7Kapitel " + d.chapter + ": §f" + this.plugin.quests().chapterName(d));
         lines.add(" ");
         lines.add("§e§lAuftrag:");
         if (q != null) {
            lines.add("§f" + q.title);
            lines.add("§7Fortschritt: §a" + progress + "§7/§a" + q.target);
         } else {
            lines.add("§fFortsetzung folgt ...");
         }

         lines.add("  ");
         lines.add("§6Kiezmark: §f" + TechCoreBridge.kiezmark(d.uuid));
         lines.add("§bEinwohner: §f" + d.residents);
         lines.add("§7Häuser mit Strom: §f" + d.powered + "/" + d.houses.size());
         int s = Math.max(0, d.taxSeconds);
         lines.add("§7Steuern in: §f" + s / 60 + ":" + String.format("%02d", s % 60));

         for (String entry : new HashSet<>(board.getEntries())) {
            board.resetScores(entry);
         }

         Set<String> used = new HashSet<>();
         int score = lines.size();
         for (String line : lines) {
            String entry = line;
            while (!used.add(entry)) {
               entry = entry + "§r";
            }

            o.getScore(entry).setScore(score--);
         }
      }
   }
}
