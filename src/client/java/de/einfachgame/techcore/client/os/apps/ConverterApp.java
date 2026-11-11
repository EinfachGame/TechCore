package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import de.einfachgame.techcore.client.os.TextBox;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/** Umrechner: Anzahl Gegenstände in Stapel, Kisten und Shulker; Ticks in Sekunden; Strom in Generator-Kohle. */
public class ConverterApp extends OsApp {

    private final TextBox input = new TextBox("1000", 12, false);

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + 16, 0xFF5D6D7E);
        OsUi.text(ctx, "Umrechner", x + 5, y + 4, 0xFFFFFFFF);
        OsUi.text(ctx, "Zahl:", x + 6, y + 22, OsUi.DARK_TEXT);
        input.render(ctx, OsUi.font(), x + 36, y + 19, w - 42, 13, os.isFocused(window), OsUi.DARK_TEXT);
        long n;
        try {
            n = Long.parseLong(input.text.trim());
        } catch (NumberFormatException e) {
            n = 0;
        }
        String[] lines = {
                "Gegenstände:",
                "  " + n / 64 + " Stapel + " + n % 64,
                "  " + String.format("%.1f", n / (27.0 * 64)) + " Kisten / " + String.format("%.2f", n / (54.0 * 64))
                        + " Doppelkisten",
                "Zeit (Ticks):",
                "  " + String.format("%.1f", n / 20.0) + " s = " + String.format("%.1f", n / 1200.0) + " min",
                "  " + String.format("%.2f", n / 24000.0) + " Spieltage",
                "Strom:",
                "  " + String.format("%.1f", n / 2000.0) + " Kohle im Generator",
                "  " + String.format("%.1f", n / 100.0) + " Sekunden PC-Betrieb",
                "Wasser (mB):",
                "  " + String.format("%.1f", n / 1000.0) + " Eimer"};
        int ly = y + 38;
        for (String l : lines) {
            boolean head = !l.startsWith(" ");
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(l, w - 10), x + 6, ly, head ? 0xFF5A6675 : OsUi.DARK_TEXT);
            ly += 10;
            if (ly > y + h - 8) {
                break;
            }
        }
    }

    @Override
    public boolean key(KeyEvent input) {
        return this.input.key(input);
    }

    @Override
    public boolean chr(CharacterEvent c) {
        return !c.codepointAsString().matches("[0-9]") || input.chr(c);
    }
}
