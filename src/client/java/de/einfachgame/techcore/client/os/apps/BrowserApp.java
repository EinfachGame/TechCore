package de.einfachgame.techcore.client.os.apps;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.einfachgame.techcore.client.os.AppInfo;
import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import de.einfachgame.techcore.client.os.TextBox;
import de.einfachgame.techcore.client.os.WebRenderer;
import de.einfachgame.techcore.computer.PcPayloads;
import java.util.ArrayList;
import java.util.List;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/**
 * Der TechNet-Browser: Webseiten anderer Spieler besuchen. Oben Zurück, Vor, Neu laden, Adresszeile, Lesezeichen und
 * Startseite. Die Startseite "TechSuche" listet alle Webseiten (nach Besuchen sortiert) und lässt sich durchsuchen.
 */
public class BrowserApp extends OsApp {

    private static final int BAR = 18;
    private static int counter;

    private final String tag = "b" + (++counter);
    private final TextBox address = new TextBox("", 60, false);
    private final TextBox search = new TextBox("", 30, false);
    private final TextBox guest = new TextBox("", 120, false);
    private final WebRenderer renderer = new WebRenderer();
    private final List<String> history = new ArrayList<>();
    private int historyIndex = -1;
    private int focus; // 0 = nichts, 1 = Adresse, 2 = Suche, 3 = Gästebuch
    private boolean loading;
    private int status = -1;
    private String current = "";
    private String title = "";
    private String body = "";
    private JsonObject extra = new JsonObject();
    private JsonArray directory = new JsonArray();
    private int scroll;
    private int pageH;
    private String confirm = "";
    private int reloadIn = -1;
    private String startAddress;

    public BrowserApp() {
        this("start");
    }

    public BrowserApp(String start) {
        this.startAddress = start == null || start.isBlank() ? "start" : start;
    }

    @Override
    protected void onOpen() {
        go(startAddress);
    }

    private String domain() {
        int slash = current.indexOf('/');
        String d = slash < 0 ? current : current.substring(0, slash);
        return d.endsWith(".tc") ? d : null;
    }

    /** Link auflösen: "seite" bleibt auf der Webseite, "name.tc/..." geht woanders hin. */
    private String resolve(String link) {
        String l = link.trim();
        if (l.startsWith("tech://")) {
            l = l.substring(7);
        }
        if (l.contains(".tc") || l.equalsIgnoreCase("start") && domain() == null) {
            return l;
        }
        String d = domain();
        if (d == null) {
            return l;
        }
        while (l.startsWith("/")) {
            l = l.substring(1);
        }
        return d + "/" + l;
    }

    public void go(String target) {
        String a = target.trim();
        if (a.isEmpty()) {
            a = "start";
        }
        if (historyIndex < history.size() - 1) {
            history.subList(historyIndex + 1, history.size()).clear();
        }
        history.add(a);
        historyIndex = history.size() - 1;
        load(a);
    }

    private void load(String a) {
        address.set(a.equals("start") ? "" : a);
        loading = true;
        confirm = "";
        scroll = 0;
        focus = 0;
        if (os != null) {
            os.send(PcPayloads.ACTION_WEB_GET, a, tag);
        }
    }

    @Override
    public void webResponse(PcPayloads.WebPage page) {
        if (!page.tag().equals(tag)) {
            return;
        }
        loading = false;
        status = page.status();
        current = page.address();
        title = page.title();
        body = page.body();
        extra = new JsonObject();
        if (status == 4) {
            try {
                directory = JsonParser.parseString(page.extra()).getAsJsonArray();
            } catch (RuntimeException e) {
                directory = new JsonArray();
            }
        } else if (!page.extra().isEmpty()) {
            try {
                extra = JsonParser.parseString(page.extra()).getAsJsonObject();
            } catch (RuntimeException e) {
                extra = new JsonObject();
            }
        }
        if (status != 4) {
            address.set(current);
        }
        window.setTitle(status == 4 ? "TechSuche" : title.isEmpty() ? "Browser" : title);
        // Verlauf merken (für die Startseite)
        if (status == 0) {
            JsonArray recent = WebRenderer.safeArray(os.storage().data, "webRecent");
            JsonArray next = new JsonArray();
            next.add(current);
            for (JsonElement e : recent) {
                if (!e.getAsString().equals(current) && next.size() < 6) {
                    next.add(e.getAsString());
                }
            }
            os.storage().data.add("webRecent", next);
            os.save();
        }
    }

    @Override
    public void tick() {
        if (reloadIn > 0 && --reloadIn == 0) {
            reloadIn = -1;
            os.send(PcPayloads.ACTION_WEB_GET, current, tag);
        }
    }

    private JsonArray bookmarks() {
        return WebRenderer.safeArray(os.storage().data, "bookmarks");
    }

    private boolean bookmarked() {
        for (JsonElement e : bookmarks()) {
            if (e.getAsString().equals(current)) {
                return true;
            }
        }
        return false;
    }

    private void toggleBookmark() {
        if (status != 0) {
            return;
        }
        JsonArray b = bookmarks();
        JsonArray next = new JsonArray();
        boolean removed = false;
        for (JsonElement e : b) {
            if (e.getAsString().equals(current)) {
                removed = true;
            } else {
                next.add(e);
            }
        }
        if (!removed && next.size() < 20) {
            next.add(current);
        }
        os.storage().data.add("bookmarks", next);
        os.save();
        os.toast(removed ? "Lesezeichen entfernt" : "Lesezeichen gespeichert");
    }

    // ------------------------------------------------------------------ Zeichnen

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + BAR, 0xFFE9EDF2);
        ctx.fill(x, y + BAR - 1, x + w, y + BAR, 0xFFC9D1DA);
        String[] left = {"◀", "▶", "⟳"};
        for (int i = 0; i < 3; i++) {
            boolean enabled = i == 0 ? historyIndex > 0 : i != 1 || historyIndex < history.size() - 1;
            boolean hover = OsUi.inside(mx, my, x + 2 + i * 14, y + 3, 13, 12);
            if (hover && enabled) {
                OsUi.roundRect(ctx, x + 2 + i * 14, y + 3, 13, 12, 3, 0x30000000);
            }
            OsUi.centered(ctx, left[i], x + 8 + i * 14, y + 5, enabled ? 0xFF34495E : 0xFFB0B8C4);
        }
        int ax = x + 46;
        int aw = w - 46 - 32;
        OsUi.roundRect(ctx, ax, y + 3, aw, 12, 5, 0xFFFFFFFF);
        if (focus == 1) {
            address.render(ctx, OsUi.font(), ax + 2, y + 3, aw - 4, 12, true, OsUi.DARK_TEXT);
        } else {
            String shown = status == 4 || current.isEmpty() ? "TechSuche - Adresse eingeben" : "tech://" + current;
            boolean secure = status == 0;
            if (secure) {
                OsUi.text(ctx, "●", ax + 3, y + 5, 0xFF27AE60);
            }
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(shown, aw - 16), ax + (secure ? 11 : 4), y + 5,
                    status == 4 ? OsUi.SUBTLE : OsUi.DARK_TEXT);
        }
        boolean hb = OsUi.inside(mx, my, x + w - 30, y + 3, 13, 12);
        boolean hh = OsUi.inside(mx, my, x + w - 15, y + 3, 13, 12);
        OsUi.centered(ctx, bookmarked() ? "★" : "☆", x + w - 23, y + 5, bookmarked() ? 0xFFF1C40F
                : hb ? 0xFF1E6FD9 : 0xFF34495E);
        OsUi.centered(ctx, "⌂", x + w - 8, y + 5, hh ? 0xFF1E6FD9 : 0xFF34495E);
        if (loading) {
            int p = (int) ((System.currentTimeMillis() / 8) % (w + 40)) - 40;
            ctx.fill(x + Math.max(0, p), y + BAR - 2, x + Math.min(w, p + 40), y + BAR, 0xFF1E6FD9);
        }
        int top = y + BAR;
        int viewH = h - BAR;
        ctx.enableScissor(x, top, x + w, top + viewH);
        switch (status) {
            case 0 -> {
                renderer.render(ctx, body, x, top, w, viewH, scroll, mx, my, extra, os.economy(), confirm, guest,
                        focus == 3);
                pageH = renderer.height() + 12;
                int fy = top + renderer.height() - scroll;
                String foot = "Betrieben von " + (extra.has("owner") ? extra.get("owner").getAsString() : "?") + " · "
                        + (extra.has("visits") ? extra.get("visits").getAsLong() : 0) + " Besuche";
                ctx.fill(x, fy, x + w, fy + 12, 0x10000000);
                OsUi.centered(ctx, OsUi.font().plainSubstrByWidth(foot, w - 8), x + w / 2, fy + 2, 0xFF8C99A8);
            }
            case 4 -> drawStart(ctx, x, top, w, viewH, mx, my);
            case -1 -> OsUi.centered(ctx, "Lädt ...", x + w / 2, top + 30, OsUi.SUBTLE);
            default -> drawError(ctx, x, top, w, viewH, mx, my);
        }
        ctx.disableScissor();
        // Bildlaufleiste
        if (pageH > viewH) {
            int bh = Math.max(10, viewH * viewH / pageH);
            int byy = top + (viewH - bh) * scroll / Math.max(1, pageH - viewH);
            ctx.fill(x + w - 3, byy, x + w - 1, byy + bh, 0x60000000);
        }
    }

    private void drawError(GuiGraphicsExtractor ctx, int x, int top, int w, int h, int mx, int my) {
        ctx.fill(x, top, x + w, top + h, 0xFFF7F9FB);
        String big;
        String text;
        switch (status) {
            case 1 -> {
                big = "404";
                text = "Diese Seite gibt es nicht. Prüfe die Adresse oder suche auf der Startseite.";
            }
            case 2 -> {
                big = "⏻";
                text = "Der Webserver dieser Seite ist aus (kein Strom). Versuch es später nochmal.";
            }
            case 3 -> {
                big = "✕";
                text = "Kein Netz: Ein Funkmast mit Strom muss in Reichweite sein.";
            }
            default -> {
                big = "?";
                text = "Unbekannter Fehler.";
            }
        }
        ctx.pose().pushMatrix();
        ctx.pose().translate(x + w / 2f, top + 16f);
        ctx.pose().scale(3f, 3f);
        OsUi.centered(ctx, big, 0, 0, 0xFF95A5A6);
        ctx.pose().popMatrix();
        OsUi.wrapped(ctx, text, x + 10, top + 50, w - 20, OsUi.DARK_TEXT);
        boolean hover = OsUi.inside(mx, my, x + w / 2 - 45, top + 84, 90, 15);
        OsUi.roundRect(ctx, x + w / 2 - 45, top + 84, 90, 15, 5, hover ? 0xFF2E86DE : 0xFF1E6FD9);
        OsUi.centered(ctx, "Zur Startseite", x + w / 2, top + 88, 0xFFFFFFFF);
        pageH = 0;
    }

    private List<JsonObject> filtered() {
        List<JsonObject> out = new ArrayList<>();
        String q = search.text.trim().toLowerCase();
        for (JsonElement e : directory) {
            JsonObject o = e.getAsJsonObject();
            if (q.isEmpty() || o.get("d").getAsString().contains(q) || o.get("t").getAsString().toLowerCase().contains(q)
                    || o.get("o").getAsString().toLowerCase().contains(q)) {
                out.add(o);
            }
        }
        return out;
    }

    private void drawStart(GuiGraphicsExtractor ctx, int x, int top, int w, int h, int mx, int my) {
        ctx.fillGradient(x, top, x + w, top + h, 0xFFFFFFFF, 0xFFEFF4FA);
        int y = top + 8 - scroll;
        // Logo in bunten Buchstaben
        String logo = "TechSuche";
        int[] colors = {0xFF1E6FD9, 0xFFC0392B, 0xFFF1C40F, 0xFF1E6FD9, 0xFF27AE60, 0xFFC0392B, 0xFF8E44AD,
                0xFFE67E22, 0xFF1E6FD9};
        int lw = OsUi.font().width(logo) * 2;
        ctx.pose().pushMatrix();
        ctx.pose().translate(x + (w - lw) / 2f, y);
        ctx.pose().scale(2f, 2f);
        int cx = 0;
        for (int i = 0; i < logo.length(); i++) {
            String c = String.valueOf(logo.charAt(i));
            OsUi.text(ctx, c, cx, 0, colors[i]);
            cx += OsUi.font().width(c);
        }
        ctx.pose().popMatrix();
        y += 22;
        int sw = Math.min(w - 16, 220);
        int sx = x + (w - sw) / 2;
        OsUi.roundRect(ctx, sx - 1, y - 1, sw + 2, 16, 7, 0xFFC9D1DA);
        OsUi.roundRect(ctx, sx, y, sw, 14, 6, 0xFFFFFFFF);
        search.render(ctx, OsUi.font(), sx + 4, y + 1, sw - 8, 12, focus == 2, OsUi.DARK_TEXT);
        ctx.fill(sx + 4, y + 1, sx + 5, y + 13, 0xFFFFFFFF);
        if (search.text.isEmpty() && focus != 2) {
            OsUi.text(ctx, "⌕ Webseiten durchsuchen ...", sx + 8, y + 3, OsUi.SUBTLE);
        }
        y += 22;
        // Lesezeichen und zuletzt besucht
        JsonArray bm = bookmarks();
        JsonArray recent = WebRenderer.safeArray(os.storage().data, "webRecent");
        y = chips(ctx, x, y, w, mx, my, "★ Lesezeichen", bm);
        y = chips(ctx, x, y, w, mx, my, "↺ Zuletzt besucht", recent);
        OsUi.text(ctx, "Alle Webseiten (" + directory.size() + ")", x + 8, y, 0xFF5D6D7E);
        y += 12;
        List<JsonObject> list = filtered();
        if (list.isEmpty()) {
            OsUi.wrapped(ctx, directory.isEmpty() ? "Noch keine Webseiten im TechNet. Bau die erste im Web-Baukasten!"
                    : "Nichts gefunden.", x + 8, y, w - 16, OsUi.SUBTLE);
            y += 22;
        }
        for (JsonObject o : list) {
            if (y > top + h) {
                y += 26;
                continue;
            }
            boolean hover = OsUi.inside(mx, my, x + 6, y, w - 12, 24);
            OsUi.roundRect(ctx, x + 6, y, w - 12, 24, 5, hover ? 0xFFE3EEFB : 0xFFFFFFFF);
            boolean on = o.get("on").getAsBoolean();
            ctx.fill(x + 11, y + 5, x + 14, y + 8, on ? 0xFF27AE60 : 0xFFC0392B);
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(o.get("t").getAsString(), w - 40), x + 18, y + 3, 0xFF1E6FD9);
            String sub = o.get("d").getAsString() + " · " + o.get("o").getAsString() + " · " + o.get("v").getAsLong()
                    + " Besuche";
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(sub, w - 28), x + 11, y + 13, 0xFF27AE60);
            y += 26;
        }
        y += 6;
        boolean hb = OsUi.inside(mx, my, x + 8, y, w - 16, 16);
        OsUi.roundRect(ctx, x + 8, y, w - 16, 16, 6, hb ? 0xFF2E86DE : 0xFF1E6FD9);
        OsUi.centered(ctx, "✎ Eigene Webseite bauen", x + w / 2, y + 4, 0xFFFFFFFF);
        y += 22;
        pageH = y - (top + 8 - scroll);
    }

    private int chips(GuiGraphicsExtractor ctx, int x, int y, int w, int mx, int my, String label, JsonArray items) {
        if (items.isEmpty()) {
            return y;
        }
        OsUi.text(ctx, label, x + 8, y, 0xFF5D6D7E);
        y += 11;
        int cx = x + 8;
        for (JsonElement e : items) {
            String s = e.getAsString();
            int cw = Math.min(w - 16, OsUi.font().width(s) + 10);
            if (cx + cw > x + w - 8) {
                cx = x + 8;
                y += 15;
            }
            boolean hover = OsUi.inside(mx, my, cx, y, cw, 13);
            OsUi.roundRect(ctx, cx, y, cw, 13, 6, hover ? 0xFFD6E6F8 : 0xFFE9EDF2);
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(s, cw - 8), cx + 5, y + 3, 0xFF34495E);
            cx += cw + 4;
        }
        return y + 19;
    }

    // ------------------------------------------------------------------ Bedienung

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        if (y < BAR) {
            focus = 0;
            if (x >= 2 && x < 44) {
                int i = (x - 2) / 14;
                if (i == 0 && historyIndex > 0) {
                    historyIndex--;
                    load(history.get(historyIndex));
                } else if (i == 1 && historyIndex < history.size() - 1) {
                    historyIndex++;
                    load(history.get(historyIndex));
                } else if (i == 2) {
                    load(history.isEmpty() ? "start" : history.get(historyIndex));
                }
            } else if (x >= w - 30 && x < w - 17) {
                toggleBookmark();
            } else if (x >= w - 15) {
                go("start");
            } else if (x >= 46) {
                focus = 1;
                address.cursor = address.text.length();
            }
            os.clickSound();
            return true;
        }
        int py = y - BAR;
        if (status == 0) {
            String hit = renderer.hitAt(x, py, scroll);
            focus = 0;
            if (hit == null) {
                confirm = "";
                return true;
            }
            os.clickSound();
            if (hit.startsWith("link:")) {
                go(resolve(hit.substring(5)));
            } else if (hit.startsWith("buy:") || hit.startsWith("pay:")) {
                if (confirm.equals(hit)) {
                    confirm = "";
                    if (hit.startsWith("buy:")) {
                        os.send(PcPayloads.ACTION_MARKET_BUY, hit.substring(4), "");
                    } else if (domain() != null) {
                        os.send(PcPayloads.ACTION_WEB_PAY, domain(), hit.substring(4));
                    }
                } else {
                    confirm = hit; // zweiter Klick bestätigt
                }
            } else if (hit.startsWith("item:")) {
                os.toast(hit.substring(5));
            } else if (hit.equals("guestfocus")) {
                focus = 3;
                guest.cursor = guest.text.length();
            } else if (hit.equals("guestsend")) {
                sendGuest();
            }
            return true;
        }
        if (status == 4) {
            clickStart(x, py, w);
            return true;
        }
        if (status >= 1 && OsUi.inside(x, py, w / 2 - 45, 84, 90, 15)) {
            go("start");
        }
        return true;
    }

    private void sendGuest() {
        if (guest.text.isBlank() || domain() == null) {
            return;
        }
        os.send(PcPayloads.ACTION_WEB_GUESTBOOK, domain(), guest.text.trim());
        guest.set("");
        focus = 0;
        reloadIn = 8;
    }

    private void clickStart(int x, int py, int w) {
        // gleiche Aufteilung wie drawStart (relativ, mit Scrollen)
        int y = 8 - scroll + 22;
        int sw = Math.min(w - 16, 220);
        int sx = (w - sw) / 2;
        if (OsUi.inside(x, py, sx, y, sw, 14)) {
            focus = 2;
            return;
        }
        focus = 0;
        y += 22;
        for (JsonArray items : new JsonArray[]{bookmarks(), WebRenderer.safeArray(os.storage().data, "webRecent")}) {
            if (items.isEmpty()) {
                continue;
            }
            y += 11;
            int cx = 8;
            for (JsonElement e : items) {
                String s = e.getAsString();
                int cw = Math.min(w - 16, OsUi.font().width(s) + 10);
                if (cx + cw > w - 8) {
                    cx = 8;
                    y += 15;
                }
                if (OsUi.inside(x, py, cx, y, cw, 13)) {
                    os.clickSound();
                    go(s);
                    return;
                }
                cx += cw + 4;
            }
            y += 19;
        }
        y += 12;
        List<JsonObject> list = filtered();
        if (list.isEmpty()) {
            y += 22;
        }
        for (JsonObject o : list) {
            if (OsUi.inside(x, py, 6, y, w - 12, 24)) {
                os.clickSound();
                go(o.get("d").getAsString());
                return;
            }
            y += 26;
        }
        y += 6;
        if (OsUi.inside(x, py, 8, y, w - 16, 16)) {
            AppInfo b = AppInfo.byId("webbuilder");
            if (b != null) {
                os.open(b);
            }
        }
    }

    @Override
    public boolean scroll(int amount) {
        int viewH = window.contentHeight() - BAR;
        scroll = Math.max(0, Math.min(Math.max(0, pageH - viewH), scroll + amount * 20));
        return true;
    }

    @Override
    public boolean key(KeyEvent input) {
        int k = input.key();
        boolean enter = k == InputConstants.KEY_RETURN || k == InputConstants.KEY_NUMPADENTER;
        if (focus == 1) {
            if (enter) {
                go(address.text.isBlank() ? "start" : address.text);
                return true;
            }
            return address.key(input);
        }
        if (focus == 2) {
            if (enter) {
                List<JsonObject> list = filtered();
                if (search.text.contains(".tc")) {
                    go(search.text.trim());
                } else if (list.size() == 1) {
                    go(list.get(0).get("d").getAsString());
                }
                return true;
            }
            boolean r = search.key(input);
            scroll = 0;
            return r;
        }
        if (focus == 3) {
            if (enter) {
                sendGuest();
                return true;
            }
            return guest.key(input);
        }
        if (k == InputConstants.KEY_DOWN || k == InputConstants.KEY_PAGEDOWN) {
            return scroll(k == InputConstants.KEY_PAGEDOWN ? 5 : 1);
        }
        if (k == InputConstants.KEY_UP || k == InputConstants.KEY_PAGEUP) {
            return scroll(k == InputConstants.KEY_PAGEUP ? -5 : -1);
        }
        if (k == InputConstants.KEY_BACKSPACE && historyIndex > 0) {
            historyIndex--;
            load(history.get(historyIndex));
            return true;
        }
        return false;
    }

    @Override
    public boolean chr(CharacterEvent input) {
        return switch (focus) {
            case 1 -> address.chr(input);
            case 2 -> {
                scroll = 0;
                yield search.chr(input);
            }
            case 3 -> guest.chr(input);
            default -> false;
        };
    }
}
