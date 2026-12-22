package de.einfachgame.kiezstory.verkehr;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Ein NPC-Auto. Fährt auf der rechten Spur von Kreuzung zu Kreuzung,
 * hält Abstand, hupt bei Spielern und fährt mit leerem Tank zur Tankstelle.
 */
public class NpcAuto {

    public static final String TAG = "kiezauto";

    enum Zustand { FAHREN, ZUR_TANKE, TANKEN }

    private record Wegpunkt(Vector pos, boolean zapfsaeule) {}

    private final KiezVerkehr verkehr;
    final VerkehrNetz netz;
    private final World welt;
    private final List<BlockDisplay> teile = new ArrayList<>();
    final String modell;

    Vector pos;
    private float yaw;
    double tank;
    Zustand zustand = Zustand.FAHREN;
    private final Deque<Wegpunkt> weg = new ArrayDeque<>();
    private int vorher, aktuell;

    // Tanken
    private VerkehrNetz.Zapfsaeule zapfsaeule;
    private VerkehrNetz.Tankstelle tankstelle;
    private int tankA, tankB;
    private Vector ausfahrt;
    private int tankTicks;
    private double tankStart;
    private TextDisplay anzeige;

    // Warten / Hupen
    private int warteTicks, geisterTicks;
    private long naechstesHupen;
    private boolean lebt = true;

    NpcAuto(KiezVerkehr verkehr, VerkehrNetz netz, World welt, int a, int b, String modell, String farbe) {
        this.verkehr = verkehr;
        this.netz = netz;
        this.welt = welt;
        this.modell = modell;
        this.vorher = a;
        this.aktuell = b;
        this.tank = 30 + ThreadLocalRandom.current().nextDouble(70);

        this.pos = spurStart(a, b);
        Vector ende = spurEnde(a, b);
        weg.add(new Wegpunkt(ende, false));
        this.yaw = yawVon(ende.clone().subtract(pos));

        Location loc = new Location(welt, pos.getX(), pos.getY(), pos.getZ(), yaw, 0);
        int dauer = verkehr.updateTicks;
        for (AutoModell.Teil t : AutoModell.bauen(modell, farbe)) {
            BlockDisplay d = welt.spawn(loc, BlockDisplay.class, bd -> {
                bd.setPersistent(false);
                bd.addScoreboardTag(TAG);
                bd.setBlock(t.block().createBlockData());
                bd.setTransformation(new Transformation(
                        new Vector3f(t.x(), t.y(), t.z()), new Quaternionf(),
                        new Vector3f(t.b(), t.h(), t.l()), new Quaternionf()));
                bd.setTeleportDuration(dauer);
                bd.setShadowRadius(0f);
                if (t.leuchtet()) bd.setBrightness(new Display.Brightness(15, 15));
            });
            teile.add(d);
        }
    }

    public boolean lebt() {
        return lebt;
    }

    public Vector position() {
        return pos.clone();
    }

    // ---------------------------------------------------------------- Bewegung

    /** @return false = Auto soll entfernt werden */
    boolean tick(List<NpcAuto> andere) {
        if (!lebt) return false;
        if (zustand == Zustand.TANKEN) {
            tanken();
            return true;
        }
        if (weg.isEmpty() && !planen()) return true;

        if (geisterTicks > 0) geisterTicks -= verkehr.updateTicks;
        else if (blockiert(andere)) {
            warteTicks += verkehr.updateTicks;
            // Nach 3 Sekunden Stau einfach weiterfahren (sonst stehen sich Autos an Kreuzungen ewig gegenüber)
            if (warteTicks < 60) return true;
            geisterTicks = 30;
        }
        warteTicks = 0;

        double rest = verkehr.geschwindigkeit * verkehr.updateTicks * (tank <= 0 ? 0.4 : 1.0);
        double gefahren = 0;
        Vector richtung = null;
        while (rest > 0.0001 && !weg.isEmpty()) {
            Wegpunkt z = weg.peek();
            Vector d = z.pos().clone().subtract(pos);
            double len = d.length();
            if (len <= rest) {
                pos = z.pos().clone();
                rest -= len;
                gefahren += len;
                if (len > 0.01) richtung = d;
                weg.poll();
                if (z.zapfsaeule()) {
                    ankunftZapfsaeule();
                    break;
                }
                if (weg.isEmpty() && !planen()) break;
            } else {
                d.multiply(rest / len);
                pos.add(d);
                gefahren += rest;
                richtung = d;
                rest = 0;
            }
        }
        tank = Math.max(0, tank - gefahren * verkehr.verbrauchProBlock);

        if (richtung != null && (richtung.getX() * richtung.getX() + richtung.getZ() * richtung.getZ()) > 0.0001) {
            float ziel = yawVon(richtung);
            float diff = wrap(ziel - yaw);
            float max = 35f;
            yaw = wrap(yaw + Math.max(-max, Math.min(max, diff)));
        }

        if (!welt.isChunkLoaded(pos.getBlockX() >> 4, pos.getBlockZ() >> 4)) return false;
        bewegen();
        return true;
    }

    private void bewegen() {
        Location loc = new Location(welt, pos.getX(), pos.getY(), pos.getZ(), yaw, 0);
        for (BlockDisplay d : teile) {
            if (d.isValid()) d.teleport(loc);
        }
    }

    /** An der Kreuzung angekommen: nächste Straße wählen oder zur Tankstelle fahren. */
    private boolean planen() {
        if (zustand == Zustand.FAHREN && tank < verkehr.tankenAb && verkehr.tankePlanen(this)) return true;

        Set<Integer> n = netz.nachbarnVon(aktuell);
        if (n.isEmpty()) return false;
        List<Integer> wahl = new ArrayList<>();
        for (int x : n) if (x != vorher) wahl.add(x);
        if (wahl.isEmpty()) wahl.addAll(n); // Sackgasse: wenden
        int naechster = wahl.get(ThreadLocalRandom.current().nextInt(wahl.size()));
        fahreKante(aktuell, naechster);
        vorher = aktuell;
        aktuell = naechster;
        return true;
    }

    private void fahreKante(int a, int b) {
        Vector s = spurStart(a, b), e = spurEnde(a, b);
        // Bei sehr kurzen Straßen nur den Endpunkt nehmen
        if (VerkehrNetz.flach(s, netz.pos(a)) < VerkehrNetz.flach(e, netz.pos(a))) weg.add(new Wegpunkt(s, false));
        weg.add(new Wegpunkt(e, false));
    }

    /**
     * Plant die Fahrt zu einer Zapfsäule. Wird von KiezVerkehr aufgerufen, nachdem die Säule reserviert wurde.
     * @return false = kein Weg gefunden
     */
    boolean fahreZurZapfsaeule(VerkehrNetz.Tankstelle t, VerkehrNetz.Zapfsaeule z) {
        VerkehrNetz.KantenPunkt kp = netz.naechsteKante(z.pos);
        if (kp == null) return false;
        int a = kp.a(), b = kp.b();
        // So herum anfahren, dass die Zapfsäule rechts liegt (Rechtsverkehr)
        Vector[] dr = richtungUndRechts(a, b);
        Vector zuSaeule = z.pos.clone().subtract(kp.punkt());
        if (zuSaeule.getX() * dr[1].getX() + zuSaeule.getZ() * dr[1].getZ() < 0) {
            int tmp = a; a = b; b = tmp;
            dr = richtungUndRechts(a, b);
        }
        List<Integer> route = netz.weg(aktuell, a);
        if (route == null) return false;

        for (int i = 0; i + 1 < route.size(); i++) fahreKante(route.get(i), route.get(i + 1));
        Vector spur = kp.punkt().clone().add(dr[1].clone().multiply(verkehr.spurAbstand));
        Vector start = spurStart(a, b);
        if (VerkehrNetz.flach(start, netz.pos(a)) < VerkehrNetz.flach(spur, netz.pos(a))) weg.add(new Wegpunkt(start, false));
        weg.add(new Wegpunkt(spur, false));
        weg.add(new Wegpunkt(z.pos.clone(), true));

        this.tankstelle = t;
        this.zapfsaeule = z;
        this.tankA = a;
        this.tankB = b;
        this.ausfahrt = spur;
        this.zustand = Zustand.ZUR_TANKE;
        z.belegtVon = this;
        return true;
    }

    private void ankunftZapfsaeule() {
        zustand = Zustand.TANKEN;
        tankTicks = 0;
        tankStart = tank;
        bewegen();
        Location oben = new Location(welt, pos.getX(), pos.getY() + 2.3, pos.getZ());
        anzeige = welt.spawn(oben, TextDisplay.class, td -> {
            td.setPersistent(false);
            td.addScoreboardTag(TAG);
            td.setBillboard(Display.Billboard.CENTER);
            td.setBackgroundColor(Color.fromARGB(150, 10, 10, 30));
            td.text(tankText(0));
        });
        welt.playSound(oben, "minecraft:block.iron_door.close", 0.6f, 1.4f);
    }

    private void tanken() {
        tankTicks += verkehr.updateTicks;
        int dauer = Math.max(20, verkehr.tankDauerSekunden * 20);
        double anteil = Math.min(1.0, tankTicks / (double) dauer);
        tank = tankStart + (100 - tankStart) * anteil;

        Location l = new Location(welt, pos.getX(), pos.getY() + 1.0, pos.getZ());
        if (tankTicks % 4 < verkehr.updateTicks) {
            welt.spawnParticle(Particle.DRIPPING_HONEY, l, 2, 0.6, 0.3, 0.6, 0);
        }
        if (tankTicks % 20 < verkehr.updateTicks) {
            welt.playSound(l, "minecraft:item.bucket.fill", 0.4f, 0.8f + (float) anteil * 0.6f);
            if (anzeige != null && anzeige.isValid()) anzeige.text(tankText(anteil));
        }
        if (anteil >= 1.0) tankenFertig();
    }

    private Component tankText(double anteil) {
        int prozent = (int) Math.round(tank);
        int voll = (int) Math.round(anteil * 10);
        String balken = "█".repeat(voll) + "░".repeat(10 - voll);
        return Component.text("⛽ Tankt… ", NamedTextColor.GOLD)
                .append(Component.text(prozent + "%", NamedTextColor.WHITE))
                .append(Component.newline())
                .append(Component.text(balken, NamedTextColor.AQUA));
    }

    private void tankenFertig() {
        double liter = 100 - tankStart;
        tank = 100;
        if (anzeige != null) anzeige.remove();
        anzeige = null;
        welt.playSound(new Location(welt, pos.getX(), pos.getY(), pos.getZ()), "minecraft:block.note_block.chime", 0.6f, 1.6f);
        Bukkit.getPluginManager().callEvent(new NpcAutoGetanktEvent(this, netz, tankstelle, liter,
                new Location(welt, pos.getX(), pos.getY(), pos.getZ())));
        if (zapfsaeule != null && zapfsaeule.belegtVon == this) zapfsaeule.belegtVon = null;
        zapfsaeule = null;
        tankstelle = null;

        weg.clear();
        weg.add(new Wegpunkt(ausfahrt, false));
        weg.add(new Wegpunkt(spurEnde(tankA, tankB), false));
        vorher = tankA;
        aktuell = tankB;
        zustand = Zustand.FAHREN;
    }

    // ---------------------------------------------------------------- Abstand halten

    private boolean blockiert(List<NpcAuto> andere) {
        double fx = -Math.sin(Math.toRadians(yaw)), fz = Math.cos(Math.toRadians(yaw));
        double abstand = verkehr.abstandVorne;
        for (NpcAuto o : andere) {
            if (o == this || !o.lebt || o.zustand == Zustand.TANKEN) continue;
            if (vorne(o.pos, fx, fz, abstand, 1.4)) return true;
        }
        for (Player p : welt.getPlayers()) {
            if (p.getGameMode() == GameMode.SPECTATOR) continue;
            Vector pp = p.getLocation().toVector();
            if (Math.abs(pp.getY() - pos.getY()) > 2.5) continue;
            if (vorne(pp, fx, fz, abstand - 1, 1.5)) {
                long jetzt = welt.getGameTime();
                if (verkehr.hupen && jetzt >= naechstesHupen) {
                    naechstesHupen = jetzt + 60;
                    Location l = new Location(welt, pos.getX(), pos.getY() + 0.8, pos.getZ());
                    welt.playSound(l, "minecraft:block.note_block.didgeridoo", 1.0f, 1.2f);
                    welt.playSound(l, "minecraft:block.note_block.bit", 0.8f, 0.9f);
                }
                return true;
            }
        }
        return false;
    }

    private boolean vorne(Vector o, double fx, double fz, double weite, double breite) {
        double dx = o.getX() - pos.getX(), dz = o.getZ() - pos.getZ();
        double vor = dx * fx + dz * fz;
        if (vor < 0.5 || vor > weite) return false;
        double seite = Math.abs(dx * fz - dz * fx);
        return seite < breite;
    }

    // ---------------------------------------------------------------- Spuren

    /** [0] = Fahrtrichtung (flach, Länge 1), [1] = rechts davon */
    private Vector[] richtungUndRechts(int a, int b) {
        Vector d = netz.pos(b).clone().subtract(netz.pos(a));
        d.setY(0);
        if (d.lengthSquared() < 0.0001) d = new Vector(0, 0, 1);
        d.normalize();
        Vector r = new Vector(-d.getZ(), 0, d.getX());
        return new Vector[]{d, r};
    }

    private Vector spurStart(int a, int b) {
        Vector[] dr = richtungUndRechts(a, b);
        double laenge = Math.sqrt(VerkehrNetz.flach(netz.pos(a), netz.pos(b)));
        double rand = Math.min(verkehr.kreuzungAbstand, laenge * 0.35);
        return netz.pos(a).clone().add(dr[0].clone().multiply(rand)).add(dr[1].clone().multiply(verkehr.spurAbstand));
    }

    private Vector spurEnde(int a, int b) {
        Vector[] dr = richtungUndRechts(a, b);
        double laenge = Math.sqrt(VerkehrNetz.flach(netz.pos(a), netz.pos(b)));
        double rand = Math.min(verkehr.kreuzungAbstand, laenge * 0.35);
        return netz.pos(b).clone().subtract(dr[0].clone().multiply(rand)).add(dr[1].clone().multiply(verkehr.spurAbstand));
    }

    private static float yawVon(Vector d) {
        return (float) Math.toDegrees(Math.atan2(-d.getX(), d.getZ()));
    }

    private static float wrap(float w) {
        w %= 360f;
        if (w >= 180f) w -= 360f;
        if (w < -180f) w += 360f;
        return w;
    }

    // ---------------------------------------------------------------- Entfernen

    void entfernen() {
        lebt = false;
        for (BlockDisplay d : teile) d.remove();
        teile.clear();
        if (anzeige != null) anzeige.remove();
        anzeige = null;
        if (zapfsaeule != null && zapfsaeule.belegtVon == this) zapfsaeule.belegtVon = null;
        zapfsaeule = null;
    }

    public String zustandText() {
        return switch (zustand) {
            case FAHREN -> "fährt";
            case ZUR_TANKE -> "fährt zur Tankstelle " + (tankstelle != null ? tankstelle.name : "");
            case TANKEN -> "tankt";
        };
    }
}
