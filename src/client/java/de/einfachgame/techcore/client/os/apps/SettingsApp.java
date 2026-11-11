package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import de.einfachgame.techcore.client.os.TextBox;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;

/** Einstellungen: Benutzername, Hintergrund, Akzentfarbe, Infos über den PC. */
public class SettingsApp extends OsApp {

    private static final String[] TABS = {"Konto", "Aussehen", "System"};
    private static final String[] WALLPAPERS = {"Blau", "Nacht", "Sonnenuntergang", "Wald", "Lila"};
    private int tab;
    private TextBox name;

    @Override
    protected void onOpen() {
        name = new TextBox(os.storage().user, 16, false);
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + 62, y + h, OsUi.PANEL);
        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 4 + i * 14;
            boolean sel = tab == i;
            if (sel || OsUi.inside(mx, my, x, ty, 62, 13)) {
                ctx.fill(x, ty, x + 62, ty + 13, sel ? os.accent() : 0x30000000);
            }
            OsUi.text(ctx, TABS[i], x + 5, ty + 3, sel ? 0xFFFFFFFF : OsUi.DARK_TEXT);
        }
        int cx = x + 68;
        int cw = w - 72;
        switch (tab) {
            case 0 -> {
                OsUi.text(ctx, "Benutzername", cx, y + 6, OsUi.DARK_TEXT);
                name.render(ctx, OsUi.font(), cx, y + 18, Math.min(cw, 110), 13, os.isFocused(window), OsUi.DARK_TEXT);
                OsUi.button(ctx, cx, y + 35, 60, 13, "Übernehmen", OsUi.inside(mx, my, cx, y + 35, 60, 13), os.accent());
                OsUi.text(ctx, "Steht im Startmenü.", cx, y + 56, OsUi.SUBTLE);
            }
            case 1 -> {
                OsUi.text(ctx, "Hintergrund", cx, y + 6, OsUi.DARK_TEXT);
                OsUi.button(ctx, cx, y + 18, 14, 13, "<", OsUi.inside(mx, my, cx, y + 18, 14, 13), os.accent());
                OsUi.centered(ctx, WALLPAPERS[Math.floorMod(os.storage().wallpaper, WALLPAPERS.length)], cx + 60,
                        y + 21, OsUi.DARK_TEXT);
                OsUi.button(ctx, cx + 106, y + 18, 14, 13, ">", OsUi.inside(mx, my, cx + 106, y + 18, 14, 13), os.accent());
                OsUi.text(ctx, "Akzentfarbe", cx, y + 42, OsUi.DARK_TEXT);
                for (int i = 0; i < OsUi.ACCENTS.length; i++) {
                    int sx = cx + i * 18;
                    ctx.fill(sx, y + 54, sx + 15, y + 69, OsUi.ACCENTS[i]);
                    if (Math.floorMod(os.storage().accent, OsUi.ACCENTS.length) == i) {
                        OsUi.border(ctx, sx - 1, y + 53, 17, 17, 0xFF1B2330);
                    }
                }
            }
            default -> {
                int ly = y + 6;
                String[] lines = {
                        "TechOS 2.0 (TechCore)",
                        "Energiebedarf: 100 pro Sekunde",
                        "Energie im PC: " + os.state().energy(),
                        "Funkmast: " + (os.state().towerDistance() >= 0 ? os.state().towerDistance() + " Blöcke" : "keiner"),
                        "Laufzeit: " + TaskManagerApp.time(os.uptimeSeconds()),
                        "Dateien: " + os.storage().files.size(),
                        "Speicher: " + Math.round(os.usedSpace() * 100) + "% belegt",
                        "Apps: " + os.installedApps().size()
                };
                for (String l : lines) {
                    OsUi.text(ctx, OsUi.font().plainSubstrByWidth(l, cw), cx, ly, OsUi.DARK_TEXT);
                    ly += 11;
                }
            }
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        if (x < 62) {
            int i = (y - 4) / 14;
            if (y >= 4 && i >= 0 && i < TABS.length) {
                tab = i;
            }
            return true;
        }
        int cx = 68;
        if (tab == 0 && OsUi.inside(x, y, cx, 35, 60, 13)) {
            apply();
        } else if (tab == 1) {
            if (OsUi.inside(x, y, cx, 18, 14, 13)) {
                os.storage().wallpaper = Math.floorMod(os.storage().wallpaper - 1, WALLPAPERS.length);
                os.save();
            } else if (OsUi.inside(x, y, cx + 106, 18, 14, 13)) {
                os.storage().wallpaper = Math.floorMod(os.storage().wallpaper + 1, WALLPAPERS.length);
                os.save();
            } else if (y >= 54 && y < 69) {
                int i = (x - cx) / 18;
                if (i >= 0 && i < OsUi.ACCENTS.length) {
                    os.storage().accent = i;
                    os.save();
                }
            }
        }
        return true;
    }

    private void apply() {
        String n = name.text.trim();
        if (!n.isEmpty()) {
            os.storage().user = n;
            os.save();
            os.toast("Name geändert");
        }
    }

    @Override
    public boolean key(KeyEvent input) {
        if (tab != 0) {
            return false;
        }
        if (input.key() == InputConstants.KEY_RETURN || input.key() == InputConstants.KEY_NUMPADENTER) {
            apply();
            return true;
        }
        return name.key(input);
    }

    @Override
    public boolean chr(CharacterEvent input) {
        return tab == 0 && name.chr(input);
    }
}
