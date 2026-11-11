package de.einfachgame.techcore.client.os.apps;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import de.einfachgame.techcore.client.os.TextBox;
import de.einfachgame.techcore.computer.PcPayloads;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/** Bank: Kontostand in Groschen, Kontoauszug, Überweisungen an andere Spieler. */
public class BankApp extends OsApp {

    private int tab;
    private int scroll;
    private final TextBox to = new TextBox("", 16, false);
    private final TextBox amount = new TextBox("", 9, false);
    private int field;

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        JsonObject e = os.economy();
        long balance = e.has("balance") ? e.get("balance").getAsLong() : 0;
        ctx.fillGradient(x, y, x + w, y + 40, 0xFF0B6E4F, 0xFF14A06F);
        OsUi.text(ctx, "Kontostand", x + 6, y + 5, 0xD0FFFFFF);
        ctx.pose().pushMatrix();
        ctx.pose().translate(x + 6, y + 17);
        ctx.pose().scale(2f, 2f);
        OsUi.text(ctx, balance + " G", 0, 0, 0xFFFFFFFF);
        ctx.pose().popMatrix();
        String[] tabs = {"Auszug", "Überweisen"};
        int tw = w / 2;
        for (int i = 0; i < 2; i++) {
            boolean sel = tab == i;
            ctx.fill(x + i * tw, y + 40, x + (i + 1) * tw, y + 53, sel ? OsUi.WINDOW_BG : OsUi.PANEL);
            OsUi.centered(ctx, tabs[i], x + i * tw + tw / 2, y + 43, sel ? 0xFF0B6E4F : OsUi.SUBTLE);
        }
        int cy = y + 57;
        if (tab == 0) {
            JsonArray hist = e.has("history") ? e.getAsJsonArray("history") : new JsonArray();
            int rows = (h - 60) / 11;
            scroll = Math.max(0, Math.min(scroll, Math.max(0, hist.size() - rows)));
            if (hist.isEmpty()) {
                OsUi.text(ctx, "Noch keine Buchungen.", x + 6, cy, OsUi.SUBTLE);
                OsUi.text(ctx, OsUi.font().plainSubstrByWidth("Erze am Bankautomaten einzahlen!", w - 12), x + 6, cy + 12,
                        OsUi.SUBTLE);
            }
            for (int i = scroll; i < Math.min(hist.size(), scroll + rows); i++) {
                String line = hist.get(i).getAsString();
                int color = line.startsWith("-") ? 0xFFC0392B : 0xFF1E8449;
                OsUi.text(ctx, OsUi.font().plainSubstrByWidth(line, w - 10), x + 5, cy, color);
                cy += 11;
            }
        } else {
            OsUi.text(ctx, "An (Spielername):", x + 6, cy, OsUi.DARK_TEXT);
            to.render(ctx, OsUi.font(), x + 6, cy + 10, w - 12, 13, field == 0 && os.isFocused(window), OsUi.DARK_TEXT);
            OsUi.text(ctx, "Betrag (Groschen):", x + 6, cy + 28, OsUi.DARK_TEXT);
            amount.render(ctx, OsUi.font(), x + 6, cy + 38, w - 12, 13, field == 1 && os.isFocused(window),
                    OsUi.DARK_TEXT);
            OsUi.button(ctx, x + 6, cy + 57, w - 12, 14, "Überweisen", OsUi.inside(mx, my, x + 6, cy + 57, w - 12, 14),
                    0xFF14A06F);
            JsonArray players = new JsonArray();
            for (String p : os.state().players()) {
                players.add(p);
            }
            int py = cy + 78;
            OsUi.text(ctx, "Online:", x + 6, py, OsUi.SUBTLE);
            int px = x + 6;
            py += 10;
            for (JsonElement p : players) {
                String n = p.getAsString();
                int bw = OsUi.font().width(n) + 6;
                if (px + bw > x + w - 4) {
                    px = x + 6;
                    py += 13;
                }
                OsUi.button(ctx, px, py, bw, 12, n, OsUi.inside(mx, my, px, py, bw, 12), 0xFF7F8C8D);
                px += bw + 3;
            }
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        if (y >= 40 && y < 53) {
            tab = x < w / 2 ? 0 : 1;
            return true;
        }
        if (tab == 1) {
            int cy = 57;
            if (y >= cy + 10 && y < cy + 23) {
                field = 0;
            } else if (y >= cy + 38 && y < cy + 51) {
                field = 1;
            } else if (OsUi.inside(x, y, 6, cy + 57, w - 12, 14)) {
                send();
            } else {
                int px = 6;
                int py = cy + 88;
                for (String n : os.state().players()) {
                    int bw = OsUi.font().width(n) + 6;
                    if (px + bw > w - 4) {
                        px = 6;
                        py += 13;
                    }
                    if (OsUi.inside(x, y, px, py, bw, 12)) {
                        to.text = n;
                        to.cursor = n.length();
                        field = 1;
                    }
                    px += bw + 3;
                }
            }
        }
        return true;
    }

    private void send() {
        if (to.text.isBlank() || amount.text.isBlank()) {
            os.toast("Name und Betrag eingeben");
            return;
        }
        os.send(PcPayloads.ACTION_BANK_TRANSFER, to.text.trim(), amount.text.trim());
        amount.text = "";
        amount.cursor = 0;
    }

    @Override
    public boolean scroll(int amount) {
        scroll = Math.max(0, scroll + amount);
        return true;
    }

    @Override
    public boolean key(KeyEvent input) {
        if (tab != 1) {
            return false;
        }
        if (input.key() == InputConstants.KEY_TAB) {
            field = 1 - field;
            return true;
        }
        if (input.key() == InputConstants.KEY_RETURN) {
            send();
            return true;
        }
        return (field == 0 ? to : amount).key(input);
    }

    @Override
    public boolean chr(CharacterEvent input) {
        if (tab != 1) {
            return false;
        }
        if (field == 1 && !input.codepointAsString().matches("[0-9]")) {
            return true;
        }
        return (field == 0 ? to : amount).chr(input);
    }
}
