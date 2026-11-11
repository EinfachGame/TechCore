package de.einfachgame.techcore.client.os;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;

/** Einfaches Textfeld (ein- oder mehrzeilig) mit Schreibmarke, für Editor, Nachrichten und Dialoge. */
public final class TextBox {

    public String text;
    public int cursor;
    public final int maxLength;
    public final boolean multiline;
    public int scroll = 0;
    private int lastX;
    private int lastY;
    private int lastW = 100;
    private int lastH = 12;

    /** Hält Text und Schreibmarke gültig (andere Stellen dürfen text direkt ändern). */
    private void fix() {
        if (text == null) {
            text = "";
        }
        if (cursor < 0) {
            cursor = 0;
        }
        if (cursor > text.length()) {
            cursor = text.length();
        }
        if (scroll < 0) {
            scroll = 0;
        }
    }

    /** Text einfügen (an der Schreibmarke). */
    public void insert(String s) {
        fix();
        if (s == null) {
            return;
        }
        if (!multiline) {
            s = s.replace("\n", " ").replace("\r", "");
        } else {
            s = s.replace("\r", "");
        }
        int room = maxLength - text.length();
        if (room <= 0) {
            return;
        }
        if (s.length() > room) {
            s = s.substring(0, room);
        }
        text = text.substring(0, cursor) + s + text.substring(cursor);
        cursor += s.length();
    }

    public void set(String s) {
        text = s == null ? "" : (s.length() > maxLength ? s.substring(0, maxLength) : s);
        cursor = text.length();
        scroll = 0;
    }

    /** Schreibmarke an die angeklickte Stelle setzen (Bildschirmkoordinaten). */
    public void clickAt(double mx, double my) {
        fix();
        Font f = OsUi.font();
        List<int[]> lines = multiline ? layout(f, lastW - 6) : List.of(new int[]{0, text.length()});
        int line = multiline ? scroll + (int) Math.floor((my - lastY - 3) / 10.0) : 0;
        line = Math.max(0, Math.min(lines.size() - 1, line));
        int[] l = lines.get(line);
        int pos = l[0];
        while (pos < l[1] && f.width(text.substring(l[0], pos + 1)) <= mx - lastX - 3) {
            pos++;
        }
        cursor = Math.min(text.length(), pos);
    }

    public boolean inside(double mx, double my) {
        return OsUi.inside(mx, my, lastX, lastY, lastW, lastH);
    }

    private void moveLine(int dir) {
        fix();
        Font f = OsUi.font();
        List<int[]> lines = layout(f, lastW - 6);
        int cur = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (cursor >= lines.get(i)[0] && cursor <= lines.get(i)[1]) {
                cur = i;
                break;
            }
        }
        int target = cur + dir;
        if (target < 0 || target >= lines.size()) {
            cursor = dir < 0 ? 0 : text.length();
            return;
        }
        int px = f.width(text.substring(lines.get(cur)[0], cursor));
        int[] l = lines.get(target);
        int pos = l[0];
        while (pos < l[1] && f.width(text.substring(l[0], pos + 1)) <= px) {
            pos++;
        }
        cursor = pos;
    }

    public TextBox(String text, int maxLength, boolean multiline) {
        this.text = text == null ? "" : text;
        this.maxLength = maxLength;
        this.multiline = multiline;
        this.cursor = this.text.length();
    }

    public boolean chr(CharacterEvent input) {
        fix();
        String s = input.codepointAsString();
        if (s.isEmpty() || text.length() + s.length() > maxLength) {
            return true;
        }
        text = text.substring(0, cursor) + s + text.substring(cursor);
        cursor += s.length();
        return true;
    }

    public boolean key(KeyEvent input) {
        fix();
        int k = input.key();
        if (input.isPaste()) {
            insert(net.minecraft.client.Minecraft.getInstance().keyboardHandler.getClipboard());
            return true;
        }
        if (input.isCopy()) {
            net.minecraft.client.Minecraft.getInstance().keyboardHandler.setClipboard(text);
            return true;
        }
        if (multiline && k == InputConstants.KEY_UP) {
            moveLine(-1);
            return true;
        }
        if (multiline && k == InputConstants.KEY_DOWN) {
            moveLine(1);
            return true;
        }
        if (k == InputConstants.KEY_BACKSPACE && cursor > 0) {
            text = text.substring(0, cursor - 1) + text.substring(cursor);
            cursor--;
            return true;
        }
        if (k == InputConstants.KEY_DELETE && cursor < text.length()) {
            text = text.substring(0, cursor) + text.substring(cursor + 1);
            return true;
        }
        if (k == InputConstants.KEY_LEFT && cursor > 0) {
            cursor--;
            return true;
        }
        if (k == InputConstants.KEY_RIGHT && cursor < text.length()) {
            cursor++;
            return true;
        }
        if (k == InputConstants.KEY_HOME) {
            cursor = 0;
            return true;
        }
        if (k == InputConstants.KEY_END) {
            cursor = text.length();
            return true;
        }
        if (multiline && (k == InputConstants.KEY_RETURN || k == InputConstants.KEY_NUMPADENTER) && text.length() < maxLength) {
            text = text.substring(0, cursor) + "\n" + text.substring(cursor);
            cursor++;
            return true;
        }
        return k == InputConstants.KEY_BACKSPACE || k == InputConstants.KEY_DELETE;
    }

    /** Zeilen nach Breite umbrechen; jede Zeile merkt sich ihren Start im Text. */
    public List<int[]> layout(Font f, int width) {
        fix();
        width = Math.max(8, width);
        List<int[]> lines = new ArrayList<>();
        int start = 0;
        int i = 0;
        while (i <= text.length()) {
            if (i == text.length() || text.charAt(i) == '\n') {
                addWrapped(f, width, start, i, lines);
                start = i + 1;
            }
            i++;
        }
        if (lines.isEmpty()) {
            lines.add(new int[]{0, 0});
        }
        return lines;
    }

    private void addWrapped(Font f, int width, int from, int to, List<int[]> out) {
        int s = from;
        if (from == to) {
            out.add(new int[]{from, to});
            return;
        }
        while (s < to) {
            int e = s + 1;
            while (e < to && f.width(text.substring(s, e + 1)) <= width) {
                e++;
            }
            out.add(new int[]{s, e});
            s = e;
        }
    }

    /** Zeichnet das Feld; blinkende Schreibmarke, wenn focused. */
    public void render(GuiGraphicsExtractor ctx, Font f, int x, int y, int w, int h, boolean focused, int color) {
        fix();
        lastX = x;
        lastY = y;
        lastW = w;
        lastH = h;
        ctx.fill(x, y, x + w, y + h, 0xFFFFFFFF);
        OsUi.border(ctx, x, y, w, h, focused ? 0xFF1E88E5 : 0xFFA9B4C0);
        List<int[]> lines = multiline ? layout(f, w - 6) : List.of(new int[]{0, text.length()});
        int visible = Math.max(1, (h - 4) / 10);
        int cursorLine = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (cursor >= lines.get(i)[0] && cursor <= lines.get(i)[1]) {
                cursorLine = i;
            }
        }
        if (cursorLine < scroll) {
            scroll = cursorLine;
        }
        if (cursorLine >= scroll + visible) {
            scroll = cursorLine - visible + 1;
        }
        int ty = y + 3;
        boolean blink = (System.currentTimeMillis() / 500) % 2 == 0;
        for (int i = scroll; i < Math.min(lines.size(), scroll + visible); i++) {
            int[] l = lines.get(i);
            String part = text.substring(l[0], l[1]);
            if (!multiline) {
                part = f.plainSubstrByWidth(part, w - 6, true);
            }
            ctx.text(f, part, x + 3, ty, color, false);
            if (focused && blink && i == cursorLine) {
                int cx = x + 3 + f.width(text.substring(l[0], Math.min(cursor, l[1])));
                if (!multiline) {
                    cx = Math.min(cx, x + w - 3);
                }
                ctx.fill(cx, ty - 1, cx + 1, ty + 9, 0xFF1B2330);
            }
            ty += 10;
        }
    }
}
