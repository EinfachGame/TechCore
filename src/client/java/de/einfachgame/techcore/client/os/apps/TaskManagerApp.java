package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import de.einfachgame.techcore.client.os.OsWindow;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Task-Manager: offene Programme (beenden) und Leistung (Energie, Laufzeit, Speicher). */
public class TaskManagerApp extends OsApp {

    private final int[] history = new int[60];
    private int ticks;

    public static String time(long seconds) {
        return String.format("%d:%02d:%02d", seconds / 3600, (seconds / 60) % 60, seconds % 60);
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        OsUi.text(ctx, "Programme", x + 4, y + 3, 0xFF5A6675);
        List<OsWindow> wins = os.windows();
        int ly = y + 14;
        for (OsWindow win : wins) {
            OsUi.icon(ctx, win.info(), x + 4, ly, 10);
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(win.title(), w - 90), x + 17, ly + 1, OsUi.DARK_TEXT);
            String st = win.minimized() ? "minimiert" : "läuft";
            OsUi.text(ctx, st, x + w - 96, ly + 1, OsUi.SUBTLE);
            OsUi.button(ctx, x + w - 46, ly, 42, 11, "Beenden", OsUi.inside(mx, my, x + w - 46, ly, 42, 11), 0xFFE53935);
            ly += 13;
            if (ly > y + h - 52) {
                break;
            }
        }
        // Leistung
        int py = y + h - 48;
        ctx.fill(x, py - 2, x + w, py - 1, 0xFFC5CDD6);
        OsUi.text(ctx, "Energie: " + os.state().energy() + "  (−100/s)", x + 4, py, OsUi.DARK_TEXT);
        OsUi.text(ctx, "Laufzeit: " + time(os.uptimeSeconds()), x + 4, py + 10, OsUi.DARK_TEXT);
        OsUi.text(ctx, "Speicher: " + Math.round(os.usedSpace() * 100) + "%", x + 4, py + 20, OsUi.DARK_TEXT);
        // kleiner Energie-Verlauf
        int gx = x + w - 66;
        int gw = 60;
        int gh = 34;
        ctx.fill(gx, py, gx + gw, py + gh, 0xFF1B2330);
        int max = 1;
        for (int v : history) {
            max = Math.max(max, v);
        }
        for (int i = 0; i < history.length; i++) {
            int bh = history[i] * (gh - 2) / max;
            ctx.fill(gx + i, py + gh - 1 - bh, gx + i + 1, py + gh - 1, os.accent());
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        int ly = 14;
        for (OsWindow win : new ArrayList<>(os.windows())) {
            if (OsUi.inside(x, y, w - 46, ly, 42, 11)) {
                os.close(win);
                return true;
            }
            ly += 13;
        }
        return true;
    }

    @Override
    public void tick() {
        if (++ticks % 20 == 0) {
            System.arraycopy(history, 1, history, 0, history.length - 1);
            history[history.length - 1] = os.state().energy();
        }
    }
}
