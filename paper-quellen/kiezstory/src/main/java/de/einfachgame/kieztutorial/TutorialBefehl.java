package de.einfachgame.kieztutorial;

import de.einfachgame.kieztutorial.daten.BlockPos;
import de.einfachgame.kieztutorial.daten.SchrittTyp;
import de.einfachgame.kieztutorial.daten.TutorialSchritt;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /kieztutorial (kurz /ktut)
 *
 * Spieler:  start, stopp
 * Admin:    start|stopp|neustart|weiter <spieler>, liste, reload
 * Editor:   punkt|block|route|rueckgaengig|leeren <schritt> [hier]
 */
final class TutorialBefehl implements TabExecutor {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final String PREFIX = "<dark_gray>[<gold>Kiez-Tutorial</gold>]</dark_gray> ";
    private static final List<String> UNTER = List.of(
            "start", "stopp", "neustart", "weiter", "liste", "reload",
            "punkt", "block", "route", "rueckgaengig", "leeren");

    private final KiezTutorialPlugin plugin;

    TutorialBefehl(KiezTutorialPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (args.length == 0) {
            hilfe(sender);
            return true;
        }
        String unter = args[0].toLowerCase(Locale.ROOT);
        boolean admin = sender.hasPermission("kieztutorial.admin");

        switch (unter) {
            case "start", "stopp", "neustart", "weiter" -> {
                Player ziel = zielSpieler(sender, args, admin);
                if (ziel == null) return true;
                if (!admin && !(unter.equals("start") || unter.equals("stopp"))) {
                    keineRechte(sender);
                    return true;
                }
                switch (unter) {
                    case "start" -> plugin.starte(ziel, false);
                    case "neustart" -> {
                        plugin.fortschrittLoeschen(ziel);
                        plugin.starte(ziel, true);
                    }
                    case "stopp" -> {
                        plugin.stoppe(ziel);
                        nachricht(sender, "<gray>Tutorial fuer <white>" + ziel.getName()
                                + "</white> angehalten. Mit <yellow>/ktut start</yellow> geht es weiter.");
                    }
                    case "weiter" -> {
                        if (!plugin.laeuft(ziel)) nachricht(sender, "<red>Bei " + ziel.getName() + " laeuft kein Tutorial.");
                        else plugin.ueberspringen(ziel);
                    }
                }
            }
            case "liste" -> {
                if (!admin) { keineRechte(sender); return true; }
                nachricht(sender, "<yellow>Schritte (Welt <gold>" + plugin.daten().weltName() + "</gold>):");
                int i = 1;
                for (TutorialSchritt s : plugin.daten().schritte()) {
                    String status = s.istEingerichtet() ? "<green>✔" : "<red>✘ fehlt";
                    String extra = switch (s.typ()) {
                        case GEHE_ZU -> s.ziel() == null ? "" : " <dark_gray>(" + s.ziel().alsText() + ")";
                        case BAUEN -> " <dark_gray>(" + s.positionen().size() + " Bloecke)";
                        case LEITUNG -> " <dark_gray>(" + s.positionen().size() + " Punkte, "
                                + s.zielBloecke().size() + " Bloecke)";
                    };
                    sender.sendMessage(MM.deserialize(" <gray>" + i++ + ". <white>" + s.id() + " <gray>["
                            + s.typ() + "] " + status + extra));
                }
            }
            case "reload" -> {
                if (!admin) { keineRechte(sender); return true; }
                plugin.neuLaden();
                nachricht(sender, "<green>config.yml und tutorial.yml neu geladen.");
            }
            case "punkt", "block", "route", "rueckgaengig", "leeren" -> {
                if (!admin) { keineRechte(sender); return true; }
                editor(sender, unter, args);
            }
            default -> hilfe(sender);
        }
        return true;
    }

    // ------------------------------------------------------------------
    //  Editor: Punkte im Spiel setzen
    // ------------------------------------------------------------------

    private void editor(CommandSender sender, String unter, String[] args) {
        if (!(sender instanceof Player p)) {
            nachricht(sender, "<red>Das geht nur im Spiel.");
            return;
        }
        if (args.length < 2) {
            nachricht(sender, "<red>Benutzung: /ktut " + unter + " <schritt> [hier]");
            return;
        }
        TutorialSchritt s = plugin.daten().schritt(args[1]);
        if (s == null) {
            nachricht(sender, "<red>Schritt '" + args[1] + "' gibt es nicht. <gray>/ktut liste");
            return;
        }
        if (!p.getWorld().getName().equals(plugin.daten().weltName())) {
            nachricht(sender, "<red>Du musst in der Welt '" + plugin.daten().weltName() + "' sein.");
            return;
        }
        boolean hier = args.length >= 3 && args[2].equalsIgnoreCase("hier");

        switch (unter) {
            case "punkt" -> {
                if (s.typ() != SchrittTyp.GEHE_ZU) { falscherTyp(sender, s, "block/route"); return; }
                s.setZiel(BlockPos.von(p.getLocation()));
                speichern(sender, s, "<green>Ziel von <white>" + s.id() + "</white> gesetzt: " + s.ziel().alsText());
            }
            case "block", "route" -> {
                SchrittTyp passend = unter.equals("block") ? SchrittTyp.BAUEN : SchrittTyp.LEITUNG;
                if (s.typ() != passend) {
                    falscherTyp(sender, s, s.typ() == SchrittTyp.GEHE_ZU ? "punkt"
                            : (s.typ() == SchrittTyp.BAUEN ? "block" : "route"));
                    return;
                }
                BlockPos pos = hier ? BlockPos.von(p.getLocation()) : angeschauterPlatz(p);
                if (pos == null) {
                    nachricht(sender, "<red>Schau auf einen Block (max. 8 Bloecke weit) – der Platz davor wird genommen."
                            + " Oder: <yellow>/ktut " + unter + " " + s.id() + " hier</yellow>");
                    return;
                }
                if (s.positionen().contains(pos)) {
                    nachricht(sender, "<yellow>Dieser Punkt ist schon drin.");
                    return;
                }
                s.positionen().add(pos);
                String info = unter.equals("route")
                        ? "Routenpunkt " + s.positionen().size() + " (" + pos.alsText() + ") – Strecke jetzt "
                          + s.zielBloecke().size() + " Bloecke lang"
                        : "Block " + s.positionen().size() + " (" + pos.alsText() + ")";
                speichern(sender, s, "<green>" + info);
            }
            case "rueckgaengig" -> {
                if (s.typ() == SchrittTyp.GEHE_ZU) {
                    s.setZiel(null);
                    speichern(sender, s, "<yellow>Ziel von " + s.id() + " entfernt.");
                } else if (s.positionen().isEmpty()) {
                    nachricht(sender, "<yellow>Keine Punkte vorhanden.");
                } else {
                    BlockPos weg = s.positionen().remove(s.positionen().size() - 1);
                    speichern(sender, s, "<yellow>Letzten Punkt entfernt (" + weg.alsText() + ").");
                }
            }
            case "leeren" -> {
                s.setZiel(null);
                s.positionen().clear();
                speichern(sender, s, "<yellow>Alle Punkte von " + s.id() + " geloescht.");
            }
        }
    }

    /** Der freie Platz vor dem Block, den der Spieler anschaut. */
    private BlockPos angeschauterPlatz(Player p) {
        Block b = p.getTargetBlockExact(8);
        BlockFace seite = p.getTargetBlockFace(8);
        if (b == null || seite == null) return null;
        return BlockPos.von(b.getRelative(seite));
    }

    private void speichern(CommandSender sender, TutorialSchritt s, String text) {
        if (plugin.daten().speichern(s)) {
            nachricht(sender, text);
            plugin.sitzungenAuffrischen();
        } else {
            nachricht(sender, "<red>Speichern fehlgeschlagen – siehe Konsole.");
        }
    }

    // ------------------------------------------------------------------
    //  Hilfen
    // ------------------------------------------------------------------

    private Player zielSpieler(CommandSender sender, String[] args, boolean admin) {
        if (args.length >= 2) {
            if (!admin) { keineRechte(sender); return null; }
            Player p = Bukkit.getPlayerExact(args[1]);
            if (p == null) nachricht(sender, "<red>Spieler '" + args[1] + "' ist nicht online.");
            return p;
        }
        if (sender instanceof Player p) return p;
        nachricht(sender, "<red>Bitte einen Spielernamen angeben.");
        return null;
    }

    private void falscherTyp(CommandSender sender, TutorialSchritt s, String richtig) {
        nachricht(sender, "<red>" + s.id() + " ist vom Typ " + s.typ() + ". Benutze hier: <yellow>/ktut " + richtig);
    }

    private void keineRechte(CommandSender sender) {
        nachricht(sender, "<red>Dafuer hast du keine Rechte.");
    }

    private void nachricht(CommandSender sender, String text) {
        sender.sendMessage(MM.deserialize(PREFIX + text));
    }

    private void hilfe(CommandSender sender) {
        nachricht(sender, "<yellow>Befehle:");
        sender.sendMessage(MM.deserialize(" <white>/ktut start</white> <gray>– Tutorial starten / weitermachen"));
        sender.sendMessage(MM.deserialize(" <white>/ktut stopp</white> <gray>– Tutorial anhalten"));
        if (!sender.hasPermission("kieztutorial.admin")) return;
        sender.sendMessage(MM.deserialize(" <white>/ktut neustart|weiter [spieler]</white> <gray>– von vorne / Schritt ueberspringen"));
        sender.sendMessage(MM.deserialize(" <white>/ktut liste</white> <gray>– alle Schritte und ob sie eingerichtet sind"));
        sender.sendMessage(MM.deserialize(" <white>/ktut punkt <schritt></white> <gray>– Ziel auf deine Position"));
        sender.sendMessage(MM.deserialize(" <white>/ktut block <schritt> [hier]</white> <gray>– Bau-Box hinzufuegen"));
        sender.sendMessage(MM.deserialize(" <white>/ktut route <schritt> [hier]</white> <gray>– Leitungs-Routenpunkt hinzufuegen"));
        sender.sendMessage(MM.deserialize(" <white>/ktut rueckgaengig|leeren <schritt></white> <gray>– Punkte entfernen"));
        sender.sendMessage(MM.deserialize(" <white>/ktut reload</white> <gray>– Dateien neu laden"));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, String @NotNull [] args) {
        boolean admin = sender.hasPermission("kieztutorial.admin");
        List<String> vorschlaege = new ArrayList<>();
        if (args.length == 1) {
            for (String u : UNTER) {
                if (!admin && !(u.equals("start") || u.equals("stopp"))) continue;
                vorschlaege.add(u);
            }
        } else if (args.length == 2 && admin) {
            String u = args[0].toLowerCase(Locale.ROOT);
            if (List.of("start", "stopp", "neustart", "weiter").contains(u)) {
                for (Player p : Bukkit.getOnlinePlayers()) vorschlaege.add(p.getName());
            } else if (List.of("punkt", "block", "route", "rueckgaengig", "leeren").contains(u)) {
                for (TutorialSchritt s : plugin.daten().schritte()) vorschlaege.add(s.id());
            }
        } else if (args.length == 3 && admin && List.of("block", "route").contains(args[0].toLowerCase(Locale.ROOT))) {
            vorschlaege.add("hier");
        }
        String anfang = args[args.length - 1].toLowerCase(Locale.ROOT);
        vorschlaege.removeIf(v -> !v.toLowerCase(Locale.ROOT).startsWith(anfang));
        return vorschlaege;
    }
}
