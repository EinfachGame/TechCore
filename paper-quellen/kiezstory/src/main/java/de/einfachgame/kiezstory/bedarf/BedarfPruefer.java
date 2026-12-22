package de.einfachgame.kiezstory.bedarf;

import de.einfachgame.kiezstory.House;
import de.einfachgame.kiezstory.PlayerData;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Prüft für jedes Haus, welche Bedürfnisse erfüllt sind,
 * und rechnet daraus die Steuer aus.
 *
 * Gedacht zum Aufruf aus dem CityManager (alle 5 Sekunden pro Spieler),
 * NACHDEM dort der Strom geprüft wurde (House.powered ist dann aktuell).
 *
 * Regeln:
 *  - Ein Haus ohne Strom zahlt gar nichts (wie bisher).
 *  - Jedes weitere erfüllte Bedürfnis (Wasser, später Gas) gibt Steuer-Bonus in Prozent.
 *  - Sind ALLE freigeschalteten Bedürfnisse erfüllt, kommt noch ein Extra-Bonus dazu.
 *  - Bedürfnisse aus späteren Kapiteln zählen noch nicht (weder als fehlend noch als Bonus).
 */
public final class BedarfPruefer {

    private final BedarfEinstellungen e;
    private final Leitungssuche leitung;
    /** Ergebnis der letzten Prüfung pro Haus (verschwindet automatisch, wenn das Haus weg ist). */
    private final Map<House, Set<Bedarf>> erfuellt = new WeakHashMap<>();

    public BedarfPruefer(BedarfEinstellungen e) {
        this.e = e;
        this.leitung = new Leitungssuche(e);
    }

    public BedarfEinstellungen einstellungen() {
        return e;
    }

    // ---------------------------------------------------------------- Freischaltung

    /** Das Kapitel, in dem der Spieler gerade ist (1 = erstes Kapitel). */
    public static int aktuellesKapitel(PlayerData d) {
        return d.completedChapters() + 1;
    }

    /** Braucht der Spieler dieses Bedürfnis schon? */
    public boolean freigeschaltet(Bedarf b, PlayerData d) {
        if (!e.aktiv) return b == Bedarf.STROM;
        BedarfEinstellungen.Eintrag en = e.von(b);
        return en != null && en.aktiv && aktuellesKapitel(d) >= en.abKapitel;
    }

    /** Alle Bedürfnisse, die der Spieler gerade braucht. */
    public Set<Bedarf> freigeschaltete(PlayerData d) {
        Set<Bedarf> s = EnumSet.noneOf(Bedarf.class);
        for (Bedarf b : Bedarf.values()) if (freigeschaltet(b, d)) s.add(b);
        return s;
    }

    // ---------------------------------------------------------------- Prüfen

    /**
     * Prüft alle Häuser eines Spielers und nimmt dabei Wasser/Gas aus den Tanks.
     * Häuser in nicht geladenen Chunks behalten ihr altes Ergebnis.
     */
    public void pruefe(PlayerData d, World w) {
        if (d == null || w == null || d.houses == null) return;
        Set<Bedarf> frei = freigeschaltete(d);
        for (House h : d.houses) {
            Block a = h.anschluss(w);
            if (a == null || !w.isChunkLoaded(a.getX() >> 4, a.getZ() >> 4)) continue;
            erfuellt.put(h, pruefeHaus(h, a, frei));
        }
    }

    private Set<Bedarf> pruefeHaus(House h, Block anschluss, Set<Bedarf> frei) {
        Set<Bedarf> s = EnumSet.noneOf(Bedarf.class);
        if (h.powered) s.add(Bedarf.STROM);
        // Ohne Strom wird kein Wasser/Gas verbraucht – das Haus ist ja "aus".
        if (!h.powered) return s;

        if (frei.contains(Bedarf.WASSER)
                && leitung.liefereWasser(anschluss, e.von(Bedarf.WASSER).menge)) {
            s.add(Bedarf.WASSER);
        }
        if (frei.contains(Bedarf.GAS)
                && leitung.liefereGas(anschluss, e.von(Bedarf.GAS).menge)) {
            s.add(Bedarf.GAS);
        }
        return s;
    }

    // ---------------------------------------------------------------- Abfragen

    /** Welche Bedürfnisse waren bei der letzten Prüfung erfüllt? */
    public Set<Bedarf> erfuellt(House h) {
        Set<Bedarf> s = erfuellt.get(h);
        if (s == null) {
            s = EnumSet.noneOf(Bedarf.class);
            if (h.powered) s.add(Bedarf.STROM);
        }
        return Collections.unmodifiableSet(s);
    }

    /** Welche freigeschalteten Bedürfnisse fehlen dem Haus noch? */
    public List<Bedarf> fehlend(House h, PlayerData d) {
        List<Bedarf> l = new ArrayList<>();
        Set<Bedarf> ok = erfuellt(h);
        for (Bedarf b : freigeschaltete(d)) if (!ok.contains(b)) l.add(b);
        return l;
    }

    /** Wie viele Häuser haben dieses Bedürfnis gerade erfüllt? (für Dashboard) */
    public int haeuserMit(Bedarf b, PlayerData d) {
        int n = 0;
        if (d.houses != null) for (House h : d.houses) if (erfuellt(h).contains(b)) n++;
        return n;
    }

    // ---------------------------------------------------------------- Steuern

    /**
     * Steuer-Faktor eines Hauses in Prozent.
     * 0 = zahlt nichts (kein Strom), 100 = normal, 150 = 50 % mehr usw.
     */
    public int steuerProzent(House h, PlayerData d) {
        Set<Bedarf> ok = erfuellt(h);
        if (!ok.contains(Bedarf.STROM)) return 0;
        if (!e.aktiv) return 100;

        int prozent = 100;
        Set<Bedarf> frei = freigeschaltete(d);
        boolean alle = true;
        for (Bedarf b : frei) {
            if (ok.contains(b)) prozent += e.von(b).steuerBonusProzent;
            else alle = false;
        }
        // Extra nur, wenn es außer Strom überhaupt etwas zu erfüllen gab
        if (alle && frei.size() > 1) prozent += e.alleErfuelltExtraProzent;
        return prozent;
    }

    /**
     * Steuer eines Hauses für einen Steuer-Zeitpunkt.
     * @param einwohner         Einwohner des Hauses (CityManager.residentsOf)
     * @param steuerProEinwohner Wert aus config.yml (steuer-pro-einwohner)
     */
    public long steuerFuerHaus(House h, PlayerData d, int einwohner, int steuerProEinwohner) {
        long basis = (long) einwohner * steuerProEinwohner;
        return Math.round(basis * steuerProzent(h, d) / 100.0);
    }

    /** Durchschnittlicher Steuer-Faktor der Stadt in Prozent (für Anzeige). */
    public int durchschnittProzent(PlayerData d) {
        if (d.houses == null || d.houses.isEmpty()) return 0;
        int summe = 0, n = 0;
        for (House h : d.houses) {
            int p = steuerProzent(h, d);
            if (p > 0) { summe += p; n++; }
        }
        return n == 0 ? 0 : summe / n;
    }
}
