package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Memory: 16 Karten, 8 Paare finden. Weniger Züge sind besser. */
public class MemoryApp extends OsApp {

    private static final String[] SYMBOLS = {"★", "♥", "♦", "♣", "☀", "☂", "♫", "⚡"};
    private static final int[] COLORS = {0xFFF1C40F, 0xFFE74C3C, 0xFF3498DB, 0xFF27AE60, 0xFFF39C12, 0xFF9B59B6,
            0xFF1ABC9C, 0xFFE67E22};
    private final int[] cards = new int[16];
    private final boolean[] open = new boolean[16];
    private int first = -1;
    private int second = -1;
    private int hideTimer;
    private int moves;
    private int pairs;
    private int cell = 30;
    private int gx;
    private int gy = 14;

    @Override
    protected void onOpen() {
        reset();
    }

    private void reset() {
        List<Integer> l = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            l.add(i);
            l.add(i);
        }
        Collections.shuffle(l);
        for (int i = 0; i < 16; i++) {
            cards[i] = l.get(i);
            open[i] = false;
        }
        first = -1;
        second = -1;
        moves = 0;
        pairs = 0;
    }

    @Override
    public void tick() {
        if (hideTimer > 0 && --hideTimer == 0) {
            open[first] = false;
            open[second] = false;
            first = -1;
            second = -1;
        }
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + h, 0xFF1F3A5F);
        OsUi.text(ctx, "Züge: " + moves, x + 4, y + 3, 0xFFFFFFFF);
        String p = pairs + "/8";
        OsUi.text(ctx, p, x + w - 4 - OsUi.font().width(p), y + 3, 0xFFF4D03F);
        cell = Math.max(12, Math.min((w - 8) / 4, (h - 18) / 4));
        gx = (w - cell * 4) / 2;
        for (int i = 0; i < 16; i++) {
            int cx = x + gx + (i % 4) * cell;
            int cy = y + gy + (i / 4) * cell;
            boolean show = open[i];
            ctx.fill(cx + 1, cy + 1, cx + cell - 1, cy + cell - 1, show ? 0xFFF2F4F7 : 0xFF2E86C1);
            if (show) {
                OsUi.centered(ctx, SYMBOLS[cards[i]], cx + cell / 2, cy + cell / 2 - 4, COLORS[cards[i]]);
            } else if (OsUi.inside(mx, my, cx, cy, cell, cell)) {
                ctx.fill(cx + 1, cy + 1, cx + cell - 1, cy + cell - 1, 0x30FFFFFF);
            }
        }
        if (pairs == 8) {
            OsUi.centered(ctx, "Geschafft in " + moves + " Zügen! (Klick)", x + w / 2, y + h - 10, 0xFFF4D03F);
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        if (pairs == 8) {
            reset();
            return true;
        }
        if (hideTimer > 0 || x < gx || y < gy) {
            return true;
        }
        int c = (x - gx) / cell;
        int r = (y - gy) / cell;
        if (c > 3 || r > 3) {
            return true;
        }
        int i = r * 4 + c;
        if (open[i]) {
            return true;
        }
        open[i] = true;
        if (first < 0) {
            first = i;
        } else {
            second = i;
            moves++;
            if (cards[first] == cards[second]) {
                pairs++;
                first = -1;
                second = -1;
            } else {
                hideTimer = 15;
            }
        }
        return true;
    }
}
