package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;

/** 2048: Zahlen mit den Pfeiltasten schieben, gleiche Zahlen verschmelzen. */
public class GameApp2048 extends OsApp {

    private final int[][] grid = new int[4][4];
    private final Random random = new Random();
    private int score;
    private boolean over;

    @Override
    protected void onOpen() {
        reset();
    }

    private void reset() {
        for (int[] row : grid) {
            java.util.Arrays.fill(row, 0);
        }
        score = 0;
        over = false;
        spawn();
        spawn();
    }

    private void spawn() {
        int free = 0;
        for (int[] row : grid) {
            for (int v : row) {
                free += v == 0 ? 1 : 0;
            }
        }
        if (free == 0) {
            return;
        }
        int n = random.nextInt(free);
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                if (grid[y][x] == 0 && n-- == 0) {
                    grid[y][x] = random.nextInt(10) == 0 ? 4 : 2;
                }
            }
        }
    }

    /** Schiebt eine Zeile nach links. */
    private boolean slide(int[] line) {
        int[] out = new int[4];
        int p = 0;
        boolean merged = false;
        for (int v : line) {
            if (v == 0) {
                continue;
            }
            if (p > 0 && out[p - 1] == v && !merged) {
                out[p - 1] *= 2;
                score += out[p - 1];
                merged = true;
            } else {
                out[p++] = v;
                merged = false;
            }
        }
        boolean changed = !java.util.Arrays.equals(line, out);
        System.arraycopy(out, 0, line, 0, 4);
        return changed;
    }

    private void move(int dir) {
        boolean changed = false;
        for (int i = 0; i < 4; i++) {
            int[] line = new int[4];
            for (int j = 0; j < 4; j++) {
                line[j] = get(dir, i, j);
            }
            if (slide(line)) {
                changed = true;
            }
            for (int j = 0; j < 4; j++) {
                set(dir, i, j, line[j]);
            }
        }
        if (changed) {
            spawn();
            if (score > os.storage().highscore2048) {
                os.storage().highscore2048 = score;
                os.save();
            }
        }
        over = !canMove();
    }

    // dir 0 = links, 1 = rechts, 2 = hoch, 3 = runter
    private int get(int dir, int i, int j) {
        return switch (dir) {
            case 0 -> grid[i][j];
            case 1 -> grid[i][3 - j];
            case 2 -> grid[j][i];
            default -> grid[3 - j][i];
        };
    }

    private void set(int dir, int i, int j, int v) {
        switch (dir) {
            case 0 -> grid[i][j] = v;
            case 1 -> grid[i][3 - j] = v;
            case 2 -> grid[j][i] = v;
            default -> grid[3 - j][i] = v;
        }
    }

    private boolean canMove() {
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                if (grid[y][x] == 0 || (x < 3 && grid[y][x] == grid[y][x + 1]) || (y < 3 && grid[y][x] == grid[y + 1][x])) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int tileColor(int v) {
        return switch (v) {
            case 2 -> 0xFFEEE4DA;
            case 4 -> 0xFFEDE0C8;
            case 8 -> 0xFFF2B179;
            case 16 -> 0xFFF59563;
            case 32 -> 0xFFF67C5F;
            case 64 -> 0xFFF65E3B;
            case 128 -> 0xFFEDCF72;
            case 256 -> 0xFFEDCC61;
            case 512 -> 0xFFEDC850;
            case 1024 -> 0xFFEDC53F;
            default -> 0xFFEDC22E;
        };
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + h, 0xFFFAF8EF);
        OsUi.text(ctx, "Punkte: " + score, x + 4, y + 3, 0xFF776E65);
        String best = "Rekord: " + os.storage().highscore2048;
        OsUi.text(ctx, best, x + w - 4 - OsUi.font().width(best), y + 3, 0xFF776E65);
        int size = Math.min(w - 8, h - 30);
        int cell = (size - 5 * 3) / 4;
        int gx = x + (w - (cell * 4 + 15)) / 2;
        int gy = y + 14;
        ctx.fill(gx, gy, gx + cell * 4 + 15, gy + cell * 4 + 15, 0xFFBBADA0);
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 4; c++) {
                int px = gx + 3 + c * (cell + 3);
                int py = gy + 3 + r * (cell + 3);
                int v = grid[r][c];
                ctx.fill(px, py, px + cell, py + cell, v == 0 ? 0xFFCDC1B4 : tileColor(v));
                if (v != 0) {
                    OsUi.centered(ctx, String.valueOf(v), px + cell / 2, py + (cell - 8) / 2,
                            v <= 4 ? 0xFF776E65 : 0xFFFFFFFF);
                }
            }
        }
        OsUi.button(ctx, x + w / 2 - 25, y + h - 13, 50, 12, "Neues Spiel",
                OsUi.inside(mx, my, x + w / 2 - 25, y + h - 13, 50, 12), os.accent());
        if (over) {
            ctx.fill(gx, gy + cell * 2 - 6, gx + cell * 4 + 15, gy + cell * 2 + 14, 0xC0FFFFFF);
            OsUi.centered(ctx, "Keine Züge mehr!", gx + (cell * 4 + 15) / 2, gy + cell * 2, 0xFF776E65);
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        int h = window.contentHeight();
        if (OsUi.inside(x, y, w / 2 - 25, h - 13, 50, 12)) {
            reset();
        }
        return true;
    }

    @Override
    public boolean key(KeyEvent input) {
        int k = input.key();
        int dir = switch (k) {
            case InputConstants.KEY_LEFT, InputConstants.KEY_A -> 0;
            case InputConstants.KEY_RIGHT, InputConstants.KEY_D -> 1;
            case InputConstants.KEY_UP, InputConstants.KEY_W -> 2;
            case InputConstants.KEY_DOWN, InputConstants.KEY_S -> 3;
            default -> -1;
        };
        if (dir < 0) {
            return false;
        }
        if (!over) {
            move(dir);
        }
        return true;
    }
}
