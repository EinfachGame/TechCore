package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.TechCore;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/**
 * Gemeinsame Zeichenhilfen für alle Oberflächen: Hintergrund aus Bilddatei (drei Farbthemen), Plätze,
 * Balken und Statuslampe. Die Bilder liegen in assets/techcore/textures/gui/ und sind 64x64 groß
 * (Aufbau siehe Kommentar in drawPanel).
 */
final class GuiHelper {

    /** Farbthemen der Oberflächen: Strom = blau, Mechanik = bronze, Bewegung = grün. */
    enum Theme {
        ELECTRIC("panel_electric", 0xFF37C8FF, 0xFF1E5676, 0xFF102C3E),
        MECHANICAL("panel_mechanical", 0xFFFFA83A, 0xFF704818, 0xFF3E280E),
        MOVER("panel_mover", 0xFF5CE08A, 0xFF1E5E3C, 0xFF103622);

        final Identifier texture;
        final int accent;
        final int headerTop;
        final int headerBottom;

        Theme(String file, int accent, int headerTop, int headerBottom) {
            this.texture = Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "textures/gui/" + file + ".png");
            this.accent = accent;
            this.headerTop = headerTop;
            this.headerBottom = headerBottom;
        }
    }

    /** Was ein leerer Platz bedeutet. Wird als kleines Symbol in den leeren Platz gezeichnet. */
    enum Hint { INPUT, OUTPUT, FUEL, FILTER, MATCH, REST }

    // Texte (helle Schrift auf dunklem Grund)
    static final int COLOR_TITLE = 0xFFFFFFFF;
    static final int COLOR_TEXT = 0xFFDCE6F2;
    static final int COLOR_SUBTLE = 0xFF8E9BAD;

    // Zustandsfarben
    static final int COLOR_GREEN = 0xFF4CE070;
    static final int COLOR_ORANGE = 0xFFFFB13B;
    static final int COLOR_RED = 0xFFFF5A5A;
    static final int COLOR_GRAY = 0xFF9AA6B4;

    private static final int COLOR_DARKEST = 0xFF05070A;
    private static final int COLOR_TROUGH = 0xFF161B22;
    private static final int COLOR_LIGHT_EDGE = 0xFF4A586C;

    private static final int TEX = 64;

    private GuiHelper() {
    }

    /**
     * Zeichnet den Hintergrund einer Oberfläche: Füllung (32x32-Kacheln), Rahmen mit Ecken, Kopfleiste.
     *
     * Aufbau der Bilddatei (64x64): Füllung bei (32,0) mit 32x32; Ecken je 8x8 bei (0,0) links oben,
     * (8,0) rechts oben, (16,0) links unten, (24,0) rechts unten; Ränder je 8x8 bei (0,8) oben, (8,8) unten,
     * (16,8) links, (24,8) rechts. Die Ränder sind 5 Pixel dick, der Rest der Felder ist durchsichtig.
     */
    static void drawPanel(GuiGraphicsExtractor context, int left, int top, int width, int height, Theme theme) {
        Identifier tex = theme.texture;
        int right = left + width;
        int bottom = top + height;

        // Füllung
        for (int yy = top; yy < bottom; yy += 32) {
            int th = Math.min(32, bottom - yy);
            for (int xx = left; xx < right; xx += 32) {
                int tw = Math.min(32, right - xx);
                context.blit(RenderPipelines.GUI_TEXTURED, tex, xx, yy, 32f, 0f, tw, th, TEX, TEX);
            }
        }

        // sanfter Verlauf: oben etwas heller, unten dunkler
        int mid = top + height / 2;
        context.fillGradient(left + 5, top + 5, right - 5, mid, 0x16FFFFFF, 0x00FFFFFF);
        context.fillGradient(left + 5, mid, right - 5, bottom - 5, 0x00000000, 0x3C000000);

        // Ränder
        for (int xx = left + 8; xx < right - 8; xx += 8) {
            int tw = Math.min(8, right - 8 - xx);
            context.blit(RenderPipelines.GUI_TEXTURED, tex, xx, top, 0f, 8f, tw, 8, TEX, TEX);
            context.blit(RenderPipelines.GUI_TEXTURED, tex, xx, bottom - 8, 8f, 8f, tw, 8, TEX, TEX);
        }
        for (int yy = top + 8; yy < bottom - 8; yy += 8) {
            int th = Math.min(8, bottom - 8 - yy);
            context.blit(RenderPipelines.GUI_TEXTURED, tex, left, yy, 16f, 8f, 8, th, TEX, TEX);
            context.blit(RenderPipelines.GUI_TEXTURED, tex, right - 8, yy, 24f, 8f, 8, th, TEX, TEX);
        }

        // Ecken
        context.blit(RenderPipelines.GUI_TEXTURED, tex, left, top, 0f, 0f, 8, 8, TEX, TEX);
        context.blit(RenderPipelines.GUI_TEXTURED, tex, right - 8, top, 8f, 0f, 8, 8, TEX, TEX);
        context.blit(RenderPipelines.GUI_TEXTURED, tex, left, bottom - 8, 16f, 0f, 8, 8, TEX, TEX);
        context.blit(RenderPipelines.GUI_TEXTURED, tex, right - 8, bottom - 8, 24f, 0f, 8, 8, TEX, TEX);

        // Kopfleiste für den Titel, mit leuchtender Linie darunter
        int x0 = left + 5;
        int x1 = right - 5;
        context.fillGradient(x0, top + 5, x1, top + 15, theme.headerTop, theme.headerBottom);
        context.fill(x0, top + 15, x1, top + 16, theme.accent);
        context.fill(x0, top + 16, x1, top + 17, (theme.accent & 0x00FFFFFF) | 0x46000000);
    }

    /** Vertiefte Plätze für alle Plätze des Screen-Handlers, dahinter eine dunkle Fläche für das Spielerinventar. */
    static void drawSlots(GuiGraphicsExtractor context, AbstractContainerMenu handler, int left, int top) {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (Slot slot : handler.slots) {
            if (slot.container instanceof Inventory) {
                minX = Math.min(minX, slot.x);
                minY = Math.min(minY, slot.y);
                maxX = Math.max(maxX, slot.x);
                maxY = Math.max(maxY, slot.y);
            }
        }
        if (minX != Integer.MAX_VALUE) {
            int x0 = left + minX - 3;
            int y0 = top + minY - 3;
            int x1 = left + maxX + 19;
            int y1 = top + maxY + 19;
            context.fill(x0, y0, x1, y1, 0xFF0E1217);
            context.fill(x0, y0, x1, y0 + 1, COLOR_DARKEST);
        }

        for (Slot slot : handler.slots) {
            int sx = left + slot.x;
            int sy = top + slot.y;
            context.fill(sx - 1, sy - 1, sx + 17, sy + 17, COLOR_LIGHT_EDGE);   // helle Kante unten und rechts
            context.fill(sx - 1, sy - 1, sx + 16, sy + 16, COLOR_DARKEST);       // dunkle Kante oben und links
            context.fillGradient(sx, sy, sx + 16, sy + 16, 0xFF1F252E, 0xFF161B22);
        }
    }

    /**
     * Zeichnet in jeden leeren Maschinenplatz ein Symbol. Die Symbole werden der Reihe nach auf die Plätze verteilt,
     * die nicht zum Spielerinventar gehören. Gibt es mehr Plätze als Symbole, gilt das letzte Symbol weiter.
     */
    static void drawHints(GuiGraphicsExtractor context, AbstractContainerMenu handler, int left, int top, Hint... hints) {
        int index = 0;
        for (Slot slot : handler.slots) {
            if (slot.container instanceof Inventory) {
                continue;
            }
            Hint hint = hints[Math.min(index, hints.length - 1)];
            index++;
            drawHint(context, slot, left, top, hint);
        }
    }

    private static void drawHint(GuiGraphicsExtractor context, Slot slot, int left, int top, Hint hint) {
        if (slot.hasItem()) {
            return;
        }
        int x = left + slot.x;
        int y = top + slot.y;
        switch (hint) {
            case INPUT -> {
                // Pfeil nach unten (blau): hier hinein
                int c = 0xB04A90E2;
                context.fill(x + 6, y + 2, x + 10, y + 7, c);
                context.fill(x + 3, y + 7, x + 13, y + 8, c);
                context.fill(x + 4, y + 8, x + 12, y + 9, c);
                context.fill(x + 5, y + 9, x + 11, y + 10, c);
                context.fill(x + 6, y + 10, x + 10, y + 11, c);
                context.fill(x + 7, y + 11, x + 9, y + 12, c);
            }
            case OUTPUT -> {
                // Pfeil nach oben (orange): hier kommt etwas heraus
                int c = 0xB0FFA030;
                context.fill(x + 7, y + 2, x + 9, y + 3, c);
                context.fill(x + 6, y + 3, x + 10, y + 4, c);
                context.fill(x + 5, y + 4, x + 11, y + 5, c);
                context.fill(x + 4, y + 5, x + 12, y + 6, c);
                context.fill(x + 3, y + 6, x + 13, y + 7, c);
                context.fill(x + 6, y + 7, x + 10, y + 13, c);
            }
            case FUEL -> {
                // Flamme
                int c = 0xB0FF8A1E;
                context.fill(x + 7, y + 2, x + 9, y + 3, c);
                context.fill(x + 7, y + 3, x + 10, y + 4, c);
                context.fill(x + 6, y + 4, x + 10, y + 5, c);
                context.fill(x + 5, y + 5, x + 11, y + 7, c);
                context.fill(x + 4, y + 7, x + 12, y + 10, c);
                context.fill(x + 5, y + 10, x + 11, y + 11, c);
                context.fill(x + 6, y + 11, x + 10, y + 12, c);
                int inner = 0xC0FFDD55;
                context.fill(x + 7, y + 8, x + 9, y + 9, inner);
                context.fill(x + 6, y + 9, x + 10, y + 11, inner);
            }
            case FILTER -> {
                // Trichter
                int c = 0xB0C792FF;
                context.fill(x + 3, y + 3, x + 13, y + 4, c);
                context.fill(x + 4, y + 4, x + 12, y + 5, c);
                context.fill(x + 5, y + 5, x + 11, y + 6, c);
                context.fill(x + 6, y + 6, x + 10, y + 7, c);
                context.fill(x + 7, y + 7, x + 9, y + 12, c);
            }
            case MATCH -> {
                // Haken (grün): passt
                int c = 0xB04CE070;
                int[][] dots = {{3, 8}, {4, 9}, {5, 10}, {6, 9}, {7, 8}, {8, 7}, {9, 6}, {10, 5}, {11, 4}};
                for (int[] d : dots) {
                    context.fill(x + d[0], y + d[1], x + d[0] + 2, y + d[1] + 2, c);
                }
            }
            case REST -> {
                // Kreuz (grau): passt nicht
                int c = 0xB09AA6B4;
                for (int i = 0; i < 8; i++) {
                    context.fill(x + 4 + i, y + 4 + i, x + 6 + i, y + 6 + i, c);
                    context.fill(x + 10 - i, y + 4 + i, x + 12 - i, y + 6 + i, c);
                }
            }
        }
    }

    /** Ein Balken, der zu "value / max" gefüllt ist, mit Skalenstrichen alle zehn Prozent. */
    static void drawBar(GuiGraphicsExtractor context, int x, int y, int width, int height,
                        int value, int max, int color) {
        context.fill(x, y, x + width, y + height, COLOR_DARKEST);
        context.fill(x + 1, y + 1, x + width - 1, y + height - 1, COLOR_TROUGH);
        if (max > 0 && value > 0) {
            int filled = (int) ((long) (width - 2) * Math.min(value, max) / max);
            context.fillGradient(x + 1, y + 1, x + 1 + filled, y + height - 1,
                    mix(color, 0xFFFFFFFF, 0.30f), mix(color, 0xFF000000, 0.25f));
        }
        for (int i = 1; i < 10; i++) {
            int tx = x + 1 + (width - 2) * i / 10;
            context.fill(tx, y + 1, tx + 1, y + height - 1, 0x5A000000);
        }
    }

    /** Große Statusanzeige: leuchtende Lampe und Text in derselben Farbe. */
    static void drawStatus(GuiGraphicsExtractor context, Font textRenderer, int x, int y,
                           Component text, int color) {
        context.fill(x, y - 2, x + 12, y + 10, COLOR_DARKEST);
        context.fill(x + 1, y - 1, x + 11, y + 9, mix(color, 0xFF000000, 0.55f));
        context.fillGradient(x + 2, y, x + 10, y + 8, mix(color, 0xFFFFFFFF, 0.35f), color);
        context.fill(x + 3, y + 1, x + 5, y + 2, 0xB0FFFFFF);
        context.text(textRenderer, text, x + 17, y, color, false);
    }

    /** Mischt zwei Farben: t = 0 ergibt a, t = 1 ergibt b. */
    private static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int g = Math.round(((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bl = Math.round((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }
}
