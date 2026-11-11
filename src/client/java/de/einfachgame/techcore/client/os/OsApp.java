package de.einfachgame.techcore.client.os;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/**
 * Grundlage aller TechOS-Apps. Koordinaten in den Methoden sind immer relativ zur linken oberen Ecke des
 * Fensterinhalts (unter der Titelleiste).
 */
public abstract class OsApp {

    protected TechOsScreen os;
    protected OsWindow window;

    /** true, wenn die App einen Fehler hatte: Sie wird dann angehalten statt das Spiel abstürzen zu lassen. */
    public boolean crashed;

    private void crash(RuntimeException e) {
        crashed = true;
        de.einfachgame.techcore.TechCore.LOGGER.error("TechOS-App {} hatte einen Fehler und wurde angehalten",
                getClass().getSimpleName(), e);
    }

    /** Führt eine App-Aktion aus; ein Fehler hält nur die App an, nicht das Spiel. */
    public static boolean guard(OsApp app, java.util.function.BooleanSupplier body) {
        if (app.crashed) {
            return true;
        }
        try {
            return body.getAsBoolean();
        } catch (RuntimeException e) {
            app.crash(e);
            return true;
        }
    }

    public static void guardRun(OsApp app, Runnable body) {
        if (app.crashed) {
            return;
        }
        try {
            body.run();
        } catch (RuntimeException e) {
            app.crash(e);
        }
    }

    /** Zeichnet die App oder, nach einem Fehler, einen Hinweis. */
    public static void renderSafe(OsApp app, GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        guardRun(app, () -> app.render(ctx, x, y, w, h, mx, my));
        if (app.crashed) {
            ctx.fill(x, y, x + w, y + h, 0xFFF4F4F6);
            OsUi.text(ctx, "Diese App hatte einen Fehler.", x + 6, y + 8, 0xFFC62828);
            OsUi.text(ctx, "Schließen und neu öffnen.", x + 6, y + 20, 0xFF333333);
        }
    }

    void attach(TechOsScreen os, OsWindow window) {
        this.os = os;
        this.window = window;
        onOpen();
    }

    /** Wird einmal beim Öffnen aufgerufen. */
    protected void onOpen() {
    }

    public abstract void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mouseX, int mouseY);

    public boolean click(int x, int y, int button, boolean doubled) {
        return false;
    }

    public void drag(int x, int y, int button) {
    }

    public void release(int x, int y, int button) {
    }

    public boolean key(KeyEvent input) {
        return false;
    }

    public boolean chr(CharacterEvent input) {
        return false;
    }

    /** Mausrad (positiv = nach unten). */
    public boolean scroll(int amount) {
        return false;
    }

    /** 20 mal pro Sekunde. */
    public void tick() {
    }

    /** Neue Daten vom Server (Energie, Posteingang ...). */
    public void serverUpdate() {
    }

    /** Antwort aus dem TechNet (Webseiten, eigene Seiten). */
    public void webResponse(de.einfachgame.techcore.computer.PcPayloads.WebPage page) {
    }
}
