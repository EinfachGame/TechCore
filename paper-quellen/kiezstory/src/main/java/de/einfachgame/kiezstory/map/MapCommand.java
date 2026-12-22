package de.einfachgame.kiezstory.map;

import de.einfachgame.kiezstory.map.build.BuildJob;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.command.CommandExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /kiezmap – Befehle zum Bauen und Testen der Karte (Recht: kiezmap.admin).
 */
public final class MapCommand implements CommandExecutor, TabCompleter {

    private static final TextColor PINK = TextColor.color(0xFF4FD8);
    private static final TextColor CYAN = TextColor.color(0x3FF3FF);

    private final KiezMap map;

    public MapCommand(KiezMap map) {
        this.map = map;
    }

    @Override
    public boolean onCommand(CommandSender s, Command command, String label, String[] args) {
        if (!s.hasPermission("kiezmap.admin")) {
            s.sendMessage(Component.text("Dafür fehlt dir das Recht kiezmap.admin.", NamedTextColor.RED));
            return true;
        }
        String sub = args.length == 0 ? "hilfe" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "bauen" -> {
                City c = cityArg(s, args, 1);
                if (c == null) return true;
                int stage = args.length >= 3 ? parseStage(s, args[2]) : c.stage();
                if (stage < 0) return true;
                map.build(c, stage);
                ok(s, "Bau von '" + c.name() + "' auf Stufe " + stage + " gestartet. Fortschritt oben am Bildschirm.");
            }
            case "stufe" -> {
                if (args.length < 3) { usage(s, "/kiezmap stufe <stadt> <0-6>"); return true; }
                City c = cityArg(s, args, 1);
                if (c == null) return true;
                int stage = parseStage(s, args[2]);
                if (stage < 0) return true;
                map.build(c, stage);
                ok(s, "'" + c.name() + "' wechselt von Stufe " + c.stage() + " auf Stufe " + stage + " ...");
            }
            case "neu" -> {
                err(s, "Städte entstehen jetzt automatisch: Jeder Spieler bekommt mit /techcore seine eigene Welt mit Stadt.");
            }
            case "tp" -> {
                if (!(s instanceof Player p)) { err(s, "Nur im Spiel möglich."); return true; }
                City c = cityArg(s, args, 1);
                if (c == null) return true;
                p.teleport(map.spawn(c));
                ok(s, "Willkommen im Kiez '" + c.name() + "' (Stufe " + c.stage() + ").");
            }
            case "liste" -> {
                s.sendMessage(Component.text("— Städte —", PINK));
                for (City c : map.cities().all()) {
                    s.sendMessage(Component.text(" " + c.name(), CYAN)
                            .append(Component.text("  Stufe " + c.stage() + (c.built() ? "" : " (noch nicht gebaut)")
                                    + "  bei " + c.originX() + " / " + c.originZ() + "  Welt " + c.worldName(), NamedTextColor.GRAY)));
                }
            }
            case "info" -> {
                if (!(s instanceof Player p)) { err(s, "Nur im Spiel möglich."); return true; }
                City c = map.cityAt(p.getLocation());
                if (c == null) { ok(s, "Du bist in keiner Stadt."); return true; }
                District d = map.districtAt(p.getLocation());
                String where = d == null ? "auf der Straße" : d.displayName()
                        + (d.restored(c.stage()) ? " (aufgebaut)" : " (Ruine – wird ab Stufe " + d.unlockStage() + " aufgebaut)");
                ok(s, "Stadt '" + c.name() + "', Stufe " + c.stage() + " – " + where
                        + (map.isOnPlot(p.getLocation()) ? " – auf einem Bauplatz" : "")
                        + (map.isInUtilityTunnel(p.getLocation()) ? " – im Versorgungsgang (hier darfst du Kabel/Rohre bauen)" : ""));
            }
            case "karte" -> {
                s.sendMessage(Component.text("— Bezirks-Karte (Norden oben) —", PINK));
                for (String row : map.layout().rows()) {
                    Component line = Component.text(" ");
                    for (char ch : row.toCharArray()) {
                        line = line.append(Component.text(ch + " ", colorFor(District.byLetter(ch))));
                    }
                    s.sendMessage(line);
                }
                StringBuilder legend = new StringBuilder();
                for (District d : District.values()) legend.append(d.letter()).append('=').append(d.displayName())
                        .append(" (").append(d.unlockStage()).append(")  ");
                s.sendMessage(Component.text(legend.toString().trim(), NamedTextColor.GRAY));
            }
            case "tunnel" -> {
                City c = cityArg(s, args, 1);
                if (c == null) return true;
                if (args.length < 3 || !args[2].equalsIgnoreCase("bestaetigen")) {
                    err(s, "Achtung: legt alle Strom-/Wasser-Gänge von '" + c.name() + "' neu an und LEERT sie (selbst gebaute Kabel weg).");
                    usage(s, "/kiezmap tunnel " + c.name() + " bestaetigen");
                    return true;
                }
                map.build(c, c.stage(), true);
                ok(s, "Versorgungsgänge von '" + c.name() + "' werden neu angelegt.");
            }
            case "stopp" -> {
                map.builds().cancelAll();
                ok(s, "Alle Bauaufträge abgebrochen. Mit /kiezmap bauen geht es weiter.");
            }
            case "status" -> {
                BuildJob j = map.builds().active();
                if (j == null) ok(s, "Gerade wird nichts gebaut.");
                else ok(s, "Baue '" + j.context().city.name() + "' Stufe " + j.context().stage + ": "
                        + Math.round(j.progress() * 100) + " % (" + j.currentLabel() + "), "
                        + j.changedBlocks() + " Blöcke geändert, " + map.builds().waiting() + " in der Warteschlange.");
            }
            case "leben" -> {
                if (args.length < 2) { usage(s, "/kiezmap leben <an|aus>"); return true; }
                boolean on = args[1].equalsIgnoreCase("an");
                map.life().configure(on, map.maxCitizens());
                ok(s, "Stadtleben (Einwohner, Verkehr, Neon-Schilder) ist jetzt " + (on ? "an." : "aus."));
            }
            case "einwohner" -> {
                if (args.length < 3) { usage(s, "/kiezmap einwohner <stadt> <zahl|auto>"); return true; }
                City c = cityArg(s, args, 1);
                if (c == null) return true;
                int n;
                if (args[2].equalsIgnoreCase("auto")) n = -1;
                else {
                    try { n = Integer.parseInt(args[2]); } catch (NumberFormatException e) { err(s, "Bitte eine Zahl oder 'auto'."); return true; }
                }
                map.setPopulation(c.name(), n);
                map.life().refresh(c);
                ok(s, "Einwohner von '" + c.name() + "': " + (n < 0 ? "automatisch nach Stufe" : n));
            }
            case "neuladen" -> {
                List<String> warnings = map.reload();
                ok(s, "karte.yml neu geladen." + (warnings.isEmpty() ? "" : " Warnungen: " + String.join(" | ", warnings)));
                ok(s, "Hinweis: Eine geänderte Bezirks-Karte wird erst mit /kiezmap bauen <stadt> sichtbar.");
            }
            default -> help(s);
        }
        return true;
    }

    private void help(CommandSender s) {
        s.sendMessage(Component.text("— KiezMap —", PINK));
        String[][] lines = {
                {"/kiezmap tp [stadt]", "zur Werkstatt teleportieren"},
                {"/kiezmap stufe <stadt> <0-6>", "Stadt auf eine Stufe bringen (Kapitel)"},
                {"/kiezmap bauen [stadt] [stufe]", "Stadt (neu) bauen / reparieren"},
                {"/kiezmap tp <spieler>", "in die Stadt eines Spielers (seine eigene Welt)"},
                {"/kiezmap liste", "alle Städte"},
                {"/kiezmap info", "wo stehe ich?"},
                {"/kiezmap karte", "Bezirks-Karte anzeigen"},
                {"/kiezmap status | stopp", "Baufortschritt / abbrechen"},
                {"/kiezmap tunnel <stadt> bestaetigen", "Strom-/Wasser-Gänge neu anlegen (leert sie)"},
                {"/kiezmap leben <an|aus>", "Einwohner, Autos, Neon-Schilder"},
                {"/kiezmap einwohner <stadt> <zahl|auto>", "Einwohnerzahl festlegen"},
                {"/kiezmap neuladen", "karte.yml neu laden"}
        };
        for (String[] l : lines) {
            s.sendMessage(Component.text(" " + l[0], CYAN).append(Component.text(" – " + l[1], NamedTextColor.GRAY)));
        }
    }

    private City cityArg(CommandSender s, String[] args, int idx) {
        City c;
        String name;
        if (args.length > idx) {
            name = args[idx];
            c = map.city(name);
        } else if (s instanceof Player p) {
            // ohne Name: die Stadt, in der man gerade steht
            name = "(hier)";
            c = map.cityAt(p.getLocation());
        } else {
            name = "?";
            c = null;
        }
        if (c == null) err(s, "Stadt '" + name + "' gibt es nicht. /kiezmap liste zeigt alle.");
        return c;
    }

    private int parseStage(CommandSender s, String arg) {
        try {
            int v = Integer.parseInt(arg);
            if (v >= 0 && v <= 6) return v;
        } catch (NumberFormatException ignored) {
        }
        err(s, "Stufe muss eine Zahl von 0 bis 6 sein.");
        return -1;
    }

    private static TextColor colorFor(District d) {
        if (d == null) return NamedTextColor.WHITE;
        return switch (d) {
            case ZENTRUM, WERKSTATT, TURM -> NamedTextColor.LIGHT_PURPLE;
            case DOWNTOWN -> NamedTextColor.AQUA;
            case WOHNEN -> NamedTextColor.BLUE;
            case INDUSTRIE, OELFELD -> NamedTextColor.GOLD;
            case TANKSTELLE -> NamedTextColor.GREEN;
            case KRAFTWERK -> NamedTextColor.YELLOW;
            case MARKT -> NamedTextColor.RED;
            case RECHENZENTRUM -> NamedTextColor.DARK_AQUA;
            case PARK -> NamedTextColor.DARK_GREEN;
            case REAKTOR -> NamedTextColor.DARK_RED;
            case BAUPLATZ -> NamedTextColor.WHITE;
        };
    }

    private static void ok(CommandSender s, String msg) { s.sendMessage(Component.text(msg, PINK)); }
    private static void err(CommandSender s, String msg) { s.sendMessage(Component.text(msg, NamedTextColor.RED)); }
    private static void usage(CommandSender s, String msg) { s.sendMessage(Component.text("Benutzung: " + msg, NamedTextColor.YELLOW)); }

    @Override
    public List<String> onTabComplete(CommandSender s, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String o : new String[]{"tp", "stufe", "bauen", "neu", "liste", "info", "karte", "status", "stopp", "tunnel", "leben", "einwohner", "neuladen", "hilfe"})
                if (o.startsWith(args[0].toLowerCase(Locale.ROOT))) out.add(o);
        } else if (args.length == 2 && List.of("tp", "stufe", "bauen", "einwohner", "tunnel").contains(args[0].toLowerCase(Locale.ROOT))) {
            for (City c : map.cities().all()) if (c.name().toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))) out.add(c.name());
        } else if (args.length == 2 && args[0].equalsIgnoreCase("leben")) {
            out.add("an");
            out.add("aus");
        } else if (args.length == 3 && List.of("stufe", "bauen").contains(args[0].toLowerCase(Locale.ROOT))) {
            for (int i = 0; i <= 6; i++) out.add(String.valueOf(i));
        }
        return out;
    }
}
