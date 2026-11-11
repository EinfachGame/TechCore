package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Reaktionstest: Warte, bis es grün wird, dann so schnell wie möglich klicken. */
public class ReactionApp extends OsApp {

    private int phase; // 0 bereit, 1 warten, 2 grün, 3 Ergebnis, 4 zu früh
    private long greenAt;
    private long result;
    private long best = Long.MAX_VALUE;

    @Override
    public void tick() {
        if (phase == 1 && System.currentTimeMillis() >= greenAt) {
            phase = 2;
            greenAt = System.currentTimeMillis();
        }
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        int bg = switch (phase) {
            case 1 -> 0xFFC0392B;
            case 2 -> 0xFF27AE60;
            case 4 -> 0xFFE67E22;
            default -> 0xFF2C3E50;
        };
        ctx.fill(x, y, x + w, y + h, bg);
        String t = switch (phase) {
            case 1 -> "Warten ...";
            case 2 -> "JETZT KLICKEN!";
            case 3 -> result + " ms";
            case 4 -> "Zu früh!";
            default -> "Reaktionstest";
        };
        OsUi.centered(ctx, t, x + w / 2, y + h / 2 - 8, 0xFFFFFFFF);
        OsUi.centered(ctx, phase == 1 || phase == 2 ? "" : "Klick zum Starten", x + w / 2, y + h / 2 + 6, 0xD0FFFFFF);
        if (best != Long.MAX_VALUE) {
            OsUi.centered(ctx, "Bestzeit: " + best + " ms", x + w / 2, y + h - 12, 0xFFF4D03F);
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        switch (phase) {
            case 1 -> phase = 4;
            case 2 -> {
                result = System.currentTimeMillis() - greenAt;
                best = Math.min(best, result);
                phase = 3;
            }
            default -> {
                phase = 1;
                greenAt = System.currentTimeMillis() + 1500 + (long) (Math.random() * 3000);
            }
        }
        return true;
    }
}
