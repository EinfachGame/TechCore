package de.einfachgame.techcore.client.os;

import de.einfachgame.techcore.computer.PcPayloads;
import de.einfachgame.techcore.client.os.apps.EditorApp;
import de.einfachgame.techcore.client.os.apps.PaintApp;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;

/**
 * TechOS 2.0: ein kleines Betriebssystem im Stil eines echten Desktops.
 *
 * <ul>
 *   <li>Desktop mit Hintergrundbild und App-Symbolen (Doppelklick öffnet, Rechtsklick zeigt ein Menü)</li>
 *   <li>Fenster: verschieben (Titelleiste), minimieren, maximieren, schließen, mehrere gleichzeitig</li>
 *   <li>Taskleiste mit Startmenü, offenen Programmen, Netz, Energie und Uhr</li>
 *   <li>Apps: Dateien, Editor, Rechner, Nachrichten, App Store, Einstellungen, Task-Manager und Store-Apps</li>
 * </ul>
 * Dateien, Apps und Einstellungen werden im PC gespeichert (auf dem Server).
 */
public class TechOsScreen extends Screen {

    public static final int TASKBAR = 18;
    /** Etwas unter dem Server-Limit (30000), damit Umlaute usw. sicher passen. */
    public static final int MAX_JSON = 28000;
    private static final int ICON = 24;
    private static final int CELL_W = 52;
    private static final int CELL_H = 46;

    private PcPayloads.State state;
    private final OsStorage storage;
    private final List<OsWindow> windows = new ArrayList<>();
    private boolean startOpen = false;
    private ContextMenu contextMenu;
    private String selectedIcon;
    private OsWindow dragging;
    private int dragDX;
    private int dragDY;
    private OsWindow pressed;
    private int saveTimer = -1;
    private int refreshTimer = 100;
    private String toast;
    private int toastTicks;
    private long bootTicks = 0;

    private record ContextMenu(int x, int y, List<String> items, List<Runnable> actions) {
    }

    public TechOsScreen(PcPayloads.State state) {
        super(Component.literal("TechOS"));
        this.state = state;
        this.storage = OsStorage.parse(state.storage());
    }

    // ------------------------------------------------------------------ Schnittstelle für Apps

    public PcPayloads.State state() {
        return state;
    }

    public OsStorage storage() {
        return storage;
    }

    /** Änderungen am Speicher: kurz danach zum Server schicken. */
    public void save() {
        saveTimer = 20;
    }

    /** Größe des Speichers in Zeichen (beim Handy hängt sie von den Speicherchips ab). */
    public int storageMax() {
        return MAX_JSON;
    }

    /** Wie viel vom PC-Speicher belegt ist (0..1). */
    public float usedSpace() {
        return storage.toJson().length() / (float) storageMax();
    }

    /** Passt der Speicher noch? Sonst Meldung und false. */
    public boolean checkSpace() {
        if (storage.toJson().length() > storageMax()) {
            toast("Speicher voll! Lösche Dateien.");
            return false;
        }
        return true;
    }

    public void send(int action, String target, String text) {
        ClientPlayNetworking.send(new PcPayloads.Action(state.pos(), action, target, text));
    }

    public int accent() {
        return OsUi.ACCENTS[Math.floorMod(storage.accent, OsUi.ACCENTS.length)];
    }

    public void toast(String message) {
        toast = message;
        toastTicks = 60;
        onToast(message);
    }

    /** Für das Handy: Hinweise auch in der Benachrichtigungsleiste sammeln. */
    protected void onToast(String message) {
    }

    /** Kurzer Klickton (nur Handys mit Lautsprecher). */
    public void clickSound() {
    }

    /** Antwort aus dem TechNet an alle offenen Apps weitergeben. */
    public void webResponse(PcPayloads.WebPage page) {
        if (page.status() == 7 && !page.body().isEmpty()) {
            toast(page.body());
        }
        for (OsWindow w : new ArrayList<>(windows)) {
            OsApp.guardRun(w.app, () -> w.app.webResponse(page));
        }
    }

    /** Öffnet die Browser-App mit einer Adresse (z. B. aus dem Web-Baukasten). */
    public void openBrowser(String address) {
        AppInfo info = AppInfo.byId("browser");
        for (OsWindow w : new ArrayList<>(windows)) {
            if (w.info == info && w.app instanceof de.einfachgame.techcore.client.os.apps.BrowserApp b) {
                focus(w);
                b.go(address);
                return;
            }
        }
        OsWindow w = open(info, new de.einfachgame.techcore.client.os.apps.BrowserApp(address));
        if (w != null) {
            focus(w);
        }
    }

    private String economyText = "";
    private com.google.gson.JsonObject economyCache = new com.google.gson.JsonObject();

    /** Bank, TechBay und Verträge des Spielers (vom Server, als JSON). */
    public com.google.gson.JsonObject economy() {
        String e = state.economy();
        if (!e.equals(economyText)) {
            economyText = e;
            try {
                economyCache = com.google.gson.JsonParser.parseString(e).getAsJsonObject();
            } catch (RuntimeException ex) {
                economyCache = new com.google.gson.JsonObject();
            }
        }
        return economyCache;
    }

    /** Ist das hier das Smartphone (und nicht ein PC)? */
    public boolean isPhone() {
        return false;
    }

    /** Der gerade angezeigte Hinweis (oder null). */
    String currentToast() {
        return toastTicks > 0 ? toast : null;
    }

    public List<OsWindow> windows() {
        return windows;
    }

    public long uptimeSeconds() {
        return state.uptime() / 20;
    }

    public boolean installed(AppInfo info) {
        return info.builtin() || storage.apps.contains(info.id());
    }

    public List<AppInfo> installedApps() {
        List<AppInfo> list = new ArrayList<>();
        for (AppInfo info : AppInfo.ALL) {
            if (installed(info)) {
                list.add(info);
            }
        }
        return list;
    }

    public OsWindow open(AppInfo info) {
        return open(info, info.factory().get());
    }

    public OsWindow open(AppInfo info, OsApp app) {
        int dw = this.width;
        int dh = this.height - TASKBAR;
        int w = Math.min(info.width(), dw - 10);
        int h = Math.min(info.height() + OsWindow.TITLE, dh - 10);
        int offset = (windows.size() % 6) * 14;
        int x = Math.max(4, (dw - w) / 2 - 40 + offset);
        int y = Math.max(4, (dh - h) / 2 - 30 + offset);
        OsWindow win = new OsWindow(info, app, x, y, w, h);
        windows.add(win);
        app.attach(this, win);
        startOpen = false;
        return win;
    }

    /** Öffnet eine Datei in der passenden App (Bilder in Paint, sonst im Editor). */
    public void openFile(String name) {
        if (name.endsWith(".bild")) {
            AppInfo paint = AppInfo.byId("paint");
            if (!installed(paint)) {
                toast("Für Bilder brauchst du Paint aus dem App Store");
                return;
            }
            open(paint, new PaintApp(name));
        } else {
            open(AppInfo.byId("editor"), new EditorApp(name));
        }
    }

    public void close(OsWindow win) {
        windows.remove(win);
        if (dragging == win) {
            dragging = null;
        }
        if (pressed == win) {
            pressed = null;
        }
    }

    protected void focus(OsWindow win) {
        windows.remove(win);
        windows.add(win);
        win.minimized = false;
    }

    private OsWindow focused() {
        for (int i = windows.size() - 1; i >= 0; i--) {
            if (!windows.get(i).minimized) {
                return windows.get(i);
            }
        }
        return null;
    }

    public boolean isFocused(OsWindow win) {
        return focused() == win;
    }

    private void toggleMax(OsWindow w) {
        if (w.maximized) {
            w.x = w.restoreX;
            w.y = w.restoreY;
            w.w = w.restoreW;
            w.h = w.restoreH;
            w.maximized = false;
        } else {
            w.restoreX = w.x;
            w.restoreY = w.y;
            w.restoreW = w.w;
            w.restoreH = w.h;
            w.x = 0;
            w.y = 0;
            w.w = this.width;
            w.h = this.height - TASKBAR;
            w.maximized = true;
        }
    }

    /** Neuer Zustand vom Server (Energie, Netz, Posteingang). Fenster und Dateien bleiben. */
    public void update(PcPayloads.State newState) {
        this.state = newState;
        for (OsWindow w : new ArrayList<>(windows)) {
            OsApp.guardRun(w.app, () -> w.app.serverUpdate());
        }
    }

    public PcPayloads.State getState() {
        return state;
    }

    private boolean running() {
        return state.status() == PcPayloads.STATUS_RUNNING;
    }

    // ------------------------------------------------------------------ Zeitgeber

    @Override
    public void tick() {
        bootTicks++;
        for (OsWindow w : new ArrayList<>(windows)) {
            OsApp.guardRun(w.app, () -> w.app.tick());
        }
        if (saveTimer > 0 && --saveTimer == 0) {
            saveTimer = -1;
            String json = storage.toJson();
            if (json.length() <= storageMax()) {
                send(PcPayloads.ACTION_SAVE_STORAGE, "", json);
            } else {
                toast("Speicher voll! Änderung nicht gespeichert.");
            }
        }
        if (--refreshTimer <= 0) {
            refreshTimer = 100;
            send(PcPayloads.ACTION_REFRESH, "", "");
        }
        if (toastTicks > 0) {
            toastTicks--;
        }
    }

    /**
     * Minecraft 26.3 bekommt Buchstaben nur, wenn die Texteingabe eingeschaltet ist (SDL). Ohne das kommen beim
     * Tippen keine Zeichen an.
     */
    @Override
    protected void init() {
        super.init();
        net.minecraft.client.Minecraft.getInstance().textInputManager().startTextInput(this);
    }

    @Override
    public void removed() {
        net.minecraft.client.Minecraft.getInstance().textInputManager().stopTextInput(this);
        if (saveTimer > 0 && storage.toJson().length() <= storageMax()) {
            saveTimer = -1;
            send(PcPayloads.ACTION_SAVE_STORAGE, "", storage.toJson());
        }
        super.removed();
    }

    // ------------------------------------------------------------------ Zeichnen

    @Override
    public void extractBackground(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        // eigener Hintergrund (Desktop), kein Abdunkeln der Welt
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        Font f = this.font;
        if (!running()) {
            ctx.fill(0, 0, width, height, 0xFF0A1A3A);
            OsUi.centered(ctx, ":(", width / 2, height / 2 - 40, 0xFFFFFFFF);
            String msg = state.status() == PcPayloads.STATUS_NO_POWER
                    ? "TechOS kann nicht starten: Der PC hat keinen Strom (100 pro Sekunde)."
                    : "TechOS: Kein Netz. Ein Funkmast mit Strom muss höchstens 400 Blöcke entfernt sein.";
            OsUi.centered(ctx, msg, width / 2, height / 2 - 10, 0xFFFFFFFF);
            OsUi.centered(ctx, "Klicken oder ESC zum Schließen", width / 2, height / 2 + 14, 0xFF9AB0D0);
            return;
        }
        if (bootTicks < 30) {
            ctx.fill(0, 0, width, height, 0xFF000000);
            OsUi.centered(ctx, "TechOS", width / 2, height / 2 - 12, 0xFFFFFFFF);
            int p = (int) (bootTicks * 80 / 30);
            ctx.fill(width / 2 - 40, height / 2 + 4, width / 2 - 40 + p, height / 2 + 7, accent());
            return;
        }
        drawWallpaper(ctx);
        drawIcons(ctx, mouseX, mouseY);
        for (OsWindow w : windows) {
            if (!w.minimized) {
                drawWindow(ctx, w, mouseX, mouseY);
            }
        }
        drawTaskbar(ctx, mouseX, mouseY);
        if (startOpen) {
            drawStartMenu(ctx, mouseX, mouseY);
        }
        if (contextMenu != null) {
            drawContextMenu(ctx, mouseX, mouseY);
        }
        if (toastTicks > 0 && toast != null) {
            int tw = f.width(toast) + 12;
            int tx = width - tw - 6;
            int ty = height - TASKBAR - 24;
            ctx.fill(tx, ty, tx + tw, ty + 18, 0xEE1B2330);
            OsUi.border(ctx, tx, ty, tw, 18, accent());
            OsUi.text(ctx, toast, tx + 6, ty + 5, 0xFFFFFFFF);
        }
    }

    private void drawWallpaper(GuiGraphicsExtractor ctx) {
        int[][] themes = {{0xFF0F3B73, 0xFF1E88E5}, {0xFF101418, 0xFF2C3E50}, {0xFF6A1B4D, 0xFFF39C12},
                {0xFF0B4F3C, 0xFF2ECC71}, {0xFF2A1458, 0xFF9B59B6}};
        int[] t = themes[Math.floorMod(storage.wallpaper, themes.length)];
        ctx.fillGradient(0, 0, width, height - TASKBAR, t[0], t[1]);
        // dezentes Logo
        int cx = width - 70;
        int cy = height - TASKBAR - 50;
        for (int i = 0; i < 4; i++) {
            int x = cx + (i % 2) * 18;
            int y = cy + (i / 2) * 18;
            ctx.fill(x, y, x + 16, y + 16, 0x30FFFFFF);
        }
        OsUi.text(ctx, "TechOS", cx + 2, cy + 40, 0x60FFFFFF);
    }

    private int iconCols() {
        return Math.max(1, (height - TASKBAR - 8) / CELL_H);
    }

    private void drawIcons(GuiGraphicsExtractor ctx, int mx, int my) {
        List<AppInfo> apps = installedApps();
        int rows = iconCols();
        for (int i = 0; i < apps.size(); i++) {
            AppInfo info = apps.get(i);
            int x = 8 + (i / rows) * CELL_W;
            int y = 6 + (i % rows) * CELL_H;
            boolean hover = OsUi.inside(mx, my, x, y, CELL_W - 4, CELL_H - 4);
            if (info.id().equals(selectedIcon) || hover) {
                ctx.fill(x - 2, y - 2, x + CELL_W - 6, y + CELL_H - 6, info.id().equals(selectedIcon) ? 0x605080FF : 0x30FFFFFF);
            }
            OsUi.icon(ctx, info, x + (CELL_W - 8 - ICON) / 2, y, ICON);
            String label = this.font.plainSubstrByWidth(info.name(), CELL_W - 6);
            ctx.text(this.font, label, x + (CELL_W - 8 - this.font.width(label)) / 2,
                    y + ICON + 3, 0xFFFFFFFF, true);
        }
    }

    private void drawWindow(GuiGraphicsExtractor ctx, OsWindow w, int mx, int my) {
        boolean active = focused() == w;
        ctx.fill(w.x + 3, w.y + 3, w.x + w.w + 3, w.y + w.h + 3, 0x50000000); // Schatten
        ctx.fill(w.x, w.y, w.x + w.w, w.y + w.h, OsUi.WINDOW_BG);
        int bar = active ? accent() : 0xFF7F8C9A;
        ctx.fill(w.x, w.y, w.x + w.w, w.y + OsWindow.TITLE, bar);
        OsUi.border(ctx, w.x, w.y, w.w, w.h, OsUi.darker(bar));
        OsUi.icon(ctx, w.info, w.x + 2, w.y + 2, 10);
        String title = this.font.plainSubstrByWidth(w.title, w.w - 64);
        ctx.text(this.font, title, w.x + 15, w.y + 3, 0xFFFFFFFF, false);
        // Knöpfe: _  □  x
        String[] glyphs = {"_", "□", "x"};
        for (int i = 0; i < 3; i++) {
            int bx = w.x + w.w - 42 + i * 14;
            boolean hover = OsUi.inside(mx, my, bx, w.y + 1, 13, 12);
            if (hover) {
                ctx.fill(bx, w.y + 1, bx + 13, w.y + 13, i == 2 ? 0xFFE53935 : 0x40FFFFFF);
            }
            OsUi.centered(ctx, glyphs[i], bx + 7, w.y + 3, 0xFFFFFFFF);
        }
        int cx = w.contentX();
        int cy = w.contentY();
        ctx.enableScissor(cx, cy, cx + w.contentW(), cy + w.contentH());
        OsApp.renderSafe(w.app, ctx, cx, cy, w.contentW(), w.contentH(), mx, my);
        ctx.disableScissor();
    }

    private void drawTaskbar(GuiGraphicsExtractor ctx, int mx, int my) {
        int y = height - TASKBAR;
        ctx.fill(0, y, width, height, 0xF0141A22);
        ctx.fill(0, y, width, y + 1, 0xFF2C3846);
        // Start
        boolean hs = OsUi.inside(mx, my, 0, y, 46, TASKBAR);
        ctx.fill(2, y + 2, 44, height - 2, startOpen || hs ? accent() : 0xFF26313E);
        OsUi.text(ctx, "⊞ Start", 6, y + 5, 0xFFFFFFFF);
        // offene Fenster
        int x = 50;
        for (OsWindow w : windows) {
            boolean active = focused() == w;
            boolean hover = OsUi.inside(mx, my, x, y + 2, 90, TASKBAR - 4);
            ctx.fill(x, y + 2, x + 90, height - 2, active ? 0xFF3A4A5E : hover ? 0xFF2E3B4B : 0xFF222C38);
            ctx.fill(x, height - 3, x + 90, height - 2, w.minimized ? 0xFF7F8C9A : accent());
            OsUi.icon(ctx, w.info, x + 3, y + 4, 10);
            OsUi.text(ctx, this.font.plainSubstrByWidth(w.title, 70), x + 16, y + 5, 0xFFFFFFFF);
            x += 94;
        }
        // rechts: Netz, Energie, Uhr
        String clock = clock();
        int cw = this.font.width(clock);
        OsUi.text(ctx, clock, width - cw - 6, y + 5, 0xFFFFFFFF);
        String net = state.towerDistance() >= 0 ? "▂▄▆ " + state.towerDistance() + "m" : "✕ Netz";
        String energy = "⚡" + state.energy();
        int nx = width - cw - 14 - this.font.width(net);
        OsUi.text(ctx, net, nx, y + 5, 0xFFB0C4DE);
        OsUi.text(ctx, energy, nx - this.font.width(energy) - 8, y + 5, 0xFFF4D03F);
    }

    public String clock() {
        if (this.minecraft == null || this.minecraft.level == null) {
            return "--:--";
        }
        long t = (this.minecraft.level.getOverworldClockTime() + 6000) % 24000;
        return String.format("%02d:%02d", t / 1000, (t % 1000) * 60 / 1000);
    }

    private static final int START_W = 150;

    private int startHeight() {
        return 30 + installedApps().size() * 14 + 34;
    }

    private void drawStartMenu(GuiGraphicsExtractor ctx, int mx, int my) {
        int h = startHeight();
        int y0 = height - TASKBAR - h;
        ctx.fill(0, y0, START_W, height - TASKBAR, 0xF51B2330);
        OsUi.border(ctx, 0, y0, START_W, h, 0xFF2C3846);
        ctx.fill(4, y0 + 4, 24, y0 + 24, accent());
        OsUi.centered(ctx, storage.user.isEmpty() ? "?" : storage.user.substring(0, 1).toUpperCase(), 14, y0 + 10,
                0xFFFFFFFF);
        OsUi.text(ctx, this.font.plainSubstrByWidth(storage.user, START_W - 34), 30, y0 + 10, 0xFFFFFFFF);
        int y = y0 + 30;
        for (AppInfo info : installedApps()) {
            boolean hover = OsUi.inside(mx, my, 2, y, START_W - 4, 13);
            if (hover) {
                ctx.fill(2, y, START_W - 2, y + 13, 0x40FFFFFF);
            }
            OsUi.icon(ctx, info, 6, y + 1, 11);
            OsUi.text(ctx, info.name(), 22, y + 3, 0xFFFFFFFF);
            y += 14;
        }
        ctx.fill(4, y + 2, START_W - 4, y + 3, 0xFF2C3846);
        String[] power = {"⟳ Neu starten", "⏻ Herunterfahren"};
        for (int i = 0; i < 2; i++) {
            int by = y + 6 + i * 13;
            boolean hover = OsUi.inside(mx, my, 2, by, START_W - 4, 12);
            if (hover) {
                ctx.fill(2, by, START_W - 2, by + 12, i == 1 ? 0x80E53935 : 0x40FFFFFF);
            }
            OsUi.text(ctx, power[i], 8, by + 2, 0xFFFFFFFF);
        }
    }

    private void drawContextMenu(GuiGraphicsExtractor ctx, int mx, int my) {
        ContextMenu m = contextMenu;
        int w = 130;
        int h = m.items().size() * 13 + 4;
        ctx.fill(m.x(), m.y(), m.x() + w, m.y() + h, 0xF5F2F4F7);
        OsUi.border(ctx, m.x(), m.y(), w, h, 0xFFA9B4C0);
        for (int i = 0; i < m.items().size(); i++) {
            int iy = m.y() + 2 + i * 13;
            if (OsUi.inside(mx, my, m.x(), iy, w, 13)) {
                ctx.fill(m.x() + 1, iy, m.x() + w - 1, iy + 13, accent());
            }
            OsUi.text(ctx, m.items().get(i), m.x() + 6, iy + 3, OsUi.inside(mx, my, m.x(), iy, w, 13)
                    ? 0xFFFFFFFF : OsUi.DARK_TEXT);
        }
    }

    // ------------------------------------------------------------------ Maus und Tastatur

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        int button = click.button();
        if (!running()) {
            this.onClose();
            return true;
        }
        // Kontextmenü
        if (contextMenu != null) {
            ContextMenu m = contextMenu;
            contextMenu = null;
            int h = m.items().size() * 13 + 4;
            if (OsUi.inside(mx, my, m.x(), m.y(), 130, h)) {
                int i = (int) ((my - m.y() - 2) / 13);
                if (i >= 0 && i < m.actions().size()) {
                    m.actions().get(i).run();
                }
            }
            return true;
        }
        // Startmenü
        if (startOpen) {
            int h = startHeight();
            int y0 = height - TASKBAR - h;
            if (OsUi.inside(mx, my, 0, y0, START_W, h)) {
                int y = y0 + 30;
                for (AppInfo info : installedApps()) {
                    if (OsUi.inside(mx, my, 2, y, START_W - 4, 13)) {
                        open(info);
                        return true;
                    }
                    y += 14;
                }
                if (OsUi.inside(mx, my, 2, y + 6, START_W - 4, 12)) {
                    windows.clear();
                    bootTicks = 0;
                    startOpen = false;
                } else if (OsUi.inside(mx, my, 2, y + 19, START_W - 4, 12)) {
                    this.onClose();
                }
                return true;
            }
            if (!OsUi.inside(mx, my, 0, height - TASKBAR, 46, TASKBAR)) {
                startOpen = false;
            }
        }
        // Taskleiste
        if (my >= height - TASKBAR) {
            if (mx < 46) {
                startOpen = !startOpen;
                return true;
            }
            int x = 50;
            for (OsWindow w : new ArrayList<>(windows)) {
                if (OsUi.inside(mx, my, x, height - TASKBAR, 90, TASKBAR)) {
                    if (focused() == w) {
                        w.minimized = true;
                    } else {
                        focus(w);
                    }
                    return true;
                }
                x += 94;
            }
            return true;
        }
        // Fenster (oberstes zuerst)
        for (int i = windows.size() - 1; i >= 0; i--) {
            OsWindow w = windows.get(i);
            if (w.minimized || !w.contains(mx, my)) {
                continue;
            }
            focus(w);
            if (w.inTitle(mx, my)) {
                int bx = w.x + w.w - 42;
                if (OsUi.inside(mx, my, bx, w.y + 1, 13, 12)) {
                    w.minimized = true;
                } else if (OsUi.inside(mx, my, bx + 14, w.y + 1, 13, 12) || doubled) {
                    toggleMax(w);
                } else if (OsUi.inside(mx, my, bx + 28, w.y + 1, 13, 12)) {
                    close(w);
                } else if (!w.maximized) {
                    dragging = w;
                    dragDX = (int) mx - w.x;
                    dragDY = (int) my - w.y;
                }
                return true;
            }
            pressed = w;
            OsApp.guardRun(w.app, () -> w.app.click((int) mx - w.contentX(), (int) my - w.contentY(), button, doubled));
            return true;
        }
        // Desktop
        selectedIcon = null;
        List<AppInfo> apps = installedApps();
        int rows = iconCols();
        for (int i = 0; i < apps.size(); i++) {
            int x = 8 + (i / rows) * CELL_W;
            int y = 6 + (i % rows) * CELL_H;
            if (OsUi.inside(mx, my, x, y, CELL_W - 4, CELL_H - 4)) {
                selectedIcon = apps.get(i).id();
                if (doubled || button == 1) {
                    if (button == 1) {
                        AppInfo info = apps.get(i);
                        contextMenu = new ContextMenu((int) mx, (int) my, List.of("Öffnen", "Info"),
                                List.of(() -> open(info), () -> toast(info.name() + ": " + info.description())));
                    } else {
                        open(apps.get(i));
                    }
                }
                return true;
            }
        }
        if (button == 1) {
            contextMenu = new ContextMenu((int) mx, (int) my,
                    List.of("Neues Textdokument", "Hintergrund wechseln", "Dateien öffnen", "Einstellungen", "Aktualisieren"),
                    List.of(() -> {
                        String name = storage.freeName("Neues Dokument", ".txt");
                        if (storage.files.size() < OsStorage.MAX_FILES) {
                            storage.files.put(name, "");
                            save();
                            openFile(name);
                        }
                    }, () -> {
                        storage.wallpaper++;
                        save();
                    }, () -> open(AppInfo.byId("explorer")),
                            () -> open(AppInfo.byId("settings")),
                            () -> send(PcPayloads.ACTION_REFRESH, "", "")));
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
        if (dragging != null) {
            dragging.x = Math.max(-dragging.w + 40, Math.min(width - 40, (int) click.x() - dragDX));
            dragging.y = Math.max(0, Math.min(height - TASKBAR - OsWindow.TITLE, (int) click.y() - dragDY));
            return true;
        }
        if (pressed != null && !pressed.minimized) {
            OsApp.guardRun(pressed.app, () -> pressed.app.drag((int) click.x() - pressed.contentX(), (int) click.y() - pressed.contentY(), click.button()));
            return true;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        if (pressed != null) {
            OsApp.guardRun(pressed.app, () -> pressed.app.release((int) click.x() - pressed.contentX(), (int) click.y() - pressed.contentY(),
                    click.button()));
        }
        dragging = null;
        pressed = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        for (int i = windows.size() - 1; i >= 0; i--) {
            OsWindow w = windows.get(i);
            if (!w.minimized && w.contains(mouseX, mouseY)) {
                OsApp.guardRun(w.app, () -> w.app.scroll(vertical > 0 ? -1 : 1));
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (input.key() == InputConstants.KEY_ESCAPE) {
            if (contextMenu != null || startOpen) {
                contextMenu = null;
                startOpen = false;
                return true;
            }
            this.onClose();
            return true;
        }
        OsWindow f = focused();
        if (f != null && OsApp.guard(f.app, () -> f.app.key(input))) {
            return true;
        }
        return true; // keine Tasten an das Spiel durchreichen (z. B. Inventar-Taste)
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        OsWindow f = focused();
        if (f != null) {
            OsApp.guardRun(f.app, () -> f.app.chr(input));
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
