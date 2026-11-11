package de.einfachgame.techcore.client.os;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Kleine Zeichenhilfen für TechOS (Knöpfe, Rahmen, Text). */
public final class OsUi {

    private OsUi() {
    }

    public static final int TEXT = 0xFFE8EEF6;
    public static final int SUBTLE = 0xFF9AA6B4;
    public static final int DARK_TEXT = 0xFF1B2330;
    public static final int WINDOW_BG = 0xFFF2F4F7;
    public static final int PANEL = 0xFFE1E6EC;

    public static final int[] ACCENTS = {0xFF1E88E5, 0xFF2ECC71, 0xFFE74C3C, 0xFF9B59B6, 0xFFF39C12, 0xFF16A085};

    public static Font font() {
        return Minecraft.getInstance().font;
    }

    public static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public static void border(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    /** Knopf im hellen Fensterstil. */
    public static void button(GuiGraphicsExtractor ctx, int x, int y, int w, int h, String label, boolean hover, int accent) {
        ctx.fill(x, y, x + w, y + h, hover ? accent : 0xFFD5DCE4);
        border(ctx, x, y, w, h, hover ? darker(accent) : 0xFFA9B4C0);
        Font f = font();
        String t = f.plainSubstrByWidth(label, w - 4);
        ctx.text(f, t, x + (w - f.width(t)) / 2, y + (h - 8) / 2, hover ? 0xFFFFFFFF : DARK_TEXT, false);
    }

    public static void text(GuiGraphicsExtractor ctx, String s, int x, int y, int color) {
        ctx.text(font(), s, x, y, color, false);
    }

    public static void centered(GuiGraphicsExtractor ctx, String s, int cx, int y, int color) {
        ctx.text(font(), s, cx - font().width(s) / 2, y, color, false);
    }

    public static int darker(int color) {
        int a = color & 0xFF000000;
        int r = (int) (((color >> 16) & 0xFF) * 0.75);
        int g = (int) (((color >> 8) & 0xFF) * 0.75);
        int b = (int) ((color & 0xFF) * 0.75);
        return a | (r << 16) | (g << 8) | b;
    }

    /** App-Symbol: farbiges Quadrat mit Zeichen. */
    public static void icon(GuiGraphicsExtractor ctx, AppInfo info, int x, int y, int size) {
        ctx.fill(x, y, x + size, y + size, info.color());
        ctx.fill(x, y + size - 3, x + size, y + size, darker(info.color()));
        border(ctx, x, y, size, size, darker(info.color()));
        Font f = font();
        ctx.text(f, info.glyph(), x + (size - f.width(info.glyph())) / 2, y + (size - 8) / 2, 0xFFFFFFFF, true);
    }

    /** Rechteck mit runden Ecken (Radius r). */
    public static void roundRect(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        ctx.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            ctx.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            ctx.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
    }

    /** Runder App-Knopf im Handy-Stil (mit leichtem Glanz). */
    public static void appIcon(GuiGraphicsExtractor ctx, AppInfo info, int x, int y, int size) {
        int r = Math.max(3, size / 4);
        roundRect(ctx, x, y + 1, size, size, r, 0x40000000);
        roundRect(ctx, x, y, size, size, r, info.color());
        roundRect(ctx, x + 1, y + 1, size - 2, size / 2 - 1, Math.max(2, r - 1), 0x22FFFFFF);
        Font f = font();
        ctx.text(f, info.glyph(), x + (size - f.width(info.glyph())) / 2, y + (size - 8) / 2, 0xFFFFFFFF, true);
    }

    /** Farbe mischen (t = 0..1). */
    public static int mix(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF, aa = (a >>> 24);
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF, ba = (b >>> 24);
        int r = (int) (ar + (br - ar) * t), g = (int) (ag + (bg - ag) * t), bl = (int) (ab + (bb - ab) * t);
        int al = (int) (aa + (ba - aa) * t);
        return (al << 24) | (r << 16) | (g << 8) | bl;
    }

    public static int lighter(int color, float t) {
        return mix(color, 0xFFFFFFFF | (color & 0xFF000000), t);
    }

    /** Kurzer, umgebrochener Text; gibt die benutzte Höhe zurück. */
    public static int wrapped(GuiGraphicsExtractor ctx, String s, int x, int y, int w, int color) {
        int yy = y;
        for (var line : font().split(net.minecraft.network.chat.Component.literal(s), Math.max(10, w))) {
            ctx.text(font(), line, x, yy, color, false);
            yy += 10;
        }
        return yy - y;
    }
}
