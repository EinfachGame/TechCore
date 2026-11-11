package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.AppInfo;
import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import de.einfachgame.techcore.client.os.OsWindow;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;

/** App Store: zusätzliche Apps installieren und wieder entfernen. Installieren dauert kurz (Ladebalken). */
public class StoreApp extends OsApp {

    private static final int ROW = 30;
    private int scroll;
    private String installing;
    private int progress;

    private List<AppInfo> storeApps() {
        List<AppInfo> list = new ArrayList<>();
        for (AppInfo a : AppInfo.ALL) {
            if (!a.builtin()) {
                list.add(a);
            }
        }
        return list;
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + 18, os.accent());
        OsUi.text(ctx, "⬇ App Store", x + 5, y + 5, 0xFFFFFFFF);
        String n = storeApps().size() + " Apps";
        OsUi.text(ctx, n, x + w - 5 - OsUi.font().width(n), y + 5, 0xD0FFFFFF);
        List<AppInfo> apps = storeApps();
        int rows = (h - 20) / ROW;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, apps.size() - rows)));
        int ry = y + 20;
        for (int i = scroll; i < Math.min(apps.size(), scroll + rows + 1); i++) {
            AppInfo a = apps.get(i);
            if (i % 2 == 0) {
                ctx.fill(x, ry, x + w, ry + ROW, 0xFFE9EDF2);
            }
            OsUi.icon(ctx, a, x + 4, ry + 4, 22);
            OsUi.text(ctx, a.name(), x + 30, ry + 4, OsUi.DARK_TEXT);
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(a.description(), w - 100), x + 30, ry + 16, 0xFF5A6675);
            int bx = x + w - 62;
            boolean inst = os.installed(a);
            if (a.id().equals(installing)) {
                ctx.fill(bx, ry + 9, bx + 58, ry + 21, 0xFFD5DCE4);
                ctx.fill(bx, ry + 9, bx + progress * 58 / 40, ry + 21, os.accent());
                OsUi.centered(ctx, progress * 100 / 40 + "%", bx + 29, ry + 11, OsUi.DARK_TEXT);
            } else if (inst) {
                OsUi.button(ctx, bx, ry + 3, 58, 11, "Öffnen", OsUi.inside(mx, my, bx, ry + 3, 58, 11), os.accent());
                OsUi.button(ctx, bx, ry + 16, 58, 11, "Entfernen", OsUi.inside(mx, my, bx, ry + 16, 58, 11), 0xFFE53935);
            } else {
                OsUi.button(ctx, bx, ry + 9, 58, 12, "Installieren", OsUi.inside(mx, my, bx, ry + 9, 58, 12), 0xFF2ECC71);
            }
            ry += ROW;
        }
        if (scroll > 0) {
            OsUi.centered(ctx, "▲", x + w / 2, y + 20, OsUi.SUBTLE);
        }
        if (scroll + rows < apps.size()) {
            OsUi.centered(ctx, "▼ (Mausrad / Pfeile)", x + w / 2, y + h - 9, OsUi.SUBTLE);
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        if (y < 20) {
            return true;
        }
        int i = scroll + (y - 20) / ROW;
        int ry = 20 + (i - scroll) * ROW;
        List<AppInfo> apps = storeApps();
        if (i < 0 || i >= apps.size() || installing != null) {
            return true;
        }
        AppInfo a = apps.get(i);
        int bx = w - 62;
        if (os.installed(a)) {
            if (OsUi.inside(x, y, bx, ry + 3, 58, 11)) {
                os.open(a);
            } else if (OsUi.inside(x, y, bx, ry + 16, 58, 11)) {
                os.storage().apps.remove(a.id());
                for (OsWindow win : new ArrayList<>(os.windows())) {
                    if (win.info() == a) {
                        os.close(win);
                    }
                }
                os.save();
                os.toast(a.name() + " entfernt");
            }
        } else if (OsUi.inside(x, y, bx, ry + 9, 58, 12)) {
            installing = a.id();
            progress = 0;
        }
        return true;
    }

    @Override
    public void tick() {
        if (installing != null) {
            progress += 2;
            if (progress >= 40) {
                os.storage().apps.add(installing);
                os.save();
                os.toast(AppInfo.byId(installing).name() + " installiert – jetzt auf dem Desktop");
                installing = null;
            }
        }
    }

    @Override
    public boolean key(KeyEvent input) {
        if (input.key() == InputConstants.KEY_DOWN) {
            scroll++;
            return true;
        }
        if (input.key() == InputConstants.KEY_UP) {
            scroll = Math.max(0, scroll - 1);
            return true;
        }
        return false;
    }

    @Override
    public boolean scroll(int amount) {
        scroll = Math.max(0, scroll + amount);
        return true;
    }
}
