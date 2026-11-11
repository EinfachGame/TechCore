package de.einfachgame.techcore.client.os.apps;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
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
 * Web-Baukasten: eigene Webseiten im TechNet anlegen und bearbeiten. Mit Bausteinen (Überschrift, Text, Knopf, Bild,
 * Kaufen-Knopf, Gästebuch ...) wird TechML geschrieben; die Vorschau zeigt, wie die Seite aussieht.
 */
public class WebBuilderApp extends OsApp {

    private enum View { LIST, NEW, SITE, EDIT, SERVERS }

    private static final String[][] SNIPPETS = {
            {"H1", "# Großer Titel"}, {"H2", "## Überschrift"}, {"Text", "Hier steht dein Text. **Fett** geht auch."},
            {"•", "- Listenpunkt"}, {"Box", "> Wichtiger Hinweis"}, {"Link", "[Linktext](ueber)"},
            {"Knopf", "[knopf:Klick mich](ueber)"}, {"Bild", "[bild:diamond]"}, {"Bilder", "[bilder:iron_ingot,gold_ingot,diamond]"},
            {"Farbe", "[farbe:#C0392B]"}, {"Hg", "[hintergrund:#EAF2FB]"}, {"Mitte", "[mitte]"}, {"Links", "[links]"},
            {"Linie", "---"}, {"Kaufen", "[kaufen:%ID%]"}, {"Zahlen", "[bezahlen:10:Spenden]"}, {"Gäste", "[gaestebuch]"}};

    private View view = View.LIST;
    private JsonObject mine = new JsonObject();
    private boolean loaded;
    private String site = "";
    private String page = "";
    private final TextBox newName = new TextBox("", 20, false);
    private final TextBox newTitle = new TextBox("", 40, false);
    private final TextBox pageName = new TextBox("", 24, false);
    private final TextBox titleBox = new TextBox("", 40, false);
    private final TextBox editor = new TextBox("", 6000, true);
    private int focus; // 1 Name, 2 Titel, 3 Seitenname, 4 Titel ändern, 5 Editor
    private boolean preview;
    private boolean dirty;
    private boolean waitingSource;
    private int scroll;
    private int previewScroll;
    private String confirmDelete = "";
    private final WebRenderer renderer = new WebRenderer();

    @Override
    protected void onOpen() {
        os.send(PcPayloads.ACTION_WEB_MY, "", "");
    }

    @Override
    public void webResponse(PcPayloads.WebPage p) {
        if (p.status() == 5) {
            try {
                mine = JsonParser.parseString(p.extra()).getAsJsonObject();
            } catch (RuntimeException e) {
                mine = new JsonObject();
            }
            loaded = true;
            if (view == View.NEW && siteObj(normalized(newName.text)) != null) {
                site = normalized(newName.text);
                view = View.SITE;
            }
            if ((view == View.SITE || view == View.EDIT) && siteObj(site) == null) {
                view = View.LIST;
            }
        } else if (p.status() == 6 && p.tag().equals("edit") && waitingSource) {
            waitingSource = false;
            editor.set(p.body());
            editor.cursor = 0;
            dirty = false;
        }
    }

    private static String normalized(String name) {
        String n = name.trim().toLowerCase();
        return n.endsWith(".tc") ? n : n + ".tc";
    }

    private JsonObject siteObj(String d) {
        for (JsonElement e : WebRenderer.safeArray(mine, "sites")) {
            if (e.getAsJsonObject().get("d").getAsString().equals(d)) {
                return e.getAsJsonObject();
            }
        }
        return null;
    }

    private List<String> pages() {
        List<String> out = new ArrayList<>();
        JsonObject s = siteObj(site);
        if (s != null) {
            for (JsonElement e : s.getAsJsonArray("pages")) {
                out.add(e.getAsString());
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ Zeichnen

    private void header(GuiGraphicsExtractor ctx, int x, int y, int w, String title, boolean back, int mx, int my) {
        ctx.fill(x, y, x + w, y + 16, 0xFF16A085);
        int tx = x + 5;
        if (back) {
            boolean h = OsUi.inside(mx, my, x, y, 16, 16);
            if (h) {
                ctx.fill(x, y, x + 16, y + 16, 0x30FFFFFF);
            }
            OsUi.text(ctx, "‹", x + 6, y + 4, 0xFFFFFFFF);
            tx = x + 18;
        }
        OsUi.text(ctx, OsUi.font().plainSubstrByWidth(title, w - tx + x - 4), tx, y + 4, 0xFFFFFFFF);
    }

    private boolean button(GuiGraphicsExtractor ctx, int x, int y, int w, int h, String label, int color, int mx, int my) {
        boolean hover = OsUi.inside(mx, my, x, y, w, h);
        OsUi.roundRect(ctx, x, y, w, h, 4, hover ? OsUi.lighter(color, 0.2f) : color);
        OsUi.centered(ctx, OsUi.font().plainSubstrByWidth(label, w - 4), x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        return hover;
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + h, 0xFFF4F7FA);
        switch (view) {
            case LIST -> renderList(ctx, x, y, w, h, mx, my);
            case NEW -> renderNew(ctx, x, y, w, h, mx, my);
            case SITE -> renderSite(ctx, x, y, w, h, mx, my);
            case EDIT -> renderEdit(ctx, x, y, w, h, mx, my);
            case SERVERS -> renderServers(ctx, x, y, w, h, mx, my);
        }
    }

    private void tabs(GuiGraphicsExtractor ctx, int x, int y, int w, int mx, int my) {
        String[] t = {"Webseiten", "Server"};
        int tw = w / 2;
        for (int i = 0; i < 2; i++) {
            boolean sel = (i == 0) == (view == View.LIST);
            ctx.fill(x + i * tw, y, x + (i + 1) * tw, y + 13, sel ? 0xFFF4F7FA : 0xFFDDE3EA);
            if (sel) {
                ctx.fill(x + i * tw, y + 11, x + (i + 1) * tw, y + 13, 0xFF16A085);
            }
            OsUi.centered(ctx, t[i], x + i * tw + tw / 2, y + 3, sel ? 0xFF16A085 : OsUi.SUBTLE);
        }
    }

    private void renderList(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        header(ctx, x, y, w, "✎ Web-Baukasten", false, mx, my);
        tabs(ctx, x, y + 16, w, mx, my);
        int cy = y + 33;
        if (!loaded) {
            OsUi.text(ctx, "Lädt ...", x + 8, cy, OsUi.SUBTLE);
            return;
        }
        JsonArray sites = WebRenderer.safeArray(mine, "sites");
        int cap = mine.has("capacity") ? mine.get("capacity").getAsInt() : 0;
        OsUi.text(ctx, "Plätze: " + sites.size() + " von " + cap, x + 8, cy, OsUi.SUBTLE);
        cy += 12;
        int list0 = cy;
        int rowH = 28;
        int visible = Math.max(1, (y + h - 24 - cy) / rowH);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, sites.size() - visible)));
        for (int i = scroll; i < Math.min(sites.size(), scroll + visible); i++) {
            JsonObject s = sites.get(i).getAsJsonObject();
            int ry = list0 + (i - scroll) * rowH;
            boolean hover = OsUi.inside(mx, my, x + 6, ry, w - 12, rowH - 3);
            OsUi.roundRect(ctx, x + 6, ry, w - 12, rowH - 3, 5, hover ? 0xFFE3F4F0 : 0xFFFFFFFF);
            boolean on = s.get("on").getAsBoolean();
            ctx.fill(x + 11, ry + 5, x + 14, ry + 8, on ? 0xFF27AE60 : 0xFFC0392B);
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(s.get("t").getAsString(), w - 32), x + 18, ry + 3,
                    OsUi.DARK_TEXT);
            String sub = s.get("d").getAsString() + " · " + s.get("v").getAsLong() + " Besuche · "
                    + s.get("income").getAsLong() + " G";
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(sub, w - 24), x + 11, ry + 13, 0xFF16A085);
        }
        if (sites.isEmpty()) {
            OsUi.wrapped(ctx, cap == 0 ? "Du hast noch keinen Webserver. Setz einen Webserver-Block und schließ Strom an."
                    : "Noch keine Webseite. Leg los!", x + 8, cy, w - 16, OsUi.DARK_TEXT);
        }
        button(ctx, x + 6, y + h - 20, w - 12, 15, "+ Neue Webseite", sites.size() < cap ? 0xFF16A085 : 0xFF95A5A6,
                mx, my);
    }

    private void renderServers(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        header(ctx, x, y, w, "✎ Web-Baukasten", false, mx, my);
        tabs(ctx, x, y + 16, w, mx, my);
        int cy = y + 36;
        int servers = mine.has("servers") ? mine.get("servers").getAsInt() : 0;
        int powered = mine.has("powered") ? mine.get("powered").getAsInt() : 0;
        OsUi.roundRect(ctx, x + 6, cy, w - 12, 40, 6, 0xFFFFFFFF);
        // kleines Server-Symbol
        for (int i = 0; i < 3; i++) {
            ctx.fill(x + 12, cy + 6 + i * 10, x + 34, cy + 14 + i * 10, 0xFF2C3E50);
            ctx.fill(x + 30, cy + 9 + i * 10, x + 32, cy + 11 + i * 10, i < powered ? 0xFF2ECC71 : 0xFFC0392B);
        }
        OsUi.text(ctx, "Webserver: " + servers, x + 42, cy + 8, OsUi.DARK_TEXT);
        OsUi.text(ctx, "mit Strom: " + powered, x + 42, cy + 22, powered > 0 ? 0xFF27AE60 : 0xFFC0392B);
        cy += 48;
        OsUi.wrapped(ctx, "So geht's: Webserver bauen und hinstellen, mit Kabel an Strom anschließen (20 pro Sekunde). "
                + "Jeder Webserver hält 3 Webseiten online. Ohne Strom sind deine Seiten für andere offline.",
                x + 8, cy, w - 16, OsUi.DARK_TEXT);
    }

    private void renderNew(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        header(ctx, x, y, w, "Neue Webseite", true, mx, my);
        int cy = y + 22;
        OsUi.text(ctx, "Adresse:", x + 8, cy, OsUi.DARK_TEXT);
        newName.render(ctx, OsUi.font(), x + 8, cy + 10, w - 40, 13, focus == 1, OsUi.DARK_TEXT);
        OsUi.text(ctx, ".tc", x + w - 30, cy + 13, OsUi.DARK_TEXT);
        OsUi.text(ctx, "Titel:", x + 8, cy + 28, OsUi.DARK_TEXT);
        newTitle.render(ctx, OsUi.font(), x + 8, cy + 38, w - 16, 13, focus == 2, OsUi.DARK_TEXT);
        OsUi.wrapped(ctx, "Erlaubt: a-z, 0-9 und -. Beispiel: mein-shop", x + 8, cy + 56, w - 16, OsUi.SUBTLE);
        button(ctx, x + 8, cy + 80, w - 16, 15, "Erstellen", 0xFF16A085, mx, my);
    }

    private void renderSite(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        JsonObject s = siteObj(site);
        header(ctx, x, y, w, site, true, mx, my);
        if (s == null) {
            return;
        }
        int cy = y + 20;
        OsUi.text(ctx, "Titel:", x + 8, cy + 3, OsUi.DARK_TEXT);
        int tw = w - 70;
        titleBox.render(ctx, OsUi.font(), x + 36, cy, tw - 28, 13, focus == 4, OsUi.DARK_TEXT);
        if (focus != 4 && titleBox.text.isEmpty()) {
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(s.get("t").getAsString(), tw - 34), x + 39, cy + 3,
                    OsUi.SUBTLE);
        }
        button(ctx, x + w - 34, cy, 28, 13, "OK", 0xFF16A085, mx, my);
        cy += 18;
        int bw = (w - 16 - 4) / 2;
        button(ctx, x + 8, cy, bw, 14, "▶ Ansehen", 0xFF1E6FD9, mx, my);
        button(ctx, x + 12 + bw, cy, bw, 14, confirmDelete.equals(site) ? "Wirklich?" : "✕ Löschen",
                0xFFC0392B, mx, my);
        cy += 20;
        OsUi.text(ctx, "Seiten (" + pages().size() + "/20) · " + s.get("guests").getAsInt() + " Gästebuch", x + 8, cy,
                OsUi.SUBTLE);
        cy += 11;
        List<String> pages = pages();
        int rowH = 16;
        int visible = Math.max(1, (y + h - 22 - cy) / rowH);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, pages.size() - visible)));
        for (int i = scroll; i < Math.min(pages.size(), scroll + visible); i++) {
            int ry = cy + (i - scroll) * rowH;
            String p = pages.get(i);
            boolean hover = OsUi.inside(mx, my, x + 6, ry, w - 12, rowH - 2);
            OsUi.roundRect(ctx, x + 6, ry, w - 12, rowH - 2, 4, hover ? 0xFFE3F4F0 : 0xFFFFFFFF);
            OsUi.text(ctx, (p.equals("start") ? "⌂ " : "▤ ") + p, x + 11, ry + 3, OsUi.DARK_TEXT);
            if (!p.equals("start")) {
                boolean dh = OsUi.inside(mx, my, x + w - 22, ry + 1, 14, 12);
                OsUi.text(ctx, confirmDelete.equals(site + "/" + p) ? "?" : "✕", x + w - 17, ry + 3,
                        dh ? 0xFFC0392B : 0xFF95A5A6);
            }
        }
        int by = y + h - 19;
        pageName.render(ctx, OsUi.font(), x + 6, by, w - 70, 14, focus == 3, OsUi.DARK_TEXT);
        if (pageName.text.isEmpty() && focus != 3) {
            OsUi.text(ctx, "neue-seite", x + 10, by + 3, OsUi.SUBTLE);
        }
        button(ctx, x + w - 60, by, 54, 14, "+ Seite", 0xFF16A085, mx, my);
    }

    private int toolbarHeight(int w) {
        int cx = 4;
        int rows = 1;
        for (String[] s : SNIPPETS) {
            int bw = OsUi.font().width(s[0]) + 8;
            if (cx + bw > w - 4) {
                cx = 4;
                rows++;
            }
            cx += bw + 2;
        }
        return rows * 13 + 2;
    }

    private void renderEdit(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        header(ctx, x, y, w, site + "/" + page + (dirty ? " •" : ""), true, mx, my);
        // Knöpfe rechts im Kopf
        int hx = x + w - 92;
        button(ctx, hx, y + 2, 44, 12, preview ? "Code" : "Vorschau", 0xFF117864, mx, my);
        button(ctx, hx + 46, y + 2, 44, 12, "Speichern", dirty ? 0xFFE67E22 : 0xFF117864, mx, my);
        int ty = y + 17;
        int th = toolbarHeight(w);
        if (!preview) {
            int cx = x + 4;
            int cy = ty;
            for (String[] s : SNIPPETS) {
                int bw = OsUi.font().width(s[0]) + 8;
                if (cx + bw > x + w - 4) {
                    cx = x + 4;
                    cy += 13;
                }
                boolean hover = OsUi.inside(mx, my, cx, cy, bw, 12);
                OsUi.roundRect(ctx, cx, cy, bw, 12, 3, hover ? 0xFF16A085 : 0xFFDDE3EA);
                OsUi.text(ctx, s[0], cx + 4, cy + 2, hover ? 0xFFFFFFFF : 0xFF34495E);
                cx += bw + 2;
            }
        }
        int ey = preview ? ty : ty + th;
        int eh = y + h - ey - 10;
        if (waitingSource) {
            OsUi.text(ctx, "Lädt ...", x + 8, ey + 6, OsUi.SUBTLE);
            return;
        }
        if (preview) {
            ctx.enableScissor(x, ey, x + w, ey + eh + 10);
            renderer.render(ctx, editor.text, x, ey, w, eh + 10, previewScroll, mx, my, new JsonObject(),
                    os.economy(), "", null, false);
            ctx.disableScissor();
        } else {
            editor.render(ctx, OsUi.font(), x + 2, ey, w - 4, eh, focus == 5, OsUi.DARK_TEXT);
            String count = editor.text.length() + "/6000";
            OsUi.text(ctx, count, x + w - 4 - OsUi.font().width(count), y + h - 9, OsUi.SUBTLE);
            OsUi.text(ctx, "Strg+S speichert", x + 4, y + h - 9, OsUi.SUBTLE);
        }
    }

    // ------------------------------------------------------------------ Bedienung

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        int h = window.contentHeight();
        os.clickSound();
        if (view == View.LIST || view == View.SERVERS) {
            if (y >= 16 && y < 29) {
                view = x < w / 2 ? View.LIST : View.SERVERS;
                scroll = 0;
                os.send(PcPayloads.ACTION_WEB_MY, "", "");
                return true;
            }
            if (view == View.SERVERS) {
                return true;
            }
            if (OsUi.inside(x, y, 6, h - 20, w - 12, 15)) {
                view = View.NEW;
                newName.set("");
                newTitle.set("");
                focus = 1;
                return true;
            }
            JsonArray sites = WebRenderer.safeArray(mine, "sites");
            int i = scroll + (y - 45) / 28;
            if (y >= 45 && i >= 0 && i < sites.size()) {
                site = sites.get(i).getAsJsonObject().get("d").getAsString();
                view = View.SITE;
                scroll = 0;
                titleBox.set("");
                focus = 0;
            }
            return true;
        }
        if (y < 16 && x < 16) {
            back();
            return true;
        }
        switch (view) {
            case NEW -> {
                if (y >= 32 && y < 45) {
                    focus = 1;
                } else if (y >= 60 && y < 73) {
                    focus = 2;
                } else if (OsUi.inside(x, y, 8, 102, w - 16, 15)) {
                    create();
                }
            }
            case SITE -> clickSite(x, y, w, h);
            case EDIT -> clickEdit(x, y, w, h);
            default -> {
            }
        }
        return true;
    }

    private void create() {
        if (newName.text.isBlank()) {
            os.toast("Adresse eingeben");
            return;
        }
        os.send(PcPayloads.ACTION_WEB_CREATE, newName.text.trim(), newTitle.text.trim());
    }

    private void clickSite(int x, int y, int w, int h) {
        if (y >= 20 && y < 33) {
            if (x >= w - 34) {
                if (!titleBox.text.isBlank()) {
                    os.send(PcPayloads.ACTION_WEB_CREATE, site, titleBox.text.trim());
                    titleBox.set("");
                    focus = 0;
                }
            } else {
                focus = 4;
            }
            return;
        }
        int bw = (w - 16 - 4) / 2;
        if (y >= 38 && y < 52) {
            if (x < 8 + bw) {
                os.openBrowser(site);
            } else if (confirmDelete.equals(site)) {
                os.send(PcPayloads.ACTION_WEB_DELETE, site, "");
                confirmDelete = "";
                view = View.LIST;
            } else {
                confirmDelete = site;
            }
            return;
        }
        if (y >= h - 19) {
            if (x >= w - 60) {
                String p = pageName.text.trim().toLowerCase().replace(' ', '-');
                if (!p.matches("[a-z0-9_-]{1,24}")) {
                    os.toast("Seitenname: a-z, 0-9, - und _");
                    return;
                }
                page = p;
                editor.set("# " + p + "\n\nNeue Seite.\n\n[knopf:Zur Startseite](start)");
                dirty = true;
                preview = false;
                view = View.EDIT;
                focus = 5;
                pageName.set("");
            } else {
                focus = 3;
            }
            return;
        }
        int cy = 69;
        List<String> pages = pages();
        int i = scroll + (y - cy) / 16;
        if (y >= cy && i >= 0 && i < pages.size()) {
            String p = pages.get(i);
            if (!p.equals("start") && x >= w - 22) {
                if (confirmDelete.equals(site + "/" + p)) {
                    os.send(PcPayloads.ACTION_WEB_DELETE, site + "/" + p, "");
                    confirmDelete = "";
                } else {
                    confirmDelete = site + "/" + p;
                }
                return;
            }
            page = p;
            openEditor();
        }
    }

    private void openEditor() {
        view = View.EDIT;
        preview = false;
        waitingSource = true;
        dirty = false;
        focus = 5;
        previewScroll = 0;
        os.send(PcPayloads.ACTION_WEB_GET, site + "/" + page, "edit");
    }

    private void clickEdit(int x, int y, int w, int h) {
        if (y < 16) {
            int hx = w - 92;
            if (x >= hx && x < hx + 44) {
                preview = !preview;
                previewScroll = 0;
            } else if (x >= hx + 46 && x < hx + 90) {
                saveEdit();
            }
            return;
        }
        if (preview) {
            return;
        }
        int th = toolbarHeight(w);
        if (y >= 17 && y < 17 + th) {
            int cx = 4;
            int cy = 17;
            for (String[] s : SNIPPETS) {
                int bw = OsUi.font().width(s[0]) + 8;
                if (cx + bw > w - 4) {
                    cx = 4;
                    cy += 13;
                }
                if (OsUi.inside(x, y, cx, cy, bw, 12)) {
                    insertSnippet(s[1]);
                    return;
                }
                cx += bw + 2;
            }
            return;
        }
        focus = 5;
        editor.clickAt(x + window.screenX(), y + window.screenY());
    }

    private void insertSnippet(String snippet) {
        String s = snippet;
        if (s.contains("%ID%")) {
            String id = "1";
            JsonObject e = os.economy();
            for (JsonElement l : WebRenderer.safeArray(e, "listings")) {
                if (l.getAsJsonObject().get("mine").getAsBoolean()) {
                    id = l.getAsJsonObject().get("id").getAsString();
                    break;
                }
            }
            s = s.replace("%ID%", id);
            os.toast("Nummer = dein TechBay-Angebot (siehe TechBay)");
        }
        int c = editor.cursor;
        boolean lineStart = c == 0 || editor.text.charAt(c - 1) == '\n';
        editor.insert((lineStart ? "" : "\n") + s + "\n");
        dirty = true;
        focus = 5;
    }

    private void saveEdit() {
        os.send(PcPayloads.ACTION_WEB_SAVE, site + "/" + page, editor.text);
        dirty = false;
    }

    private void back() {
        focus = 0;
        scroll = 0;
        switch (view) {
            case EDIT -> {
                if (dirty) {
                    saveEdit();
                }
                view = View.SITE;
            }
            case SITE, NEW -> view = View.LIST;
            default -> {
            }
        }
    }

    @Override
    public boolean scroll(int amount) {
        if (view == View.EDIT && preview) {
            previewScroll = Math.max(0, Math.min(Math.max(0, renderer.height() - 60), previewScroll + amount * 20));
        } else if (view == View.EDIT) {
            editor.scroll = Math.max(0, editor.scroll + amount * 3);
        } else {
            scroll = Math.max(0, scroll + amount);
        }
        return true;
    }

    @Override
    public boolean key(KeyEvent input) {
        int k = input.key();
        boolean enter = k == InputConstants.KEY_RETURN || k == InputConstants.KEY_NUMPADENTER;
        if (view == View.EDIT && input.hasControlDown() && k == InputConstants.KEY_S) {
            saveEdit();
            return true;
        }
        TextBox box = box();
        if (box == null) {
            return false;
        }
        if (enter && box != editor) {
            if (view == View.NEW) {
                if (focus == 1) {
                    focus = 2;
                } else {
                    create();
                }
            } else if (focus == 4 && !titleBox.text.isBlank()) {
                os.send(PcPayloads.ACTION_WEB_CREATE, site, titleBox.text.trim());
                titleBox.set("");
                focus = 0;
            }
            return true;
        }
        boolean r = box.key(input);
        if (box == editor && r) {
            dirty = true;
        }
        return r;
    }

    private TextBox box() {
        return switch (focus) {
            case 1 -> newName;
            case 2 -> newTitle;
            case 3 -> pageName;
            case 4 -> titleBox;
            case 5 -> view == View.EDIT && !preview && !waitingSource ? editor : null;
            default -> null;
        };
    }

    @Override
    public boolean chr(CharacterEvent input) {
        TextBox box = box();
        if (box == null) {
            return false;
        }
        if (box == newName && !input.codepointAsString().matches("[a-zA-Z0-9-]")) {
            return true;
        }
        if (box == editor) {
            dirty = true;
        }
        return box.chr(input);
    }
}
