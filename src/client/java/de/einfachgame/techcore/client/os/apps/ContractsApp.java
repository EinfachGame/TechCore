package de.einfachgame.techcore.client.os.apps;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import de.einfachgame.techcore.computer.PcPayloads;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Verträge: alle Strom- und Wasserzähler, bei denen du Verkäufer oder Kunde bist, mit Verbrauch und Kosten. */
public class ContractsApp extends OsApp {

    private static final int ROW = 34;
    private int scroll;

    private List<JsonObject> rows() {
        List<JsonObject> out = new ArrayList<>();
        JsonObject e = os.economy();
        if (e.has("contracts")) {
            for (JsonElement el : e.getAsJsonArray("contracts")) {
                out.add(el.getAsJsonObject());
            }
        }
        return out;
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + 16, 0xFF2C3E50);
        OsUi.text(ctx, "Strom & Wasser", x + 5, y + 4, 0xFFFFFFFF);
        List<JsonObject> rows = rows();
        int top = y + 18;
        if (rows.isEmpty()) {
            OsUi.text(ctx, "Keine Verträge.", x + 6, top + 4, OsUi.SUBTLE);
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth("Rechtsklick auf einen Zähler", w - 12), x + 6, top + 16,
                    OsUi.SUBTLE);
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth("schließt einen Vertrag ab.", w - 12), x + 6, top + 26,
                    OsUi.SUBTLE);
            return;
        }
        int visible = Math.max(1, (h - 18) / ROW);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, rows.size() - visible)));
        for (int i = scroll; i < Math.min(rows.size(), scroll + visible); i++) {
            JsonObject c = rows.get(i);
            int ry = top + (i - scroll) * ROW;
            boolean water = c.get("water").getAsBoolean();
            boolean owner = c.get("mineAsOwner").getAsBoolean();
            ctx.fill(x + 2, ry, x + w - 2, ry + ROW - 2, 0xFFE9EDF2);
            ctx.fill(x + 2, ry, x + 5, ry + ROW - 2, water ? 0xFF3F76E4 : 0xFFF1C40F);
            String who = owner ? "Du verkaufst an " + (c.get("customer").getAsString().isEmpty() ? "-"
                    : c.get("customer").getAsString()) : "Du kaufst von " + c.get("owner").getAsString();
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth((water ? "Wasser: " : "Strom: ") + who, w - 14), x + 8, ry + 2,
                    OsUi.DARK_TEXT);
            String unit = water ? "Eimer" : "100 Strom";
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(c.get("price").getAsInt() + " G je " + unit + " - "
                    + c.get("status").getAsString(), w - 14), x + 8, ry + 12, 0xFF5A6675);
            long used = c.get("used").getAsLong();
            String amount = water ? (used / 1000) + " Eimer" : used + " Strom";
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(amount + ", " + c.get("paid").getAsLong() + " G", w - 70),
                    x + 8, ry + 22, 0xFF5A6675);
            if (!c.get("customer").getAsString().isEmpty()) {
                OsUi.button(ctx, x + w - 58, ry + 19, 52, 11, "Kündigen", OsUi.inside(mx, my, x + w - 58, ry + 19, 52, 11),
                        0xFFC0392B);
            }
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        List<JsonObject> rows = rows();
        int i = scroll + (y - 18) / ROW;
        if (y < 18 || i < 0 || i >= rows.size()) {
            return true;
        }
        int ry = 18 + (i - scroll) * ROW;
        if (OsUi.inside(x, y, w - 58, ry + 19, 52, 11)) {
            os.send(PcPayloads.ACTION_CONTRACT_END, rows.get(i).get("key").getAsString(), "");
        }
        return true;
    }

    @Override
    public boolean scroll(int amount) {
        scroll = Math.max(0, scroll + amount);
        return true;
    }
}
