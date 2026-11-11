package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;

/** Pong gegen den Computer. Schläger mit der Maus oder den Pfeiltasten hoch/runter. Erster mit 7 Punkten gewinnt. */
public class PongApp extends OsApp {

    private float ballX = 0.5f;
    private float ballY = 0.5f;
    private float vx = 0.012f;
    private float vy = 0.008f;
    private float me = 0.5f;
    private float cpu = 0.5f;
    private int myScore;
    private int cpuScore;
    private boolean running;
    private int lastH = 100;

    @Override
    public void tick() {
        if (!running || !os.isFocused(window)) {
            return;
        }
        cpu += Math.max(-0.018f, Math.min(0.018f, ballY - cpu));
        for (int step = 0; step < 2; step++) {
            ballX += vx;
            ballY += vy;
            if (ballY < 0.02f || ballY > 0.98f) {
                vy = -vy;
            }
            if (ballX < 0.05f && Math.abs(ballY - me) < 0.12f && vx < 0) {
                vx = -vx * 1.05f;
                vy += (ballY - me) * 0.05f;
            }
            if (ballX > 0.95f && Math.abs(ballY - cpu) < 0.12f && vx > 0) {
                vx = -vx * 1.03f;
            }
            if (ballX < 0) {
                cpuScore++;
                reset(1);
            } else if (ballX > 1) {
                myScore++;
                reset(-1);
            }
        }
        if (myScore >= 7 || cpuScore >= 7) {
            running = false;
        }
    }

    private void reset(int dir) {
        ballX = 0.5f;
        ballY = 0.5f;
        vx = 0.012f * dir;
        vy = (float) (Math.random() - 0.5) * 0.016f;
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        lastH = h;
        ctx.fill(x, y, x + w, y + h, 0xFF101418);
        for (int yy = y; yy < y + h; yy += 8) {
            ctx.fill(x + w / 2, yy, x + w / 2 + 1, yy + 4, 0x60FFFFFF);
        }
        OsUi.centered(ctx, myScore + "   " + cpuScore, x + w / 2, y + 4, 0xFFFFFFFF);
        int ph = (int) (h * 0.22f);
        ctx.fill(x + 4, y + (int) (me * h) - ph / 2, x + 7, y + (int) (me * h) + ph / 2, 0xFF2ECC71);
        ctx.fill(x + w - 7, y + (int) (cpu * h) - ph / 2, x + w - 4, y + (int) (cpu * h) + ph / 2, 0xFFE74C3C);
        int bx = x + (int) (ballX * w);
        int by = y + (int) (ballY * h);
        ctx.fill(bx - 2, by - 2, bx + 2, by + 2, 0xFFFFFFFF);
        if (!running) {
            String t = myScore >= 7 ? "Gewonnen!" : cpuScore >= 7 ? "Verloren" : "Pong";
            OsUi.centered(ctx, t, x + w / 2, y + h / 2 - 10, 0xFFF4D03F);
            OsUi.centered(ctx, "Klick = Start", x + w / 2, y + h / 2 + 4, 0xFFB0BEC5);
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        if (!running) {
            if (myScore >= 7 || cpuScore >= 7) {
                myScore = 0;
                cpuScore = 0;
            }
            reset(1);
            running = true;
        }
        return true;
    }

    @Override
    public void drag(int x, int y, int button) {
        me = Math.max(0.1f, Math.min(0.9f, y / (float) Math.max(1, lastH)));
    }

    @Override
    public boolean key(KeyEvent input) {
        if (input.key() == InputConstants.KEY_UP || input.key() == InputConstants.KEY_W) {
            me = Math.max(0.1f, me - 0.06f);
            return true;
        }
        if (input.key() == InputConstants.KEY_DOWN || input.key() == InputConstants.KEY_S) {
            me = Math.min(0.9f, me + 0.06f);
            return true;
        }
        return false;
    }

}
