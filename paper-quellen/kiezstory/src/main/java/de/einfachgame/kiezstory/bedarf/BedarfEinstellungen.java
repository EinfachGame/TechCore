package de.einfachgame.kiezstory.bedarf;

import de.einfachgame.techcoreplugin.block.Kind;
import de.einfachgame.techcoreplugin.fluid.FluidType;
import org.bukkit.configuration.ConfigurationSection;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Liest den Abschnitt "bedarf:" aus der config.yml.
 * Fehlt etwas, werden sinnvolle Standardwerte benutzt.
 */
public final class BedarfEinstellungen {

    /** Ein Bedürfnis mit seinen Werten. */
    public static final class Eintrag {
        public final boolean aktiv;
        /** Ab diesem Kapitel brauchen die Bewohner das (1 = von Anfang an). */
        public final int abKapitel;
        /** So viel Wasser/Gas nimmt sich jedes Haus pro Prüfung (alle 5 Sekunden). */
        public final int menge;
        /** So viel Prozent mehr Steuern zahlt ein Haus, wenn das erfüllt ist. */
        public final int steuerBonusProzent;

        Eintrag(boolean aktiv, int abKapitel, int menge, int steuerBonusProzent) {
            this.aktiv = aktiv;
            this.abKapitel = Math.max(1, abKapitel);
            this.menge = Math.max(0, menge);
            this.steuerBonusProzent = Math.max(0, steuerBonusProzent);
        }
    }

    public final boolean aktiv;
    public final Map<Bedarf, Eintrag> eintraege = new EnumMap<>(Bedarf.class);
    /** Extra-Prozent, wenn ALLE freigeschalteten Bedürfnisse eines Hauses erfüllt sind. */
    public final int alleErfuelltExtraProzent;
    /** So weit (in Blöcken) um den Hausanschluss wird nach einem Rohr gesucht. */
    public final int anschlussRadius;
    /** So viele Rohrblöcke werden höchstens abgesucht (Schutz gegen Lag). */
    public final int maxRohre;
    /** Aus diesen TechCore-Maschinen darf Wasser/Gas genommen werden. */
    public final Set<Kind> quellen = EnumSet.noneOf(Kind.class);
    /** Diese Gasarten zählen als "Gas" für die Häuser. */
    public final Set<FluidType> gasarten = EnumSet.noneOf(FluidType.class);

    public BedarfEinstellungen(ConfigurationSection c, Logger log) {
        if (c == null) {
            // Abschnitt fehlt ganz -> leere Sektion, alles Standard
            c = new org.bukkit.configuration.MemoryConfiguration();
        }
        aktiv = c.getBoolean("aktiv", true);
        alleErfuelltExtraProzent = Math.max(0, c.getInt("alle-erfuellt-extra-prozent", 25));
        anschlussRadius = Math.max(1, Math.min(6, c.getInt("anschluss-radius", 2)));
        maxRohre = Math.max(16, c.getInt("max-rohre", 512));

        // Standard: Strom von Anfang an, Wasser ab Kapitel 2, Gas ab Kapitel 4 (Gaskraftwerk)
        eintraege.put(Bedarf.STROM, lies(c, "strom", 1, 0, 0));
        eintraege.put(Bedarf.WASSER, lies(c, "wasser", 2, 20, 50));
        eintraege.put(Bedarf.GAS, lies(c, "gas", 4, 20, 50));

        List<String> q = c.getStringList("quellen");
        if (q.isEmpty()) q = List.of("STORAGE", "WATER_PUMP", "GAS_MACHINE");
        for (String s : q) {
            try {
                quellen.add(Kind.valueOf(s.trim().toUpperCase()));
            } catch (IllegalArgumentException e) {
                log.warning("[Bedarf] Unbekannte Quelle in config.yml: " + s);
            }
        }

        List<String> g = c.getStringList("gas.gasarten");
        if (g.isEmpty()) g = List.of("NATURAL_GAS", "FUEL_GAS", "LPG");
        for (String s : g) {
            try {
                gasarten.add(FluidType.valueOf(s.trim().toUpperCase()));
            } catch (IllegalArgumentException e) {
                log.warning("[Bedarf] Unbekannte Gasart in config.yml: " + s);
            }
        }
    }

    private static Eintrag lies(ConfigurationSection c, String key, int abKapitel, int menge, int bonus) {
        return new Eintrag(
                c.getBoolean(key + ".aktiv", true),
                c.getInt(key + ".ab-kapitel", abKapitel),
                c.getInt(key + ".menge-pro-pruefung", menge),
                c.getInt(key + ".steuer-bonus-prozent", bonus));
    }

    public Eintrag von(Bedarf b) {
        return eintraege.get(b);
    }
}
