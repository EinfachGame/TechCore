package de.einfachgame.kieztutorial;

import de.einfachgame.kieztutorial.anzeige.LeuchtBox;
import de.einfachgame.kieztutorial.anzeige.Wegpfeil;
import de.einfachgame.kieztutorial.anzeige.Zielmarke;
import de.einfachgame.kieztutorial.daten.BlockPos;
import de.einfachgame.kieztutorial.daten.SchrittTyp;
import de.einfachgame.kieztutorial.daten.TutorialDaten;
import de.einfachgame.kieztutorial.daten.TutorialSchritt;
import de.einfachgame.kieztutorial.event.TutorialFertigEvent;
import de.einfachgame.kieztutorial.event.TutorialSchrittFertigEvent;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.*;

/** Das laufende Tutorial eines einzelnen Spielers mit allen Anzeigen. */
final class TutorialSitzung {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final KiezTutorialPlugin plugin;
    private final Player spieler;
    private final BossBar bar;

    private final Wegpfeil pfeil;
    private final Zielmarke marke;
    private final double pfeilAusblenden;
    private final int maxBoxen;
    private final double boxSichtweiteQ;

    private int index;
    private TutorialSchritt schritt;          // null = gerade Pause zwischen zwei Schritten
    private List<BlockPos> zielBloecke = List.of();
    private Set<BlockPos> zielSet = Set.of();
    private Set<BlockPos> erledigt = new HashSet<>();
    private final Map<BlockPos, LeuchtBox> boxen = new HashMap<>();
    private boolean neuPruefen = true;
    private boolean pulsGross;
    private double startAbstand = -1;

    TutorialSitzung(KiezTutorialPlugin plugin, Player spieler) {
        this.plugin = plugin;
        this.spieler = spieler;
        FileConfiguration cfg = plugin.getConfig();

        Material pfeilBlock = Material.matchMaterial(cfg.getString("pfeil.block", "LIME_CONCRETE"));
        if (pfeilBlock == null || !pfeilBlock.isBlock()) pfeilBlock = Material.LIME_CONCRETE;
        this.pfeil = new Wegpfeil(spieler, pfeilBlock,
                TutorialDaten.farbe(cfg.getString("pfeil.farbe"), Color.LIME),
                (float) cfg.getDouble("pfeil.groesse", 1.0),
                cfg.getDouble("pfeil.abstand", 2.4));
        this.pfeilAusblenden = cfg.getDouble("pfeil.ausblenden-ab", 5.0);
        this.marke = new Zielmarke(spieler, (float) cfg.getDouble("zielmarke.saeulen-hoehe", 25));
        this.maxBoxen = Math.max(1, cfg.getInt("boxen.max-gleichzeitig", 16));
        double sw = cfg.getDouble("boxen.sichtweite", 48);
        this.boxSichtweiteQ = sw * sw;

        this.bar = BossBar.bossBar(Component.empty(), 0f, BossBar.Color.GREEN, BossBar.Overlay.PROGRESS);
        spieler.showBossBar(bar);
    }

    Player spieler() { return spieler; }
    int index() { return index; }

    // ------------------------------------------------------------------
    //  Schritt wechseln
    // ------------------------------------------------------------------

    void starteSchritt(int neuerIndex) {
        anzeigenWeg();
        List<TutorialSchritt> alle = plugin.daten().schritte();
        index = neuerIndex;
        plugin.speichereFortschritt(spieler, index);

        if (index >= alle.size()) {
            tutorialGeschafft();
            return;
        }
        schritt = alle.get(index);
        zielNeuBerechnen();
        startAbstand = -1;

        String nummer = "Schritt " + (index + 1) + "/" + alle.size();
        spieler.showTitle(Title.title(
                MM.deserialize("<gold>" + schritt.titel()),
                MM.deserialize("<gray>" + nummer),
                Title.Times.times(Duration.ofMillis(300), Duration.ofMillis(2500), Duration.ofMillis(600))));
        spieler.sendMessage(MM.deserialize("<dark_gray>[<gold>Kiez-Tutorial</gold>]</dark_gray> <yellow>"
                + nummer + ":</yellow> <white>" + schritt.titel()));
        if (!schritt.text().isBlank()) spieler.sendMessage(MM.deserialize("<gray>" + schritt.text()));
        spieler.playSound(spieler.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.8f, 1.2f);

        bar.name(MM.deserialize("<gold>" + nummer + "</gold> <white>" + schritt.titel()));
        bar.progress(0f);
        bar.color(barFarbe(schritt.farbe()));
    }

    /** Nach Aenderungen im Editor: Ziele neu einlesen, ohne Titel neu zu zeigen. */
    void schrittNeuLaden() {
        List<TutorialSchritt> alle = plugin.daten().schritte();
        if (schritt == null || index >= alle.size()) return;
        anzeigenWeg();
        schritt = alle.get(index);
        zielNeuBerechnen();
    }

    private void zielNeuBerechnen() {
        zielBloecke = schritt.zielBloecke();
        zielSet = new HashSet<>(zielBloecke);
        erledigt = new HashSet<>();
        neuPruefen = true;
    }

    void ueberspringen() {
        if (schritt != null) schrittGeschafft();
    }

    private void schrittGeschafft() {
        TutorialSchritt fertig = schritt;
        int fertigIndex = index;
        schritt = null;
        anzeigenWeg();
        bar.progress(1f);

        spieler.showTitle(Title.title(
                MM.deserialize("<green>✔ Geschafft!"),
                MM.deserialize("<gray>" + fertig.titel()),
                Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(1500), Duration.ofMillis(400))));
        spieler.playSound(spieler.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.4f);
        Bukkit.getPluginManager().callEvent(new TutorialSchrittFertigEvent(spieler, fertig.id(), fertigIndex));

        // kurze Pause, dann naechster Schritt
        Bukkit.getScheduler().runTaskLater(plugin.host(), () -> {
            if (spieler.isOnline() && plugin.sitzung(spieler) == this) starteSchritt(fertigIndex + 1);
        }, 50L);
    }

    private void tutorialGeschafft() {
        schritt = null;
        anzeigenWeg();
        spieler.hideBossBar(bar);
        spieler.showTitle(Title.title(
                MM.deserialize("<gold>Tutorial geschafft!"),
                MM.deserialize("<gray>Der Kiez gehoert jetzt dir, Techniker."),
                Title.Times.times(Duration.ofMillis(300), Duration.ofMillis(3000), Duration.ofMillis(800))));
        spieler.playSound(spieler.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1f);
        spieler.sendMessage(MM.deserialize("<dark_gray>[<gold>Kiez-Tutorial</gold>]</dark_gray> <green>Alle Schritte erledigt!"));
        Bukkit.getPluginManager().callEvent(new TutorialFertigEvent(spieler));
        plugin.sitzungEntfernen(spieler);
    }

    // ------------------------------------------------------------------
    //  Jeder Tick
    // ------------------------------------------------------------------

    void tick(long t) {
        if (schritt == null || !spieler.isOnline()) return;

        World welt = spieler.getWorld();
        if (!KiezTutorialPlugin.tutorialWelt.test(spieler, welt)) {
            anzeigenWeg();
            if (t % 40 == 0) spieler.sendActionBar(MM.deserialize(
                    "<yellow>Geh mit <gold>/techcore</gold> in deine Stadt, um das Tutorial weiterzumachen."));
            return;
        }

        if (!schritt.istEingerichtet()) {
            anzeigenWeg();
            if (t % 40 == 0) {
                String hilfe = switch (schritt.typ()) {
                    case GEHE_ZU -> "/ktut punkt " + schritt.id();
                    case BAUEN -> "/ktut block " + schritt.id();
                    case LEITUNG -> "/ktut route " + schritt.id();
                };
                spieler.sendActionBar(MM.deserialize(spieler.hasPermission("kieztutorial.admin")
                        ? "<red>Schritt noch nicht eingerichtet: <white>" + hilfe
                        : "<red>Dieser Schritt wird gerade noch gebaut. Komm spaeter wieder!"));
            }
            return;
        }

        if (schritt.typ() == SchrittTyp.GEHE_ZU) tickGeheZu(welt, t);
        else tickBauen(welt, t);

        if (schritt == null) return; // gerade fertig geworden
        if (t % 20 == 0) {
            pulsGross = !pulsGross;
            boxen.values().forEach(b -> b.puls(pulsGross));
        }
        boxen.values().forEach(LeuchtBox::tick);
    }

    private void tickGeheZu(World welt, long t) {
        Location ziel = schritt.ziel().mitte(welt);
        double abstand = spieler.getLocation().distance(ziel);
        if (abstand <= schritt.radius()) {
            schrittGeschafft();
            return;
        }
        if (startAbstand < 0) startAbstand = Math.max(abstand, 1);
        bar.progress((float) Math.max(0, Math.min(1, 1 - abstand / startAbstand)));

        zeigeWeg(ziel, abstand, t, "<green>➜ " + schritt.titel());
    }

    private void tickBauen(World welt, long t) {
        if (neuPruefen || t % 10 == 0) {
            pruefe(welt);
            neuPruefen = false;
        }
        int gesamt = zielBloecke.size();
        if (erledigt.size() >= gesamt) {
            schrittGeschafft();
            return;
        }
        bar.progress((float) erledigt.size() / gesamt);

        // fehlende Bloecke: bei Leitungen in Reihenfolge der Strecke, beim Bauen nach Naehe
        List<BlockPos> fehlend = new ArrayList<>();
        for (BlockPos p : zielBloecke) if (!erledigt.contains(p)) fehlend.add(p);
        Location sp = spieler.getLocation();
        if (schritt.typ() == SchrittTyp.BAUEN) {
            fehlend.sort(Comparator.comparingDouble(p -> p.abstandQuadrat(sp)));
        }

        if (t % 5 == 0) aktualisiereBoxen(welt, fehlend);

        BlockPos naechster = fehlend.get(0);
        Location zielOrt = naechster.mitte(welt);
        double abstand = sp.distance(zielOrt);
        zeigeWeg(zielOrt, abstand, t, "<white>" + schritt.symbol() + " " + schritt.bauName() + " hier");

        if (t % 30 == 0) {
            int rest = gesamt - erledigt.size();
            spieler.sendActionBar(MM.deserialize("<gray>Setze <white>" + schritt.bauName()
                    + "</white> in die leuchtenden Boxen – <yellow>noch " + rest + " Block" + (rest == 1 ? "" : "e")));
        }
    }

    /** Pfeil (wenn weit weg) + Lichtsaeule mit Schild am Ziel. */
    private void zeigeWeg(Location ziel, double abstand, long t, String schildText) {
        if (abstand > pfeilAusblenden) {
            if (t % 2 == 0) pfeil.zeigeAuf(ziel, t);
        } else if (pfeil.sichtbar()) {
            pfeil.entfernen();
        }
        if (t % 10 == 0 || neuPruefen) {
            Component text = MM.deserialize(schildText + "\n<gray>" + Math.round(abstand) + " m");
            marke.setze(ziel, schritt.farbe(), schritt.boxBlock(), text);
        }
    }

    /** Welche Zielbloecke sind schon richtig gefuellt? */
    private void pruefe(World welt) {
        Set<BlockPos> neu = new HashSet<>();
        for (BlockPos p : zielBloecke) {
            if (!welt.isChunkLoaded(p.x() >> 4, p.z() >> 4)) {
                if (erledigt.contains(p)) neu.add(p); // alten Stand behalten
                continue;
            }
            if (schritt.passt(welt.getBlockAt(p.x(), p.y(), p.z()))) neu.add(p);
        }
        erledigt = neu;
    }

    private void aktualisiereBoxen(World welt, List<BlockPos> fehlend) {
        Location sp = spieler.getLocation();
        Set<BlockPos> soll = new LinkedHashSet<>();
        for (BlockPos p : fehlend) {
            if (soll.size() >= maxBoxen) break;
            if (p.abstandQuadrat(sp) <= boxSichtweiteQ) soll.add(p);
        }
        boxen.entrySet().removeIf(e -> {
            if (!soll.contains(e.getKey()) || !e.getValue().gueltig()) {
                e.getValue().entfernen();
                return true;
            }
            return false;
        });
        for (BlockPos p : soll) {
            if (!boxen.containsKey(p)) {
                boxen.put(p, new LeuchtBox(spieler, welt, p, schritt.boxBlock(), schritt.farbe()));
            }
        }
    }

    // ------------------------------------------------------------------
    //  Block gesetzt
    // ------------------------------------------------------------------

    void blockGesetzt(Block block) {
        if (schritt == null || schritt.typ() == SchrittTyp.GEHE_ZU) return;
        BlockPos pos = BlockPos.von(block);
        if (!zielSet.contains(pos)) return;

        if (schritt.passt(block)) {
            spieler.playSound(block.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.7f, 1.8f);
            spieler.spawnParticle(Particle.HAPPY_VILLAGER, block.getLocation().add(0.5, 0.5, 0.5), 12, 0.3, 0.3, 0.3, 0);
        } else {
            LeuchtBox box = boxen.get(pos);
            if (box != null) box.blinkeFalsch();
            spieler.playSound(block.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 0.6f);
            spieler.sendActionBar(MM.deserialize("<red>Falscher Block! Hier gehoert <white>"
                    + schritt.bauName() + "</white> hin."));
        }
        neuPruefen = true;
    }

    void blockEntfernt(Block block) {
        if (schritt != null && zielSet.contains(BlockPos.von(block))) neuPruefen = true;
    }

    // ------------------------------------------------------------------
    //  Aufraeumen
    // ------------------------------------------------------------------

    private void anzeigenWeg() {
        pfeil.entfernen();
        marke.entfernen();
        boxen.values().forEach(LeuchtBox::entfernen);
        boxen.clear();
    }

    void beenden() {
        schritt = null;
        anzeigenWeg();
        spieler.hideBossBar(bar);
    }

    private static BossBar.Color barFarbe(Color c) {
        int r = c.getRed(), g = c.getGreen(), b = c.getBlue();
        if (r > 200 && g > 150 && b < 100) return BossBar.Color.YELLOW;
        if (b > 180 && r < 120) return BossBar.Color.BLUE;
        if (r > 200 && g < 120) return BossBar.Color.RED;
        if (g > 180 && r < 150) return BossBar.Color.GREEN;
        return BossBar.Color.WHITE;
    }
}
