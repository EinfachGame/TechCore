package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import java.util.Random;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;

/**
 * Blöcke: Fallende Formen stapeln, volle Reihen verschwinden. Pfeile links/rechts = schieben, hoch = drehen,
 * runter = schneller, Leertaste = ganz runter.
 */
public class BlocksApp extends OsApp {

    private static final int W = 10;
    private static final int H = 18;
    private static final int[][][] SHAPES = {
            {{0, 0}, {1, 0}, {2, 0}, {3, 0}}, {{0, 0}, {1, 0}, {0, 1}, {1, 1}}, {{1, 0}, {0, 1}, {1, 1}, {2, 1}},
            {{0, 0}, {0, 1}, {1, 1}, {2, 1}}, {{2, 0}, {0, 1}, {1, 1}, {2, 1}}, {{1, 0}, {2, 0}, {0, 1}, {1, 1}},
            {{0, 0}, {1, 0}, {1, 1}, {2, 1}}};
    private static final int[] COLORS = {0xFF00BCD4, 0xFFF1C40F, 0xFF9B59B6, 0xFF3498DB, 0xFFE67E22, 0xFF2ECC71,
            0xFFE74C3C};
    private final int[][] grid = new int[H][W];
    private final Random random = new Random();
    private int[][] cur;
    private int curColor;
    private int px;
    private int py;
    private int timer;
    private int score;
    private int lines;
    private boolean over = true;

    private void reset() {
        for (int[] row : grid) {
            java.util.Arrays.fill(row, 0);
        }
        score = 0;
        lines = 0;
        over = false;
        spawn();
    }

    private void spawn() {
        int k = random.nextInt(SHAPES.length);
        cur = new int[4][2];
        for (int i = 0; i < 4; i++) {
            cur[i] = SHAPES[k][i].clone();
        }
        curColor = k + 1;
        px = 3;
        py = 0;
        if (!fits(cur, px, py)) {
            over = true;
        }
    }

    private boolean fits(int[][] s, int ox, int oy) {
        for (int[] c : s) {
            int x = c[0] + ox;
            int y = c[1] + oy;
            if (x < 0 || x >= W || y >= H || (y >= 0 && grid[y][x] != 0)) {
                return false;
            }
        }
        return true;
    }

    private void lock() {
        for (int[] c : cur) {
            if (c[1] + py >= 0) {
                grid[c[1] + py][c[0] + px] = curColor;
            }
        }
        int cleared = 0;
        for (int y = H - 1; y >= 0; y--) {
            boolean full = true;
            for (int x = 0; x < W; x++) {
                full &= grid[y][x] != 0;
            }
            if (full) {
                cleared++;
                for (int yy = y; yy > 0; yy--) {
                    grid[yy] = grid[yy - 1].clone();
                }
                grid[0] = new int[W];
                y++;
            }
        }
        lines += cleared;
        score += new int[]{0, 100, 300, 500, 800}[cleared];
        spawn();
    }

    @Override
    public void tick() {
        if (over || !os.isFocused(window)) {
            return;
        }
        int speed = Math.max(3, 14 - lines / 5);
        if (++timer >= speed) {
            timer = 0;
            if (fits(cur, px, py + 1)) {
                py++;
            } else {
                lock();
            }
        }
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + h, 0xFF17202A);
        int cell = Math.max(4, Math.min((w - 60) / W, (h - 4) / H));
        int gx = x + 4;
        int gy = y + 2;
        ctx.fill(gx - 1, gy - 1, gx + W * cell + 1, gy + H * cell + 1, 0xFF566573);
        ctx.fill(gx, gy, gx + W * cell, gy + H * cell, 0xFF0B0F14);
        for (int r = 0; r < H; r++) {
            for (int c = 0; c < W; c++) {
                if (grid[r][c] != 0) {
                    ctx.fill(gx + c * cell, gy + r * cell, gx + c * cell + cell - 1, gy + r * cell + cell - 1,
                            COLORS[grid[r][c] - 1]);
                }
            }
        }
        if (!over && cur != null) {
            for (int[] c : cur) {
                int cx = gx + (c[0] + px) * cell;
                int cy = gy + (c[1] + py) * cell;
                if (c[1] + py >= 0) {
                    ctx.fill(cx, cy, cx + cell - 1, cy + cell - 1, COLORS[curColor - 1]);
                }
            }
        }
        int sx = gx + W * cell + 8;
        OsUi.text(ctx, "Punkte", sx, y + 6, 0xFF9AA6B4);
        OsUi.text(ctx, String.valueOf(score), sx, y + 16, 0xFFFFFFFF);
        OsUi.text(ctx, "Reihen", sx, y + 32, 0xFF9AA6B4);
        OsUi.text(ctx, String.valueOf(lines), sx, y + 42, 0xFFFFFFFF);
        if (over) {
            OsUi.text(ctx, score > 0 ? "Ende!" : "Blöcke", sx, y + 62, 0xFFF4D03F);
            OsUi.text(ctx, "Klick", sx, y + 74, 0xFFB0BEC5);
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        if (over) {
            reset();
        }
        return true;
    }

    @Override
    public boolean key(KeyEvent input) {
        if (over) {
            return false;
        }
        int k = input.key();
        if (k == InputConstants.KEY_LEFT && fits(cur, px - 1, py)) {
            px--;
        } else if (k == InputConstants.KEY_RIGHT && fits(cur, px + 1, py)) {
            px++;
        } else if (k == InputConstants.KEY_DOWN) {
            if (fits(cur, px, py + 1)) {
                py++;
                score++;
            }
        } else if (k == InputConstants.KEY_UP) {
            int[][] r = new int[4][2];
            for (int i = 0; i < 4; i++) {
                r[i][0] = 2 - cur[i][1];
                r[i][1] = cur[i][0];
            }
            for (int kick : new int[]{0, -1, 1, -2, 2}) {
                if (fits(r, px + kick, py)) {
                    cur = r;
                    px += kick;
                    break;
                }
            }
        } else if (k == InputConstants.KEY_SPACE) {
            while (fits(cur, px, py + 1)) {
                py++;
                score += 2;
            }
            lock();
        } else {
            return false;
        }
        return true;
    }
}
