package de.einfachgame.techcore.client.os.apps;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import de.einfachgame.techcore.client.os.TextBox;
import de.einfachgame.techcore.computer.PcPayloads;
import java.util.ArrayList;
import java.util.List;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.item.ItemStack;

/**
 * TechBay: der Marktplatz. Kaufen (Angebote anderer), Meine (eigene Angebote zurücknehmen), Verkaufen (Gegenstand
 * direkt aus dem Inventar auswählen, Anzahl und Preis festlegen).
 */
public class TechBayApp extends OsApp {

    private static final int ROW = 22;
    private int tab;
    private int scroll;
    private final TextBox price = new TextBox("", 9, false);
    private final TextBox search = new TextBox("", 20, false);
    private boolean searchFocus;
    private int confirm = -1;

    private List<JsonObject> rows() {
        List<JsonObject> out = new ArrayList<>();
        JsonObject e = os.economy();
        if (!e.has("listings")) {
            return out;
        }
        String q = search.text.trim().toLowerCase();
        for (JsonElement el : e.getAsJsonArray("listings")) {
            JsonObject l = el.getAsJsonObject();
            boolean mine = l.get("mine").getAsBoolean();
            if ((tab == 0 && mine) || (tab == 1 && !mine)) {
                continue;
            }
            if (tab == 0 && !q.isEmpty() && !l.get("name").getAsString().toLowerCase().contains(q)) {
                continue;
            }
            out.add(l);
        }
        return out;
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        JsonObject e = os.economy();
        long balance = e.has("balance") ? e.get("balance").getAsLong() : 0;
        ctx.fill(x, y, x + w, y + 16, 0xFFE67E22);
        OsUi.text(ctx, "TechBay", x + 5, y + 4, 0xFFFFFFFF);
        String b = balance + " G";
        OsUi.text(ctx, b, x + w - 5 - OsUi.font().width(b), y + 4, 0xFFFFFFFF);
        String[] tabs = {"Kaufen", "Meine", "Verkaufen"};
        int tw = w / 3;
        for (int i = 0; i < 3; i++) {
            boolean sel = tab == i;
            ctx.fill(x + i * tw, y + 16, x + (i + 1) * tw, y + 29, sel ? OsUi.WINDOW_BG : OsUi.PANEL);
            OsUi.centered(ctx, tabs[i], x + i * tw + tw / 2, y + 19, sel ? 0xFFE67E22 : OsUi.SUBTLE);
        }
        int cy = y + 32;
        if (tab == 2) {
            renderSell(ctx, x, cy, w, mx, my);
            return;
        }
        if (tab == 0) {
            search.render(ctx, OsUi.font(), x + 4, cy, w - 8, 13, searchFocus && os.isFocused(window), OsUi.DARK_TEXT);
            if (search.text.isEmpty() && !searchFocus) {
                OsUi.text(ctx, "Suchen ...", x + 8, cy + 3, OsUi.SUBTLE);
            }
            cy += 16;
        }
        List<JsonObject> rows = rows();
        int visible = Math.max(1, (y + h - cy) / ROW);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, rows.size() - visible)));
        if (rows.isEmpty()) {
            OsUi.text(ctx, tab == 0 ? "Keine Angebote." : "Du verkaufst gerade nichts.", x + 6, cy + 4, OsUi.SUBTLE);
        }
        for (int i = scroll; i < Math.min(rows.size(), scroll + visible); i++) {
            JsonObject l = rows.get(i);
            int ry = cy + (i - scroll) * ROW;
            if (i % 2 == 0) {
                ctx.fill(x, ry, x + w, ry + ROW, 0xFFE9EDF2);
            }
            String name = l.get("count").getAsInt() + "x " + l.get("name").getAsString();
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(name, w - 64), x + 4, ry + 3, OsUi.DARK_TEXT);
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth("von " + l.get("seller").getAsString(), w - 64), x + 4, ry + 12,
                    OsUi.SUBTLE);
            int id = l.get("id").getAsInt();
            String label = tab == 1 ? "Zurück" : (confirm == id ? "Sicher?" : l.get("price").getAsLong() + " G");
            int bx = x + w - 58;
            OsUi.button(ctx, bx, ry + 4, 54, 14, label, OsUi.inside(mx, my, bx, ry + 4, 54, 14),
                    tab == 1 ? 0xFF7F8C8D : (confirm == id ? 0xFFC0392B : 0xFF27AE60));
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        if (y >= 16 && y < 29) {
            tab = Math.min(2, x / Math.max(1, w / 3));
            scroll = 0;
            confirm = -1;
            return true;
        }
        int cy = 32;
        if (tab == 2) {
            clickSell(x, y, cy, w);
            return true;
        }
        if (tab == 0) {
            searchFocus = y >= cy && y < cy + 13;
            if (searchFocus) {
                return true;
            }
            cy += 16;
        }
        List<JsonObject> rows = rows();
        int i = scroll + (y - cy) / ROW;
        if (y < cy || i < 0 || i >= rows.size()) {
            confirm = -1;
            return true;
        }
        int ry = cy + (i - scroll) * ROW;
        int id = rows.get(i).get("id").getAsInt();
        if (OsUi.inside(x, y, w - 58, ry + 4, 54, 14)) {
            if (tab == 1) {
                os.send(PcPayloads.ACTION_MARKET_CANCEL, String.valueOf(id), "");
            } else if (confirm == id) {
                os.send(PcPayloads.ACTION_MARKET_BUY, String.valueOf(id), "");
                confirm = -1;
            } else {
                confirm = id; // zweiter Klick kauft
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ Verkaufen aus dem Inventar

    private int selected = -1;
    private int amount = 1;

    /** Inventarplätze in Anzeige-Reihenfolge (oben Rucksack, unten Schnellleiste). */
    private static int slotAt(int index) {
        return index < 27 ? index + 9 : index - 27;
    }

    private static ItemStack stack(int slot) {
        var p = Minecraft.getInstance().player;
        return p == null || slot < 0 ? ItemStack.EMPTY : p.getInventory().getItem(slot);
    }

    private int gridX(int w) {
        return Math.max(2, (w - 9 * 18) / 2);
    }

    private void renderSell(GuiGraphicsExtractor ctx, int x, int cy, int w, int mx, int my) {
        OsUi.text(ctx, "Was willst du verkaufen?", x + 6, cy, OsUi.DARK_TEXT);
        int gx = x + gridX(w);
        int gy = cy + 11;
        for (int i = 0; i < 36; i++) {
            int sx = gx + (i % 9) * 18;
            int sy = gy + (i / 9) * 18 + (i >= 27 ? 3 : 0);
            int slot = slotAt(i);
            ItemStack st = stack(slot);
            boolean sel = slot == selected;
            boolean hover = OsUi.inside(mx, my, sx, sy, 18, 18);
            ctx.fill(sx, sy, sx + 18, sy + 18, sel ? 0xFFE67E22 : 0xFF8B8B8B);
            ctx.fill(sx + 1, sy + 1, sx + 17, sy + 17, sel ? 0xFFFAD7A0 : hover ? 0xFFC6C6C6 : 0xFFB0B0B0);
            if (!st.isEmpty()) {
                ctx.item(st, sx + 1, sy + 1);
                if (st.getCount() > 1) {
                    String c = String.valueOf(st.getCount());
                    ctx.text(OsUi.font(), c, sx + 18 - OsUi.font().width(c), sy + 10, 0xFFFFFFFF, true);
                }
            }
        }
        int iy = gy + 4 * 18 + 6;
        ItemStack st = stack(selected);
        if (st.isEmpty() || st.getItem() instanceof de.einfachgame.techcore.economy.SmartphoneItem
                && st == de.einfachgame.techcore.economy.SmartphoneItem.held(Minecraft.getInstance().player)) {
            selected = -1;
            OsUi.text(ctx, "Klick einen Gegenstand an.", x + 6, iy + 4, OsUi.SUBTLE);
        } else {
            amount = Math.max(1, Math.min(amount, st.getCount()));
            ctx.item(st, x + 6, iy);
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(st.getHoverName().getString(), w - 110), x + 26, iy + 4,
                    OsUi.DARK_TEXT);
            int bx = x + w - 82;
            OsUi.button(ctx, bx, iy + 1, 14, 14, "-", OsUi.inside(mx, my, bx, iy + 1, 14, 14), 0xFFE67E22);
            OsUi.centered(ctx, String.valueOf(amount), bx + 25, iy + 4, OsUi.DARK_TEXT);
            OsUi.button(ctx, bx + 36, iy + 1, 14, 14, "+", OsUi.inside(mx, my, bx + 36, iy + 1, 14, 14), 0xFFE67E22);
            OsUi.button(ctx, bx + 52, iy + 1, 26, 14, "Alle", OsUi.inside(mx, my, bx + 52, iy + 1, 26, 14), 0xFFE67E22);
        }
        int py = iy + 20;
        OsUi.text(ctx, "Preis:", x + 6, py + 3, OsUi.DARK_TEXT);
        price.render(ctx, OsUi.font(), x + 40, py, w - 110, 13, os.isFocused(window), OsUi.DARK_TEXT);
        if (price.text.isEmpty()) {
            OsUi.text(ctx, "Groschen", x + 44, py + 3, OsUi.SUBTLE);
        }
        OsUi.button(ctx, x + w - 66, py, 60, 13, "Einstellen", OsUi.inside(mx, my, x + w - 66, py, 60, 13), 0xFFE67E22);
    }

    private void clickSell(int x, int y, int cy, int w) {
        int gx = gridX(w);
        int gy = cy + 11;
        for (int i = 0; i < 36; i++) {
            int sx = gx + (i % 9) * 18;
            int sy = gy + (i / 9) * 18 + (i >= 27 ? 3 : 0);
            if (OsUi.inside(x, y, sx, sy, 18, 18)) {
                int slot = slotAt(i);
                if (!stack(slot).isEmpty()) {
                    selected = slot;
                    amount = stack(slot).getCount();
                    os.clickSound();
                }
                return;
            }
        }
        int iy = gy + 4 * 18 + 6;
        int bx = w - 82;
        if (selected >= 0 && y >= iy + 1 && y < iy + 15) {
            if (x >= bx && x < bx + 14) {
                amount = Math.max(1, amount - 1);
            } else if (x >= bx + 36 && x < bx + 50) {
                amount++;
            } else if (x >= bx + 52 && x < bx + 78) {
                amount = stack(selected).getCount();
            }
            return;
        }
        int py = iy + 20;
        if (OsUi.inside(x, y, w - 66, py, 60, 13)) {
            sell();
        }
    }

    private void sell() {
        if (selected < 0 || stack(selected).isEmpty()) {
            os.toast("Erst einen Gegenstand auswählen");
            return;
        }
        if (price.text.isBlank()) {
            os.toast("Preis eingeben");
            return;
        }
        os.send(PcPayloads.ACTION_MARKET_SELL, selected + ":" + amount, price.text.trim());
        price.text = "";
        price.cursor = 0;
        selected = -1;
    }

    @Override
    public boolean scroll(int amount) {
        scroll = Math.max(0, scroll + amount);
        return true;
    }

    @Override
    public boolean key(KeyEvent input) {
        if (tab == 2) {
            if (input.key() == InputConstants.KEY_RETURN) {
                sell();
                return true;
            }
            return price.key(input);
        }
        if (tab == 0 && searchFocus) {
            return search.key(input);
        }
        return false;
    }

    @Override
    public boolean chr(CharacterEvent input) {
        if (tab == 2) {
            return !input.codepointAsString().matches("[0-9]") || price.chr(input);
        }
        if (tab == 0 && searchFocus) {
            return search.chr(input);
        }
        return false;
    }
}
