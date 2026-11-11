package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Tic-Tac-Toe gegen den Computer (du bist X). */
public class TicTacToeApp extends OsApp {

    private static final int[][] LINES = {{0, 1, 2}, {3, 4, 5}, {6, 7, 8}, {0, 3, 6}, {1, 4, 7}, {2, 5, 8}, {0, 4, 8}, {2, 4, 6}};
    private final char[] board = new char[9];
    private final Random random = new Random();
    private char winner;
    private int wins;
    private int losses;
    private int cell;
    private int gx;
    private int gy = 14;

    @Override
    protected void onOpen() {
        reset();
    }

    private void reset() {
        java.util.Arrays.fill(board, ' ');
        winner = 0;
    }

    private char check() {
        for (int[] l : LINES) {
            if (board[l[0]] != ' ' && board[l[0]] == board[l[1]] && board[l[1]] == board[l[2]]) {
                return board[l[0]];
            }
        }
        for (char c : board) {
            if (c == ' ') {
                return 0;
            }
        }
        return '=';
    }

    private int findLine(char who) {
        for (int[] l : LINES) {
            int count = 0;
            int empty = -1;
            for (int i : l) {
                if (board[i] == who) {
                    count++;
                } else if (board[i] == ' ') {
                    empty = i;
                }
            }
            if (count == 2 && empty >= 0) {
                return empty;
            }
        }
        return -1;
    }

    private void computer() {
        int m = findLine('O');
        if (m < 0) {
            m = findLine('X');
        }
        if (m < 0 && board[4] == ' ') {
            m = 4;
        }
        if (m < 0) {
            List<Integer> free = new ArrayList<>();
            for (int i = 0; i < 9; i++) {
                if (board[i] == ' ') {
                    free.add(i);
                }
            }
            if (free.isEmpty()) {
                return;
            }
            m = free.get(random.nextInt(free.size()));
        }
        board[m] = 'O';
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + h, 0xFF2A2140);
        OsUi.text(ctx, "Du " + wins + " : " + losses + " PC", x + 4, y + 3, 0xFFFFFFFF);
        cell = Math.min((w - 10) / 3, (h - 30) / 3);
        gx = (w - cell * 3) / 2;
        for (int i = 0; i < 9; i++) {
            int px = x + gx + (i % 3) * cell;
            int py = y + gy + (i / 3) * cell;
            boolean hover = winner == 0 && board[i] == ' ' && OsUi.inside(mx, my, px, py, cell, cell);
            ctx.fill(px + 1, py + 1, px + cell - 1, py + cell - 1, hover ? 0xFF4A3B6E : 0xFF3A2D58);
            if (board[i] == 'X') {
                int c = 0xFF64B5F6;
                for (int k = 4; k < cell - 4; k++) {
                    ctx.fill(px + k, py + k, px + k + 2, py + k + 2, c);
                    ctx.fill(px + cell - k - 2, py + k, px + cell - k, py + k + 2, c);
                }
            } else if (board[i] == 'O') {
                int r = cell / 2 - 5;
                int cx = px + cell / 2;
                int cy = py + cell / 2;
                for (int a = 0; a < 48; a++) {
                    double ang = a * Math.PI * 2 / 48;
                    int ox = (int) Math.round(Math.cos(ang) * r);
                    int oy = (int) Math.round(Math.sin(ang) * r);
                    ctx.fill(cx + ox - 1, cy + oy - 1, cx + ox + 1, cy + oy + 1, 0xFFFF8A80);
                }
            }
        }
        if (winner != 0) {
            String t = winner == 'X' ? "Gewonnen!" : winner == 'O' ? "Der PC gewinnt" : "Unentschieden";
            OsUi.centered(ctx, t + " (Klick = neu)", x + w / 2, y + h - 11, 0xFFF4D03F);
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        if (winner != 0) {
            reset();
            return true;
        }
        if (x < gx || y < gy) {
            return true;
        }
        int c = (x - gx) / cell;
        int r = (y - gy) / cell;
        if (c > 2 || r > 2) {
            return true;
        }
        int i = r * 3 + c;
        if (board[i] != ' ') {
            return true;
        }
        board[i] = 'X';
        winner = check();
        if (winner == 0) {
            computer();
            winner = check();
        }
        if (winner == 'X') {
            wins++;
        } else if (winner == 'O') {
            losses++;
        }
        return true;
    }
}
