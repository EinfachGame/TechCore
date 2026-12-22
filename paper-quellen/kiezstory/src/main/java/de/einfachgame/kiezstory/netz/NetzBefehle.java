package de.einfachgame.kiezstory.netz;

import de.einfachgame.kiezstory.KiezStoryPlugin;
import de.einfachgame.kiezstory.Msg;
import de.einfachgame.kiezstory.PlayerData;
import de.einfachgame.techcoreplugin.funk.Funkmast;
import de.einfachgame.techcoreplugin.funk.FunkmastTile;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Befehle /webseite und /funkmast. */
final class NetzBefehle implements TabExecutor {

    private static final Pattern KNOPF = Pattern.compile("\\[knopf:([^\\]]{1,40})\\]\\(([a-z0-9_-]{1,20})\\)");

    private final KiezNetz netz;
    private final KiezStoryPlugin plugin;

    NetzBefehle(KiezNetz netz) {
        this.netz = netz;
        this.plugin = netz.plugin();
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
        if (cmd.getName().equalsIgnoreCase("webseite")) return webseite(s, args);
        if (cmd.getName().equalsIgnoreCase("funkmast")) return funkmast(s, args);
        return false;
    }

    // ===================== /webseite =====================

    private boolean webseite(CommandSender s, String[] args) {
        String unter = args.length == 0 ? "info" : args[0].toLowerCase();

        if (unter.equals("ansehen")) {
            ansehen(s, args);
            return true;
        }
        if (!(s instanceof Player p)) {
            Msg.send(s, "<red>Nur im Spiel.</red>");
            return true;
        }
        WebseitenVerwaltung web = netz.webseiten();
        PlayerData d = plugin.store().get(p);

        switch (unter) {
            case "info" -> {
                WebseitenVerwaltung.Webseite w = web.von(p.getUniqueId());
                if (w == null) {
                    Msg.send(p, "<gray>Du hast noch keine Webseite. Geh in die Kiez-Welt – Otto richtet dir eine ein.</gray>");
                    return true;
                }
                String ort = w.domain == null ? "Ottos Server" : "tech://" + w.domain + " (dein Server)";
                Msg.send(p, "<aqua>Deine Webseite</aqua> <gray>– " + ort + ", " + web.seitenNamen(w).size() + " Seiten</gray>");
                if (web.istVeraltet(p.getUniqueId())) {
                    Msg.send(p, "<red>Veraltet oder offline!</red> <gray>Deine Einwohner zahlen "
                            + netz.einstellungen().veraltetAbzugProzent + " % weniger Steuern. Aktualisieren: Buch und Feder in die Hand, <white>/webseite schreiben</white></gray>");
                } else {
                    Msg.send(p, "<green>Aktuell.</green> <gray>Aktualisieren in spätestens <white>"
                            + web.stundenBisVeraltet(p.getUniqueId()) + " Stunden</white>.</gray>");
                }
                Msg.send(p, "<gray>/webseite schreiben [seite] · ansehen [spieler] [seite] · seiten · loeschen (seite)"
                        + (w.domain == null ? " · umziehen (adresse)" : "") + "</gray>");
            }
            case "schreiben" -> {
                ItemStack hand = p.getInventory().getItemInMainHand();
                if (!(hand.getItemMeta() instanceof BookMeta buch)) {
                    Msg.send(p, "<red>Halte ein Buch und Feder (oder ein signiertes Buch) mit deinem Text in der Hand.</red>");
                    return true;
                }
                StringBuilder text = new StringBuilder();
                for (Component seite : buch.pages()) {
                    if (!text.isEmpty()) text.append('\n');
                    text.append(PlainTextComponentSerializer.plainText().serialize(seite));
                }
                String inhalt = text.toString().strip();
                if (inhalt.isEmpty()) {
                    Msg.send(p, "<red>Das Buch ist leer.</red>");
                    return true;
                }
                int max = netz.einstellungen().maxZeichen;
                boolean gekuerzt = inhalt.length() > max;
                if (gekuerzt) inhalt = inhalt.substring(0, max);
                String seite = args.length > 1 ? args[1].toLowerCase() : "start";
                String fehler = web.schreiben(p, seite, inhalt);
                if (fehler != null) {
                    Msg.send(p, "<red>" + fehler + "</red>");
                } else {
                    Msg.send(p, "<green>Seite \"" + seite + "\" gespeichert – deine Webseite ist wieder aktuell.</green>"
                            + (gekuerzt ? " <yellow>(auf " + max + " Zeichen gekürzt)</yellow>" : ""));
                    Msg.send(p, "<gray>Tipp: Zeilen mit <white># </white> am Anfang werden Überschriften, "
                            + "<white>[knopf:Text](seite)</white> wird ein Link.</gray>");
                }
            }
            case "seiten" -> {
                WebseitenVerwaltung.Webseite w = web.von(p.getUniqueId());
                if (w == null) {
                    Msg.send(p, "<gray>Du hast noch keine Webseite.</gray>");
                    return true;
                }
                Msg.send(p, "<aqua>Seiten:</aqua> <white>" + String.join(", ", web.seitenNamen(w)) + "</white>");
            }
            case "loeschen" -> {
                if (args.length < 2) {
                    Msg.send(p, "<gray>/webseite loeschen (seite)</gray>");
                    return true;
                }
                String fehler = web.loeschen(p, args[1].toLowerCase());
                Msg.send(p, fehler == null ? "<yellow>Seite gelöscht.</yellow>" : "<red>" + fehler + "</red>");
            }
            case "umziehen" -> {
                if (args.length < 2) {
                    Msg.send(p, "<gray>/webseite umziehen (adresse) – braucht einen TechCore-Server mit Strom.</gray>");
                    return true;
                }
                String fehler = web.umziehen(p, d, args[1]);
                if (fehler != null) {
                    Msg.send(p, "<red>" + fehler + "</red>");
                } else {
                    WebseitenVerwaltung.Webseite w = web.von(p.getUniqueId());
                    Msg.otto(p, "Geschafft – deine Webseite läuft jetzt auf deinem eigenen Server: tech://" + w.domain
                            + ". Bearbeiten kannst du sie am PC im Web-Editor oder weiter mit /webseite schreiben. "
                            + "Aber vergiss nicht: Server aus = Webseite offline!");
                }
            }
            default -> Msg.send(p, "<gray>/webseite [info|schreiben|ansehen|seiten|loeschen|umziehen]</gray>");
        }
        return true;
    }

    private void ansehen(CommandSender s, String[] args) {
        // /webseite ansehen [spieler] [seite]
        PlayerData ziel = null;
        String seite = "start";
        if (args.length > 1) {
            ziel = plugin.store().byName(args[1]);
            if (ziel == null) {
                if (s instanceof Player p) {
                    ziel = plugin.store().get(p);
                    seite = args[1].toLowerCase();
                } else {
                    Msg.send(s, "<red>Spieler nicht gefunden.</red>");
                    return;
                }
            } else if (args.length > 2) {
                seite = args[2].toLowerCase();
            }
        } else if (s instanceof Player p) {
            ziel = plugin.store().get(p);
        }
        if (ziel == null) {
            Msg.send(s, "<gray>/webseite ansehen (spieler) [seite]</gray>");
            return;
        }
        WebseitenVerwaltung web = netz.webseiten();
        WebseitenVerwaltung.Webseite w = web.von(ziel.uuid);
        String text = w == null ? null : web.text(w, seite);
        if (text == null) {
            Msg.send(s, "<red>Diese Seite gibt es nicht.</red>");
            return;
        }
        String name = ziel.name == null ? "?" : ziel.name;
        String adresse = w.domain == null ? "otto/" + name.toLowerCase() : w.domain;
        s.sendMessage(Component.text("─── tech://" + adresse + "/" + seite + " ───", NamedTextColor.DARK_AQUA));
        for (String zeile : text.split("\n")) {
            s.sendMessage(zeile(zeile, name));
        }
        s.sendMessage(Component.text("──────────────", NamedTextColor.DARK_AQUA));
    }

    /** Eine Zeile der Webseite: Überschrift, Text und Knöpfe (klickbar). Text des Spielers wird nie als Befehl gelesen. */
    private Component zeile(String zeile, String besitzer) {
        if (zeile.startsWith("# ")) {
            return Component.text(zeile.substring(2), NamedTextColor.GOLD).decorate(TextDecoration.BOLD);
        }
        if (zeile.trim().equals("[gaestebuch]")) {
            return Component.text("(Gästebuch – nur im TechCore-Browser)", NamedTextColor.DARK_GRAY);
        }
        Component ergebnis = Component.empty();
        Matcher m = KNOPF.matcher(zeile);
        int pos = 0;
        while (m.find()) {
            ergebnis = ergebnis.append(Component.text(zeile.substring(pos, m.start()), NamedTextColor.WHITE));
            ergebnis = ergebnis.append(Component.text("[" + m.group(1) + "]", NamedTextColor.AQUA)
                    .clickEvent(ClickEvent.runCommand("/webseite ansehen " + besitzer + " " + m.group(2))));
            pos = m.end();
        }
        return ergebnis.append(Component.text(zeile.substring(pos), NamedTextColor.WHITE));
    }

    // ===================== /funkmast =====================

    private boolean funkmast(CommandSender s, String[] args) {
        if (!(s instanceof Player p)) {
            Msg.send(s, "<red>Nur im Spiel.</red>");
            return true;
        }
        PlayerData d = plugin.store().get(p);
        String unter = args.length == 0 ? "info" : args[0].toLowerCase();
        World kiez = plugin.cityWorld(d);
        int reichweite = kiez == null ? Funkmast.reichweite(p.getWorld()) : Funkmast.reichweite(kiez);

        switch (unter) {
            case "info" -> {
                List<FunkmastTile> masten = netz.funkmastenInStadt(d);
                int mitStrom = 0;
                for (FunkmastTile f : masten) {
                    if (f.laeuft()) mitStrom++;
                }
                int[] internet = netz.haeuserMitInternet(d);
                Msg.send(p, "<aqua>Funkmasten in deiner Stadt:</aqua> <white>" + masten.size() + "</white> <gray>(mit Strom: "
                        + mitStrom + ") · Reichweite " + reichweite + " Blöcke</gray>");
                Msg.send(p, "<aqua>Häuser mit Netz:</aqua> <white>" + internet[0] + " von " + internet[1] + "</white>");
                Msg.send(p, "<gray>Funkmasten gibt es bei Otto (TechCore-Funkmast). Strom: Kabel unten anschließen. /funkmast zeigen</gray>");
            }
            case "zeigen" -> zeigen(p, netz.funkmastenInStadt(d), reichweite);
            default -> Msg.send(p, "<gray>/funkmast [info|zeigen]</gray>");
        }
        return true;
    }

    /** Zeigt 10 Sekunden lang die Reichweite der Masten in deiner Stadt als Ring (nur für dich sichtbar). */
    private void zeigen(Player p, List<FunkmastTile> masten, int r) {
        if (masten.isEmpty()) {
            Msg.send(p, "<gray>In deiner Stadt steht noch kein Funkmast.</gray>");
            return;
        }
        int punkte = Math.max(32, Math.min(256, r * 2));
        Msg.send(p, "<gray>Reichweite wird 10 Sekunden angezeigt. <aqua>Blau</aqua> = mit Strom, <red>Rot</red> = ohne Strom.</gray>");
        new BukkitRunnable() {
            int runden = 0;

            @Override
            public void run() {
                if (!p.isOnline() || runden++ >= 10) {
                    cancel();
                    return;
                }
                World w = p.getWorld();
                double y = p.getLocation().getY() + 1;
                for (FunkmastTile m : masten) {
                    if (!m.world().equals(w)) continue;
                    Location mitte = m.center();
                    Particle.DustOptions farbe = new Particle.DustOptions(m.laeuft() ? Color.AQUA : Color.RED, 2.0f);
                    for (int i = 0; i < punkte; i++) {
                        double winkel = 2 * Math.PI * i / punkte;
                        Location l = new Location(w, mitte.getX() + Math.cos(winkel) * r, y, mitte.getZ() + Math.sin(winkel) * r);
                        if (l.distanceSquared(p.getLocation()) < 128 * 128) {
                            p.spawnParticle(Particle.DUST, l, 1, 0, 0, 0, 0, farbe);
                        }
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    // ===================== Tab =====================

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] args) {
        List<String> liste = new ArrayList<>();
        if (args.length == 1) {
            List<String> alle = cmd.getName().equalsIgnoreCase("webseite")
                    ? List.of("info", "schreiben", "ansehen", "seiten", "loeschen", "umziehen")
                    : List.of("info", "zeigen");
            for (String a : alle) {
                if (a.startsWith(args[0].toLowerCase())) liste.add(a);
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("ansehen")) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(args[1].toLowerCase())) liste.add(p.getName());
            }
        }
        return liste;
    }
}
