package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Kalender der Spielwelt: ein Monat hat 4 Wochen à 7 Spieltage. Heute ist markiert, Vollmond-Tage haben einen
 * Punkt. Mit den Pfeilen blättert man.
 */
public class CalendarApp extends OsApp {

    private static final String[] DAYS = {"Mo", "Di", "Mi", "Do", "Fr", "Sa", "So"};
    private int monthOffset;

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + h, 0xFFFFFFFF);
        var world = Minecraft.getInstance().level;
        long today = world == null ? 0 : world.getOverworldClockTime() / 24000;
        long month = today / 28 + monthOffset;
        ctx.fill(x, y, x + w, y + 16, 0xFFC0392B);
        OsUi.button(ctx, x + 2, y + 2, 12, 12, "<", OsUi.inside(mx, my, x + 2, y + 2, 12, 12), 0xFF8E2A1F);
        OsUi.button(ctx, x + w - 14, y + 2, 12, 12, ">", OsUi.inside(mx, my, x + w - 14, y + 2, 12, 12), 0xFF8E2A1F);
        OsUi.centered(ctx, "Monat " + (month + 1) + (monthOffset == 0 ? " (jetzt)" : ""), x + w / 2, y + 4, 0xFFFFFFFF);
        int cw = (w - 4) / 7;
        int ch = Math.max(10, (h - 41) / 4);
        for (int d = 0; d < 7; d++) {
            OsUi.centered(ctx, DAYS[d], x + 2 + d * cw + cw / 2, y + 19, 0xFF7F8C8D);
        }
        for (int i = 0; i < 28; i++) {
            long day = month * 28 + i;
            int cx = x + 2 + (i % 7) * cw;
            int cy = y + 29 + (i / 7) * ch;
            if (day == today) {
                ctx.fill(cx + 1, cy, cx + cw - 1, cy + ch - 1, 0xFFC0392B);
            } else if (OsUi.inside(mx, my, cx, cy, cw, ch)) {
                ctx.fill(cx + 1, cy, cx + cw - 1, cy + ch - 1, 0xFFF2D7D5);
            }
            OsUi.centered(ctx, String.valueOf(day + 1), cx + cw / 2, cy + 2, day == today ? 0xFFFFFFFF
                    : day < today ? 0xFFB0B0B0 : OsUi.DARK_TEXT);
            if (day % 8 == 0) {
                ctx.fill(cx + cw / 2 - 1, cy + ch - 4, cx + cw / 2 + 1, cy + ch - 2, 0xFFF4D03F);
            }
        }
        if (OsUi.inside(mx, my, x, y + 29, w, ch * 4)) {
            int i = ((my - y - 29) / ch) * 7 + (mx - x - 2) / cw;
            if (i >= 0 && i < 28) {
                long day = month * 28 + i;
                String tip = "Tag " + (day + 1) + ": " + WeatherApp.MOON[(int) (day % 8)];
                OsUi.text(ctx, OsUi.font().plainSubstrByWidth(tip, w - 6), x + 3, y + h - 9, 0xFF5A6675);
            }
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        if (y < 16) {
            if (x < 16) {
                monthOffset--;
            } else if (x > w - 16) {
                monthOffset++;
            }
        }
        return true;
    }
}
