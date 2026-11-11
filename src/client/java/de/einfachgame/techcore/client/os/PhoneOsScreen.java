package de.einfachgame.techcore.client.os;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.einfachgame.techcore.computer.PcPayloads;
import de.einfachgame.techcore.electronics.PhoneDesign;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import com.mojang.blaze3d.platform.InputConstants;

/**
 * TechOS Mobile: das System auf Handy und Tablet. Eigenes Bedienkonzept wie bei einem echten Handy:
 * Sperrbildschirm, Startbildschirm mit Seiten und Dock, Apps im Vollbild mit App-Leiste, unten die Navigation
 * (Zurück, Start, Übersicht), oben die Statusleiste mit Benachrichtigungen zum Herunterziehen.
 *
 * <p>Der Bildschirm bleibt im Speicher: Beim nächsten Öffnen geht es genau da weiter, wo man aufgehört hat
 * (offene Apps, eingegebene Texte, Spielstände). Nur ein anderes Gerät startet neu.
 */
public class PhoneOsScreen extends TechOsScreen {

    private static PhoneOsScreen cached;
    private static String cachedId = "";

    private static final int STATUS = 10;
    private static final int NAV = 14;
    private static final int[][] WALLPAPERS = {{0xFF0F2F5C, 0xFF3A7BD5}, {0xFF141E30, 0xFF243B55},
            {0xFF7B2F59, 0xFFF0A04B}, {0xFF0B4F3C, 0xFF56C596}, {0xFF2A1458, 0xFFB06AB3}};
    private static final String[] DOCK = {"bank", "techbay", "browser", "messages"};

    private enum Mode { LOCK, HOME, APP, RECENTS }

    private Mode mode = Mode.LOCK;
    private final PhoneDesign design;
    private int limit;
    private boolean tablet;
    // Gerät und Bildschirm
    private int px, py, pw, ph;
    private int sx, sy, sw, sh;
    // Startbildschirm
    private int page;
    private double dragStartX = Double.NaN;
    private double dragNowX;
    // Benachrichtigungen
    private boolean shade;
    private final List<String> notes = new ArrayList<>();
    private int seenInbox;
    private boolean soundOn = true;
    // Animationen
    private int unlockAnim = -1;
    private int openAnim = -1;
    private int animX, animY;
    private int animColor;
    private OsWindow pressedWindow;
    private long ticks;
    private double lastMX;
    private double lastMY;

    private PhoneOsScreen(PcPayloads.State state, JsonObject meta) {
        super(state);
        PhoneDesign d = meta.has("design") && !meta.get("design").getAsString().isEmpty()
                ? PhoneDesign.parse(meta.get("design").getAsString()) : null;
        this.design = d;
        this.tablet = d != null && d.form == PhoneDesign.FORM_TABLET;
        this.limit = meta.has("limit") ? meta.get("limit").getAsInt() : MAX_JSON;
        this.seenInbox = state.inbox().size();
        this.soundOn = storage().getInt("phoneSound", 1) == 1;
    }

    private static JsonObject meta(PcPayloads.State state) {
        try {
            return JsonParser.parseString(state.note()).getAsJsonObject();
        } catch (RuntimeException e) {
            return new JsonObject();
        }
    }

    /** Handy öffnen: dasselbe Gerät macht genau da weiter, wo es war. */
    public static void show(PcPayloads.State state) {
        JsonObject meta = meta(state);
        String id = meta.has("id") ? meta.get("id").getAsString() : "";
        Minecraft mc = Minecraft.getInstance();
        if (cached == null || !cachedId.equals(id)) {
            cached = new PhoneOsScreen(state, meta);
            cachedId = id;
        } else {
            cached.update(state);
            cached.limit = meta.has("limit") ? meta.get("limit").getAsInt() : MAX_JSON;
        }
        mc.gui.setScreen(cached);
    }

    /** Beim Verlassen der Welt vergessen. */
    public static void forget() {
        cached = null;
        cachedId = "";
    }

    @Override
    public boolean isPhone() {
        return true;
    }

    @Override
    public int storageMax() {
        return Math.min(MAX_JSON, limit);
    }

    private int maxApps() {
        return design == null ? 8 : design.maxApps();
    }

    @Override
    public void clickSound() {
        if (soundOn && (design == null || design.hasSpeaker())) {
            Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.8f, 0.15f));
        }
    }

    private void ding() {
        if (soundOn && (design == null || design.hasSpeaker())) {
            Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), 1.5f, 0.4f));
        }
    }

    @Override
    protected void onToast(String message) {
        notes.add(0, message);
        while (notes.size() > 8) {
            notes.remove(notes.size() - 1);
        }
    }

    @Override
    public void update(PcPayloads.State newState) {
        int before = state().inbox().size();
        super.update(newState);
        if (newState.inbox().size() > before) {
            ding();
            String last = newState.inbox().get(newState.inbox().size() - 1);
            toast("✉ " + last);
        }
    }

    // ------------------------------------------------------------------ Aufbau

    @Override
    protected void init() {
        super.init();
        if (tablet) {
            pw = Math.min(440, this.width - 12);
            ph = Math.min(280, this.height - 12);
            px = (this.width - pw) / 2;
            py = (this.height - ph) / 2;
            sx = px + 9;
            sy = py + 9;
            sw = pw - 18;
            sh = ph - 18;
        } else {
            ph = Math.min(360, this.height - 10);
            pw = Math.min(200, Math.max(150, (int) (ph * 0.56)));
            px = (this.width - pw) / 2;
            py = (this.height - ph) / 2;
            sx = px + 6;
            sy = py + 16;
            sw = pw - 12;
            sh = ph - 16 - 8;
        }
        for (OsWindow w : windows()) {
            fit(w);
        }
    }

    private int appTop() {
        return sy + STATUS;
    }

    private int appBottom() {
        return sy + sh - NAV;
    }

    private void fit(OsWindow w) {
        w.x = sx - 1;
        w.y = appTop();
        w.w = sw + 2;
        w.h = appBottom() - appTop() + 1;
        w.maximized = true;
    }

    @Override
    public OsWindow open(AppInfo info, OsApp app) {
        clickSound();
        // Jede App läuft nur einmal (Editor und Browser dürfen mehrfach)
        boolean multi = info.id().equals("editor") || info.id().equals("browser");
        if (!multi) {
            for (OsWindow w : new ArrayList<>(windows())) {
                if (w.info == info) {
                    bringToFront(w);
                    return w;
                }
            }
        }
        // Prozessor-Grenze: älteste App schließen
        while (windows().size() >= maxApps()) {
            OsWindow oldest = windows().get(0);
            close(oldest);
            toast("Zu wenig Leistung: " + oldest.title + " wurde beendet");
        }
        OsWindow w = super.open(info, app);
        fit(w);
        for (OsWindow o : windows()) {
            o.minimized = o != w;
        }
        startOpenAnim(info.color());
        mode = Mode.APP;
        return w;
    }

    private void bringToFront(OsWindow w) {
        focus(w);
        startOpenAnim(w.info.color());
    }

    @Override
    protected void focus(OsWindow w) {
        super.focus(w);
        for (OsWindow o : windows()) {
            o.minimized = o != w;
        }
        mode = Mode.APP;
    }

    private void startOpenAnim(int color) {
        openAnim = 0;
        animColor = color;
        animX = (int) lastMX;
        animY = (int) lastMY;
    }

    private OsWindow top() {
        List<OsWindow> ws = windows();
        for (int i = ws.size() - 1; i >= 0; i--) {
            if (!ws.get(i).minimized) {
                return ws.get(i);
            }
        }
        return null;
    }

    private void goHome() {
        clickSound();
        for (OsWindow w : windows()) {
            w.minimized = true;
        }
        mode = Mode.HOME;
        shade = false;
    }

    private void goBack() {
        clickSound();
        OsWindow t = top();
        if (mode == Mode.RECENTS) {
            mode = t == null ? Mode.HOME : Mode.APP;
            return;
        }
        if (t != null) {
            close(t);
            if (!windows().isEmpty()) {
                bringToFront(windows().get(windows().size() - 1));
                openAnim = -1;
            } else {
                mode = Mode.HOME;
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        ticks++;
        if (unlockAnim >= 0 && ++unlockAnim > 6) {
            unlockAnim = -1;
            mode = top() != null ? Mode.APP : Mode.HOME;
        }
        if (openAnim >= 0 && ++openAnim > 5) {
            openAnim = -1;
        }
        if (mode == Mode.APP && top() == null) {
            mode = Mode.HOME;
        }
    }

    // ------------------------------------------------------------------ Zeichnen

    @Override
    public void extractBackground(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        // Kein Abdunkeln: Man sieht die Welt, nur das Gerät liegt davor.
    }

    private int caseColor() {
        return design == null ? 0xFF1C1F24 : design.caseColor;
    }

    private int frameColor() {
        return design == null ? 0xFF3A3F47 : design.frameColor;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        drawBody(ctx);
        ctx.enableScissor(sx, sy, sx + sw, sy + sh);
        boolean signal = state().status() == PcPayloads.STATUS_RUNNING;
        if (mode == Mode.LOCK || unlockAnim >= 0) {
            if (unlockAnim >= 0) {
                drawHome(ctx, mouseX, mouseY);
            }
            int off = unlockAnim < 0 ? 0 : (int) (sh * (unlockAnim + delta) / 6f);
            drawLock(ctx, off);
        } else if (!signal) {
            drawNoSignal(ctx);
        } else if (mode == Mode.RECENTS) {
            drawRecents(ctx, mouseX, mouseY);
        } else if (mode == Mode.APP && top() != null) {
            drawApp(ctx, top(), mouseX, mouseY);
            if (openAnim >= 0) {
                float t = Math.min(1f, (openAnim + delta) / 5f);
                int x0 = (int) (animX + (sx - animX) * t);
                int y0 = (int) (animY + (appTop() - animY) * t);
                int x1 = (int) (animX + (sx + sw - animX) * t);
                int y1 = (int) (animY + (appBottom() - animY) * t);
                int alpha = (int) (255 * (1f - t));
                ctx.fill(sx, appTop(), sx + sw, appBottom(), (alpha << 24) | (animColor & 0xFFFFFF));
                ctx.fill(x0, y0, x1, y1, ((int) (alpha * 0.8f) << 24) | 0xFFFFFF);
            }
        } else {
            drawHome(ctx, mouseX, mouseY);
        }
        if (mode != Mode.LOCK) {
            drawNav(ctx, mouseX, mouseY);
        }
        drawStatus(ctx);
        if (shade) {
            drawShade(ctx, mouseX, mouseY);
        }
        drawBanner(ctx);
        ctx.disableScissor();
    }

    private void drawBody(GuiGraphicsExtractor ctx) {
        int r = tablet ? 10 : 14;
        OsUi.roundRect(ctx, px - 2, py - 2, pw + 4, ph + 4, r + 2, frameColor());
        OsUi.roundRect(ctx, px, py, pw, ph, r, caseColor());
        // Glanzkante
        OsUi.roundRect(ctx, px + 2, py + 2, pw - 4, 3, 2, 0x18FFFFFF);
        // Bildschirmglas-Rand
        ctx.fill(sx - 1, sy - 1, sx + sw + 1, sy + sh + 1, 0xFF050607);
        if (!tablet) {
            // Lautsprecher und Kamera
            int cx = px + pw / 2;
            OsUi.roundRect(ctx, cx - 14, py + 6, 28, 3, 1, OsUi.darker(OsUi.darker(caseColor())));
            OsUi.roundRect(ctx, cx + 20, py + 5, 5, 5, 2, 0xFF0C1220);
            ctx.fill(cx + 21, py + 6, cx + 22, py + 7, 0xFF3A5A8C);
        } else {
            int cy = py + ph / 2;
            OsUi.roundRect(ctx, px + 2, cy - 2, 4, 4, 2, 0xFF0C1220);
        }
        // Seitentasten
        ctx.fill(px + pw + 2, py + 40, px + pw + 3, py + 62, OsUi.darker(frameColor()));
        ctx.fill(px - 3, py + 36, px - 2, py + 48, OsUi.darker(frameColor()));
        ctx.fill(px - 3, py + 52, px - 2, py + 64, OsUi.darker(frameColor()));
        // Benachrichtigungs-LED
        int led = design == null ? 0 : design.ledColor();
        if (led != 0 && state().inbox().size() > seenInbox && (ticks / 10) % 2 == 0) {
            int lx = tablet ? px + pw - 6 : px + 10;
            int ly = tablet ? py + 4 : py + 6;
            OsUi.roundRect(ctx, lx - 1, ly - 1, 5, 5, 2, (led & 0xFFFFFF) | 0x60000000);
            ctx.fill(lx, ly, lx + 3, ly + 3, led);
        }
    }

    private void drawStatus(GuiGraphicsExtractor ctx) {
        boolean dark = mode == Mode.APP && top() != null;
        ctx.fill(sx, sy, sx + sw, sy + STATUS, dark ? 0xFF101418 : 0x40000000);
        OsUi.text(ctx, clock(), sx + 4, sy + 1, 0xFFFFFFFF);
        int x = sx + sw - 4;
        // Akku
        ctx.fill(x - 11, sy + 2, x - 1, sy + 7, 0xFFFFFFFF);
        ctx.fill(x - 10, sy + 3, x - 2, sy + 6, 0xFF2ECC71);
        ctx.fill(x - 1, sy + 3, x, sy + 6, 0xFFFFFFFF);
        x -= 15;
        // Netz: Balken nach Abstand
        int d = state().towerDistance();
        int range = 400 + (design == null ? 0 : design.rangeBonus());
        int bars = d < 0 ? 0 : d < range / 4 ? 4 : d < range / 2 ? 3 : d < range * 3 / 4 ? 2 : 1;
        for (int i = 0; i < 4; i++) {
            int bh = 2 + i * 2;
            ctx.fill(x - 14 + i * 3, sy + 8 - bh, x - 12 + i * 3, sy + 8, i < bars ? 0xFFFFFFFF : 0x50FFFFFF);
        }
        if (bars == 0) {
            OsUi.text(ctx, "✕", x - 22, sy + 1, 0xFFE74C3C);
        }
        // Ungelesene Nachrichten
        if (state().inbox().size() > seenInbox) {
            OsUi.text(ctx, "✉", sx + 4 + OsUi.font().width(clock()) + 5, sy + 1, 0xFFF4D03F);
        }
    }

    private void drawLock(GuiGraphicsExtractor ctx, int off) {
        int y = sy - off;
        int[] wp = WALLPAPERS[Math.floorMod(storage().wallpaper, WALLPAPERS.length)];
        ctx.fillGradient(sx, y, sx + sw, y + sh, OsUi.darker(wp[0]), OsUi.darker(wp[1]));
        String time = clock();
        ctx.pose().pushMatrix();
        ctx.pose().translate(sx + sw / 2f, y + sh * 0.18f);
        ctx.pose().scale(3f, 3f);
        OsUi.centered(ctx, time, 0, 0, 0xFFFFFFFF);
        ctx.pose().popMatrix();
        long day = Minecraft.getInstance().level == null ? 0
                : Minecraft.getInstance().level.getOverworldClockTime() / 24000 + 1;
        OsUi.centered(ctx, "Tag " + day, sx + sw / 2, (int) (y + sh * 0.18f) + 30, 0xFFE0E6EE);
        int ny = (int) (y + sh * 0.40f);
        int unread = state().inbox().size() - seenInbox;
        if (unread > 0) {
            OsUi.roundRect(ctx, sx + 8, ny, sw - 16, 28, 6, 0x60FFFFFF);
            OsUi.text(ctx, "✉ Nachrichten", sx + 14, ny + 4, 0xFFFFFFFF);
            String last = state().inbox().get(state().inbox().size() - 1);
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(last, sw - 30), sx + 14, ny + 15, 0xFFE8EEF6);
            ny += 32;
        }
        if (economy().has("balance")) {
            OsUi.roundRect(ctx, sx + 8, ny, sw - 16, 18, 6, 0x40FFFFFF);
            OsUi.text(ctx, "Konto: " + economy().get("balance").getAsLong() + " Groschen", sx + 14, ny + 5, 0xFFF4D03F);
        }
        String name = design != null && !design.name.isBlank() ? design.name : storage().user;
        OsUi.centered(ctx, name, sx + sw / 2, y + sh - 34, 0xB0FFFFFF);
        boolean blink = (ticks / 15) % 2 == 0;
        OsUi.centered(ctx, "▲ Zum Entsperren tippen", sx + sw / 2, y + sh - 20, blink ? 0xFFFFFFFF : 0x90FFFFFF);
        OsUi.roundRect(ctx, sx + sw / 2 - 20, y + sh - 6, 40, 3, 1, 0xC0FFFFFF);
    }

    private void drawNoSignal(GuiGraphicsExtractor ctx) {
        ctx.fillGradient(sx, appTop(), sx + sw, appBottom(), 0xFF1B2631, 0xFF0B0F14);
        int cy = (appTop() + appBottom()) / 2;
        OsUi.roundRect(ctx, sx + sw / 2 - 16, cy - 46, 32, 32, 16, 0xFF3A2224);
        OsUi.centered(ctx, "✕", sx + sw / 2, cy - 34, 0xFFE74C3C);
        OsUi.centered(ctx, "Kein Netz", sx + sw / 2, cy - 6, 0xFFFFFFFF);
        int range = 400 + (design == null ? 0 : design.rangeBonus());
        OsUi.wrapped(ctx, "Ein Funkmast mit Strom muss höchstens " + range + " Blöcke entfernt sein.",
                sx + 12, cy + 8, sw - 24, 0xFF9AA6B4);
    }

    private List<AppInfo> gridApps() {
        List<AppInfo> out = new ArrayList<>();
        for (AppInfo a : installedApps()) {
            boolean dock = false;
            for (String d : DOCK) {
                if (d.equals(a.id())) {
                    dock = true;
                }
            }
            if (!dock) {
                out.add(a);
            }
        }
        return out;
    }

    private int cols() {
        return tablet ? 7 : 4;
    }

    private int cellW() {
        return sw / cols();
    }

    private static final int CELL_H = 40;
    private static final int ICON = 22;

    private int gridTop() {
        return appTop() + (page == 0 && !tablet ? 44 : 8);
    }

    private int dockTop() {
        return appBottom() - 34;
    }

    private int rowsPerPage(int p) {
        int top = appTop() + (p == 0 && !tablet ? 44 : 8);
        return Math.max(1, (dockTop() - 10 - top) / CELL_H);
    }

    private int pages() {
        int n = gridApps().size();
        int p = 0;
        while (n > 0) {
            n -= rowsPerPage(p) * cols();
            p++;
        }
        return Math.max(1, p);
    }

    private int firstIndex(int p) {
        int i = 0;
        for (int k = 0; k < p; k++) {
            i += rowsPerPage(k) * cols();
        }
        return i;
    }

    private void drawWallpaper(GuiGraphicsExtractor ctx, int top, int bottom) {
        int[] wp = WALLPAPERS[Math.floorMod(storage().wallpaper, WALLPAPERS.length)];
        ctx.fillGradient(sx, sy, sx + sw, sy + sh, wp[0], wp[1]);
        // weiche Kreise als Muster
        OsUi.roundRect(ctx, sx + sw - 50, sy + sh / 3, 90, 90, 45, 0x14FFFFFF);
        OsUi.roundRect(ctx, sx - 30, sy + sh * 2 / 3, 70, 70, 35, 0x10FFFFFF);
        OsUi.roundRect(ctx, sx + sw / 3, sy + 24, 40, 40, 20, 0x0CFFFFFF);
    }

    private void drawHome(GuiGraphicsExtractor ctx, int mx, int my) {
        drawWallpaper(ctx, appTop(), appBottom());
        int shift = Double.isNaN(dragStartX) ? 0 : (int) (dragNowX - dragStartX);
        // Uhr-Widget auf der ersten Seite
        if (page == 0 && !tablet) {
            int wy = appTop() + 6;
            OsUi.roundRect(ctx, sx + 6 + shift, wy, sw - 12, 34, 8, 0x30FFFFFF);
            ctx.pose().pushMatrix();
            ctx.pose().translate(sx + 12f + shift, wy + 5f);
            ctx.pose().scale(2f, 2f);
            OsUi.text(ctx, clock(), 0, 0, 0xFFFFFFFF);
            ctx.pose().popMatrix();
            long day = Minecraft.getInstance().level == null ? 0
                    : Minecraft.getInstance().level.getOverworldClockTime() / 24000 + 1;
            OsUi.text(ctx, "Tag " + day, sx + 14 + shift, wy + 23, 0xFFE0E6EE);
            if (economy().has("balance")) {
                String b = economy().get("balance").getAsLong() + " G";
                OsUi.text(ctx, b, sx + sw - 12 - OsUi.font().width(b) + shift, wy + 6, 0xFFF4D03F);
            }
            String net = state().towerDistance() >= 0 ? state().towerDistance() + " m zum Mast" : "kein Netz";
            OsUi.text(ctx, net, sx + sw - 12 - OsUi.font().width(net) + shift, wy + 22, 0xFFE0E6EE);
        }
        List<AppInfo> apps = gridApps();
        int pages = pages();
        page = Math.max(0, Math.min(page, pages - 1));
        int from = firstIndex(page);
        int count = rowsPerPage(page) * cols();
        int cw = cellW();
        for (int i = from; i < Math.min(apps.size(), from + count); i++) {
            int k = i - from;
            int cx = sx + (k % cols()) * cw + shift;
            int cy = gridTop() + (k / cols()) * CELL_H;
            drawIconCell(ctx, apps.get(i), cx, cy, cw, mx, my);
        }
        // Seitenpunkte
        if (pages > 1) {
            int dy = dockTop() - 7;
            int total = pages * 6;
            for (int p = 0; p < pages; p++) {
                int dx = sx + sw / 2 - total / 2 + p * 6;
                ctx.fill(dx, dy, dx + 3, dy + 3, p == page ? 0xFFFFFFFF : 0x70FFFFFF);
            }
        }
        // Dock
        int dt = dockTop();
        OsUi.roundRect(ctx, sx + 4, dt, sw - 8, 32, 10, 0x40FFFFFF);
        int dcw = (sw - 8) / DOCK.length;
        for (int i = 0; i < DOCK.length; i++) {
            AppInfo a = AppInfo.byId(DOCK[i]);
            if (a == null) {
                continue;
            }
            int ix = sx + 4 + i * dcw + (dcw - ICON) / 2;
            boolean hover = OsUi.inside(mx, my, ix - 2, dt + 3, ICON + 4, ICON + 4);
            OsUi.appIcon(ctx, a, ix, dt + 5 - (hover ? 1 : 0), ICON);
        }
    }

    private void drawIconCell(GuiGraphicsExtractor ctx, AppInfo a, int cx, int cy, int cw, int mx, int my) {
        int ix = cx + (cw - ICON) / 2;
        boolean hover = OsUi.inside(mx, my, cx, cy, cw, CELL_H - 4);
        OsUi.appIcon(ctx, a, ix, cy - (hover ? 1 : 0), ICON);
        String label = OsUi.font().plainSubstrByWidth(a.name(), cw - 2);
        ctx.text(OsUi.font(), label, cx + (cw - OsUi.font().width(label)) / 2, cy + ICON + 3, 0xFFFFFFFF, true);
        // Punkt unter laufenden Apps
        for (OsWindow w : windows()) {
            if (w.info == a) {
                ctx.fill(cx + cw / 2 - 1, cy + ICON + 12, cx + cw / 2 + 1, cy + ICON + 13, 0xFFFFFFFF);
                break;
            }
        }
    }

    private void drawApp(GuiGraphicsExtractor ctx, OsWindow win, int mx, int my) {
        ctx.fill(sx, appTop(), sx + sw, appBottom(), OsUi.WINDOW_BG);
        int bar = win.info.color();
        int barTop = win.y;
        ctx.fill(sx, barTop, sx + sw, barTop + OsWindow.TITLE, bar);
        ctx.fill(sx, barTop + OsWindow.TITLE - 1, sx + sw, barTop + OsWindow.TITLE, OsUi.darker(bar));
        boolean hb = OsUi.inside(mx, my, sx, barTop, 18, OsWindow.TITLE);
        if (hb) {
            ctx.fill(sx, barTop, sx + 18, barTop + OsWindow.TITLE - 1, 0x30FFFFFF);
        }
        OsUi.text(ctx, "‹", sx + 6, barTop + 3, 0xFFFFFFFF);
        String title = OsUi.font().plainSubstrByWidth(win.title, sw - 44);
        OsUi.centered(ctx, title, sx + sw / 2, barTop + 3, 0xFFFFFFFF);
        // Fenster-Zähler rechts
        if (windows().size() > 1) {
            String n = windows().size() + "";
            OsUi.roundRect(ctx, sx + sw - 16, barTop + 2, 12, 10, 3, 0x40FFFFFF);
            OsUi.centered(ctx, n, sx + sw - 10, barTop + 3, 0xFFFFFFFF);
        }
        int cx = win.contentX();
        int cy = win.contentY();
        ctx.enableScissor(cx, cy, cx + win.contentW(), cy + win.contentH());
        OsApp.renderSafe(win.app, ctx, cx, cy, win.contentW(), win.contentH(), mx, my);
        ctx.disableScissor();
    }

    private void drawRecents(GuiGraphicsExtractor ctx, int mx, int my) {
        ctx.fill(sx, appTop(), sx + sw, appBottom(), 0xF0141A22);
        OsUi.text(ctx, "Offene Apps (" + windows().size() + "/" + maxApps() + ")", sx + 8, appTop() + 6, 0xFFFFFFFF);
        List<OsWindow> ws = windows();
        int y = appTop() + 20;
        int cardH = 34;
        for (int i = ws.size() - 1; i >= 0; i--) {
            OsWindow w = ws.get(i);
            if (y + cardH > appBottom() - 22) {
                break;
            }
            boolean hover = OsUi.inside(mx, my, sx + 6, y, sw - 12, cardH - 4);
            OsUi.roundRect(ctx, sx + 6, y, sw - 12, cardH - 4, 6, hover ? 0xFF2C3A4C : 0xFF222C38);
            OsUi.roundRect(ctx, sx + 6, y, 5, cardH - 4, 2, w.info.color());
            OsUi.appIcon(ctx, w.info, sx + 15, y + 5, 20);
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(w.title, sw - 70), sx + 40, y + 7, 0xFFFFFFFF);
            OsUi.text(ctx, w.info.description().length() > 0
                    ? OsUi.font().plainSubstrByWidth(w.info.description(), sw - 70) : "", sx + 40, y + 17, 0xFF8C99A8);
            boolean hx = OsUi.inside(mx, my, sx + sw - 22, y + 7, 12, 12);
            OsUi.roundRect(ctx, sx + sw - 22, y + 7, 12, 12, 6, hx ? 0xFFE74C3C : 0xFF3A4656);
            OsUi.centered(ctx, "x", sx + sw - 16, y + 9, 0xFFFFFFFF);
            y += cardH;
        }
        if (ws.isEmpty()) {
            OsUi.centered(ctx, "Keine offenen Apps", sx + sw / 2, appTop() + 60, 0xFF8C99A8);
        } else {
            int by = appBottom() - 20;
            boolean h = OsUi.inside(mx, my, sx + sw / 2 - 40, by, 80, 14);
            OsUi.roundRect(ctx, sx + sw / 2 - 40, by, 80, 14, 7, h ? 0xFFE74C3C : 0xFF3A4656);
            OsUi.centered(ctx, "Alle schließen", sx + sw / 2, by + 3, 0xFFFFFFFF);
        }
    }

    private void drawNav(GuiGraphicsExtractor ctx, int mx, int my) {
        int y = appBottom();
        boolean inApp = mode == Mode.APP;
        ctx.fill(sx, y, sx + sw, y + NAV, inApp || mode == Mode.RECENTS ? 0xFF0A0D10 : 0x30000000);
        String[] g = {"◁", "○", "▢"};
        int w3 = sw / 3;
        for (int i = 0; i < 3; i++) {
            boolean h = OsUi.inside(mx, my, sx + i * w3, y, w3, NAV);
            if (h) {
                OsUi.roundRect(ctx, sx + i * w3 + w3 / 2 - 12, y + 1, 24, NAV - 2, 6, 0x30FFFFFF);
            }
            OsUi.centered(ctx, g[i], sx + i * w3 + w3 / 2, y + 3, 0xFFFFFFFF);
        }
    }

    private void drawShade(GuiGraphicsExtractor ctx, int mx, int my) {
        int h = Math.min(sh - 20, 200);
        ctx.fill(sx, sy, sx + sw, sy + h, 0xF2141A22);
        int y = sy + STATUS + 4;
        // Schnellschalter
        String[] tiles = {"◐ Hintergrund", (soundOn ? "♪ Ton an" : "♪ Ton aus"), "✉ Gelesen"};
        int tw = (sw - 16) / 3;
        for (int i = 0; i < 3; i++) {
            int tx = sx + 6 + i * (tw + 2);
            boolean hv = OsUi.inside(mx, my, tx, y, tw, 22);
            boolean on = i == 1 && soundOn;
            OsUi.roundRect(ctx, tx, y, tw, 22, 6, on ? accent() : hv ? 0xFF3A4A5E : 0xFF2A3644);
            String[] parts = tiles[i].split(" ", 2);
            OsUi.centered(ctx, parts[0], tx + tw / 2, y + 3, 0xFFFFFFFF);
            OsUi.centered(ctx, OsUi.font().plainSubstrByWidth(parts[1], tw - 2), tx + tw / 2, y + 12, 0xFFC8D2DC);
        }
        y += 28;
        OsUi.text(ctx, "Benachrichtigungen", sx + 8, y, 0xFF8C99A8);
        y += 12;
        List<String> items = new ArrayList<>();
        List<String> inbox = state().inbox();
        for (int i = inbox.size() - 1; i >= Math.max(0, inbox.size() - 4); i--) {
            items.add("✉ " + inbox.get(i));
        }
        items.addAll(notes);
        if (items.isEmpty()) {
            OsUi.text(ctx, "Keine Benachrichtigungen", sx + 8, y + 2, 0xFF6C7A89);
        }
        for (String s : items) {
            if (y + 16 > sy + h - 10) {
                break;
            }
            OsUi.roundRect(ctx, sx + 6, y, sw - 12, 15, 5, 0xFF222C38);
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(s, sw - 22), sx + 11, y + 4, 0xFFE8EEF6);
            y += 17;
        }
        OsUi.roundRect(ctx, sx + sw / 2 - 16, sy + h - 6, 32, 3, 1, 0x90FFFFFF);
    }

    private void drawBanner(GuiGraphicsExtractor ctx) {
        String t = currentToast();
        if (t == null || shade || mode == Mode.LOCK) {
            return;
        }
        List<net.minecraft.util.FormattedCharSequence> lines = OsUi.font()
                .split(net.minecraft.network.chat.Component.literal(t), sw - 26);
        int bh = Math.min(3, lines.size()) * 9 + 8;
        int by = sy + STATUS + 3;
        OsUi.roundRect(ctx, sx + 5, by, sw - 10, bh, 6, 0xF0222C38);
        ctx.fill(sx + 9, by + 4, sx + 11, by + bh - 4, accent());
        int ly = by + 4;
        for (int i = 0; i < Math.min(3, lines.size()); i++) {
            ctx.text(OsUi.font(), lines.get(i), sx + 15, ly, 0xFFFFFFFF, false);
            ly += 9;
        }
    }

    // ------------------------------------------------------------------ Bedienung

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        lastMX = mx;
        lastMY = my;
        if (!OsUi.inside(mx, my, sx, sy, sw, sh)) {
            if (!OsUi.inside(mx, my, px - 4, py - 4, pw + 8, ph + 8)) {
                this.onClose(); // neben das Gerät geklickt: weglegen (es läuft beim nächsten Öffnen weiter)
            }
            return true;
        }
        if (mode == Mode.LOCK) {
            if (unlockAnim < 0) {
                unlockAnim = 0;
                clickSound();
            }
            return true;
        }
        // Benachrichtigungsleiste
        if (shade) {
            int h = Math.min(sh - 20, 200);
            int y = sy + STATUS + 4;
            int tw = (sw - 16) / 3;
            for (int i = 0; i < 3; i++) {
                int tx = sx + 6 + i * (tw + 2);
                if (OsUi.inside(mx, my, tx, y, tw, 22)) {
                    clickSound();
                    if (i == 0) {
                        storage().wallpaper++;
                        save();
                    } else if (i == 1) {
                        soundOn = !soundOn;
                        storage().putInt("phoneSound", soundOn ? 1 : 0);
                        save();
                    } else {
                        seenInbox = state().inbox().size();
                        notes.clear();
                    }
                    return true;
                }
            }
            if (my > sy + h - 12 || my >= sy + h) {
                shade = false;
            }
            return true;
        }
        if (my < sy + STATUS) {
            shade = true;
            seenInbox = state().inbox().size();
            clickSound();
            return true;
        }
        // Navigation
        if (my >= appBottom()) {
            int w3 = sw / 3;
            int i = (int) ((mx - sx) / w3);
            if (i == 0) {
                goBack();
            } else if (i == 1) {
                goHome();
            } else {
                clickSound();
                mode = mode == Mode.RECENTS ? (top() != null ? Mode.APP : Mode.HOME) : Mode.RECENTS;
            }
            return true;
        }
        if (state().status() != PcPayloads.STATUS_RUNNING) {
            return true;
        }
        if (mode == Mode.RECENTS) {
            clickRecents(mx, my);
            return true;
        }
        OsWindow top = top();
        if (mode == Mode.APP && top != null) {
            if (OsUi.inside(mx, my, sx, top.y, 18, OsWindow.TITLE)) {
                goBack();
                return true;
            }
            if (my >= top.contentY()) {
                pressedWindow = top;
                OsApp.guardRun(top.app, () -> top.app.click((int) mx - top.contentX(), (int) my - top.contentY(), click.button(), doubled));
            }
            return true;
        }
        // Startbildschirm: Dock
        int dt = dockTop();
        if (my >= dt && my < dt + 32) {
            int dcw = (sw - 8) / DOCK.length;
            int i = (int) ((mx - sx - 4) / dcw);
            if (i >= 0 && i < DOCK.length && AppInfo.byId(DOCK[i]) != null) {
                open(AppInfo.byId(DOCK[i]));
            }
            return true;
        }
        dragStartX = mx;
        dragNowX = mx;
        return true;
    }

    private void clickRecents(double mx, double my) {
        List<OsWindow> ws = windows();
        int y = appTop() + 20;
        int cardH = 34;
        for (int i = ws.size() - 1; i >= 0; i--) {
            OsWindow w = ws.get(i);
            if (y + cardH > appBottom() - 22) {
                break;
            }
            if (OsUi.inside(mx, my, sx + sw - 22, y + 7, 12, 12)) {
                clickSound();
                close(w);
                return;
            }
            if (OsUi.inside(mx, my, sx + 6, y, sw - 12, cardH - 4)) {
                bringToFront(w);
                return;
            }
            y += cardH;
        }
        if (!ws.isEmpty() && OsUi.inside(mx, my, sx + sw / 2 - 40, appBottom() - 20, 80, 14)) {
            clickSound();
            for (OsWindow w : new ArrayList<>(ws)) {
                close(w);
            }
            mode = Mode.HOME;
        }
    }

    private void clickHomeIcon(double mx, double my) {
        List<AppInfo> apps = gridApps();
        int cw = cellW();
        int col = (int) ((mx - sx) / cw);
        int row = (int) Math.floor((my - gridTop()) / CELL_H);
        if (my < gridTop() || col < 0 || col >= cols() || row < 0 || row >= rowsPerPage(page)) {
            return;
        }
        int i = firstIndex(page) + row * cols() + col;
        if (i < apps.size() && i < firstIndex(page) + rowsPerPage(page) * cols()) {
            open(apps.get(i));
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
        if (!Double.isNaN(dragStartX)) {
            dragNowX = click.x();
            return true;
        }
        if (pressedWindow != null && !pressedWindow.minimized) {
            OsApp.guardRun(pressedWindow.app, () -> pressedWindow.app.drag((int) click.x() - pressedWindow.contentX(),
                    (int) click.y() - pressedWindow.contentY(), click.button()));
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        if (!Double.isNaN(dragStartX)) {
            double dx = click.x() - dragStartX;
            if (Math.abs(dx) > 25) {
                page = Math.max(0, Math.min(pages() - 1, page + (dx < 0 ? 1 : -1)));
                clickSound();
            } else if (mode == Mode.HOME) {
                lastMX = click.x();
                lastMY = click.y();
                clickHomeIcon(click.x(), click.y());
            }
            dragStartX = Double.NaN;
            return true;
        }
        if (pressedWindow != null) {
            OsApp.guardRun(pressedWindow.app, () -> pressedWindow.app.release((int) click.x() - pressedWindow.contentX(),
                    (int) click.y() - pressedWindow.contentY(), click.button()));
        }
        pressedWindow = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        OsWindow top = top();
        if (mode == Mode.APP && top != null) {
            OsApp.guardRun(top.app, () -> top.app.scroll(vertical > 0 ? -1 : 1));
        } else if (mode == Mode.HOME) {
            page = Math.max(0, Math.min(pages() - 1, page + (vertical > 0 ? -1 : 1)));
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (input.key() == InputConstants.KEY_ESCAPE && shade) {
            shade = false;
            return true;
        }
        if (mode == Mode.LOCK && input.key() != InputConstants.KEY_ESCAPE) {
            unlockAnim = 0;
            return true;
        }
        if (mode != Mode.APP && input.key() != InputConstants.KEY_ESCAPE) {
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void removed() {
        super.removed();
        shade = false;
    }
}
