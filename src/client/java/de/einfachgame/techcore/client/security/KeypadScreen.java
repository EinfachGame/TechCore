package de.einfachgame.techcore.client.security;

import de.einfachgame.techcore.client.os.OsUi;
import de.einfachgame.techcore.security.KeypadPayloads;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;

/**
 * Zahlenschloss-Oberfläche (Kiste, Tür, Atombombe): Ziffernfeld mit Anzeige, für Besitzer rechts die Verwaltung
 * (Code ändern, sperren, Autosperre, Redstone, Spieler freigeben). Ziffern auch über die Tastatur, Enter = OK,
 * Rücktaste = löschen.
 */
public class KeypadScreen extends Screen {

    private static final int W = 300;
    private static final int H = 210;
    private static final int BG = 0xF0141A22;
    private static final int PANEL = 0xFF1C2530;
    private static final int KEY = 0xFF26313E;
    private static final int KEY_HOVER = 0xFF324152;
    private static final int ACCENT = 0xFF19C3C3;
    private static final int TEXT = 0xFFE6EDF3;
    private static final int SUB = 0xFF8C99A8;
    private static final int RED = 0xFFE5534B;

    private KeypadPayloads.Open data;
    private String entered = "";
    private boolean setMode;
    private EditBox name;
    private int left;
    private int top;
    private final List<Key> keys = new ArrayList<>();

    private record Key(int x, int y, int w, int h, String label, Runnable action, int color) {
        boolean over(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    public KeypadScreen(KeypadPayloads.Open data) {
        super(Component.literal(data.title()));
        this.data = data;
        this.setMode = (data.flags() & 2) == 0 && (data.flags() & 1) != 0;
    }

    public boolean shows(KeypadPayloads.Open other) {
        return data.pos().equals(other.pos());
    }

    public void update(KeypadPayloads.Open fresh) {
        this.data = fresh;
        this.entered = "";
        if ((fresh.flags() & 2) != 0 && fresh.message().isEmpty()) {
            setMode = false;
        }
        if (!fresh.message().isEmpty() && (fresh.flags() & 2) != 0) {
            setMode = false;
        }
        rebuild();
    }

    private boolean owner() {
        return (data.flags() & 1) != 0;
    }

    private boolean codeSet() {
        return (data.flags() & 2) != 0;
    }

    private boolean trusted() {
        return (data.flags() & 4) != 0;
    }

    private void send(int action, String text) {
        ClientPlayNetworking.send(new KeypadPayloads.Action(data.pos(), action, text));
    }

    @Override
    protected void init() {
        Minecraft.getInstance().textInputManager().startTextInput(this);
        left = (this.width - W) / 2;
        top = (this.height - H) / 2;
        String old = name == null ? "" : name.getValue();
        name = new EditBox(this.font, left + 170, top + 150, 120, 14, Component.empty());
        name.setMaxLength(16);
        name.setValue(old);
        name.setHint(Component.translatable("gui.techcore.keypad.name_hint"));
        rebuild();
    }

    private void rebuild() {
        this.clearWidgets();
        keys.clear();
        int kx = left + 14;
        int ky = top + 62;
        String[] labels = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "OK"};
        for (int i = 0; i < labels.length; i++) {
            String l = labels[i];
            int x = kx + (i % 3) * 44;
            int y = ky + (i / 3) * 30;
            Runnable r = switch (l) {
                case "C" -> () -> entered = "";
                case "OK" -> this::confirm;
                default -> () -> digit(l.charAt(0));
            };
            keys.add(new Key(x, y, 40, 26, l, r, l.equals("OK") ? 0xFF0E7C7B : l.equals("C") ? 0xFF5A2F2F : KEY));
        }
        if (trusted() || owner() && !codeSet()) {
            keys.add(new Key(left + 14, top + 184, 128, 18, Component.translatable("gui.techcore.keypad.open_trusted")
                    .getString(), () -> send(KeypadPayloads.OPEN_TRUSTED, ""), 0xFF0E7C7B));
        }
        if (owner()) {
            int x = left + 170;
            keys.add(new Key(x, top + 30, 120, 16, Component.translatable("gui.techcore.keypad.new_code").getString(),
                    () -> {
                        setMode = true;
                        entered = "";
                    }, KEY));
            keys.add(new Key(x, top + 50, 120, 16, Component.translatable("gui.techcore.keypad.lock").getString(),
                    () -> send(KeypadPayloads.LOCK, ""), KEY));
            String auto = data.autoLock() <= 0 ? Component.translatable("gui.techcore.keypad.never").getString()
                    : data.autoLock() + " s";
            keys.add(new Key(x, top + 70, 120, 16, Component.translatable("gui.techcore.keypad.autolock", auto)
                    .getString(), () -> send(KeypadPayloads.AUTOLOCK, ""), KEY));
            if (data.kind() == 1) {
                keys.add(new Key(x, top + 90, 120, 16, Component.translatable((data.flags() & 8) != 0
                        ? "gui.techcore.keypad.redstone_on" : "gui.techcore.keypad.redstone_off").getString(),
                        () -> send(KeypadPayloads.REDSTONE, ""), KEY));
            }
            keys.add(new Key(x, top + 168, 58, 16, Component.translatable("gui.techcore.keypad.allow").getString(),
                    () -> send(KeypadPayloads.AUTHORIZE, name.getValue()), 0xFF0E7C7B));
            keys.add(new Key(x + 62, top + 168, 58, 16, Component.translatable("gui.techcore.keypad.remove")
                    .getString(), () -> send(KeypadPayloads.DEAUTHORIZE, name.getValue()), 0xFF5A2F2F));
            this.addRenderableWidget(name);
        } else {
            keys.add(new Key(left + 170, top + 50, 120, 16, Component.translatable("gui.techcore.keypad.lock")
                    .getString(), () -> send(KeypadPayloads.LOCK, ""), KEY));
        }
    }

    private void digit(char c) {
        if (entered.length() < 8) {
            entered += c;
        }
    }

    private void confirm() {
        if (entered.isEmpty()) {
            return;
        }
        send(setMode ? KeypadPayloads.SET_CODE : KeypadPayloads.ENTER, entered);
        entered = "";
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        ctx.fillGradient(0, 0, this.width, this.height, 0x90000000, 0xA0000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
        OsUi.roundRect(ctx, left, top, W, H, 8, BG);
        ctx.fill(left, top + 20, left + W, top + 21, ACCENT);
        String icon = data.kind() == 2 ? "☢ " : data.kind() == 1 ? "🚪 " : "🔒 ";
        OsUi.text(ctx, icon + data.title(), left + 10, top + 7, TEXT);
        // Anzeige
        OsUi.roundRect(ctx, left + 14, top + 28, 128, 28, 4, 0xFF0A0F14);
        String shown = entered.isEmpty() ? (setMode ? Component.translatable("gui.techcore.keypad.enter_new")
                .getString() : Component.translatable("gui.techcore.keypad.enter").getString())
                : "● ".repeat(entered.length()).trim();
        OsUi.centered(ctx, shown, left + 78, top + 38, entered.isEmpty() ? SUB : ACCENT);
        for (Key k : keys) {
            int c = k.over(mx, my) ? (k.color == KEY ? KEY_HOVER : brighten(k.color)) : k.color;
            OsUi.roundRect(ctx, k.x, k.y, k.w, k.h, 4, c);
            OsUi.centered(ctx, this.font.plainSubstrByWidth(k.label, k.w - 4), k.x + k.w / 2, k.y + (k.h - 8) / 2, TEXT);
        }
        // Infos rechts
        int x = left + 170;
        OsUi.roundRect(ctx, x - 6, top + 26, W - 170, owner() ? 116 : 60, 4, PANEL);
        int y = owner() ? top + 112 : top + 72;
        OsUi.text(ctx, Component.translatable("gui.techcore.keypad.owner", data.owner().isEmpty() ? "-"
                : data.owner()).getString(), x, owner() ? y : top + 30, SUB);
        if (!owner()) {
            OsUi.text(ctx, Component.translatable("gui.techcore.keypad.failed", data.failed()).getString(), x, top + 72,
                    SUB);
        } else {
            OsUi.text(ctx, Component.translatable("gui.techcore.keypad.failed", data.failed()).getString(), x, y + 10,
                    SUB);
            OsUi.text(ctx, Component.translatable("gui.techcore.keypad.allowed").getString(), x, top + 140, SUB);
            String list = data.authorized().isEmpty() ? "-" : data.authorized();
            OsUi.text(ctx, this.font.plainSubstrByWidth(list, 120), x, top + 188, TEXT);
        }
        if (data.countdown() >= 0) {
            String cd = Component.translatable("gui.techcore.keypad.countdown", data.countdown()).getString();
            OsUi.text(ctx, cd, left + W - 10 - this.font.width(cd), top + 7, RED);
        }
        if (!data.message().isEmpty()) {
            int tw = this.font.width(data.message()) + 14;
            OsUi.roundRect(ctx, left + (W - tw) / 2, top + H + 4, tw, 14, 4, 0xF02C3A4C);
            OsUi.centered(ctx, data.message(), left + W / 2, top + H + 7, TEXT);
        }
        super.extractRenderState(ctx, mx, my, delta);
    }

    private static int brighten(int c) {
        int r = Math.min(255, ((c >> 16) & 0xFF) + 30);
        int g = Math.min(255, ((c >> 8) & 0xFF) + 30);
        int b = Math.min(255, (c & 0xFF) + 30);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        try {
            for (Key k : keys) {
                if (k.over(event.x(), event.y())) {
                    k.action.run();
                    return true;
                }
            }
        } catch (RuntimeException e) {
            de.einfachgame.techcore.TechCore.LOGGER.error("Zahlenschloss: Fehler (abgefangen)", e);
            return true;
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (name != null && name.isFocused()) {
            return super.keyPressed(input);
        }
        if (input.key() == InputConstants.KEY_BACKSPACE && !entered.isEmpty()) {
            entered = entered.substring(0, entered.length() - 1);
            return true;
        }
        if (input.key() == InputConstants.KEY_RETURN || input.key() == InputConstants.KEY_NUMPADENTER) {
            confirm();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        if (name != null && name.isFocused()) {
            return super.charTyped(input);
        }
        String s = input.codepointAsString();
        if (s.length() == 1 && Character.isDigit(s.charAt(0))) {
            digit(s.charAt(0));
            return true;
        }
        return super.charTyped(input);
    }

    @Override
    public void removed() {
        Minecraft.getInstance().textInputManager().stopTextInput(this);
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
