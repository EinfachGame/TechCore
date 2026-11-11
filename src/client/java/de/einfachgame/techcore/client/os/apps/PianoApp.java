package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import java.util.ArrayList;
import java.util.List;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Klavier mit den Klängen der Notenblöcke (zwei Oktaven, sechs Instrumente). Spielen mit der Maus oder der
 * Tastatur (A S D F G H J K L = weiße Tasten, W E T Z U O P = schwarze). Aufnehmen und Abspielen.
 */
public class PianoApp extends OsApp {

    private static final String[] INSTRUMENT_NAMES = {"Harfe", "Glocke", "Flöte", "Gitarre", "Bass", "Xylophon"};
    @SuppressWarnings("unchecked")
    private static final Holder<SoundEvent>[] INSTRUMENTS = new Holder[]{SoundEvents.NOTE_BLOCK_HARP,
            SoundEvents.NOTE_BLOCK_BELL, SoundEvents.NOTE_BLOCK_FLUTE, SoundEvents.NOTE_BLOCK_GUITAR,
            SoundEvents.NOTE_BLOCK_BASS, SoundEvents.NOTE_BLOCK_XYLOPHONE};
    /** Halbtöne der weißen Tasten in einer Oktave. */
    private static final int[] WHITE = {0, 2, 4, 5, 7, 9, 11};
    private static final int[] WHITE_KEYS = {InputConstants.KEY_A, InputConstants.KEY_S, InputConstants.KEY_D,
            InputConstants.KEY_F, InputConstants.KEY_G, InputConstants.KEY_H, InputConstants.KEY_J,
            InputConstants.KEY_K, InputConstants.KEY_L};
    private static final int[] BLACK_KEYS = {InputConstants.KEY_W, InputConstants.KEY_E, -1, InputConstants.KEY_T,
            InputConstants.KEY_Y, InputConstants.KEY_U, -1, InputConstants.KEY_O, InputConstants.KEY_P};

    private int instrument;
    private final int[] glow = new int[25];
    private boolean recording;
    private final List<int[]> song = new ArrayList<>(); // {tick, note}
    private int tick;
    private int playPos = -1;
    private int playStart;

    private void play(int note) {
        if (note < 0 || note > 24) {
            return;
        }
        float pitch = (float) Math.pow(2, (note - 12) / 12.0);
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(INSTRUMENTS[instrument].value(), pitch, 0.8f));
        glow[note] = 6;
        if (recording && song.size() < 400) {
            song.add(new int[]{tick, note});
        }
    }

    @Override
    public void tick() {
        tick++;
        for (int i = 0; i < glow.length; i++) {
            if (glow[i] > 0) {
                glow[i]--;
            }
        }
        if (playPos >= 0) {
            int base = song.isEmpty() ? 0 : song.get(0)[0];
            while (playPos < song.size() && song.get(playPos)[0] - base <= tick - playStart) {
                boolean rec = recording;
                recording = false;
                play(song.get(playPos)[1]);
                recording = rec;
                playPos++;
            }
            if (playPos >= song.size()) {
                playPos = -1;
            }
        }
    }

    /** Weiße Taste i (0..14) -> Ton (0..24). */
    private static int whiteNote(int i) {
        return (i / 7) * 12 + WHITE[i % 7];
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + h, 0xFF1E1E24);
        int iw = (w - 8) / 3;
        for (int i = 0; i < 6; i++) {
            int bx = x + 4 + (i % 3) * iw;
            int by = y + 3 + (i / 3) * 14;
            OsUi.roundRect(ctx, bx, by, iw - 2, 12, 3, instrument == i ? 0xFFE91E63 : 0xFF3A3A44);
            OsUi.centered(ctx, INSTRUMENT_NAMES[i], bx + iw / 2 - 1, by + 2, 0xFFFFFFFF);
        }
        int ky = y + 34;
        int kh = Math.max(40, h - 34 - 22);
        int whites = 15;
        int kw = (w - 4) / whites;
        int kx = x + 2;
        for (int i = 0; i < whites; i++) {
            int note = whiteNote(i);
            boolean lit = note <= 24 && glow[note] > 0;
            ctx.fill(kx + i * kw, ky, kx + (i + 1) * kw - 1, ky + kh, lit ? 0xFFF8BBD0 : 0xFFF5F5F5);
            ctx.fill(kx + i * kw, ky + kh - 3, kx + (i + 1) * kw - 1, ky + kh, 0xFFBDBDBD);
        }
        for (int i = 0; i < whites - 1; i++) {
            int n = i % 7;
            if (n == 2 || n == 6) {
                continue;
            }
            int note = whiteNote(i) + 1;
            boolean lit = note <= 24 && glow[note] > 0;
            int bx = kx + (i + 1) * kw - kw / 3;
            ctx.fill(bx, ky, bx + kw * 2 / 3, ky + kh * 6 / 10, lit ? 0xFFE91E63 : 0xFF111111);
        }
        int by = y + h - 18;
        int bw = (w - 10) / 3;
        OsUi.button(ctx, x + 4, by, bw, 14, recording ? "● Stopp" : "● Aufnehmen", OsUi.inside(mx, my, x + 4, by, bw, 14),
                0xFFE53935);
        OsUi.button(ctx, x + 6 + bw, by, bw, 14, playPos >= 0 ? "■ Stopp" : "▶ Abspielen",
                OsUi.inside(mx, my, x + 6 + bw, by, bw, 14), 0xFF43A047);
        OsUi.button(ctx, x + 8 + 2 * bw, by, bw, 14, "✕ Löschen", OsUi.inside(mx, my, x + 8 + 2 * bw, by, bw, 14),
                0xFF757575);
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        int h = window.contentHeight();
        if (y < 31) {
            int iw = (w - 8) / 3;
            int i = (y - 3) / 14 * 3 + (x - 4) / iw;
            if (i >= 0 && i < 6) {
                instrument = i;
                play(12);
            }
            return true;
        }
        if (y >= h - 18) {
            int bw = (w - 10) / 3;
            int i = (x - 4) / (bw + 2);
            if (i == 0) {
                recording = !recording;
                if (recording) {
                    song.clear();
                }
            } else if (i == 1) {
                recording = false;
                if (playPos >= 0) {
                    playPos = -1;
                } else if (!song.isEmpty()) {
                    playPos = 0;
                    playStart = tick;
                }
            } else {
                song.clear();
                playPos = -1;
            }
            return true;
        }
        int ky = 34;
        int kh = Math.max(40, h - 34 - 22);
        int kw = (w - 4) / 15;
        int i = (x - 2) / kw;
        if (y >= ky && y < ky + kh * 6 / 10) {
            // schwarze Taste?
            int rel = (x - 2) - i * kw;
            int n = i % 7;
            if (rel > kw * 2 / 3 && n != 2 && n != 6 && i < 14) {
                play(whiteNote(i) + 1);
                return true;
            }
            if (rel < kw / 3 && i > 0 && (i - 1) % 7 != 2 && (i - 1) % 7 != 6) {
                play(whiteNote(i - 1) + 1);
                return true;
            }
        }
        if (y >= ky && y < ky + kh && i >= 0 && i < 15) {
            play(whiteNote(i));
        }
        return true;
    }

    @Override
    public boolean key(KeyEvent input) {
        int k = input.key();
        for (int i = 0; i < WHITE_KEYS.length; i++) {
            if (WHITE_KEYS[i] == k) {
                play(whiteNote(i));
                return true;
            }
            if (BLACK_KEYS[i] == k) {
                play(whiteNote(i) + 1);
                return true;
            }
        }
        return false;
    }
}
