package de.einfachgame.kiezstory;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Die Anzeige rechts am Bildschirm: Kapitel, Auftrag, Kiezmark, Einwohner, Steuern. */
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
        update(p);
    }

    public void hide(Player p) {
        if (p.getScoreboard().getObjective("kiez") != null) {
            p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        }
    }

    public void update(Player p) {
        Scoreboard board = p.getScoreboard();
        Objective o = board.getObjective("kiez");
        if (o == null) {
            return;
        }
        PlayerData d = plugin.store().get(p);
        QuestManager.Quest q = plugin.quests().current(d);

        List<String> lines = new ArrayList<>();
        lines.add("§7Kapitel " + d.chapter + ": §f" + plugin.quests().chapterName(d));
        lines.add(" ");
        lines.add("§e§lAuftrag:");
        if (q != null) {
            lines.add("§f" + q.title);
            lines.add("§7Fortschritt: §a" + Math.min(q.target, plugin.quests().progress(p, d, q)) + "§7/§a" + q.target);
        } else {
            lines.add("§fFortsetzung folgt ...");
        }
        lines.add("  ");
        lines.add("§6Kiezmark: §f" + d.kiezmark);
        lines.add("§bEinwohner: §f" + d.residents);
        lines.add("§7Häuser mit Strom: §f" + d.powered + "/" + d.houses.size());
        int s = Math.max(0, d.taxSeconds);
        lines.add("§7Steuern in: §f" + (s / 60) + ":" + String.format("%02d", s % 60));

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
