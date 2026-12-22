package de.einfachgame.kiezstory.verkehr;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /kverkehr – Straßennetz, Tankstellen und NPC-Autos einrichten. */
public class VerkehrBefehl implements TabExecutor {

    private static final List<String> UNTER = List.of("hilfe", "liste", "netz", "loeschen", "raster", "knoten",
            "verbinde", "trenne", "entferne", "tankstelle", "tankstelle-entfernen", "zeigen", "an", "aus",
            "autos", "info", "neu");

    private final KiezVerkehr verkehr;

    public VerkehrBefehl(KiezVerkehr verkehr) {
        this.verkehr = verkehr;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender s, @NotNull Command cmd, @NotNull String label, String @NotNull [] a) {
        if (a.length == 0 || a[0].equalsIgnoreCase("hilfe")) {
            hilfe(s);
            return true;
        }
        String unter = a[0].toLowerCase(Locale.ROOT);
        switch (unter) {
            case "liste" -> liste(s);
            case "neu" -> {
                verkehr.neuLaden();
                ok(s, "config.yml und verkehr.yml neu geladen.");
            }
            case "netz" -> {
                Player p = spieler(s);
                if (p == null || !args(s, a, 2, "/kverkehr netz <name>")) return true;
                VerkehrNetz n = verkehr.netzErstellen(a[1], p.getWorld().getName());
                verkehr.speichern();
                ok(s, "Netz '" + n.name + "' in Welt '" + n.welt + "' ist bereit. Jetzt Kreuzungen setzen: /kverkehr knoten " + n.name
                        + " oder alles auf einmal: /kverkehr raster " + n.name);
            }
            case "loeschen" -> {
                if (!args(s, a, 2, "/kverkehr loeschen <netz>")) return true;
                if (verkehr.netzLoeschen(a[1])) ok(s, "Netz '" + a[1] + "' gelöscht.");
                else fehler(s, "Netz '" + a[1] + "' gibt es nicht.");
            }
            case "raster" -> raster(s, a);
            case "knoten" -> knoten(s, a);
            case "verbinde", "trenne" -> verbinden(s, a, unter.equals("verbinde"));
            case "entferne" -> {
                Player p = spieler(s);
                VerkehrNetz n = netzArg(s, a, "/kverkehr entferne <netz>  (entfernt die Kreuzung, an der du stehst)");
                if (p == null || n == null) return true;
                int id = n.naechsterKnoten(p.getLocation().toVector());
                if (id < 0 || Math.sqrt(VerkehrNetz.flach(n.pos(id), p.getLocation().toVector())) > 6) {
                    fehler(s, "Keine Kreuzung in deiner Nähe (max. 6 Blöcke).");
                    return true;
                }
                n.knotenEntfernen(id);
                fertig(n);
                ok(s, "Kreuzung #" + id + " entfernt.");
            }
            case "tankstelle" -> {
                Player p = spieler(s);
                if (p == null || !args(s, a, 3, "/kverkehr tankstelle <netz> <name>  (Zapfsäule genau hier, wo das Auto halten soll)")) return true;
                VerkehrNetz n = netzArg(s, a, "");
                if (n == null) return true;
                if (n.kanten().isEmpty()) {
                    fehler(s, "Das Netz hat noch keine Straßen. Setz zuerst Kreuzungen.");
                    return true;
                }
                VerkehrNetz.Tankstelle t = n.tankstelle(a[2], true);
                Location l = p.getLocation();
                t.saeulen.add(new VerkehrNetz.Zapfsaeule(new Vector(l.getBlockX() + 0.5, l.getY(), l.getBlockZ() + 0.5)));
                verkehr.speichern();
                VerkehrNetz.KantenPunkt kp = n.naechsteKante(l.toVector());
                ok(s, "Zapfsäule " + t.saeulen.size() + " für Tankstelle '" + t.name + "' gesetzt.");
                if (kp != null && kp.abstand() > 12) {
                    s.sendMessage(Component.text("Achtung: Die nächste Straße ist " + Math.round(kp.abstand())
                            + " Blöcke weg. Die Autos fahren in gerader Linie von der Straße zur Säule – also lieber nah an die Straße.", NamedTextColor.YELLOW));
                }
            }
            case "tankstelle-entfernen" -> {
                if (!args(s, a, 3, "/kverkehr tankstelle-entfernen <netz> <name>")) return true;
                VerkehrNetz n = netzArg(s, a, "");
                if (n == null) return true;
                if (n.tankstelleEntfernen(a[2])) {
                    fertig(n);
                    ok(s, "Tankstelle '" + a[2] + "' entfernt.");
                } else fehler(s, "Tankstelle '" + a[2] + "' gibt es nicht.");
            }
            case "zeigen" -> {
                Player p = spieler(s);
                VerkehrNetz n = netzArg(s, a, "/kverkehr zeigen <netz>");
                if (p != null && n != null) zeigen(p, n);
            }
            case "an", "aus" -> {
                VerkehrNetz n = netzArg(s, a, "/kverkehr " + unter + " <netz>");
                if (n == null) return true;
                verkehr.freischalten(n.name, unter.equals("an"));
                ok(s, "NPC-Autos in '" + n.name + "' sind jetzt " + (unter.equals("an") ? "AN – sie tauchen auf, sobald ein Spieler in der Nähe ist." : "AUS."));
            }
            case "autos" -> {
                if (!args(s, a, 3, "/kverkehr autos <netz> <anzahl|standard>")) return true;
                VerkehrNetz n = netzArg(s, a, "");
                if (n == null) return true;
                try {
                    n.autos = a[2].equalsIgnoreCase("standard") ? -1 : Math.max(0, Math.min(60, Integer.parseInt(a[2])));
                } catch (NumberFormatException e) {
                    fehler(s, "Bitte eine Zahl angeben.");
                    return true;
                }
                verkehr.speichern();
                verkehr.autosNeu(n.name);
                ok(s, "Netz '" + n.name + "': " + (n.autos < 0 ? "Anzahl aus config.yml" : n.autos + " Autos") + ".");
            }
            case "info" -> {
                VerkehrNetz n = netzArg(s, a, "/kverkehr info <netz>");
                if (n != null) info(s, n);
            }
            default -> hilfe(s);
        }
        return true;
    }

    // ---------------------------------------------------------------- Unterbefehle

    private void raster(CommandSender s, String[] a) {
        Player p = spieler(s);
        if (p == null || !args(s, a, 2, "/kverkehr raster <netz> [blöcke=8] [blockgröße=40] [straßenbreite=8]")) return;
        VerkehrNetz n = verkehr.netzErstellen(a[1], p.getWorld().getName());
        int anzahl = zahl(a, 2, 8), block = zahl(a, 3, 40), strasse = zahl(a, 4, 8);
        if (anzahl < 1 || anzahl > 30 || block < 4 || strasse < 3) {
            fehler(s, "Ungültige Werte.");
            return;
        }
        Location l = p.getLocation();
        n.welt = p.getWorld().getName();
        n.rasterErzeugen(new Vector(l.getBlockX(), l.getY(), l.getBlockZ()), anzahl, block, strasse);
        fertig(n);
        ok(s, "Raster-Straßennetz erzeugt: " + n.knoten.size() + " Kreuzungen, " + n.kanten().size()
                + " Straßen. Deine Position = Nordwest-Ecke der äußeren Straße. Prüfen mit /kverkehr zeigen " + n.name);
    }

    private void knoten(CommandSender s, String[] a) {
        Player p = spieler(s);
        VerkehrNetz n = netzArg(s, a, "/kverkehr knoten <netz> [neu]");
        if (p == null || n == null) return;
        if (!p.getWorld().getName().equals(n.welt)) {
            fehler(s, "Das Netz liegt in Welt '" + n.welt + "'.");
            return;
        }
        Location l = p.getLocation();
        Vector pos = new Vector(l.getBlockX() + 0.5, l.getY(), l.getBlockZ() + 0.5);
        int alt = n.naechsterKnoten(pos);
        // Steht man auf einer bestehenden Kreuzung, wird nur dorthin verbunden (zum Schließen von Ringen)
        if (alt >= 0 && Math.sqrt(VerkehrNetz.flach(n.pos(alt), pos)) < 3) {
            if (n.letzterKnoten > 0 && n.letzterKnoten != alt && !(a.length > 2 && a[2].equalsIgnoreCase("neu"))) {
                n.verbinden(n.letzterKnoten, alt);
                ok(s, "Kreuzung #" + n.letzterKnoten + " mit #" + alt + " verbunden.");
            } else ok(s, "Kreuzung #" + alt + " ausgewählt.");
            n.letzterKnoten = alt;
            fertig(n);
            return;
        }
        int id = n.knotenHinzufuegen(pos);
        boolean neu = a.length > 2 && a[2].equalsIgnoreCase("neu");
        String text = "Kreuzung #" + id + " gesetzt";
        if (!neu && n.letzterKnoten > 0 && n.pos(n.letzterKnoten) != null) {
            n.verbinden(n.letzterKnoten, id);
            text += " und mit #" + n.letzterKnoten + " verbunden";
        }
        n.letzterKnoten = id;
        fertig(n);
        ok(s, text + ". Zur nächsten Kreuzung laufen und wieder /kverkehr knoten " + n.name + " eingeben.");
    }

    private void verbinden(CommandSender s, String[] a, boolean verbinden) {
        if (!args(s, a, 4, "/kverkehr " + (verbinden ? "verbinde" : "trenne") + " <netz> <nr> <nr>")) return;
        VerkehrNetz n = netzArg(s, a, "");
        if (n == null) return;
        int x = zahl(a, 2, -1), y = zahl(a, 3, -1);
        boolean ok = verbinden ? n.verbinden(x, y) : n.trennen(x, y);
        if (!ok) {
            fehler(s, "Das ging nicht – gibt es #" + x + " und #" + y + "? (Nummern siehst du mit /kverkehr zeigen " + n.name + ")");
            return;
        }
        fertig(n);
        ok(s, "#" + x + " und #" + y + (verbinden ? " verbunden." : " getrennt."));
    }

    private void liste(CommandSender s) {
        if (verkehr.netze().isEmpty()) {
            s.sendMessage(Component.text("Noch kein Netz. Erstellen mit /kverkehr netz <name>", NamedTextColor.GRAY));
            return;
        }
        s.sendMessage(Component.text("Straßennetze:", NamedTextColor.AQUA));
        for (VerkehrNetz n : verkehr.netze()) {
            s.sendMessage(Component.text(" • " + n.name + " (" + n.welt + ") – ", NamedTextColor.WHITE)
                    .append(Component.text(n.freigeschaltet ? "AN" : "AUS", n.freigeschaltet ? NamedTextColor.GREEN : NamedTextColor.RED))
                    .append(Component.text(" – " + verkehr.autos(n.name).size() + " Autos unterwegs", NamedTextColor.GRAY)));
        }
    }

    private void info(CommandSender s, VerkehrNetz n) {
        s.sendMessage(Component.text("Netz " + n.name + " (Welt " + n.welt + ")", NamedTextColor.AQUA));
        s.sendMessage(Component.text(" Status: " + (n.freigeschaltet ? "AN" : "AUS") + ", Kreuzungen: " + n.knoten.size()
                + ", Straßen: " + n.kanten().size() + ", Ziel-Autos: " + (n.autos < 0 ? verkehr.autosProNetz + " (Standard)" : n.autos), NamedTextColor.WHITE));
        for (VerkehrNetz.Tankstelle t : n.tankstellen()) {
            long belegt = t.saeulen.stream().filter(z -> !z.frei()).count();
            s.sendMessage(Component.text(" ⛽ " + t.name + ": " + t.saeulen.size() + " Zapfsäulen, " + belegt + " belegt", NamedTextColor.GOLD));
        }
        if (n.tankstellen().isEmpty())
            s.sendMessage(Component.text(" Keine Tankstelle – die Autos fahren dann einfach mit leerem Tank langsamer.", NamedTextColor.GRAY));
        for (NpcAuto auto : verkehr.autos(n.name)) {
            Vector p = auto.position();
            s.sendMessage(Component.text(String.format(Locale.ROOT, " 🚗 %s bei %d/%d/%d – Tank %d%% – %s", auto.modell,
                    p.getBlockX(), p.getBlockY(), p.getBlockZ(), Math.round(auto.tank), auto.zustandText()), NamedTextColor.GRAY));
        }
    }

    /** Zeigt Kreuzungen (grün, mit Nummer), Straßen (weiß) und Zapfsäulen (orange) für 30 Sekunden – nur für dich. */
    private void zeigen(Player p, VerkehrNetz n) {
        World w = Bukkit.getWorld(n.welt);
        if (w == null || !w.equals(p.getWorld())) {
            fehler(p, "Du musst in Welt '" + n.welt + "' sein.");
            return;
        }
        List<TextDisplay> schilder = new ArrayList<>();
        KiezVerkehrPluginZugriff.schilder(verkehr, p, w, n, schilder);
        Particle.DustOptions weiss = new Particle.DustOptions(Color.WHITE, 1.0f);
        Particle.DustOptions gruen = new Particle.DustOptions(Color.LIME, 1.6f);
        Particle.DustOptions orange = new Particle.DustOptions(Color.ORANGE, 1.6f);
        new BukkitRunnable() {
            int runden = 0;

            @Override
            public void run() {
                if (!p.isOnline() || runden++ > 30) {
                    schilder.forEach(TextDisplay::remove);
                    cancel();
                    return;
                }
                Vector pp = p.getLocation().toVector();
                for (int[] k : n.kanten()) {
                    Vector a = n.pos(k[0]), b = n.pos(k[1]);
                    if (VerkehrNetz.flach(a, pp) > 160 * 160 && VerkehrNetz.flach(b, pp) > 160 * 160) continue;
                    Vector d = b.clone().subtract(a);
                    double len = d.length();
                    int schritte = (int) Math.max(1, len / 1.5);
                    for (int i = 0; i <= schritte; i++) {
                        Vector q = a.clone().add(d.clone().multiply(i / (double) schritte));
                        p.spawnParticle(Particle.DUST, q.getX(), q.getY() + 0.3, q.getZ(), 1, 0, 0, 0, 0, weiss);
                    }
                }
                for (int id : n.knotenIds()) {
                    Vector v = n.pos(id);
                    for (double y = 0; y < 3; y += 0.5)
                        p.spawnParticle(Particle.DUST, v.getX(), v.getY() + y, v.getZ(), 1, 0, 0, 0, 0, gruen);
                }
                for (VerkehrNetz.Tankstelle t : n.tankstellen())
                    for (VerkehrNetz.Zapfsaeule z : t.saeulen)
                        for (double y = 0; y < 3; y += 0.5)
                            p.spawnParticle(Particle.DUST, z.pos.getX(), z.pos.getY() + y, z.pos.getZ(), 1, 0, 0, 0, 0, orange);
            }
        }.runTaskTimer(verkehr.plugin(), 0L, 20L);
        ok(p, "Netz wird 30 Sekunden angezeigt: grün = Kreuzung, weiß = Straße, orange = Zapfsäule.");
    }

    private void hilfe(CommandSender s) {
        String[] z = {
                "§b§lKiezVerkehr – NPC-Autos",
                "§e/kverkehr netz <name> §7– neues Straßennetz in deiner Welt",
                "§e/kverkehr raster <netz> [8] [40] [8] §7– Raster-Straßen automatisch (du stehst an der NW-Ecke)",
                "§e/kverkehr knoten <netz> [neu] §7– Kreuzung hier setzen (verbindet mit der letzten)",
                "§e/kverkehr verbinde|trenne <netz> <nr> <nr> §7– Straße zwischen zwei Kreuzungen",
                "§e/kverkehr entferne <netz> §7– Kreuzung hier löschen",
                "§e/kverkehr tankstelle <netz> <name> §7– Zapfsäule hier (mehrmals = mehrere Säulen)",
                "§e/kverkehr tankstelle-entfernen <netz> <name>",
                "§e/kverkehr zeigen <netz> §7– Netz sichtbar machen",
                "§e/kverkehr an|aus <netz> §7– Autos freischalten (später macht das die Story)",
                "§e/kverkehr autos <netz> <anzahl|standard>",
                "§e/kverkehr info <netz> §7| §eliste §7| §eloeschen <netz> §7| §eneu"
        };
        for (String l : z) s.sendMessage(net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().deserialize(l));
    }

    // ---------------------------------------------------------------- Hilfen

    private void fertig(VerkehrNetz n) {
        verkehr.speichern();
        verkehr.autosNeu(n.name);
    }

    private VerkehrNetz netzArg(CommandSender s, String[] a, String nutzung) {
        if (a.length < 2) {
            fehler(s, "Benutzung: " + nutzung);
            return null;
        }
        VerkehrNetz n = verkehr.netz(a[1]);
        if (n == null) fehler(s, "Netz '" + a[1] + "' gibt es nicht. Erstellen mit /kverkehr netz " + a[1]);
        return n;
    }

    private static Player spieler(CommandSender s) {
        if (s instanceof Player p) return p;
        s.sendMessage(Component.text("Nur im Spiel möglich.", NamedTextColor.RED));
        return null;
    }

    private static boolean args(CommandSender s, String[] a, int n, String nutzung) {
        if (a.length >= n) return true;
        fehler(s, "Benutzung: " + nutzung);
        return false;
    }

    private static int zahl(String[] a, int i, int standard) {
        if (a.length <= i) return standard;
        try {
            return Integer.parseInt(a[i]);
        } catch (NumberFormatException e) {
            return standard;
        }
    }

    private static void ok(CommandSender s, String t) {
        s.sendMessage(Component.text("[Verkehr] ", NamedTextColor.AQUA).append(Component.text(t, NamedTextColor.GREEN)));
    }

    private static void fehler(CommandSender s, String t) {
        s.sendMessage(Component.text("[Verkehr] ", NamedTextColor.AQUA).append(Component.text(t, NamedTextColor.RED)));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender s, @NotNull Command cmd, @NotNull String label, String @NotNull [] a) {
        List<String> l = new ArrayList<>();
        if (a.length == 1) {
            for (String u : UNTER) if (u.startsWith(a[0].toLowerCase(Locale.ROOT))) l.add(u);
        } else if (a.length == 2 && !a[0].equalsIgnoreCase("neu") && !a[0].equalsIgnoreCase("liste")) {
            for (VerkehrNetz n : verkehr.netze()) if (n.name.startsWith(a[1].toLowerCase(Locale.ROOT))) l.add(n.name);
        } else if (a.length == 3 && a[0].toLowerCase(Locale.ROOT).startsWith("tankstelle")) {
            VerkehrNetz n = verkehr.netz(a[1]);
            if (n != null) for (VerkehrNetz.Tankstelle t : n.tankstellen()) l.add(t.name);
        } else if (a.length == 3 && a[0].equalsIgnoreCase("knoten")) {
            l.add("neu");
        }
        return l;
    }

    /** Nummernschilder über den Kreuzungen, nur für den einen Spieler sichtbar. */
    private static final class KiezVerkehrPluginZugriff {
        static void schilder(KiezVerkehr verkehr, Player p, World w, VerkehrNetz n, List<TextDisplay> liste) {
            Vector pp = p.getLocation().toVector();
            for (int id : n.knotenIds()) {
                Vector v = n.pos(id);
                if (VerkehrNetz.flach(v, pp) > 128 * 128) continue;
                liste.add(schild(verkehr, p, w, v, Component.text("#" + id, NamedTextColor.GREEN)));
            }
            for (VerkehrNetz.Tankstelle t : n.tankstellen()) {
                int i = 1;
                for (VerkehrNetz.Zapfsaeule z : t.saeulen) {
                    liste.add(schild(verkehr, p, w, z.pos, Component.text("⛽ " + t.name + " " + i++, NamedTextColor.GOLD)));
                }
            }
        }

        private static TextDisplay schild(KiezVerkehr verkehr, Player p, World w, Vector v, Component text) {
            TextDisplay td = w.spawn(new Location(w, v.getX(), v.getY() + 3.3, v.getZ()), TextDisplay.class, t -> {
                t.setPersistent(false);
                t.addScoreboardTag(NpcAuto.TAG);
                t.setVisibleByDefault(false);
                t.setBillboard(Display.Billboard.CENTER);
                t.setSeeThrough(true);
                t.text(text);
            });
            p.showEntity(verkehr.plugin(), td);
            return td;
        }
    }
}
