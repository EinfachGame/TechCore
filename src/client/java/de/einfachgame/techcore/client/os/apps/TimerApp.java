package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/**
 * Wecker und Kurzzeitmesser: Countdown in Minuten/Sekunden und ein Wecker für eine Uhrzeit in der Spielwelt
 * (z. B. "Bescheid sagen, wenn es Nacht wird"). Läuft, solange das Gerät offen ist.
 */
public class TimerApp extends OsApp {

    private int minutes = 1;
    private int seconds = 0;
    private int remaining = -1; // in Ticks
    private boolean paused;
    private int alarmHour = 19;
    private boolean alarmOn;
    private int ringing;

    @Override
    public void tick() {
        if (remaining > 0 && !paused) {
            remaining--;
            if (remaining == 0) {
                ring("Zeit ist um!");
                remaining = -1;
            }
        }
        if (alarmOn && Minecraft.getInstance().level != null) {
            long t = (Minecraft.getInstance().level.getOverworldClockTime() + 6000) % 24000;
            int hour = (int) (t / 1000);
            if (hour == alarmHour && t % 1000 < 25) {
                ring("Wecker: " + alarmHour + ":00 Uhr");
                alarmOn = false;
            }
        }
        if (ringing > 0) {
            if (ringing % 10 == 0) {
                Minecraft.getInstance().getSoundManager().play(
                        SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), 1.2f + (ringing % 20) / 40f, 0.6f));
            }
            ringing--;
        }
    }

    private void ring(String text) {
        ringing = 60;
        os.toast("◔ " + text);
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fillGradient(x, y, x + w, y + h, 0xFF263238, 0xFF102027);
        int total = remaining > 0 ? remaining / 20 : minutes * 60 + seconds;
        String t = String.format("%02d:%02d", total / 60, total % 60);
        ctx.pose().pushMatrix();
        ctx.pose().translate(x + w / 2f, y + 10f);
        ctx.pose().scale(3f, 3f);
        OsUi.centered(ctx, t, 0, 0, ringing > 0 && (ringing / 5) % 2 == 0 ? 0xFFFF7043 : 0xFFFFFFFF);
        ctx.pose().popMatrix();
        if (remaining > 0) {
            int full = (minutes * 60 + seconds) * 20;
            int bw = (int) ((w - 20) * (1 - remaining / (double) Math.max(1, full)));
            ctx.fill(x + 10, y + 40, x + w - 10, y + 43, 0xFF37474F);
            ctx.fill(x + 10, y + 40, x + 10 + Math.max(0, bw), y + 43, 0xFFFF7043);
        }
        int by = y + 50;
        int bw = (w - 20) / 4;
        String[] adj = {"-1 min", "+1 min", "-10 s", "+10 s"};
        for (int i = 0; i < 4; i++) {
            int bx = x + 8 + i * (bw + 1);
            OsUi.button(ctx, bx, by, bw, 14, adj[i], OsUi.inside(mx, my, bx, by, bw, 14), 0xFFFF7043);
        }
        by += 18;
        int hw = (w - 18) / 2;
        String main = remaining > 0 ? (paused ? "▶ Weiter" : "❚❚ Pause") : "▶ Start";
        OsUi.button(ctx, x + 8, by, hw, 16, main, OsUi.inside(mx, my, x + 8, by, hw, 16), 0xFF43A047);
        OsUi.button(ctx, x + 10 + hw, by, hw, 16, ringing > 0 ? "Aus" : "↺ Zurück", OsUi.inside(mx, my, x + 10 + hw, by,
                hw, 16), 0xFF757575);
        by += 26;
        ctx.fill(x + 8, by, x + w - 8, by + 1, 0x40FFFFFF);
        by += 6;
        OsUi.text(ctx, "Wecker (Spielzeit)", x + 8, by, 0xFFB0BEC5);
        by += 12;
        OsUi.button(ctx, x + 8, by, 16, 14, "-", OsUi.inside(mx, my, x + 8, by, 16, 14), 0xFF5C6BC0);
        OsUi.centered(ctx, String.format("%02d:00", alarmHour), x + 44, by + 3, 0xFFFFFFFF);
        OsUi.button(ctx, x + 64, by, 16, 14, "+", OsUi.inside(mx, my, x + 64, by, 16, 14), 0xFF5C6BC0);
        OsUi.button(ctx, x + 86, by, w - 94, 14, alarmOn ? "◔ an" : "aus", OsUi.inside(mx, my, x + 86, by, w - 94, 14),
                alarmOn ? 0xFF43A047 : 0xFF757575);
        OsUi.wrapped(ctx, "Tipp: 18 Uhr = Sonnenuntergang, 6 Uhr = Morgen.", x + 8, by + 20, w - 16, 0xFF78909C);
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        os.clickSound();
        int by = 50;
        int bw = (w - 20) / 4;
        if (y >= by && y < by + 14 && remaining <= 0) {
            int i = (x - 8) / (bw + 1);
            int total = minutes * 60 + seconds + new int[]{-60, 60, -10, 10}[Math.max(0, Math.min(3, i))];
            total = Math.max(10, Math.min(99 * 60, total));
            minutes = total / 60;
            seconds = total % 60;
            return true;
        }
        by += 18;
        int hw = (w - 18) / 2;
        if (y >= by && y < by + 16) {
            if (x < 8 + hw) {
                if (remaining > 0) {
                    paused = !paused;
                } else {
                    remaining = (minutes * 60 + seconds) * 20;
                    paused = false;
                }
            } else {
                remaining = -1;
                ringing = 0;
            }
            return true;
        }
        by += 44;
        if (y >= by && y < by + 14) {
            if (x >= 8 && x < 24) {
                alarmHour = (alarmHour + 23) % 24;
            } else if (x >= 64 && x < 80) {
                alarmHour = (alarmHour + 1) % 24;
            } else if (x >= 86) {
                alarmOn = !alarmOn;
            }
        }
        return true;
    }
}
