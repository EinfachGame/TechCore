package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;

/** Flappy Vogel: Klick oder Leertaste lässt den Vogel flattern. Durch die Lücken fliegen! */
public class FlappyApp extends OsApp {

    private final Random random = new Random();
    private double birdY;
    private double speed;
    private final List<double[]> pipes = new ArrayList<>(); // {x, gapY}
    private int score;
    private boolean running;
    private boolean dead;
    private int frame;
    private int viewW = 180;
    private int viewH = 200;

    private void reset() {
        birdY = viewH / 2.0;
        speed = 0;
        pipes.clear();
        score = 0;
        dead = false;
        running = true;
    }

    private void flap() {
        if (!running || dead) {
            reset();
        }
        speed = -3.3;
        os.clickSound();
    }

    @Override
    public void tick() {
        frame++;
        if (!running || dead || !os.isFocused(window)) {
            return;
        }
        speed = Math.min(4.5, speed + 0.42);
        birdY += speed;
        double pipeSpeed = 2.2 + score * 0.05;
        if (pipes.isEmpty() || pipes.get(pipes.size() - 1)[0] < viewW - 70) {
            pipes.add(new double[]{viewW + 10, 30 + random.nextInt(Math.max(1, viewH - 100))});
        }
        for (double[] p : pipes) {
            p[0] -= pipeSpeed;
        }
        pipes.removeIf(p -> p[0] < -24);
        int gap = Math.max(46, 62 - score);
        for (double[] p : pipes) {
            if (p[0] < 34 && p[0] + 20 > 22) {
                if (birdY - 5 < p[1] || birdY + 5 > p[1] + gap) {
                    die();
                    return;
                }
            }
            if (p[0] + 20 < 22 && p[0] + 20 + pipeSpeed >= 22) {
                score++;
            }
        }
        if (birdY > viewH - 12 || birdY < 0) {
            die();
        }
    }

    private void die() {
        dead = true;
        int best = os.storage().getInt("flappy", 0);
        if (score > best) {
            os.storage().putInt("flappy", score);
            os.save();
            os.toast("Neuer Rekord: " + score);
        }
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        viewW = w;
        viewH = h;
        ctx.fillGradient(x, y, x + w, y + h, 0xFF6EC6FF, 0xFFB3E5FC);
        // Wolken
        for (int i = 0; i < 3; i++) {
            int cx = x + (int) ((i * 80 - frame * 0.4) % (w + 60) + w + 60) % (w + 60) - 30;
            OsUi.roundRect(ctx, cx, y + 20 + i * 25, 36, 12, 6, 0xC0FFFFFF);
        }
        int gap = Math.max(46, 62 - score);
        for (double[] p : pipes) {
            int px = x + (int) p[0];
            int gy = y + (int) p[1];
            ctx.fill(px, y, px + 20, gy, 0xFF43A047);
            ctx.fill(px - 2, gy - 6, px + 22, gy, 0xFF2E7D32);
            ctx.fill(px, gy + gap, px + 20, y + h - 10, 0xFF43A047);
            ctx.fill(px - 2, gy + gap, px + 22, gy + gap + 6, 0xFF2E7D32);
        }
        ctx.fill(x, y + h - 10, x + w, y + h, 0xFFD7B66A);
        ctx.fill(x, y + h - 10, x + w, y + h - 8, 0xFF7CB342);
        // Vogel
        int bx = x + 24;
        int by = y + (int) birdY;
        OsUi.roundRect(ctx, bx - 6, by - 5, 12, 10, 4, 0xFFFDD835);
        ctx.fill(bx + 2, by - 3, bx + 4, by - 1, 0xFF000000);
        ctx.fill(bx + 5, by, bx + 9, by + 2, 0xFFFF7043);
        ctx.fill(bx - 6, by + ((frame / 3) % 2 == 0 ? -1 : 1), bx - 1, by + 2, 0xFFF9A825);
        String s = String.valueOf(score);
        ctx.pose().pushMatrix();
        ctx.pose().translate(x + w / 2f, y + 8f);
        ctx.pose().scale(2f, 2f);
        OsUi.centered(ctx, s, 0, 0, 0xFFFFFFFF);
        ctx.pose().popMatrix();
        if (!running || dead) {
            OsUi.roundRect(ctx, x + w / 2 - 70, y + h / 2 - 22, 140, 44, 8, 0xD0000000);
            OsUi.centered(ctx, dead ? "Autsch!" : "Flappy Vogel", x + w / 2, y + h / 2 - 16, 0xFFFFFFFF);
            OsUi.centered(ctx, "Klick / Leertaste: flattern", x + w / 2, y + h / 2 - 4, 0xFFB0BEC5);
            OsUi.centered(ctx, "Rekord: " + os.storage().getInt("flappy", 0), x + w / 2, y + h / 2 + 8, 0xFFFDD835);
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        flap();
        return true;
    }

    @Override
    public boolean key(KeyEvent input) {
        if (input.key() == InputConstants.KEY_SPACE || input.key() == InputConstants.KEY_UP
                || input.key() == InputConstants.KEY_W) {
            flap();
            return true;
        }
        return false;
    }
}
