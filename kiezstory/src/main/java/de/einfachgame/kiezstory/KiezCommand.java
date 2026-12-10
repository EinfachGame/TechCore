package de.einfachgame.kiezstory;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * /kiez                  – in die eigene Stadt (beim ersten Mal wird sie gebaut)
 * /kiez verlassen        – zurück in die normale Welt
 * /kiez shop             – Händler öffnen
 * /kiez auftrag          – aktuellen Auftrag anzeigen
 * /kiez info             – Übersicht über die Stadt
 * /kiez admin ...        – Werkzeuge für Admins
 */
public class KiezCommand implements TabExecutor {

    private final KiezStoryPlugin plugin;

    public KiezCommand(KiezStoryPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("admin")) {
            return admin(sender, args);
        }
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Nur im Spiel nutzbar.");
            return true;
        }
        PlayerData d = plugin.store().get(p);
        String sub = args.length == 0 ? "" : args[0].toLowerCase();
        switch (sub) {
            case "" -> plugin.enter(p);
            case "verlassen" -> plugin.leave(p);
            case "shop", "haendler" -> {
                if (!p.getWorld().equals(plugin.kiezWorld()) || !d.built) {
                    Msg.send(p, "<red>Den Händler gibt es nur in deinem Kiez. Geh mit <white>/kiez</white> hin.");
                } else {
                    plugin.shop().open(p);
                }
            }
            case "auftrag" -> {
                QuestManager.Quest q = plugin.quests().current(d);
                if (q == null) {
                    Msg.send(p, "<gray>Gerade gibt es keinen Auftrag – neue Kapitel folgen.");
                } else {
                    Msg.send(p, "<yellow>Kapitel " + d.chapter + " – " + plugin.quests().chapterName(d));
                    Msg.send(p, "<yellow>Auftrag:</yellow> <white>" + q.title + "</white> <gray>("
                            + plugin.quests().progress(p, d, q) + "/" + q.target + ")");
                    q.text.forEach(line -> Msg.otto(p, line));
                }
            }
            case "anschluss" -> {
                House h = plugin.city().nearestUnpowered(p, d);
                if (h == null) {
                    Msg.send(p, "<green>Alle deine Gebäude haben Strom!");
                } else {
                    org.bukkit.Location target = new org.bukkit.Location(p.getWorld(), h.ax + 0.5, h.ay, h.az + 0.5);
                    p.setCompassTarget(target);
                    int dist = (int) p.getLocation().distance(target);
                    Msg.send(p, "<yellow>Nächster Hausanschluss ohne Strom:</yellow> <white>" + h.ax + " / " + h.ay + " / " + h.az
                            + "</white> <gray>(" + dist + " Blöcke " + direction(p, target) + ")");
                    Msg.send(p, "<gray>Er funkelt und hat ein rotes Schild darüber. Dein Kompass zeigt jetzt dorthin.");
                }
            }
            case "info" -> {
                Msg.send(p, "<gold>Dein Kiez</gold> <gray>(Grundstück " + d.plot + ")");
                Msg.send(p, "<gray>Kiezmark: <gold>" + d.kiezmark);
                Msg.send(p, "<gray>Einwohner: <aqua>" + d.residents + "</aqua>  Häuser mit Strom: <white>" + d.powered + "/" + d.houses.size());
                Msg.send(p, "<gray>Steuern bisher: <white>" + d.taxTotal + "</white>  Neubauten: <white>" + d.neubauten);
            }
            default -> help(p);
        }
        return true;
    }

    private static String direction(Player p, org.bukkit.Location t) {
        double dx = t.getX() - p.getLocation().getX(), dz = t.getZ() - p.getLocation().getZ();
        String ns = dz < -3 ? "Norden" : dz > 3 ? "Süden" : "";
        String ew = dx > 3 ? "Osten" : dx < -3 ? "Westen" : "";
        String dir = ns.isEmpty() ? ew : ew.isEmpty() ? ns : ns.replace("en", "") + ew.toLowerCase();
        return dir.isEmpty() ? "direkt hier" : "Richtung " + dir;
    }

    private void help(CommandSender s) {
        Msg.send(s, "<gold>Kiez-Story</gold> <gray>– Befehle:");
        Msg.send(s, "<white>/kiez</white> <gray>– in deine Stadt");
        Msg.send(s, "<white>/kiez verlassen</white> <gray>– zurück in die normale Welt");
        Msg.send(s, "<white>/kiez shop</white> <gray>– Händler öffnen");
        Msg.send(s, "<white>/kiez auftrag</white> <gray>– aktueller Auftrag");
        Msg.send(s, "<white>/kiez anschluss</white> <gray>– zum nächsten Hausanschluss ohne Strom");
        Msg.send(s, "<white>/kiez info</white> <gray>– Übersicht");
    }

    private boolean admin(CommandSender s, String[] a) {
        if (!s.hasPermission("kiezstory.admin")) {
            Msg.send(s, "<red>Dafür hast du keine Rechte.");
            return true;
        }
        if (a.length < 2) {
            Msg.send(s, "<white>/kiez admin geld <spieler> <betrag></white> <gray>– Kiezmark geben (oder abziehen mit -)");
            Msg.send(s, "<white>/kiez admin kapitel <spieler> <nummer></white> <gray>– Kapitel setzen");
            Msg.send(s, "<white>/kiez admin auftrag <spieler></white> <gray>– aktuellen Auftrag überspringen");
            Msg.send(s, "<white>/kiez admin figuren <spieler></white> <gray>– Otto und Händler neu aufstellen");
            Msg.send(s, "<white>/kiez admin neuladen</white> <gray>– quests.yml, shop.yml und config.yml neu laden");
            return true;
        }
        String sub = a[1].toLowerCase();
        if (sub.equals("neuladen")) {
            plugin.reloadConfig();
            plugin.quests().load();
            plugin.shop().load();
            Msg.send(s, "<green>Neu geladen.");
            return true;
        }
        if (a.length < 3) {
            Msg.send(s, "<red>Spielername fehlt.");
            return true;
        }
        PlayerData d = plugin.store().byName(a[2]);
        if (d == null) {
            Msg.send(s, "<red>Spieler nicht gefunden (er muss schon einmal im Kiez gewesen sein).");
            return true;
        }
        switch (sub) {
            case "geld" -> {
                long amount = a.length > 3 ? parse(a[3]) : 0;
                d.kiezmark = Math.max(0, d.kiezmark + amount);
                Msg.send(s, "<green>" + d.name + " hat jetzt " + d.kiezmark + " Kiezmark.");
            }
            case "kapitel" -> {
                d.chapter = Math.max(1, (int) (a.length > 3 ? parse(a[3]) : 1));
                d.quest = 0;
                d.progress = 0;
                d.questStarted = false;
                Msg.send(s, "<green>" + d.name + " ist jetzt in Kapitel " + d.chapter + ".");
            }
            case "auftrag" -> {
                QuestManager.Quest q = plugin.quests().current(d);
                if (q != null) {
                    d.progress = q.target;
                    if (q.type != QuestManager.Type.GESPRAECH && q.type != QuestManager.Type.LIEFERN) {
                        // Fortschritt kommt bei diesen Typen aus der Welt – direkt weiterschalten
                        d.quest++;
                        d.progress = 0;
                        d.questStarted = false;
                    }
                    Msg.send(s, "<green>Auftrag „" + q.title + "“ übersprungen.");
                }
            }
            case "figuren" -> {
                if (d.built) {
                    plugin.spawnNpcs(d);
                    Msg.send(s, "<green>Otto und der Händler stehen wieder.");
                }
            }
            default -> Msg.send(s, "<red>Unbekannter Admin-Befehl.");
        }
        plugin.store().save(d);
        return true;
    }

    private static long parse(String s) {
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : List.of("verlassen", "shop", "auftrag", "anschluss", "info")) {
                if (s.startsWith(args[0].toLowerCase())) {
                    out.add(s);
                }
            }
            if (sender.hasPermission("kiezstory.admin") && "admin".startsWith(args[0].toLowerCase())) {
                out.add("admin");
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("admin") && sender.hasPermission("kiezstory.admin")) {
            for (String s : List.of("geld", "kapitel", "auftrag", "figuren", "neuladen")) {
                if (s.startsWith(args[1].toLowerCase())) {
                    out.add(s);
                }
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("admin")) {
            return null; // Spielernamen
        }
        return out;
    }
}
