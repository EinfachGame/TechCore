package de.einfachgame.techcore.client.os;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Zeigt Seiten in TechML an, der einfachen Seitensprache des TechNet. Jede Zeile ist ein Baustein:
 *
 * <pre>
 * # Großer Titel          ## Überschrift          ### kleine Überschrift
 * normaler Text (mit **fett**)                     - Listenpunkt
 * &gt; Hinweisbox             ---  Trennlinie          (leere Zeile) Abstand
 * [Linktext](seite)       [knopf:Text](seite)      [bild:diamond]   [bilder:diamond,emerald]
 * [kaufen:12]  TechBay-Angebot 12 mit Kaufen-Knopf  [bezahlen:10:Spenden]  Zahlung an den Besitzer
 * [gaestebuch]            [farbe:#C0392B]  Textfarbe   [hintergrund:#EEF3F8]   [mitte]  [links]
 * </pre>
 *
 * Adressen in Links: "seite" (gleiche Webseite), "name.tc" oder "name.tc/seite" (andere Webseite).
 */
public final class WebRenderer {

    public static final int DEFAULT_TEXT = 0xFF1B2330;

    /** Klickbare Stelle (relativ zum Seitenanfang, ohne Scrollen). */
    public record Hit(int x, int y, int w, int h, String action) {
    }

    private enum Kind { H1, H2, H3, TEXT, LIST, QUOTE, RULE, LINK, BUTTON, IMAGE, IMAGES, BUY, PAY, GUESTBOOK, SPACE }

    private static final class Block {
        Kind kind;
        String text = "";
        String arg = "";
        int color;
        boolean center;
        int y;
        int h;
        List<FormattedCharSequence> lines = List.of();
        List<ItemStack> items = List.of();
    }

    private String cachedContent;
    private int cachedWidth = -1;
    private final List<Block> blocks = new ArrayList<>();
    private final List<Hit> hits = new ArrayList<>();
    private int height;
    private int background = 0xFFFFFFFF;
    private int guestY = -1;

    public int height() {
        return height;
    }

    public int background() {
        return background;
    }

    public List<Hit> hits() {
        return hits;
    }

    /** Position des Gästebuch-Eingabefelds (oder -1). */
    public int guestY() {
        return guestY;
    }

    private static Font font() {
        return OsUi.font();
    }

    public static ItemStack itemFor(String id) {
        String s = id.trim().toLowerCase();
        if (s.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Identifier key = s.contains(":") ? Identifier.tryParse(s) : Identifier.tryParse("minecraft:" + s);
        if (key == null) {
            return ItemStack.EMPTY;
        }
        Item item = BuiltInRegistries.ITEM.getValue(key);
        if (item == Items.AIR && !s.contains(":")) {
            Identifier mod = Identifier.tryParse("techcore:" + s);
            item = mod == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(mod);
        }
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static int parseColor(String hex, int def) {
        String h = hex.trim();
        if (h.startsWith("#")) {
            h = h.substring(1);
        }
        try {
            if (h.length() == 6) {
                return 0xFF000000 | Integer.parseInt(h, 16);
            }
        } catch (NumberFormatException e) {
            // ungültig
        }
        String[][] names = {{"rot", "C0392B"}, {"blau", "1E6FD9"}, {"gruen", "1E8449"}, {"grün", "1E8449"},
                {"gelb", "D4AC0D"}, {"orange", "E67E22"}, {"lila", "8E44AD"}, {"schwarz", "1B2330"},
                {"weiss", "FFFFFF"}, {"weiß", "FFFFFF"}, {"grau", "7F8C8D"}, {"hellblau", "EAF2FB"},
                {"hellgrau", "F2F4F7"}, {"dunkel", "1B2330"}, {"pink", "E84393"}};
        for (String[] n : names) {
            if (n[0].equals(h.toLowerCase())) {
                return 0xFF000000 | Integer.parseInt(n[1], 16);
            }
        }
        return def;
    }

    /** "Text mit **fett**" -> Komponente mit fetten Stellen. */
    private static MutableComponent rich(String s, int color) {
        MutableComponent c = Component.empty();
        String[] parts = s.split("\\*\\*", -1);
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty()) {
                continue;
            }
            MutableComponent p = Component.literal(parts[i]).withColor(color & 0xFFFFFF);
            if (i % 2 == 1) {
                p = p.withStyle(ChatFormatting.BOLD);
            }
            c.append(p);
        }
        return c;
    }

    private void layout(String content, int width) {
        blocks.clear();
        background = 0xFFFFFFFF;
        int color = DEFAULT_TEXT;
        boolean center = false;
        boolean bgSet = false;
        int y = 4;
        int w = width - 12;
        for (String raw : content.split("\n", -1)) {
            String line = raw.strip();
            Block b = new Block();
            b.color = color;
            b.center = center;
            String low = line.toLowerCase();
            if (line.isEmpty()) {
                b.kind = Kind.SPACE;
                b.h = 6;
            } else if (low.startsWith("[farbe:") && line.endsWith("]")) {
                color = parseColor(line.substring(7, line.length() - 1), DEFAULT_TEXT);
                continue;
            } else if (low.startsWith("[hintergrund:") && line.endsWith("]")) {
                if (!bgSet) {
                    background = parseColor(line.substring(13, line.length() - 1), 0xFFFFFFFF);
                    bgSet = true;
                }
                continue;
            } else if (low.equals("[mitte]")) {
                center = true;
                continue;
            } else if (low.equals("[links]")) {
                center = false;
                continue;
            } else if (line.startsWith("### ")) {
                b.kind = Kind.H3;
                b.lines = font().split(rich(line.substring(4), color).withStyle(ChatFormatting.BOLD), w);
                b.h = b.lines.size() * 10 + 3;
            } else if (line.startsWith("## ")) {
                b.kind = Kind.H2;
                b.lines = font().split(rich(line.substring(3), color).withStyle(ChatFormatting.BOLD), w - 6);
                b.h = b.lines.size() * 10 + 8;
            } else if (line.startsWith("# ")) {
                b.kind = Kind.H1;
                b.lines = font().split(rich(line.substring(2), color), Math.max(20, w / 2));
                b.h = b.lines.size() * 18 + 6;
            } else if (line.startsWith("- ") || line.startsWith("* ")) {
                b.kind = Kind.LIST;
                b.lines = font().split(rich(line.substring(2), color), w - 10);
                b.h = b.lines.size() * 10;
            } else if (line.startsWith("> ")) {
                b.kind = Kind.QUOTE;
                b.lines = font().split(rich(line.substring(2), color), w - 14);
                b.h = b.lines.size() * 10 + 8;
            } else if (line.equals("---")) {
                b.kind = Kind.RULE;
                b.h = 9;
            } else if (low.equals("[gaestebuch]") || low.equals("[gästebuch]")) {
                b.kind = Kind.GUESTBOOK;
                b.h = 34; // Kopf + Eingabe; Einträge kommen beim Zeichnen dazu (siehe guestLines)
            } else if (low.startsWith("[kaufen:") && line.endsWith("]")) {
                b.kind = Kind.BUY;
                b.arg = line.substring(8, line.length() - 1).trim();
                b.h = 30;
            } else if (low.startsWith("[bezahlen:") && line.endsWith("]")) {
                String[] p = line.substring(10, line.length() - 1).split(":", 2);
                b.kind = Kind.PAY;
                b.arg = p[0].trim();
                b.text = p.length > 1 ? p[1].trim() : "Bezahlen";
                b.h = 20;
            } else if (low.startsWith("[bild:") && line.endsWith("]")) {
                b.kind = Kind.IMAGE;
                ItemStack st = itemFor(line.substring(6, line.length() - 1));
                b.items = st.isEmpty() ? List.of() : List.of(st);
                b.h = 38;
            } else if (low.startsWith("[bilder:") && line.endsWith("]")) {
                b.kind = Kind.IMAGES;
                List<ItemStack> list = new ArrayList<>();
                for (String id : line.substring(8, line.length() - 1).split(",")) {
                    ItemStack st = itemFor(id);
                    if (!st.isEmpty() && list.size() < 16) {
                        list.add(st);
                    }
                }
                b.items = list;
                int perRow = Math.max(1, w / 20);
                b.h = ((list.size() + perRow - 1) / perRow) * 20 + 4;
            } else if (low.startsWith("[knopf:") && line.contains("](") && line.endsWith(")")) {
                int mid = line.indexOf("](");
                b.kind = Kind.BUTTON;
                b.text = line.substring(7, mid);
                b.arg = line.substring(mid + 2, line.length() - 1);
                b.h = 20;
            } else if (line.startsWith("[") && line.contains("](") && line.endsWith(")")) {
                int mid = line.indexOf("](");
                b.kind = Kind.LINK;
                b.text = line.substring(1, mid);
                b.arg = line.substring(mid + 2, line.length() - 1);
                b.lines = font().split(Component.literal(b.text).withStyle(ChatFormatting.UNDERLINE)
                        .withColor(0x1E6FD9), w);
                b.h = b.lines.size() * 10 + 2;
            } else {
                b.kind = Kind.TEXT;
                b.lines = font().split(rich(line, color), w);
                b.h = b.lines.size() * 10;
            }
            b.y = y;
            y += b.h;
            blocks.add(b);
        }
        height = y + 8;
    }

    /**
     * Zeichnet die Seite. x/y = obere linke Ecke des sichtbaren Bereichs, scroll = verschoben um so viele Pixel.
     * extra = Zusatzdaten (Gästebuch), economy = Marktdaten (für Kaufen-Knöpfe), confirm = Aktion, die gerade
     * bestätigt werden soll.
     */
    public void render(GuiGraphicsExtractor ctx, String content, int x, int y, int width, int viewH, int scroll,
                       int mx, int my, JsonObject extra, JsonObject economy, String confirm, TextBox guest,
                       boolean guestFocus) {
        if (!content.equals(cachedContent) || width != cachedWidth) {
            cachedContent = content;
            cachedWidth = width;
            layout(content, width);
        }
        hits.clear();
        guestY = -1;
        ctx.fill(x, y, x + width, y + viewH, background);
        boolean darkBg = brightness(background) < 110;
        int extraShift = 0;
        Font f = font();
        int w = width - 12;
        for (Block b : blocks) {
            int by = y + b.y + extraShift - scroll;
            int bh = b.h;
            if (b.kind == Kind.GUESTBOOK) {
                bh += guestLines(extra).size() * 11;
            }
            if (by > y + viewH) {
                break;
            }
            int left = x + 6;
            switch (b.kind) {
                case H1 -> {
                    int ly = by + 3;
                    for (FormattedCharSequence l : b.lines) {
                        int lx = b.center ? x + width / 2 - f.width(l) : left;
                        ctx.pose().pushMatrix();
                        ctx.pose().translate(lx, ly);
                        ctx.pose().scale(2f, 2f);
                        ctx.text(f, l, 0, 0, b.color, false);
                        ctx.pose().popMatrix();
                        ly += 18;
                    }
                }
                case H2 -> {
                    ctx.fill(left, by + 2, left + 2, by + b.h - 4, b.color);
                    drawLines(ctx, b, left + 6, by + 3, width);
                    ctx.fill(left, by + b.h - 3, x + width - 6, by + b.h - 2, (b.color & 0xFFFFFF) | 0x30000000);
                }
                case H3, TEXT -> drawLines(ctx, b, left, by, width);
                case LIST -> {
                    ctx.fill(left + 2, by + 3, left + 5, by + 6, b.color);
                    drawLinesAt(ctx, b, left + 10, by);
                }
                case QUOTE -> {
                    ctx.fill(left, by + 1, x + width - 6, by + b.h - 2, darkBg ? 0x30FFFFFF : 0x14000000);
                    ctx.fill(left, by + 1, left + 2, by + b.h - 2, 0xFF1E6FD9);
                    drawLinesAt(ctx, b, left + 7, by + 4);
                }
                case RULE -> ctx.fill(left, by + 4, x + width - 6, by + 5, darkBg ? 0x50FFFFFF : 0x30000000);
                case LINK -> {
                    int ly = by;
                    for (FormattedCharSequence l : b.lines) {
                        int lx = b.center ? x + (width - f.width(l)) / 2 : left;
                        ctx.text(f, l, lx, ly, 0xFF1E6FD9, false);
                        addHit(lx - x, ly - y + scroll - extraShift + extraShift, f.width(l), 9, "link:" + b.arg);
                        ly += 10;
                    }
                }
                case BUTTON -> {
                    int bw = Math.min(w, f.width(b.text) + 20);
                    int bx = b.center ? x + (width - bw) / 2 : left;
                    boolean hover = OsUi.inside(mx, my, bx, by + 2, bw, 15);
                    int c = b.color == DEFAULT_TEXT ? 0xFF1E6FD9 : b.color;
                    OsUi.roundRect(ctx, bx, by + 2, bw, 15, 5, hover ? OsUi.lighter(c, 0.2f) : c);
                    OsUi.centered(ctx, f.plainSubstrByWidth(b.text, bw - 6), bx + bw / 2, by + 6, 0xFFFFFFFF);
                    addHit(bx - x, by + 2 - y + scroll, bw, 15, "link:" + b.arg);
                }
                case IMAGE -> {
                    if (!b.items.isEmpty()) {
                        int ix = b.center ? x + width / 2 - 16 : left;
                        ctx.pose().pushMatrix();
                        ctx.pose().translate(ix, by + 3);
                        ctx.pose().scale(2f, 2f);
                        ctx.item(b.items.get(0), 0, 0);
                        ctx.pose().popMatrix();
                        addHit(ix - x, by + 3 - y + scroll, 32, 32, "item:" + b.items.get(0).getHoverName().getString());
                    }
                }
                case IMAGES -> {
                    int perRow = Math.max(1, w / 20);
                    for (int i = 0; i < b.items.size(); i++) {
                        int ix = left + (i % perRow) * 20;
                        int iy = by + 2 + (i / perRow) * 20;
                        ctx.item(b.items.get(i), ix, iy);
                        addHit(ix - x, iy - y + scroll, 16, 16, "item:" + b.items.get(i).getHoverName().getString());
                    }
                }
                case BUY -> drawBuy(ctx, b, x, by, width, mx, my, economy, confirm, scroll, y);
                case PAY -> {
                    String label = "◆ " + b.text + " (" + b.arg + " G)";
                    boolean conf = ("pay:" + b.arg).equals(confirm);
                    if (conf) {
                        label = "Wirklich " + b.arg + " G zahlen?";
                    }
                    int bw = Math.min(w, f.width(label) + 20);
                    int bx = b.center ? x + (width - bw) / 2 : left;
                    boolean hover = OsUi.inside(mx, my, bx, by + 2, bw, 15);
                    int c = conf ? 0xFFC0392B : 0xFFD4AC0D;
                    OsUi.roundRect(ctx, bx, by + 2, bw, 15, 5, hover ? OsUi.lighter(c, 0.2f) : c);
                    OsUi.centered(ctx, f.plainSubstrByWidth(label, bw - 6), bx + bw / 2, by + 6, 0xFFFFFFFF);
                    addHit(bx - x, by + 2 - y + scroll, bw, 15, "pay:" + b.arg);
                }
                case GUESTBOOK -> {
                    OsUi.text(ctx, "✎ Gästebuch", left, by + 2, darkBg ? 0xFFFFFFFF : DEFAULT_TEXT);
                    int boxW = w - 52;
                    guestY = by + 13 - y + scroll;
                    if (guest != null) {
                        guest.render(ctx, f, left, by + 13, boxW, 13, guestFocus, DEFAULT_TEXT);
                        if (guest.text.isEmpty() && !guestFocus) {
                            OsUi.text(ctx, "Schreib etwas ...", left + 4, by + 16, OsUi.SUBTLE);
                        }
                    }
                    boolean hover = OsUi.inside(mx, my, left + boxW + 4, by + 13, 46, 13);
                    OsUi.roundRect(ctx, left + boxW + 4, by + 13, 46, 13, 4, hover ? 0xFF2E86DE : 0xFF1E6FD9);
                    OsUi.centered(ctx, "Senden", left + boxW + 27, by + 16, 0xFFFFFFFF);
                    addHit(left - x, by + 13 - y + scroll, boxW, 13, "guestfocus");
                    addHit(left + boxW + 4 - x, by + 13 - y + scroll, 46, 13, "guestsend");
                    int ey = by + 32;
                    for (String g : guestLines(extra)) {
                        if (ey > y + viewH) {
                            break;
                        }
                        int colon = g.indexOf(':');
                        String who = colon > 0 ? g.substring(0, colon + 1) : "";
                        String what = colon > 0 ? g.substring(colon + 1) : g;
                        OsUi.text(ctx, who, left, ey, 0xFF1E6FD9);
                        OsUi.text(ctx, f.plainSubstrByWidth(what, w - f.width(who) - 2), left + f.width(who), ey,
                                darkBg ? 0xFFE8EEF6 : 0xFF3A4656);
                        ey += 11;
                    }
                    extraShift += bh - b.h;
                }
                default -> {
                }
            }
        }
        height = (blocks.isEmpty() ? 12 : blocks.get(blocks.size() - 1).y + blocks.get(blocks.size() - 1).h)
                + extraShift + 10;
    }

    private void addHit(int x, int y, int w, int h, String action) {
        hits.add(new Hit(x, y, w, h, action));
    }

    private static List<String> guestLines(JsonObject extra) {
        List<String> out = new ArrayList<>();
        if (extra != null && extra.has("guestbook")) {
            for (JsonElement e : extra.getAsJsonArray("guestbook")) {
                out.add(e.getAsString());
                if (out.size() >= 15) {
                    break;
                }
            }
        }
        if (out.isEmpty()) {
            out.add("Noch keine Einträge. Sei der Erste!");
        }
        return out;
    }

    private static int brightness(int c) {
        return (((c >> 16) & 0xFF) * 3 + ((c >> 8) & 0xFF) * 6 + (c & 0xFF)) / 10;
    }

    private void drawLines(GuiGraphicsExtractor ctx, Block b, int left, int y, int width) {
        int ly = y;
        for (FormattedCharSequence l : b.lines) {
            int lx = b.center ? (left - 6) + (width - font().width(l)) / 2 : left;
            ctx.text(font(), l, lx, ly, b.color, false);
            ly += 10;
        }
    }

    private void drawLinesAt(GuiGraphicsExtractor ctx, Block b, int left, int y) {
        int ly = y;
        for (FormattedCharSequence l : b.lines) {
            ctx.text(font(), l, left, ly, b.color, false);
            ly += 10;
        }
    }

    private void drawBuy(GuiGraphicsExtractor ctx, Block b, int x, int by, int width, int mx, int my,
                         JsonObject economy, String confirm, int scroll, int top) {
        int left = x + 6;
        int w = width - 12;
        JsonObject listing = null;
        if (economy != null && economy.has("listings")) {
            for (JsonElement e : economy.getAsJsonArray("listings")) {
                JsonObject l = e.getAsJsonObject();
                if (l.get("id").getAsString().equals(b.arg)) {
                    listing = l;
                }
            }
        }
        OsUi.roundRect(ctx, left, by + 1, w, 27, 6, 0xFFFDF2E9);
        OsUi.roundRect(ctx, left, by + 1, 4, 27, 2, 0xFFE67E22);
        if (listing == null) {
            OsUi.text(ctx, "TechBay-Angebot " + b.arg + " ist ausverkauft.", left + 8, by + 10, 0xFF7F8C8D);
            return;
        }
        String name = listing.get("count").getAsInt() + "x " + listing.get("name").getAsString();
        OsUi.text(ctx, font().plainSubstrByWidth(name, w - 80), left + 8, by + 5, DEFAULT_TEXT);
        OsUi.text(ctx, font().plainSubstrByWidth("von " + listing.get("seller").getAsString(), w - 80), left + 8,
                by + 16, 0xFF7F8C8D);
        boolean mine = listing.get("mine").getAsBoolean();
        boolean conf = ("buy:" + b.arg).equals(confirm);
        String label = mine ? "Dein Angebot" : conf ? "Sicher?" : listing.get("price").getAsLong() + " G";
        int bx = left + w - 66;
        boolean hover = OsUi.inside(mx, my, bx, by + 7, 60, 15);
        int c = mine ? 0xFF95A5A6 : conf ? 0xFFC0392B : 0xFF27AE60;
        OsUi.roundRect(ctx, bx, by + 7, 60, 15, 5, hover && !mine ? OsUi.lighter(c, 0.2f) : c);
        OsUi.centered(ctx, label, bx + 30, by + 11, 0xFFFFFFFF);
        if (!mine) {
            addHit(bx - x, by + 7 - top + scroll, 60, 15, "buy:" + b.arg);
        }
    }

    /** Was wurde angeklickt? (Koordinaten relativ zum Seitenbereich, ohne Scrollen) */
    public String hitAt(int x, int y, int scroll) {
        for (Hit h : hits) {
            if (x >= h.x() && x < h.x() + h.w() && y + scroll >= h.y() && y + scroll < h.y() + h.h()) {
                return h.action();
            }
        }
        return null;
    }

    public static JsonArray safeArray(JsonObject o, String key) {
        return o != null && o.has(key) && o.get(key).isJsonArray() ? o.getAsJsonArray(key) : new JsonArray();
    }
}
