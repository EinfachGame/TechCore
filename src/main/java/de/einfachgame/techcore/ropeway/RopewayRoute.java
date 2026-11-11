package de.einfachgame.techcore.ropeway;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/**
 * Rechnet eine Seilbahnstrecke aus (reine Mathematik, ohne Welt). Server und Client benutzen dieselbe Rechnung.
 *
 * <p>Die Strecke geht durch die Seilpunkte der Stationen und Stützen. Es gibt zwei Fahrspuren: hin rechts, zurück
 * rechts (also auf der anderen Seite). Zusammen bilden sie eine Schleife der Länge 2 x Streckenlänge. An den
 * Endstationen fahren die Kabinen langsam im Halbkreis um das Seilrad (mit offenen Türen), an Mittelstationen
 * halten sie auf ihrer Spur.
 *
 * <p>Jede Kabine fährt dasselbe Geschwindigkeitsprofil (anfahren, fahren, bremsen, halten). Darum bleibt der
 * Abstand zwischen den Kabinen immer gleich, und die Lage jeder Kabine ist nur eine Frage der Uhrzeit der Bahn:
 * {@link #at(double)} gibt zu jedem Zeitpunkt im Umlauf die Lage.
 */
public final class RopewayRoute {

    /** Abstand jeder Fahrspur von der Mitte (Blöcke). Die Querträger der Stützen passen dazu. */
    public static final double LANE = 1.5;
    /** Wie weit der Halbkreis am Seilrad über die Station hinausragt (Anteil von LANE). */
    private static final double BULGE = 0.6;

    public record Pose(Vec3 rope, float yaw, boolean dwelling, int stopPoint, double dwellFraction,
                       boolean terminal, double speed) {
    }

    private final List<Vec3> points;
    private final boolean[] station;
    private final double[] dist;
    private final Vec3[] right;
    private final double length;
    private final double v;
    private final double a;
    private final int dwell;

    private final double[] stopS;
    private final int[] stopPoint;
    private final double[] segTime;
    private final double period;

    /**
     * @param points  Seilpunkte (erster und letzter Punkt sind Stationen)
     * @param station welche Punkte Stationen sind
     * @param speed   Höchstgeschwindigkeit in Blöcken pro Tick
     * @param dwell   Haltezeit in Ticks
     */
    public RopewayRoute(List<Vec3> points, boolean[] station, double speed, int dwell) {
        this.points = List.copyOf(points);
        this.station = station.clone();
        int n = points.size();
        this.dist = new double[n];
        for (int i = 1; i < n; i++) {
            dist[i] = dist[i - 1] + points.get(i).distanceTo(points.get(i - 1));
        }
        this.length = dist[n - 1];
        this.v = Math.max(0.02, speed);
        this.a = Math.max(0.002, v / 40.0); // in 2 Sekunden auf Höchstgeschwindigkeit
        this.dwell = Math.max(10, dwell);

        // Querrichtung (rechts) je Punkt: Mittel der angrenzenden Abschnitte
        this.right = new Vec3[n];
        for (int i = 0; i < n; i++) {
            Vec3 r = Vec3.ZERO;
            if (i > 0) {
                r = r.add(segRight(i - 1));
            }
            if (i < n - 1) {
                r = r.add(segRight(i));
            }
            right[i] = r.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : r.normalize();
        }

        // Haltepunkte in der Schleife (0 .. 2 x Länge)
        List<double[]> stops = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (!this.station[i] && i != 0 && i != n - 1) {
                continue;
            }
            stops.add(new double[]{dist[i], i});
            if (i != 0 && i != n - 1) {
                stops.add(new double[]{2 * length - dist[i], i});
            }
        }
        stops.sort((x, y) -> Double.compare(x[0], y[0]));
        this.stopS = new double[stops.size()];
        this.stopPoint = new int[stops.size()];
        this.segTime = new double[stops.size()];
        double total = 0;
        for (int k = 0; k < stops.size(); k++) {
            stopS[k] = stops.get(k)[0];
            stopPoint[k] = (int) stops.get(k)[1];
        }
        for (int k = 0; k < stopS.length; k++) {
            double next = k + 1 < stopS.length ? stopS[k + 1] : 2 * length;
            segTime[k] = travelTime(next - stopS[k]);
            total += this.dwell + segTime[k];
        }
        this.period = Math.max(1, total);
    }

    private Vec3 segRight(int i) {
        Vec3 d = points.get(i + 1).subtract(points.get(i));
        Vec3 r = new Vec3(-d.z, 0, d.x);
        return r.lengthSqr() < 1e-6 ? Vec3.ZERO : r.normalize();
    }

    private Vec3 segDir(int i) {
        Vec3 d = points.get(i + 1).subtract(points.get(i));
        Vec3 h = new Vec3(d.x, 0, d.z);
        return h.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : h.normalize();
    }

    private double travelTime(double d) {
        if (d <= 0) {
            return 0;
        }
        return d >= v * v / a ? d / v + v / a : 2 * Math.sqrt(d / a);
    }

    /** Zurückgelegter Weg nach Zeit t auf einem Abschnitt der Länge d; [0] = Weg, [1] = Tempo. */
    private double[] travel(double t, double d) {
        if (d >= v * v / a) {
            double ta = v / a;
            double cruise = (d - v * v / a) / v;
            if (t < ta) {
                return new double[]{0.5 * a * t * t, a * t};
            }
            if (t < ta + cruise) {
                return new double[]{v * v / (2 * a) + v * (t - ta), v};
            }
            double rest = Math.max(0, 2 * ta + cruise - t);
            return new double[]{d - 0.5 * a * rest * rest, a * rest};
        }
        double tp = Math.sqrt(d / a);
        if (t < tp) {
            return new double[]{0.5 * a * t * t, a * t};
        }
        double rest = Math.max(0, 2 * tp - t);
        return new double[]{d - 0.5 * a * rest * rest, a * rest};
    }

    public double length() {
        return length;
    }

    /** Dauer eines ganzen Umlaufs in Ticks. */
    public double period() {
        return period;
    }

    public int dwell() {
        return dwell;
    }

    public List<Vec3> points() {
        return points;
    }

    /** Fahrspur als Linienzug (side = +1 hin, -1 zurück), für das Zeichnen der Seile. */
    public List<Vec3> lane(int side) {
        List<Vec3> out = new ArrayList<>();
        for (int i = 0; i < points.size(); i++) {
            out.add(points.get(i).add(right[i].scale(LANE * side)));
        }
        return out;
    }

    /** Querrichtung und Fahrtrichtung an einer Endstation (first = Anfang), für das Seilrad. */
    public Vec3[] terminalFrame(boolean first) {
        int i = first ? 0 : points.size() - 1;
        int seg = first ? 0 : points.size() - 2;
        return new Vec3[]{points.get(i), right[i], segDir(seg)};
    }

    /** Lage zu einem Zeitpunkt im Umlauf (phase in Ticks, beliebig groß). */
    public Pose at(double phase) {
        double t = phase % period;
        if (t < 0) {
            t += period;
        }
        for (int k = 0; k < stopS.length; k++) {
            if (t < dwell) {
                return stopPose(k, t / dwell);
            }
            t -= dwell;
            if (t < segTime[k] || k == stopS.length - 1) {
                double next = k + 1 < stopS.length ? stopS[k + 1] : 2 * length;
                double[] tr = travel(Math.min(t, segTime[k]), next - stopS[k]);
                return linePose(stopS[k] + tr[0], tr[1]);
            }
            t -= segTime[k];
        }
        return linePose(0, 0);
    }

    private Pose stopPose(int k, double f) {
        int p = stopPoint[k];
        boolean first = p == 0;
        boolean last = p == points.size() - 1;
        if (!first && !last) {
            Pose base = linePose(stopS[k], 0);
            return new Pose(base.rope(), base.yaw(), true, p, f, false, 0);
        }
        Vec3[] fr = terminalFrame(first);
        double theta = first ? Math.PI * (1 - f) : Math.PI * f;
        double bulge = first ? -BULGE : BULGE;
        Vec3 off = fr[1].scale(LANE * Math.cos(theta)).add(fr[2].scale(LANE * bulge * Math.sin(theta)));
        Vec3 tangent = fr[1].scale(-Math.sin(theta)).add(fr[2].scale(bulge * Math.cos(theta)));
        if (first) {
            tangent = tangent.scale(-1); // Winkel läuft rückwärts
        }
        return new Pose(fr[0].add(off), yawOf(tangent), true, p, f, true, 0);
    }

    private Pose linePose(double s, double speed) {
        boolean back = s > length;
        double x = back ? 2 * length - s : s;
        int n = points.size();
        int j = 0;
        while (j < n - 2 && dist[j + 1] < x) {
            j++;
        }
        double segLen = dist[j + 1] - dist[j];
        double f = segLen <= 1e-9 ? 0 : (x - dist[j]) / segLen;
        f = Math.max(0, Math.min(1, f));
        int side = back ? -1 : 1;
        Vec3 a0 = points.get(j).add(right[j].scale(LANE * side));
        Vec3 a1 = points.get(j + 1).add(right[j + 1].scale(LANE * side));
        Vec3 pos = a0.add(a1.subtract(a0).scale(f));
        Vec3 dir = segDir(j);
        return new Pose(pos, yawOf(back ? dir.scale(-1) : dir), false, -1, 0, false, speed);
    }

    /** Minecraft-Blickwinkel zu einer Richtung. */
    public static float yawOf(Vec3 dir) {
        return (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
    }
}
