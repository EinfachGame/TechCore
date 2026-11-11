package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;

/** Snake mit Pfeiltasten (oder WASD). Leertaste startet neu / pausiert. */
public class SnakeApp extends OsApp {

    private static final int GW = 18;
    private static final int GH = 13;
    private final Deque<int[]> body = new ArrayDeque<>();
    private final Random random = new Random();
    private int dx = 1;
    private int dy;
    private int nextDx = 1;
    private int nextDy;
    private int[] apple;
    private int score;
    private boolean dead;
    private boolean paused = true;
    private int timer;

    @Override
    protected void onOpen() {
        reset();
    }

    private void reset() {
        body.clear();
        body.add(new int[]{5, 6});
        body.add(new int[]{4, 6});
        body.add(new int[]{3, 6});
        dx = nextDx = 1;
        dy = nextDy = 0;
        score = 0;
        dead = false;
        paused = true;
        placeApple();
    }

    private void placeApple() {
        while (true) {
            int[] a = {random.nextInt(GW), random.nextInt(GH)};
            boolean free = true;
            for (int[] b : body) {
                if (b[0] == a[0] && b[1] == a[1]) {
                    free = false;
                    break;
                }
            }
            if (free) {
                apple = a;
                return;
            }
        }
    }

    @Override
    public void tick() {
        if (dead || paused || !os.isFocused(window)) {
            return;
        }
        int speed = Math.max(2, 5 - score / 5);
        if (++timer < speed) {
            return;
        }
        timer = 0;
        dx = nextDx;
        dy = nextDy;
        int[] head = body.peekFirst();
        int[] n = {head[0] + dx, head[1] + dy};
        if (n[0] < 0 || n[1] < 0 || n[0] >= GW || n[1] >= GH) {
            die();
            return;
        }
        boolean eat = n[0] == apple[0] && n[1] == apple[1];
        if (!eat) {
            body.pollLast();
        }
        for (int[] b : body) {
            if (b[0] == n[0] && b[1] == n[1]) {
                die();
                return;
            }
        }
        body.addFirst(n);
        if (eat) {
            score++;
            placeApple();
        }
    }

    private void die() {
        dead = true;
        if (score > os.storage().highscoreSnake) {
            os.storage().highscoreSnake = score;
            os.save();
            os.toast("Neuer Rekord: " + score);
        }
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + h, 0xFF1B2A1B);
        OsUi.text(ctx, "Punkte: " + score, x + 4, y + 3, 0xFFFFFFFF);
        String hs = "Rekord: " + os.storage().highscoreSnake;
        OsUi.text(ctx, hs, x + w - 4 - OsUi.font().width(hs), y + 3, 0xFFF4D03F);
        int cell = Math.max(3, Math.min((w - 6) / GW, (h - 16) / GH));
        int gx = x + (w - cell * GW) / 2;
        int gy = y + 13;
        ctx.fill(gx, gy, gx + cell * GW, gy + cell * GH, 0xFF2E4A2E);
        ctx.fill(gx + apple[0] * cell + 1, gy + apple[1] * cell + 1, gx + apple[0] * cell + cell - 1,
                gy + apple[1] * cell + cell - 1, 0xFFE53935);
        boolean first = true;
        for (int[] b : body) {
            ctx.fill(gx + b[0] * cell, gy + b[1] * cell, gx + b[0] * cell + cell - 1, gy + b[1] * cell + cell - 1,
                    first ? 0xFFB9F6CA : 0xFF4CAF50);
            first = false;
        }
        if (dead || paused) {
            ctx.fill(gx, gy + cell * GH / 2 - 12, gx + cell * GW, gy + cell * GH / 2 + 14, 0xB0000000);
            OsUi.centered(ctx, dead ? "Verloren! " + score + " Punkte" : "Snake", gx + cell * GW / 2,
                    gy + cell * GH / 2 - 9, 0xFFFFFFFF);
            OsUi.centered(ctx, "Leertaste = Start", gx + cell * GW / 2, gy + cell * GH / 2 + 3, 0xFFB0BEC5);
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        if (dead) {
            reset();
        }
        paused = !paused;
        return true;
    }

    @Override
    public boolean key(KeyEvent input) {
        int k = input.key();
        if (k == InputConstants.KEY_SPACE) {
            if (dead) {
                reset();
                paused = false;
            } else {
                paused = !paused;
            }
            return true;
        }
        if ((k == InputConstants.KEY_UP || k == InputConstants.KEY_W) && dy == 0) {
            nextDx = 0;
            nextDy = -1;
        } else if ((k == InputConstants.KEY_DOWN || k == InputConstants.KEY_S) && dy == 0) {
            nextDx = 0;
            nextDy = 1;
        } else if ((k == InputConstants.KEY_LEFT || k == InputConstants.KEY_A) && dx == 0) {
            nextDx = -1;
            nextDy = 0;
        } else if ((k == InputConstants.KEY_RIGHT || k == InputConstants.KEY_D) && dx == 0) {
            nextDx = 1;
            nextDy = 0;
        } else {
            return false;
        }
        if (paused && !dead) {
            paused = false;
        }
        return true;
    }
}
