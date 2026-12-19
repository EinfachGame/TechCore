package de.einfachgame.kiezstory;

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

public class Sidebar {
   private final KiezStoryPlugin plugin;

   public Sidebar(KiezStoryPlugin plugin) {
      this.plugin = plugin;
   }

   public void show(Player p) {
      Scoreboard board = p.getScoreboard();
      if (board == Bukkit.getScoreboardManager().getMainScoreboard() || board.getObjective("kiez") == null) {
         board = Bukkit.getScoreboardManager().getNewScoreboard();
         Objective o = board.registerNewObjective("kiez", Criteria.DUMMY, Msg.c("<gold><bold>KIEZ-STORY"));
         o.setDisplaySlot(DisplaySlot.SIDEBAR);
         o.numberFormat(NumberFormat.blank());
         p.setScoreboard(board);
      }

      this.update(p);
   }

   public void hide(Player p) {
      if (p.getScoreboard().getObjective("kiez") != null) {
         p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
      }

   }

   public void update(Player p) {
      Scoreboard board = p.getScoreboard();
      Objective o = board.getObjective("kiez");
      if (o != null) {
         PlayerData d = this.plugin.store().get(p);
         QuestManager.Quest q = this.plugin.quests().current(d);
         List<String> lines = new ArrayList();
         int var10001 = d.chapter;
         lines.add("§7Kapitel " + var10001 + ": §f" + this.plugin.quests().chapterName(d));
         lines.add(" ");
         lines.add("§e§lAuftrag:");
         if (q != null) {
            lines.add("§f" + q.title);
            var10001 = Math.min(q.target, Math.max(0, d.lastProgress));
            lines.add("§7Fortschritt: §a" + var10001 + "§7/§a" + q.target);
         } else {
            lines.add("§fFortsetzung folgt ...");
         }

         lines.add("  ");
         lines.add("§6Kiezmark: §f" + TechCoreBridge.kiezmark(d.uuid));
         lines.add("§bEinwohner: §f" + d.residents);
         var10001 = d.powered;
         lines.add("§7Häuser mit Strom: §f" + var10001 + "/" + d.houses.size());
         int s = Math.max(0, d.taxSeconds);
         lines.add("§7Steuern in: §f" + s / 60 + ":" + String.format("%02d", s % 60));

         for(String entry : new HashSet<>(board.getEntries())) {
            board.resetScores(entry);
         }

         Set<String> used = new HashSet();
         int score = lines.size();

         for(String line : lines) {
            String entry;
            for(entry = line; !used.add(entry); entry = entry + "§r") {
            }

            o.getScore(entry).setScore(score--);
         }

      }
   }
}
