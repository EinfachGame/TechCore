package de.einfachgame.techcore.client.os;

/** Ein Fenster auf dem TechOS-Desktop. */
public final class OsWindow {

    public static final int TITLE = 14;

    final AppInfo info;
    final OsApp app;
    int x;
    int y;
    int w;
    int h;
    boolean minimized;
    boolean maximized;
    int restoreX;
    int restoreY;
    int restoreW;
    int restoreH;
    String title;

    OsWindow(AppInfo info, OsApp app, int x, int y, int w, int h) {
        this.info = info;
        this.app = app;
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.title = info.name();
    }

    boolean contains(double mx, double my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    boolean inTitle(double mx, double my) {
        return mx >= x && mx < x + w && my >= y && my < y + TITLE;
    }

    int contentX() {
        return x + 1;
    }

    int contentY() {
        return y + TITLE;
    }

    int contentW() {
        return w - 2;
    }

    int contentH() {
        return h - TITLE - 1;
    }

    /** Bildschirmposition des Inhalts (für Apps, die Mausklicks umrechnen). */
    public int screenX() {
        return contentX();
    }

    public int screenY() {
        return contentY();
    }

    public int contentWidth() {
        return contentW();
    }

    public int contentHeight() {
        return contentH();
    }

    public AppInfo info() {
        return info;
    }

    public OsApp app() {
        return app;
    }

    public String title() {
        return title;
    }

    public boolean minimized() {
        return minimized;
    }

    public void setTitle(String title) {
        this.title = title;
    }
}
