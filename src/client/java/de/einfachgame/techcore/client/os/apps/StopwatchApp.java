package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Stoppuhr mit Rundenzeiten (echte Zeit). */
public class StopwatchApp extends OsApp {

    private long startedAt;
    private long elapsed;
    private boolean running;
    private final List<Long> laps = new ArrayList<>();

    private long now() {
        return running ? elapsed + System.currentTimeMillis() - startedAt : elapsed;
    }

    private static String fmt(long ms) {
        return String.format("%02d:%02d,%02d", ms / 60000, (ms / 1000) % 60, (ms / 10) % 100);
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + h, 0xFF263238);
        String t = fmt(now());
        ctx.pose().pushMatrix();
        ctx.pose().translate(x + w / 2f, y + 10);
        ctx.pose().scale(2f, 2f);
        OsUi.centered(ctx, t, 0, 0, 0xFFFFFFFF);
        ctx.pose().popMatrix();
        String[] b = {running ? "Stopp" : "Start", "Runde", "Reset"};
        int bw = (w - 16) / 3;
        for (int i = 0; i < 3; i++) {
            int bx = x + 4 + i * (bw + 4);
            OsUi.button(ctx, bx, y + 34, bw, 13, b[i], OsUi.inside(mx, my, bx, y + 34, bw, 13),
                    i == 0 ? (running ? 0xFFE53935 : 0xFF2ECC71) : os.accent());
        }
        int ly = y + 52;
        for (int i = laps.size() - 1; i >= 0 && ly < y + h - 9; i--) {
            OsUi.text(ctx, "Runde " + (i + 1), x + 8, ly, 0xFFB0BEC5);
            String lt = fmt(laps.get(i));
            OsUi.text(ctx, lt, x + w - 8 - OsUi.font().width(lt), ly, 0xFFFFFFFF);
            ly += 10;
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        int bw = (w - 16) / 3;
        if (y < 34 || y >= 47) {
            return true;
        }
        int i = (x - 4) / (bw + 4);
        if (i == 0) {
            if (running) {
                elapsed = now();
                running = false;
            } else {
                startedAt = System.currentTimeMillis();
                running = true;
            }
        } else if (i == 1 && running) {
            laps.add(now());
        } else if (i == 2) {
            running = false;
            elapsed = 0;
            laps.clear();
        }
        return true;
    }
}
