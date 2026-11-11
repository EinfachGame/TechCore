package de.einfachgame.techcore.client.bench;

import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Ein kleiner 3D-Zeichner für Menüs: Quader werden gedreht, beleuchtet und mit Tiefenpuffer in ein eigenes Bild
 * gerastert (so verdeckt Vorderes immer Hinteres). Das Bild wird dann zeilenweise als Rechtecke ausgegeben. Damit
 * zeigt die Werkbank das Gerät frei drehbar in 3D, ohne eigene Shader.
 */
public final class Soft3D {

    /** Ziel zum Zeichnen von Rechtecken (im Spiel: das Menü; zum Testen: ein Bild). */
    public interface Sink {
        void fill(int x0, int y0, int x1, int y1, int color);
    }

    private double cosY, sinY, cosX, sinX;
    private double scale;
    private double cx, cy;
    private int areaX, areaY, k;
    private int bw, bh;
    private int[] color = new int[0];
    private float[] depth = new float[0];
    private static final double LX = -0.35, LY = 0.75, LZ = 0.56; // Licht (im Blickraum)

    /**
     * Neues Bild. yaw/pitch in Grad, scale = Menü-Einheiten je Modell-Einheit, cx/cy = Mittelpunkt (Menü),
     * Bereich x/y/w/h (Menü), k = Bildpunkte je Menü-Einheit.
     */
    public void begin(double yaw, double pitch, double scale, double cx, double cy, int x, int y, int w, int h, int k) {
        double ry = Math.toRadians(yaw);
        double rx = Math.toRadians(pitch);
        cosY = Math.cos(ry);
        sinY = Math.sin(ry);
        cosX = Math.cos(rx);
        sinX = Math.sin(rx);
        this.scale = scale;
        this.cx = cx;
        this.cy = cy;
        this.areaX = x;
        this.areaY = y;
        this.k = Math.max(1, k);
        bw = Math.max(1, w * this.k);
        bh = Math.max(1, h * this.k);
        if (color.length < bw * bh) {
            color = new int[bw * bh];
            depth = new float[bw * bh];
        }
        Arrays.fill(color, 0, bw * bh, 0);
        Arrays.fill(depth, 0, bw * bh, Float.NEGATIVE_INFINITY);
    }

    /** Punkt in den Blickraum drehen: Ergebnis {x, y, z} (z groß = näher am Betrachter). */
    private double[] view(double x, double y, double z) {
        double x1 = x * cosY + z * sinY;
        double z1 = -x * sinY + z * cosY;
        double y2 = y * cosX - z1 * sinX;
        double z2 = y * sinX + z1 * cosX;
        return new double[]{x1, y2, z2};
    }

    /** Quader von (x0,y0,z0) bis (x1,y1,z1); y ist oben. top = Farbe der Oberseite (0 = wie color). */
    public void box(double x0, double y0, double z0, double x1, double y1, double z1, int color, int top) {
        double[][] c = new double[8][];
        int i = 0;
        for (int a = 0; a < 2; a++) {
            for (int b = 0; b < 2; b++) {
                for (int d = 0; d < 2; d++) {
                    c[i++] = view(a == 0 ? x0 : x1, b == 0 ? y0 : y1, d == 0 ? z0 : z1);
                }
            }
        }
        // Ecken-Index: a*4 + b*2 + d  (a = x, b = y, d = z)
        int topColor = top == 0 ? color : top;
        quad(c[2], c[6], c[7], c[3], topColor);   // oben (y1)
        quad(c[0], c[1], c[5], c[4], color);      // unten (y0)
        quad(c[0], c[2], c[3], c[1], color);      // x0
        quad(c[4], c[5], c[7], c[6], color);      // x1
        quad(c[0], c[4], c[6], c[2], color);      // z0
        quad(c[1], c[3], c[7], c[5], color);      // z1
    }

    public void box(double x0, double y0, double z0, double x1, double y1, double z1, int color) {
        box(x0, y0, z0, x1, y1, z1, color, 0);
    }

    private void quad(double[] a, double[] b, double[] c, double[] d, int col) {
        double ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
        double vx = d[0] - a[0], vy = d[1] - a[1], vz = d[2] - a[2];
        // Ecken sind so sortiert, dass das Kreuzprodukt nach innen zeigt: umdrehen
        double nx = -(uy * vz - uz * vy);
        double ny = -(uz * vx - ux * vz);
        double nz = -(ux * vy - uy * vx);
        double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-12) {
            return;
        }
        nx /= len;
        ny /= len;
        nz /= len;
        if (nz <= 0.0005) {
            return; // Rückseite oder genau von der Seite
        }
        double light = 0.5 + 0.5 * Math.max(0, nx * LX + ny * LY + nz * LZ);
        int r = (int) Math.min(255, ((col >> 16) & 0xFF) * light);
        int g = (int) Math.min(255, ((col >> 8) & 0xFF) * light);
        int bl = (int) Math.min(255, (col & 0xFF) * light);
        int shaded = 0xFF000000 | (r << 16) | (g << 8) | bl;
        // Bildpunkt-Koordinaten im Puffer
        double s = scale * k;
        double ox = (cx - areaX) * k;
        double oy = (cy - areaY) * k;
        double[] xs = {ox + a[0] * s, ox + b[0] * s, ox + c[0] * s, ox + d[0] * s};
        double[] ys = {oy - a[1] * s, oy - b[1] * s, oy - c[1] * s, oy - d[1] * s};
        // Tiefe als Ebene: z = a.z - (nx*(X-a.x) + ny*(Y-a.y)) / nz, mit X = (px-ox)/s, Y = (oy-py)/s
        double za = a[2];
        double ax = a[0];
        double ay = a[1];
        double minY = Math.min(Math.min(ys[0], ys[1]), Math.min(ys[2], ys[3]));
        double maxY = Math.max(Math.max(ys[0], ys[1]), Math.max(ys[2], ys[3]));
        int y0 = Math.max(0, (int) Math.floor(minY));
        int y1 = Math.min(bh - 1, (int) Math.ceil(maxY));
        for (int py = y0; py <= y1; py++) {
            double sy = py + 0.5;
            double l = Double.MAX_VALUE;
            double rr = -Double.MAX_VALUE;
            for (int e = 0; e < 4; e++) {
                double ex = xs[e], ey = ys[e];
                double fx = xs[(e + 1) % 4], fy = ys[(e + 1) % 4];
                if ((sy >= ey && sy < fy) || (sy >= fy && sy < ey)) {
                    double t = (sy - ey) / (fy - ey);
                    double x = ex + (fx - ex) * t;
                    l = Math.min(l, x);
                    rr = Math.max(rr, x);
                }
            }
            if (l == Double.MAX_VALUE) {
                continue;
            }
            int x0 = Math.max(0, (int) Math.round(l));
            int x1 = Math.min(bw, (int) Math.round(rr));
            double yy = (oy - sy) / s;
            int row = py * bw;
            for (int px = x0; px < x1; px++) {
                double xx = (px + 0.5 - ox) / s;
                float z = (float) (za - (nx * (xx - ax) + ny * (yy - ay)) / nz);
                int idx = row + px;
                if (z > depth[idx]) {
                    depth[idx] = z;
                    color[idx] = shaded;
                }
            }
        }
    }

    /** Fertiges Bild ins Menü zeichnen. */
    public void render(GuiGraphicsExtractor ctx) {
        ctx.pose().pushMatrix();
        ctx.pose().translate(areaX, areaY);
        ctx.pose().scale(1f / k, 1f / k);
        render(ctx::fill);
        ctx.pose().popMatrix();
    }

    /** Bild als Rechtecke ausgeben (gleiche Farben nebeneinander werden zusammengefasst). */
    public void render(Sink sink) {
        for (int y = 0; y < bh; y++) {
            int row = y * bw;
            int x = 0;
            while (x < bw) {
                int c = color[row + x];
                int e = x + 1;
                while (e < bw && color[row + e] == c) {
                    e++;
                }
                if (c != 0) {
                    sink.fill(x, y, e, y + 1, c);
                }
                x = e;
            }
        }
    }

    /** Bildpunkte je Menü-Einheit passend zur Bildschirmgröße (höchstens 2). */
    public static int detail() {
        return (int) Math.max(1, Math.min(2, Minecraft.getInstance().getWindow().getGuiScale()));
    }
}
