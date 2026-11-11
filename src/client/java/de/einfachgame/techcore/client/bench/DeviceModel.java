package de.einfachgame.techcore.client.bench;

import de.einfachgame.techcore.client.os.OsUi;
import de.einfachgame.techcore.electronics.PhoneDesign;

/**
 * Baut aus einem Bauplan das 3D-Modell des Geräts: Glas mit Bildschirm (vorne/unten), Rahmen, Platine mit
 * Leiterbahnen und Bauteilen, Rückdeckel mit Kamera. Einheit: ein Feld der Platine.
 */
public final class DeviceModel {

    public static final int VIEW_OPEN = 0;
    public static final int VIEW_CLOSED = 1;
    public static final int VIEW_EXPLODED = 2;

    private DeviceModel() {
    }

    private static final int COPPER = 0xFFC9822B;
    private static final int GOLD = 0xFFD4AF37;
    private static final int SILVER = 0xFFB8C0CA;

    /** explode = 0..1 (Auseinanderziehen der Schichten). selected = hervorgehobenes Bauteil oder null. */
    public static void build(Soft3D g, PhoneDesign d, int view, double explode, PhoneDesign.Part selected,
                             long time) {
        double bw = d.boardW();
        double bh = d.boardH();
        double hw = bw / 2 + 0.6;
        double hl = bh / 2 + 0.6;
        double e = view == VIEW_EXPLODED ? 2.4 * explode : 0;

        // ---- Bildschirm (Vorderseite zeigt nach unten)
        double gy = -0.55 - e * 1.2;
        g.box(-hw, gy, -hl, hw, gy + 0.12, hl, 0xFF0A0E14);
        // App-Symbole auf dem Bildschirm (stehen minimal nach unten heraus)
        int[] icons = {0xFF2ECC71, 0xFF1E88E5, 0xFFE67E22, 0xFF9B59B6, 0xFFE74C3C, 0xFF16A085, 0xFFF1C40F,
                0xFF14A06F};
        int cols = d.form == PhoneDesign.FORM_TABLET ? 6 : 4;
        double iconSize = Math.min(1.1, (hw * 2 - 1.4) / cols * 0.6);
        double step = (hw * 2 - 1.4) / cols;
        int rows = d.form == PhoneDesign.FORM_TABLET ? 3 : 4;
        for (int i = 0; i < cols * rows; i++) {
            double x = -hw + 0.7 + (i % cols) * step + (step - iconSize) / 2;
            double z = -hl + 1.6 + (i / cols) * step * 1.2;
            g.box(x, gy - 0.02, z, x + iconSize, gy, z + iconSize, icons[i % icons.length]);
        }
        g.box(-hw + 0.3, gy - 0.02, -hl + 0.3, hw - 0.3, gy, -hl + 0.8, 0xFF1B2330); // Statusleiste

        // ---- Rahmen
        double fy0 = -0.45 - e * 0.4;
        double fy1 = 0.45 - e * 0.4;
        int frame = d.frameColor;
        g.box(-hw - 0.15, fy0, -hl - 0.15, hw + 0.15, fy1, -hl + 0.15, frame);
        g.box(-hw - 0.15, fy0, hl - 0.15, hw + 0.15, fy1, hl + 0.15, frame);
        g.box(-hw - 0.15, fy0, -hl + 0.15, -hw + 0.15, fy1, hl - 0.15, frame);
        g.box(hw - 0.15, fy0, -hl + 0.15, hw + 0.15, fy1, hl - 0.15, frame);
        // Tasten an der Seite
        g.box(hw + 0.15, fy0 + 0.25, -hl + 2.0, hw + 0.3, fy1 - 0.25, -hl + 3.6, OsUi.darker(frame));
        g.box(-hw - 0.3, fy0 + 0.25, -hl + 1.6, -hw - 0.15, fy1 - 0.25, -hl + 2.6, OsUi.darker(frame));

        // ---- Platine
        double by = -0.3 + e * 0.2;
        double ox = -bw / 2;
        double oz = -bh / 2;
        g.box(ox, by, oz, ox + bw, by + 0.12, oz + bh, OsUi.darker(d.boardColor), d.boardColor);
        double top = by + 0.12;
        // Leiterbahnen vom Prozessor zu allen anderen Bauteilen
        PhoneDesign.Part cpu = null;
        for (PhoneDesign.Part p : d.parts) {
            if (p.type.equals("cpu")) {
                cpu = p;
                break;
            }
        }
        if (cpu != null) {
            double ccx = cpu.x + cpu.w() / 2.0;
            double ccz = cpu.y + cpu.h() / 2.0;
            for (PhoneDesign.Part p : d.parts) {
                if (p == cpu) {
                    continue;
                }
                double px = p.x + p.w() / 2.0;
                double pz = p.y + p.h() / 2.0;
                trace(g, ox, oz, top, ccx, ccz, px, ccz);
                trace(g, ox, oz, top, px, ccz, px, pz);
            }
        }
        // Bauteile
        for (PhoneDesign.Part p : d.parts) {
            part(g, p, ox + p.x, top, oz + p.y, p == selected, time);
        }

        // ---- Rückdeckel
        if (view != VIEW_OPEN) {
            double cy = 0.45 + e * 1.4;
            int c = d.caseColor;
            g.box(-hw - 0.15, cy, -hl - 0.15, hw + 0.15, cy + 0.15, hl + 0.15, OsUi.darker(c), c);
            // Kamera-Insel
            double kx = -hw + 0.6;
            double kz = -hl + 0.6;
            g.box(kx, cy + 0.15, kz, kx + 2.2, cy + 0.3, kz + 2.2, OsUi.darker(c), OsUi.lighter(c, 0.12f));
            g.box(kx + 0.3, cy + 0.3, kz + 0.3, kx + 1.0, cy + 0.42, kz + 1.0, 0xFF101418);
            g.box(kx + 1.2, cy + 0.3, kz + 1.2, kx + 1.9, cy + 0.42, kz + 1.9, 0xFF101418);
            g.box(kx + 1.35, cy + 0.3, kz + 0.45, kx + 1.75, cy + 0.36, kz + 0.85, 0xFFFFF4C8);
            // Logo in der Mitte
            g.box(-0.6, cy + 0.15, -0.6, 0.6, cy + 0.17, 0.6, OsUi.lighter(c, 0.3f));
        }
    }

    private static void trace(Soft3D g, double ox, double oz, double y, double x0, double z0, double x1, double z1) {
        double w = 0.09;
        double ax = Math.min(x0, x1);
        double bx = Math.max(x0, x1);
        double az = Math.min(z0, z1);
        double bz = Math.max(z0, z1);
        if (bx - ax < 0.01 && bz - az < 0.01) {
            return;
        }
        g.box(ox + ax - w, y, oz + az - w, ox + bx + w, y + 0.015, oz + bz + w, COPPER);
    }

    private static void part(Soft3D g, PhoneDesign.Part p, double x, double y, double z, boolean selected, long time) {
        double w = p.w();
        double l = p.h();
        int c = p.color;
        double lift = selected ? 0.15 + 0.08 * Math.sin(time / 4.0) : 0;
        y += lift;
        double i = 0.08;
        switch (p.type) {
            case "cpu" -> {
                g.box(x + i, y, z + i, x + w - i, y + 0.22, z + l - i, OsUi.darker(c), c);
                g.box(x + w * 0.25, y + 0.22, z + l * 0.25, x + w * 0.75, y + 0.3, z + l * 0.75, SILVER);
                for (int k = 0; k < 4; k++) { // Beinchen
                    double t = 0.3 + k * 0.4;
                    g.box(x + t, y, z, x + t + 0.12, y + 0.06, z + i, SILVER);
                    g.box(x + t, y, z + l - i, x + t + 0.12, y + 0.06, z + l, SILVER);
                }
            }
            case "memory" -> {
                g.box(x + i, y, z + i, x + w - i, y + 0.18, z + l - i, OsUi.darker(c), c);
                int n = (int) Math.max(w, l) * 3;
                for (int k = 0; k < n; k++) {
                    double t = 0.15 + k * (Math.max(w, l) - 0.3) / n;
                    if (w >= l) {
                        g.box(x + t, y, z + l - i - 0.05, x + t + 0.1, y + 0.05, z + l, GOLD);
                    } else {
                        g.box(x + w - i - 0.05, y, z + t, x + w, y + 0.05, z + t + 0.1, GOLD);
                    }
                }
            }
            case "battery" -> {
                g.box(x + i, y, z + i, x + w - i, y + 0.45, z + l - i, OsUi.darker(c), c);
                g.box(x + w * 0.2, y + 0.45, z + l * 0.3, x + w * 0.8, y + 0.47, z + l * 0.7, OsUi.lighter(c, 0.4f));
                g.box(x + w * 0.4, y + 0.45, z + i, x + w * 0.6, y + 0.5, z + i + 0.2, SILVER);
            }
            case "antenna" -> {
                for (int k = 0; k < 4; k++) {
                    double zz = z + 0.15 + k * (l - 0.3) / 4;
                    g.box(x + 0.15, y, zz, x + w - 0.15, y + 0.25, zz + 0.12, c);
                }
                g.box(x + w / 2 - 0.06, y, z + 0.1, x + w / 2 + 0.06, y + 0.3, z + l - 0.1, OsUi.darker(c));
            }
            case "speaker" -> {
                g.box(x + i, y, z + i, x + w - i, y + 0.22, z + l - i, OsUi.darker(c), c);
                for (int k = 0; k < 5; k++) {
                    double xx = x + 0.25 + k * (w - 0.5) / 5;
                    g.box(xx, y + 0.22, z + l * 0.3, xx + 0.12, y + 0.24, z + l * 0.7, 0xFF101010);
                }
            }
            case "led" -> {
                g.box(x + 0.25, y, z + 0.25, x + w - 0.25, y + 0.1, z + l - 0.25, SILVER);
                g.box(x + 0.32, y + 0.1, z + 0.32, x + w - 0.32, y + 0.28, z + l - 0.32, OsUi.lighter(c, 0.25f));
            }
            default -> g.box(x + i, y, z + i, x + w - i, y + 0.2, z + l - i, c);
        }
    }
}
