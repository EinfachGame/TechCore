package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;

/** Galgenraten mit Minecraft-Wörtern. Buchstaben anklicken oder tippen; 8 Fehler sind erlaubt. */
public class HangmanApp extends OsApp {

    private static final String[] WORDS = {"CREEPER", "DIAMANT", "SPITZHACKE", "REDSTONE", "OBSIDIAN", "ENDERMAN",
            "NETHERPORTAL", "WERKBANK", "SMARAGD", "FACKEL", "SCHWEIN", "DORFBEWOHNER", "KUPFERBARREN", "SKELETT",
            "LEUCHTFEUER", "ZAUBERTISCH", "FUNKMAST", "GROSCHEN", "PLATINE", "PROZESSOR", "WEBSERVER", "DAMPFKESSEL",
            "FOERDERBAND", "KABELTROMMEL", "AMBOSS", "BRAUSTAND", "SCHILD", "TRIDENT", "AXOLOTL", "BIENENSTOCK"};
    private static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private final Random random = new Random();
    private String word;
    private final Set<Character> guessed = new HashSet<>();
    private int wrong;

    @Override
    protected void onOpen() {
        start();
    }

    private void start() {
        word = WORDS[random.nextInt(WORDS.length)];
        guessed.clear();
        wrong = 0;
    }

    private boolean won() {
        for (char c : word.toCharArray()) {
            if (!guessed.contains(c)) {
                return false;
            }
        }
        return true;
    }

    private boolean over() {
        return wrong >= 8 || won();
    }

    private void guess(char c) {
        if (over() || guessed.contains(c)) {
            return;
        }
        guessed.add(c);
        if (word.indexOf(c) < 0) {
            wrong++;
        }
        if (won()) {
            os.toast("Richtig: " + word);
        }
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + h, 0xFFFFF8E1);
        // Galgen
        int gx = x + 10;
        int gy = y + 6;
        int c = 0xFF5D4037;
        if (wrong > 0) ctx.fill(gx, gy + 56, gx + 40, gy + 58, c);
        if (wrong > 1) ctx.fill(gx + 8, gy, gx + 10, gy + 58, c);
        if (wrong > 2) ctx.fill(gx + 8, gy, gx + 34, gy + 2, c);
        if (wrong > 3) ctx.fill(gx + 32, gy, gx + 33, gy + 10, 0xFF8D6E63);
        if (wrong > 4) OsUi.roundRect(ctx, gx + 28, gy + 10, 9, 9, 4, 0xFF37474F);
        if (wrong > 5) ctx.fill(gx + 32, gy + 19, gx + 33, gy + 34, 0xFF37474F);
        if (wrong > 6) {
            ctx.fill(gx + 27, gy + 23, gx + 38, gy + 24, 0xFF37474F);
        }
        if (wrong > 7) {
            ctx.fill(gx + 29, gy + 34, gx + 31, gy + 44, 0xFF37474F);
            ctx.fill(gx + 34, gy + 34, gx + 36, gy + 44, 0xFF37474F);
        }
        OsUi.text(ctx, "Fehler: " + wrong + "/8", x + 60, y + 8, 0xFF8D6E63);
        // Wort
        StringBuilder shown = new StringBuilder();
        for (char ch : word.toCharArray()) {
            shown.append(guessed.contains(ch) || wrong >= 8 ? ch : '_').append(' ');
        }
        int ww = OsUi.font().width(shown.toString());
        float scale = Math.min(2f, (w - 70) / (float) Math.max(1, ww));
        ctx.pose().pushMatrix();
        ctx.pose().translate(x + 60, y + 30);
        ctx.pose().scale(scale, scale);
        OsUi.text(ctx, shown.toString(), 0, 0, wrong >= 8 && !won() ? 0xFFC62828 : 0xFF3E2723);
        ctx.pose().popMatrix();
        // Buchstaben
        int cols = 9;
        int bw = (w - 8) / cols;
        int ky = y + 72;
        for (int i = 0; i < LETTERS.length(); i++) {
            char ch = LETTERS.charAt(i);
            int bx = x + 4 + (i % cols) * bw;
            int by = ky + (i / cols) * 16;
            boolean used = guessed.contains(ch);
            int col = !used ? 0xFF8D6E63 : word.indexOf(ch) >= 0 ? 0xFF66BB6A : 0xFFBDBDBD;
            OsUi.roundRect(ctx, bx, by, bw - 2, 14, 3, OsUi.inside(mx, my, bx, by, bw - 2, 14) && !used
                    ? 0xFFA1887F : col);
            OsUi.centered(ctx, String.valueOf(ch), bx + bw / 2 - 1, by + 3, 0xFFFFFFFF);
        }
        if (over()) {
            int by = ky + 3 * 16 + 4;
            OsUi.button(ctx, x + w / 2 - 40, by, 80, 14, won() ? "Gewonnen! Neu" : "Verloren - Neu",
                    OsUi.inside(mx, my, x + w / 2 - 40, by, 80, 14), 0xFF6D4C41);
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        int cols = 9;
        int bw = (w - 8) / cols;
        int ky = 72;
        if (over() && OsUi.inside(x, y, w / 2 - 40, ky + 52, 80, 14)) {
            start();
            return true;
        }
        if (y >= ky && x >= 4) {
            int i = (y - ky) / 16 * cols + (x - 4) / bw;
            if (i >= 0 && i < LETTERS.length()) {
                guess(LETTERS.charAt(i));
            }
        }
        return true;
    }

    @Override
    public boolean chr(CharacterEvent input) {
        String s = input.codepointAsString().toUpperCase();
        if (s.length() == 1 && LETTERS.contains(s)) {
            guess(s.charAt(0));
            return true;
        }
        return false;
    }
}
