package de.einfachgame.kiezstory.verkehr;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.util.Vector;

import java.util.*;

/**
 * Ein Straßennetz: Kreuzungen (Knoten), Straßen dazwischen (Kanten) und Tankstellen.
 * Jede Stadt bekommt ihr eigenes Netz, damit die Autos pro Stadt freigeschaltet werden können.
 */
public class VerkehrNetz {

    /** Eine Zapfsäule: hier hält ein Auto zum Tanken. Immer nur ein Auto gleichzeitig. */
    public static class Zapfsaeule {
        public final Vector pos;
        transient NpcAuto belegtVon;

        public Zapfsaeule(Vector pos) {
            this.pos = pos;
        }

        public boolean frei() {
            return belegtVon == null || !belegtVon.lebt();
        }
    }

    public static class Tankstelle {
        public final String name;
        public final List<Zapfsaeule> saeulen = new ArrayList<>();

        public Tankstelle(String name) {
            this.name = name;
        }
    }

    /** Ergebnis von naechsteKante: der Punkt auf der Straße a-b, der einem Ort am nächsten liegt. */
    public record KantenPunkt(int a, int b, Vector punkt, double abstand) {}

    public final String name;
    public String welt;
    public boolean freigeschaltet;
    /** -1 = Wert aus config.yml */
    public int autos = -1;

    final Map<Integer, Vector> knoten = new LinkedHashMap<>();
    final Map<Integer, Set<Integer>> nachbarn = new HashMap<>();
    final Map<String, Tankstelle> tankstellen = new LinkedHashMap<>();
    int naechsteId = 1;
    /** Zuletzt gesetzter Knoten (für /kverkehr knoten, verbindet automatisch) */
    transient int letzterKnoten = -1;

    public VerkehrNetz(String name, String welt) {
        this.name = name;
        this.welt = welt;
    }

    // ---------------- Knoten und Kanten ----------------

    public int knotenHinzufuegen(Vector pos) {
        int id = naechsteId++;
        knoten.put(id, pos.clone());
        nachbarn.put(id, new LinkedHashSet<>());
        return id;
    }

    public boolean verbinden(int a, int b) {
        if (a == b || !knoten.containsKey(a) || !knoten.containsKey(b)) return false;
        nachbarn.get(a).add(b);
        nachbarn.get(b).add(a);
        return true;
    }

    public boolean trennen(int a, int b) {
        if (!knoten.containsKey(a) || !knoten.containsKey(b)) return false;
        boolean x = nachbarn.get(a).remove(b);
        nachbarn.get(b).remove(a);
        return x;
    }

    public boolean knotenEntfernen(int id) {
        if (knoten.remove(id) == null) return false;
        Set<Integer> n = nachbarn.remove(id);
        if (n != null) for (int o : n) {
            Set<Integer> s = nachbarn.get(o);
            if (s != null) s.remove(id);
        }
        if (letzterKnoten == id) letzterKnoten = -1;
        return true;
    }

    public Vector pos(int id) {
        return knoten.get(id);
    }

    public Set<Integer> nachbarnVon(int id) {
        return nachbarn.getOrDefault(id, Set.of());
    }

    public Set<Integer> knotenIds() {
        return knoten.keySet();
    }

    /** Alle Kanten einmal (a < b). */
    public List<int[]> kanten() {
        List<int[]> l = new ArrayList<>();
        for (var e : nachbarn.entrySet()) {
            for (int b : e.getValue()) if (e.getKey() < b) l.add(new int[]{e.getKey(), b});
        }
        return l;
    }

    public int naechsterKnoten(Vector p) {
        int best = -1;
        double bd = Double.MAX_VALUE;
        for (var e : knoten.entrySet()) {
            double d = flach(e.getValue(), p);
            if (d < bd) {
                bd = d;
                best = e.getKey();
            }
        }
        return best;
    }

    public double abstandZumNetz(Vector p) {
        double bd = Double.MAX_VALUE;
        for (Vector v : knoten.values()) bd = Math.min(bd, flach(v, p));
        return Math.sqrt(bd);
    }

    /** Sucht die Straße, die dem Punkt am nächsten liegt. */
    public KantenPunkt naechsteKante(Vector p) {
        KantenPunkt best = null;
        for (int[] k : kanten()) {
            Vector a = knoten.get(k[0]), b = knoten.get(k[1]);
            Vector ab = b.clone().subtract(a);
            double len2 = ab.getX() * ab.getX() + ab.getZ() * ab.getZ();
            if (len2 < 0.0001) continue;
            double t = ((p.getX() - a.getX()) * ab.getX() + (p.getZ() - a.getZ()) * ab.getZ()) / len2;
            t = Math.max(0, Math.min(1, t));
            Vector q = a.clone().add(ab.clone().multiply(t));
            double d = Math.sqrt(flach(q, p));
            if (best == null || d < best.abstand()) best = new KantenPunkt(k[0], k[1], q, d);
        }
        return best;
    }

    /** Kürzester Weg (Dijkstra) von start nach ziel, inklusive beider Enden. null = kein Weg. */
    public List<Integer> weg(int start, int ziel) {
        if (!knoten.containsKey(start) || !knoten.containsKey(ziel)) return null;
        Map<Integer, Double> dist = new HashMap<>();
        Map<Integer, Integer> vor = new HashMap<>();
        PriorityQueue<double[]> q = new PriorityQueue<>(Comparator.comparingDouble(x -> x[0]));
        dist.put(start, 0.0);
        q.add(new double[]{0, start});
        while (!q.isEmpty()) {
            double[] cur = q.poll();
            int u = (int) cur[1];
            if (cur[0] > dist.getOrDefault(u, Double.MAX_VALUE)) continue;
            if (u == ziel) break;
            for (int v : nachbarnVon(u)) {
                double nd = cur[0] + Math.sqrt(flach(knoten.get(u), knoten.get(v)));
                if (nd < dist.getOrDefault(v, Double.MAX_VALUE)) {
                    dist.put(v, nd);
                    vor.put(v, u);
                    q.add(new double[]{nd, v});
                }
            }
        }
        if (!dist.containsKey(ziel)) return null;
        LinkedList<Integer> weg = new LinkedList<>();
        for (Integer c = ziel; c != null; c = vor.get(c)) weg.addFirst(c);
        return weg;
    }

    /**
     * Erzeugt ein Raster-Straßennetz wie bei KiezMap: anzahl x anzahl Häuserblöcke,
     * dazwischen Straßen. ecke = Nordwest-Ecke der äußeren Straße (Boden-Höhe).
     */
    public void rasterErzeugen(Vector ecke, int anzahl, int blockGroesse, int strassenBreite) {
        knoten.clear();
        nachbarn.clear();
        naechsteId = 1;
        int schritt = blockGroesse + strassenBreite;
        double mitte = strassenBreite / 2.0;
        int[][] ids = new int[anzahl + 1][anzahl + 1];
        for (int i = 0; i <= anzahl; i++) {
            for (int j = 0; j <= anzahl; j++) {
                ids[i][j] = knotenHinzufuegen(new Vector(
                        ecke.getX() + i * schritt + mitte, ecke.getY(), ecke.getZ() + j * schritt + mitte));
            }
        }
        for (int i = 0; i <= anzahl; i++) {
            for (int j = 0; j <= anzahl; j++) {
                if (i < anzahl) verbinden(ids[i][j], ids[i + 1][j]);
                if (j < anzahl) verbinden(ids[i][j], ids[i][j + 1]);
            }
        }
    }

    // ---------------- Tankstellen ----------------

    public Tankstelle tankstelle(String name, boolean erstellen) {
        Tankstelle t = tankstellen.get(name.toLowerCase(Locale.ROOT));
        if (t == null && erstellen) {
            t = new Tankstelle(name.toLowerCase(Locale.ROOT));
            tankstellen.put(t.name, t);
        }
        return t;
    }

    public Collection<Tankstelle> tankstellen() {
        return tankstellen.values();
    }

    public boolean tankstelleEntfernen(String name) {
        return tankstellen.remove(name.toLowerCase(Locale.ROOT)) != null;
    }

    // ---------------- Speichern / Laden ----------------

    public void speichern(ConfigurationSection s) {
        s.set("welt", welt);
        s.set("freigeschaltet", freigeschaltet);
        s.set("autos", autos);
        s.set("naechste-id", naechsteId);
        s.set("knoten", null);
        ConfigurationSection k = s.createSection("knoten");
        for (var e : knoten.entrySet()) k.set(String.valueOf(e.getKey()), vec(e.getValue()));
        List<String> kl = new ArrayList<>();
        for (int[] e : kanten()) kl.add(e[0] + "-" + e[1]);
        s.set("kanten", kl);
        s.set("tankstellen", null);
        ConfigurationSection ts = s.createSection("tankstellen");
        for (Tankstelle t : tankstellen.values()) {
            List<String> l = new ArrayList<>();
            for (Zapfsaeule z : t.saeulen) l.add(vec(z.pos));
            ts.set(t.name, l);
        }
    }

    public static VerkehrNetz laden(String name, ConfigurationSection s) {
        VerkehrNetz n = new VerkehrNetz(name, s.getString("welt", "kiez"));
        n.freigeschaltet = s.getBoolean("freigeschaltet", false);
        n.autos = s.getInt("autos", -1);
        ConfigurationSection k = s.getConfigurationSection("knoten");
        if (k != null) for (String id : k.getKeys(false)) {
            try {
                int i = Integer.parseInt(id);
                n.knoten.put(i, vec(k.getString(id)));
                n.nachbarn.put(i, new LinkedHashSet<>());
            } catch (RuntimeException ignored) {
            }
        }
        for (String e : s.getStringList("kanten")) {
            String[] p = e.split("-");
            try {
                n.verbinden(Integer.parseInt(p[0].trim()), Integer.parseInt(p[1].trim()));
            } catch (RuntimeException ignored) {
            }
        }
        int maxId = n.knoten.keySet().stream().mapToInt(Integer::intValue).max().orElse(0);
        n.naechsteId = Math.max(s.getInt("naechste-id", 1), maxId + 1);
        ConfigurationSection ts = s.getConfigurationSection("tankstellen");
        if (ts != null) for (String t : ts.getKeys(false)) {
            Tankstelle tank = n.tankstelle(t, true);
            for (String v : ts.getStringList(t)) {
                try {
                    tank.saeulen.add(new Zapfsaeule(vec(v)));
                } catch (RuntimeException ignored) {
                }
            }
        }
        return n;
    }

    // ---------------- Hilfen ----------------

    static double flach(Vector a, Vector b) {
        double dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }

    private static String vec(Vector v) {
        return String.format(Locale.ROOT, "%.2f, %.2f, %.2f", v.getX(), v.getY(), v.getZ());
    }

    private static Vector vec(String s) {
        String[] p = s.split(",");
        return new Vector(Double.parseDouble(p[0].trim()), Double.parseDouble(p[1].trim()), Double.parseDouble(p[2].trim()));
    }
}
