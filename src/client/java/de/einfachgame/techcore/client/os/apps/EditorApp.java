package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.AppInfo;
import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsStorage;
import de.einfachgame.techcore.client.os.OsUi;
import de.einfachgame.techcore.client.os.TextBox;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;

/** Texteditor. Speichern mit dem Knopf oder Strg+S. */
public class EditorApp extends OsApp {

    private String fileName;
    private TextBox box;
    private boolean dirty;
    private String saved = "";
    private int lastW = 200;

    public EditorApp(String fileName) {
        this.fileName = fileName;
    }

    @Override
    protected void onOpen() {
        String content = fileName == null ? "" : os.storage().files.getOrDefault(fileName, "");
        box = new TextBox(content, OsStorage.MAX_FILE_LENGTH, true);
        saved = content;
        updateTitle();
    }

    private void updateTitle() {
        window.setTitle((dirty ? "*" : "") + (fileName == null ? "Unbenannt" : fileName) + " - Editor");
    }

    private void save() {
        OsStorage s = os.storage();
        if (fileName == null) {
            if (s.files.size() >= OsStorage.MAX_FILES) {
                os.toast("Zu viele Dateien");
                return;
            }
            fileName = s.freeName("Dokument", ".txt");
        }
        String old = s.files.put(fileName, box.text);
        if (!os.checkSpace()) {
            if (old == null) {
                s.files.remove(fileName);
            } else {
                s.files.put(fileName, old);
            }
            return;
        }
        saved = box.text;
        dirty = false;
        os.save();
        os.toast("Gespeichert: " + fileName);
        updateTitle();
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        lastW = w;
        ctx.fill(x, y, x + w, y + 16, OsUi.PANEL);
        OsUi.button(ctx, x + 2, y + 2, 60, 12, "Speichern", OsUi.inside(mx, my, x + 2, y + 2, 60, 12), os.accent());
        OsUi.button(ctx, x + 64, y + 2, 40, 12, "Neu", OsUi.inside(mx, my, x + 64, y + 2, 40, 12), os.accent());
        String info = box.text.length() + "/" + OsStorage.MAX_FILE_LENGTH;
        OsUi.text(ctx, info, x + w - 4 - OsUi.font().width(info), y + 4, 0xFF5A6675);
        box.render(ctx, OsUi.font(), x + 1, y + 17, w - 2, h - 18, os.isFocused(window), OsUi.DARK_TEXT);
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        if (y < 16) {
            if (x >= 2 && x < 62) {
                save();
            } else if (x >= 64 && x < 104) {
                os.open(AppInfo.byId("editor"), new EditorApp(null));
            }
            return true;
        }
        // Schreibmarke ans Ende der angeklickten Zeile bzw. an die Stelle setzen
        var f = OsUi.font();
        var lines = box.layout(f, lastW - 8);
        int line = box.scroll + (y - 20) / 10;
        if (line >= 0 && line < lines.size()) {
            int[] l = lines.get(line);
            int pos = l[0];
            while (pos < l[1] && f.width(box.text.substring(l[0], pos + 1)) < x - 4) {
                pos++;
            }
            box.cursor = pos;
        } else if (line >= lines.size()) {
            box.cursor = box.text.length();
        }
        return true;
    }

    @Override
    public void tick() {
        dirty = !box.text.equals(saved);
        updateTitle();
    }

    @Override
    public boolean key(KeyEvent input) {
        if (input.key() == InputConstants.KEY_S && (input.modifiers() & InputConstants.MOD_CONTROL) != 0) {
            save();
            return true;
        }
        if (input.key() == InputConstants.KEY_UP || input.key() == InputConstants.KEY_DOWN) {
            var f = OsUi.font();
            var lines = box.layout(f, lastW - 8);
            for (int i = 0; i < lines.size(); i++) {
                int[] l = lines.get(i);
                if (box.cursor >= l[0] && box.cursor <= l[1]) {
                    int col = box.cursor - l[0];
                    int j = i + (input.key() == InputConstants.KEY_DOWN ? 1 : -1);
                    if (j >= 0 && j < lines.size()) {
                        int[] t = lines.get(j);
                        box.cursor = Math.min(t[1], t[0] + col);
                    }
                    break;
                }
            }
            return true;
        }
        return box.key(input);
    }

    @Override
    public boolean chr(CharacterEvent input) {
        return box.chr(input);
    }
}
