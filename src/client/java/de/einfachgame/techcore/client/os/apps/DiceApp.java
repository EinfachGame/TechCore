package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Würfel: ein oder zwei Würfel werfen (für Spiele mit Freunden). Klick = werfen, Knopf = Anzahl. */
public class DiceApp extends OsApp {

    private final Random random = new Random();
    private final int[] values = {6, 6};
    private int count = 2;
    private int rolling;

    @Override
    public void tick() {
        if (rolling > 0) {
            rolling--;
            for (int i = 0; i < 2; i++) {
                values[i] = 1 + random.nextInt(6);
            }
        }
    }

    private static void die(GuiGraphicsExtractor ctx, int x, int y, int s, int v) {
        ctx.fill(x, y, x + s, y + s, 0xFFFDFEFE);
        OsUi.border(ctx, x, y, s, s, 0xFF2C3E50);
        int d = Math.max(2, s / 7);
        int[][] pos = {{1, 1}, {0, 0}, {2, 2}, {0, 2}, {2, 0}, {0, 1}, {2, 1}};
        boolean[][] map = {
                {true, false, false, false, false, false, false},
                {false, true, true, false, false, false, false},
                {true, true, true, false, false, false, false},
                {false, true, true, true, true, false, false},
                {true, true, true, true, true, false, false},
                {false, true, true, true, true, true, true}};
        for (int i = 0; i < 7; i++) {
            if (map[v - 1][i]) {
                int px = x + s / 4 + pos[i][0] * s / 4 - d / 2;
                int py = y + s / 4 + pos[i][1] * s / 4 - d / 2;
                ctx.fill(px, py, px + d, py + d, 0xFF2C3E50);
            }
        }
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + h, 0xFF145A32);
        int s = Math.min(54, Math.min((w - 30) / 2, h - 50));
        if (count == 1) {
            die(ctx, x + (w - s) / 2, y + 18, s, values[0]);
        } else {
            die(ctx, x + w / 2 - s - 5, y + 18, s, values[0]);
            die(ctx, x + w / 2 + 5, y + 18, s, values[1]);
        }
        int sum = count == 1 ? values[0] : values[0] + values[1];
        OsUi.centered(ctx, rolling > 0 ? "..." : "Summe: " + sum, x + w / 2, y + 24 + s, 0xFFFFFFFF);
        OsUi.button(ctx, x + 4, y + h - 16, 60, 12, count + " Würfel", OsUi.inside(mx, my, x + 4, y + h - 16, 60, 12),
                0xFF1E8449);
        OsUi.text(ctx, "Klick = werfen", x + w - 4 - OsUi.font().width("Klick = werfen"), y + h - 14, 0xFFB7E4C7);
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int h = window.contentHeight();
        if (OsUi.inside(x, y, 4, h - 16, 60, 12)) {
            count = count == 1 ? 2 : 1;
        } else {
            rolling = 12;
        }
        return true;
    }
}
