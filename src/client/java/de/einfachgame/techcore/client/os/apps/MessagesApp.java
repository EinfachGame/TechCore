package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import de.einfachgame.techcore.client.os.TextBox;
import de.einfachgame.techcore.computer.PcPayloads;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import com.mojang.blaze3d.platform.InputConstants;

/** Nachrichten an andere Spieler (die sie an einem PC lesen; sie bekommen auch einen Hinweis im Chat). */
public class MessagesApp extends OsApp {

    private static final int LIST_W = 70;
    private String to;
    private final TextBox box = new TextBox("", 200, false);
    private int scroll;

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        // Kontakte
        ctx.fill(x, y, x + LIST_W, y + h, OsUi.PANEL);
        OsUi.text(ctx, "Spieler", x + 4, y + 3, 0xFF5A6675);
        List<String> players = os.state().players();
        int ly = y + 14;
        for (String p : players) {
            boolean sel = p.equals(to);
            if (sel || OsUi.inside(mx, my, x, ly - 1, LIST_W, 11)) {
                ctx.fill(x, ly - 1, x + LIST_W, ly + 10, sel ? os.accent() : 0x30000000);
            }
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(p, LIST_W - 6), x + 4, ly, sel ? 0xFFFFFFFF : OsUi.DARK_TEXT);
            ly += 11;
        }
        if (players.isEmpty()) {
            OsUi.text(ctx, "niemand", x + 4, ly, OsUi.SUBTLE);
        }
        // Posteingang
        int cx = x + LIST_W + 3;
        int cw = w - LIST_W - 5;
        OsUi.text(ctx, "Posteingang", cx, y + 3, 0xFF5A6675);
        OsUi.button(ctx, cx + cw - 40, y + 1, 40, 11, "Leeren", OsUi.inside(mx, my, cx + cw - 40, y + 1, 40, 11),
                os.accent());
        List<String> inbox = os.state().inbox();
        int my0 = y + 14;
        int bottom = y + h - 18;
        int ty = bottom;
        // von unten nach oben (neueste unten)
        for (int i = inbox.size() - 1 - scroll; i >= 0; i--) {
            List<FormattedCharSequence> lines = OsUi.font().split(Component.literal(inbox.get(i)), cw - 10);
            int bh = lines.size() * 9 + 4;
            if (ty - bh < my0) {
                break;
            }
            ty -= bh + 2;
            ctx.fill(cx, ty, cx + cw - 4, ty + bh, 0xFFDDEBFA);
            int yy = ty + 2;
            for (FormattedCharSequence line : lines) {
                ctx.text(OsUi.font(), line, cx + 3, yy, OsUi.DARK_TEXT, false);
                yy += 9;
            }
        }
        if (inbox.isEmpty()) {
            OsUi.text(ctx, "Keine Nachrichten", cx, y + 16, OsUi.SUBTLE);
        }
        // Eingabe
        String hint = to == null ? "Links Spieler wählen" : "An " + to + " (Enter)";
        box.render(ctx, OsUi.font(), cx, y + h - 15, cw - 36, 13, os.isFocused(window) && to != null,
                OsUi.DARK_TEXT);
        if (box.text.isEmpty()) {
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(hint, cw - 44), cx + 3, y + h - 12, OsUi.SUBTLE);
        }
        OsUi.button(ctx, cx + cw - 34, y + h - 15, 32, 13, "Senden",
                OsUi.inside(mx, my, cx + cw - 34, y + h - 15, 32, 13), os.accent());
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        int h = window.contentHeight();
        if (x < LIST_W) {
            int i = (y - 13) / 11;
            List<String> players = os.state().players();
            if (y >= 13 && i >= 0 && i < players.size()) {
                to = players.get(i);
            }
            return true;
        }
        int cx = LIST_W + 3;
        int cw = w - LIST_W - 5;
        if (OsUi.inside(x, y, cx + cw - 40, 1, 40, 11)) {
            os.send(PcPayloads.ACTION_CLEAR_INBOX, "", "");
            os.send(PcPayloads.ACTION_REFRESH, "", "");
        } else if (OsUi.inside(x, y, cx + cw - 34, h - 15, 32, 13)) {
            send();
        }
        return true;
    }

    private void send() {
        if (to == null) {
            os.toast("Erst einen Spieler wählen");
            return;
        }
        if (box.text.isBlank()) {
            return;
        }
        os.send(PcPayloads.ACTION_SEND_MESSAGE, to, box.text);
        os.toast("Gesendet an " + to);
        box.text = "";
        box.cursor = 0;
    }

    @Override
    public boolean key(KeyEvent input) {
        if (input.key() == InputConstants.KEY_RETURN || input.key() == InputConstants.KEY_NUMPADENTER) {
            send();
            return true;
        }
        if (input.key() == InputConstants.KEY_PAGEUP) {
            scroll = Math.min(scroll + 1, Math.max(0, os.state().inbox().size() - 1));
            return true;
        }
        if (input.key() == InputConstants.KEY_PAGEDOWN) {
            scroll = Math.max(0, scroll - 1);
            return true;
        }
        return to != null && box.key(input);
    }

    @Override
    public boolean chr(CharacterEvent input) {
        return to != null && box.chr(input);
    }

    @Override
    public boolean scroll(int amount) {
        scroll = Math.max(0, Math.min(scroll - amount, Math.max(0, os.state().inbox().size() - 1)));
        return true;
    }

    @Override
    protected void onOpen() {
        os.send(PcPayloads.ACTION_REFRESH, "", "");
    }
}
