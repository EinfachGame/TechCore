package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Minesweeper 9x9 mit 10 Minen. Linksklick = aufdecken, Rechtsklick = Fahne. */
public class MinesweeperApp extends OsApp {

    private static final int N = 9;
    private static final int MINES = 10;
    private static final int[] NUM_COLORS = {0, 0xFF1E88E5, 0xFF2E7D32, 0xFFE53935, 0xFF283593, 0xFF8D1D1D,
            0xFF00838F, 0xFF000000, 0xFF616161};
    private final boolean[] mine = new boolean[N * N];
    private final boolean[] open = new boolean[N * N];
    private final boolean[] flag = new boolean[N * N];
    private boolean started;
    private boolean lost;
    private boolean won;
    private int ticks;
    private int cell = 16;
    private int gx;
    private int gy = 16;

    private void reset() {
        java.util.Arrays.fill(mine, false);
        java.util.Arrays.fill(open, false);
        java.util.Arrays.fill(flag, false);
        started = false;
        lost = false;
        won = false;
        ticks = 0;
    }

    private void placeMines(int safe) {
        Random r = new Random();
        int placed = 0;
        while (placed < MINES) {
            int i = r.nextInt(N * N);
            if (!mine[i] && i != safe) {
                mine[i] = true;
                placed++;
            }
        }
        started = true;
    }

    private int count(int i) {
        int cx = i % N;
        int cy = i / N;
        int c = 0;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int x = cx + dx;
                int y = cy + dy;
                if (x >= 0 && y >= 0 && x < N && y < N && mine[y * N + x]) {
                    c++;
                }
            }
        }
        return c;
    }

    private void reveal(int i) {
        if (open[i] || flag[i]) {
            return;
        }
        open[i] = true;
        if (mine[i]) {
            lost = true;
            return;
        }
        if (count(i) == 0) {
            int cx = i % N;
            int cy = i / N;
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int x = cx + dx;
                    int y = cy + dy;
                    if (x >= 0 && y >= 0 && x < N && y < N) {
                        reveal(y * N + x);
                    }
                }
            }
        }
    }

    @Override
    public void tick() {
        if (started && !lost && !won) {
            ticks++;
        }
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + h, 0xFFC5CDD6);
        int flags = 0;
        for (boolean f : flag) {
            flags += f ? 1 : 0;
        }
        OsUi.text(ctx, "✹ " + (MINES - flags), x + 4, y + 4, 0xFFE53935);
        String t = "◷ " + ticks / 20;
        OsUi.text(ctx, t, x + w - 4 - OsUi.font().width(t), y + 4, OsUi.DARK_TEXT);
        String face = lost ? "X(" : won ? "B)" : ":)";
        OsUi.button(ctx, x + w / 2 - 10, y + 1, 20, 13, face, OsUi.inside(mx, my, x + w / 2 - 10, y + 1, 20, 13), 0xFFF4D03F);
        cell = Math.max(8, Math.min((w - 4) / N, (h - 18) / N));
        gx = (w - cell * N) / 2;
        for (int i = 0; i < N * N; i++) {
            int px = x + gx + (i % N) * cell;
            int py = y + gy + (i / N) * cell;
            if (open[i] || (lost && mine[i])) {
                ctx.fill(px, py, px + cell, py + cell, mine[i] ? 0xFFE57373 : 0xFFE9EDF2);
                OsUi.border(ctx, px, py, cell, cell, 0xFFB0BAC5);
                if (mine[i]) {
                    OsUi.centered(ctx, "✹", px + cell / 2, py + (cell - 8) / 2, 0xFF000000);
                } else {
                    int c = count(i);
                    if (c > 0) {
                        OsUi.centered(ctx, String.valueOf(c), px + cell / 2 + 1, py + (cell - 8) / 2, NUM_COLORS[c]);
                    }
                }
            } else {
                boolean hover = OsUi.inside(mx, my, px, py, cell, cell);
                ctx.fill(px, py, px + cell, py + cell, hover ? 0xFF9FB3C8 : 0xFF8FA3B8);
                ctx.fill(px, py, px + cell, py + 1, 0xFFDDE5EE);
                ctx.fill(px, py, px + 1, py + cell, 0xFFDDE5EE);
                ctx.fill(px, py + cell - 1, px + cell, py + cell, 0xFF5A6675);
                ctx.fill(px + cell - 1, py, px + cell, py + cell, 0xFF5A6675);
                if (flag[i]) {
                    OsUi.centered(ctx, "⚑", px + cell / 2, py + (cell - 8) / 2, 0xFFE53935);
                }
            }
        }
        if (won) {
            OsUi.centered(ctx, "Gewonnen! " + ticks / 20 + " s", x + w / 2, y + h - 10, 0xFF2E7D32);
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        if (y < 15) {
            if (x >= w / 2 - 10 && x < w / 2 + 10) {
                reset();
            }
            return true;
        }
        if (lost || won || x < gx || y < gy) {
            return true;
        }
        int cx = (x - gx) / cell;
        int cy = (y - gy) / cell;
        if (cx >= N || cy >= N) {
            return true;
        }
        int i = cy * N + cx;
        if (button == 1) {
            if (!open[i]) {
                flag[i] = !flag[i];
            }
            return true;
        }
        if (!started) {
            placeMines(i);
        }
        reveal(i);
        if (!lost) {
            int closed = 0;
            for (boolean o : open) {
                closed += o ? 0 : 1;
            }
            won = closed == MINES;
        }
        return true;
    }
}
