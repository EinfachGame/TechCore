package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/** Sudoku: Feld anklicken, Zahl tippen oder unten wählen. Fehler werden rot. Drei Schwierigkeiten. */
public class SudokuApp extends OsApp {

    private final Random random = new Random();
    private final int[] solution = new int[81];
    private final int[] grid = new int[81];
    private final boolean[] fixed = new boolean[81];
    private int sel = -1;
    private int level = 1;
    private boolean won;
    private long started;

    @Override
    protected void onOpen() {
        newGame();
    }

    private void newGame() {
        java.util.Arrays.fill(solution, 0);
        fill(0);
        System.arraycopy(solution, 0, grid, 0, 81);
        List<Integer> cells = new ArrayList<>();
        for (int i = 0; i < 81; i++) {
            cells.add(i);
        }
        Collections.shuffle(cells, random);
        int remove = new int[]{34, 44, 52}[level];
        for (int i = 0; i < remove; i++) {
            grid[cells.get(i)] = 0;
        }
        for (int i = 0; i < 81; i++) {
            fixed[i] = grid[i] != 0;
        }
        sel = -1;
        won = false;
        started = System.currentTimeMillis();
    }

    private boolean ok(int[] g, int i, int v) {
        int r = i / 9;
        int c = i % 9;
        for (int k = 0; k < 9; k++) {
            if ((g[r * 9 + k] == v && r * 9 + k != i) || (g[k * 9 + c] == v && k * 9 + c != i)) {
                return false;
            }
        }
        int br = r / 3 * 3;
        int bc = c / 3 * 3;
        for (int a = 0; a < 3; a++) {
            for (int b = 0; b < 3; b++) {
                int j = (br + a) * 9 + bc + b;
                if (j != i && g[j] == v) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean fill(int i) {
        if (i == 81) {
            return true;
        }
        List<Integer> nums = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9));
        Collections.shuffle(nums, random);
        for (int v : nums) {
            if (ok(solution, i, v)) {
                solution[i] = v;
                if (fill(i + 1)) {
                    return true;
                }
                solution[i] = 0;
            }
        }
        return false;
    }

    private void set(int v) {
        if (sel < 0 || fixed[sel] || won) {
            return;
        }
        grid[sel] = v;
        for (int i = 0; i < 81; i++) {
            if (grid[i] != solution[i]) {
                return;
            }
        }
        won = true;
        long secs = (System.currentTimeMillis() - started) / 1000;
        os.toast("Gelöst in " + secs / 60 + ":" + String.format("%02d", secs % 60) + "!");
    }

    private int cellSize(int w, int h) {
        return Math.max(8, Math.min((w - 8) / 9, (h - 44) / 9));
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + h, 0xFFF4F1EA);
        int cs = cellSize(w, h);
        int ox = x + (w - cs * 9) / 2;
        int oy = y + 16;
        String[] lv = {"Leicht", "Mittel", "Schwer"};
        for (int i = 0; i < 3; i++) {
            int bx = x + 4 + i * 46;
            OsUi.roundRect(ctx, bx, y + 2, 44, 12, 3, level == i ? 0xFF8E44AD : 0xFFDDD5E6);
            OsUi.centered(ctx, lv[i], bx + 22, y + 4, level == i ? 0xFFFFFFFF : 0xFF5B4A6E);
        }
        OsUi.button(ctx, x + w - 34, y + 2, 30, 12, "Neu", OsUi.inside(mx, my, x + w - 34, y + 2, 30, 12), 0xFF8E44AD);
        int selVal = sel >= 0 ? grid[sel] : 0;
        for (int i = 0; i < 81; i++) {
            int cx = ox + (i % 9) * cs;
            int cy = oy + (i / 9) * cs;
            int bg = 0xFFFFFFFF;
            if (sel >= 0 && (i / 9 == sel / 9 || i % 9 == sel % 9)) {
                bg = 0xFFEDE7F6;
            }
            if (selVal != 0 && grid[i] == selVal) {
                bg = 0xFFD1C4E9;
            }
            if (i == sel) {
                bg = 0xFFB39DDB;
            }
            ctx.fill(cx, cy, cx + cs, cy + cs, bg);
            if (grid[i] != 0) {
                boolean wrong = !fixed[i] && !ok(grid, i, grid[i]);
                int color = fixed[i] ? 0xFF1B2330 : wrong ? 0xFFC0392B : 0xFF5E35B1;
                OsUi.centered(ctx, String.valueOf(grid[i]), cx + cs / 2 + 1, cy + (cs - 8) / 2 + 1, color);
            }
        }
        for (int k = 0; k <= 9; k++) {
            int c = k % 3 == 0 ? 0xFF4A3B5C : 0xFFC9C0D3;
            ctx.fill(ox + k * cs, oy, ox + k * cs + 1, oy + 9 * cs, c);
            ctx.fill(ox, oy + k * cs, ox + 9 * cs + 1, oy + k * cs + 1, c);
        }
        int py = oy + 9 * cs + 4;
        int bw = (w - 8) / 10;
        for (int n = 0; n <= 9; n++) {
            int bx = x + 4 + n * bw;
            OsUi.button(ctx, bx, py, bw - 1, 14, n == 0 ? "⌫" : String.valueOf(n),
                    OsUi.inside(mx, my, bx, py, bw - 1, 14), 0xFF8E44AD);
        }
        if (won) {
            OsUi.roundRect(ctx, x + w / 2 - 50, oy + cs * 4, 100, 18, 6, 0xE0388E3C);
            OsUi.centered(ctx, "Geschafft!", x + w / 2, oy + cs * 4 + 5, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        int h = window.contentHeight();
        if (y < 15) {
            if (x >= w - 34) {
                newGame();
            } else if (x >= 4 && x < 4 + 3 * 46) {
                level = (x - 4) / 46;
                newGame();
            }
            return true;
        }
        int cs = cellSize(w, h);
        int ox = (w - cs * 9) / 2;
        int oy = 16;
        if (x >= ox && y >= oy && x < ox + 9 * cs && y < oy + 9 * cs) {
            sel = (y - oy) / cs * 9 + (x - ox) / cs;
            return true;
        }
        int py = oy + 9 * cs + 4;
        int bw = (w - 8) / 10;
        if (y >= py && y < py + 14) {
            int n = (x - 4) / bw;
            if (n >= 0 && n <= 9) {
                set(n);
            }
        }
        return true;
    }

    @Override
    public boolean key(KeyEvent input) {
        int k = input.key();
        if (sel >= 0) {
            if (k == InputConstants.KEY_LEFT && sel % 9 > 0) {
                sel--;
            } else if (k == InputConstants.KEY_RIGHT && sel % 9 < 8) {
                sel++;
            } else if (k == InputConstants.KEY_UP && sel >= 9) {
                sel -= 9;
            } else if (k == InputConstants.KEY_DOWN && sel < 72) {
                sel += 9;
            } else if (k == InputConstants.KEY_BACKSPACE || k == InputConstants.KEY_DELETE) {
                set(0);
            } else {
                return false;
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean chr(CharacterEvent input) {
        String s = input.codepointAsString();
        if (s.matches("[1-9]")) {
            set(Integer.parseInt(s));
            return true;
        }
        return false;
    }
}
