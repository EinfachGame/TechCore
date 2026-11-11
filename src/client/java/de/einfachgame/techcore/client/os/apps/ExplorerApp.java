package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsStorage;
import de.einfachgame.techcore.client.os.OsUi;
import de.einfachgame.techcore.client.os.TextBox;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;

/** Dateimanager: Dateien auflisten, öffnen (Doppelklick), neu anlegen, umbenennen, löschen. */
public class ExplorerApp extends OsApp {

    private static final String[] TOOLS = {"Neu", "Öffnen", "Umbenennen", "Löschen"};
    private String selected;
    private int scroll;
    private TextBox rename;
    private int lastW = 200;
    private int lastH = 120;

    private List<String> names() {
        return new ArrayList<>(os.storage().files.keySet());
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        lastW = w;
        lastH = h;
        ctx.fill(x, y, x + w, y + 16, OsUi.PANEL);
        int bx = x + 2;
        for (String t : TOOLS) {
            int bw = OsUi.font().width(t) + 8;
            OsUi.button(ctx, bx, y + 2, bw, 12, t, OsUi.inside(mx, my, bx, y + 2, bw, 12), os.accent());
            bx += bw + 2;
        }
        List<String> names = names();
        int rows = (h - 30) / 11;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, names.size() - rows)));
        int ly = y + 18;
        for (int i = scroll; i < Math.min(names.size(), scroll + rows); i++) {
            String n = names.get(i);
            boolean sel = n.equals(selected);
            if (sel) {
                ctx.fill(x + 1, ly - 1, x + w - 1, ly + 10, 0x501E88E5);
            } else if (OsUi.inside(mx, my, x, ly - 1, w, 11)) {
                ctx.fill(x + 1, ly - 1, x + w - 1, ly + 10, 0x20000000);
            }
            int color = n.endsWith(".bild") ? 0xFFE74C3C : 0xFF4A90E2;
            ctx.fill(x + 4, ly, x + 11, ly + 9, color);
            ctx.fill(x + 5, ly + 2, x + 10, ly + 3, 0xFFFFFFFF);
            if (sel && rename != null) {
                rename.render(ctx, OsUi.font(), x + 14, ly - 2, w - 70, 12, true, OsUi.DARK_TEXT);
            } else {
                OsUi.text(ctx, OsUi.font().plainSubstrByWidth(n, w - 70), x + 14, ly, OsUi.DARK_TEXT);
            }
            String size = os.storage().files.get(n).length() + " Z.";
            OsUi.text(ctx, size, x + w - 6 - OsUi.font().width(size), ly, OsUi.SUBTLE);
            ly += 11;
        }
        if (names.isEmpty()) {
            OsUi.text(ctx, "Keine Dateien", x + 6, y + 20, OsUi.SUBTLE);
        }
        // Statusleiste
        ctx.fill(x, y + h - 11, x + w, y + h, OsUi.PANEL);
        int pct = Math.round(os.usedSpace() * 100);
        OsUi.text(ctx, names.size() + " Dateien  •  Speicher " + pct + "% belegt", x + 4, y + h - 10, 0xFF5A6675);
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        if (y < 16) {
            int bx = 2;
            for (int i = 0; i < TOOLS.length; i++) {
                int bw = OsUi.font().width(TOOLS[i]) + 8;
                if (x >= bx && x < bx + bw) {
                    tool(i);
                    return true;
                }
                bx += bw + 2;
            }
            return true;
        }
        List<String> names = names();
        int i = scroll + (y - 17) / 11;
        if (y >= 17 && y < lastH - 11 && i >= 0 && i < names.size()) {
            String n = names.get(i);
            if (!n.equals(selected)) {
                finishRename();
            }
            selected = n;
            if (doubled && rename == null) {
                os.openFile(n);
            }
        } else {
            finishRename();
            selected = null;
        }
        return true;
    }

    private void tool(int i) {
        finishRename();
        OsStorage s = os.storage();
        switch (i) {
            case 0 -> {
                if (s.files.size() >= OsStorage.MAX_FILES) {
                    os.toast("Zu viele Dateien (max. " + OsStorage.MAX_FILES + ")");
                    return;
                }
                String name = s.freeName("Neues Dokument", ".txt");
                s.files.put(name, "");
                selected = name;
                os.save();
            }
            case 1 -> {
                if (selected != null) {
                    os.openFile(selected);
                }
            }
            case 2 -> {
                if (selected != null) {
                    rename = new TextBox(selected, 40, false);
                }
            }
            case 3 -> {
                if (selected != null) {
                    s.files.remove(selected);
                    selected = null;
                    os.save();
                }
            }
            default -> {
            }
        }
    }

    private void finishRename() {
        if (rename == null || selected == null) {
            rename = null;
            return;
        }
        String name = rename.text.trim().replace("\n", "");
        rename = null;
        OsStorage s = os.storage();
        if (name.isEmpty() || name.equals(selected)) {
            return;
        }
        if (!name.contains(".")) {
            name = name + (selected.endsWith(".bild") ? ".bild" : ".txt");
        }
        if (s.files.containsKey(name)) {
            os.toast("Den Namen gibt es schon");
            return;
        }
        // Reihenfolge behalten
        List<String> keys = names();
        java.util.LinkedHashMap<String, String> copy = new java.util.LinkedHashMap<>();
        for (String k : keys) {
            copy.put(k.equals(selected) ? name : k, s.files.get(k));
        }
        s.files.clear();
        s.files.putAll(copy);
        selected = name;
        os.save();
    }

    @Override
    public boolean key(KeyEvent input) {
        int k = input.key();
        if (rename != null) {
            if (k == InputConstants.KEY_RETURN || k == InputConstants.KEY_NUMPADENTER) {
                finishRename();
                return true;
            }
            return rename.key(input);
        }
        if (k == InputConstants.KEY_DELETE && selected != null) {
            tool(3);
            return true;
        }
        if ((k == InputConstants.KEY_RETURN || k == InputConstants.KEY_NUMPADENTER) && selected != null) {
            os.openFile(selected);
            return true;
        }
        if (k == InputConstants.KEY_F2 && selected != null) {
            tool(2);
            return true;
        }
        if (k == InputConstants.KEY_DOWN || k == InputConstants.KEY_UP) {
            List<String> names = names();
            if (names.isEmpty()) {
                return true;
            }
            int i = selected == null ? -1 : names.indexOf(selected);
            i = Math.max(0, Math.min(names.size() - 1, i + (k == InputConstants.KEY_DOWN ? 1 : -1)));
            selected = names.get(i);
            int rows = (lastH - 30) / 11;
            if (i < scroll) {
                scroll = i;
            } else if (i >= scroll + rows) {
                scroll = i - rows + 1;
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean chr(CharacterEvent input) {
        if (rename != null) {
            String s = input.codepointAsString();
            if (s.matches("[\\\\/:*?\"<>|]")) {
                return true;
            }
            return rename.chr(input);
        }
        return false;
    }

    @Override
    public boolean scroll(int amount) {
        scroll = Math.max(0, scroll + amount);
        return true;
    }
}
