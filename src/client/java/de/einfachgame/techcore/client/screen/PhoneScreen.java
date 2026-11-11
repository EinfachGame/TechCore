package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.phone.PhonePayloads;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Bildschirm des Telefons. Je nach Zustand: Namen eingeben, Telefonbuch (anrufen), es klingelt (annehmen /
 * ablehnen), Gespräch (schreiben, auflegen). Alles nur mit Knöpfen und Textfeldern.
 */
public class PhoneScreen extends Screen {

    private static final int W = 230;
    private static final int H = 200;
    private static final int PER_PAGE = 6;

    /** Die letzten Zeilen des Gesprächs (vom Server). */
    public static final List<String> LOG = new ArrayList<>();

    private PhonePayloads.State state;
    private int page = 0;
    private int left;
    private int top;
    private EditBox field;

    public PhoneScreen(PhonePayloads.State state) {
        super(Component.translatable("block.techcore.phone"));
        this.state = state;
    }

    public PhonePayloads.State getState() {
        return state;
    }

    /** Neuer Zustand vom Server: Bildschirm neu aufbauen, eingegebenen Text behalten. */
    public void update(PhonePayloads.State newState) {
        boolean sameMode = newState.status() == this.state.status();
        String keep = field != null && sameMode ? field.getValue() : "";
        this.state = newState;
        this.rebuildWidgets();
        if (field != null) {
            field.setValue(keep);
        }
    }

    public static void addLine(String line) {
        LOG.add(line);
        while (LOG.size() > 40) {
            LOG.remove(0);
        }
    }

    private void send(int action, String text) {
        ClientPlayNetworking.send(new PhonePayloads.Action(state.pos(), action, text));
    }

    @Override
    protected void init() {
        left = (this.width - W) / 2;
        top = (this.height - H) / 2;
        field = null;
        int x = left + 12;
        int bottom = top + H - 28;
        switch (state.status()) {
            case PhonePayloads.STATUS_NEED_NAME -> {
                field = new EditBox(this.font, x, top + 60, W - 24, 18, Component.empty());
                field.setMaxLength(20);
                this.addRenderableWidget(field);
                this.setInitialFocus(field);
                this.addRenderableWidget(Button.builder(Component.translatable("gui.techcore.phone.save"),
                        b -> send(PhonePayloads.ACTION_SET_NAME, field.getValue()))
                        .bounds(x, top + 86, W - 24, 20).build());
            }
            case PhonePayloads.STATUS_IDLE -> {
                List<String> phones = state.phones();
                int pages = Math.max(1, (phones.size() + PER_PAGE - 1) / PER_PAGE);
                page = Math.max(0, Math.min(page, pages - 1));
                for (int i = 0; i < PER_PAGE; i++) {
                    int idx = page * PER_PAGE + i;
                    if (idx >= phones.size()) {
                        break;
                    }
                    String name = phones.get(idx);
                    this.addRenderableWidget(Button.builder(Component.translatable("gui.techcore.phone.call", name),
                            b -> send(PhonePayloads.ACTION_CALL, name))
                            .bounds(x, top + 44 + i * 22, W - 24, 20).build());
                }
                if (pages > 1) {
                    Button prev = Button.builder(Component.literal("<"), b -> {
                        page--;
                        rebuildWidgets();
                    }).bounds(x, bottom, 20, 20).build();
                    Button next = Button.builder(Component.literal(">"), b -> {
                        page++;
                        rebuildWidgets();
                    }).bounds(left + W - 32, bottom, 20, 20).build();
                    prev.active = page > 0;
                    next.active = page < pages - 1;
                    this.addRenderableWidget(prev);
                    this.addRenderableWidget(next);
                }
            }
            case PhonePayloads.STATUS_CALLING -> this.addRenderableWidget(Button.builder(
                    Component.translatable("gui.techcore.phone.hang_up"), b -> send(PhonePayloads.ACTION_HANG_UP, ""))
                    .bounds(x, bottom, W - 24, 20).build());
            case PhonePayloads.STATUS_RINGING -> {
                this.addRenderableWidget(Button.builder(Component.translatable("gui.techcore.phone.accept"),
                        b -> send(PhonePayloads.ACTION_ACCEPT, "")).bounds(x, bottom, 100, 20).build());
                this.addRenderableWidget(Button.builder(Component.translatable("gui.techcore.phone.decline"),
                        b -> send(PhonePayloads.ACTION_HANG_UP, "")).bounds(left + W - 112, bottom, 100, 20)
                        .build());
            }
            default -> {
                field = new EditBox(this.font, x, bottom - 24, W - 24 - 64, 18, Component.empty());
                field.setMaxLength(200);
                this.addRenderableWidget(field);
                this.setInitialFocus(field);
                this.addRenderableWidget(Button.builder(Component.translatable("gui.techcore.phone.send"), b -> {
                    if (!field.getValue().isBlank()) {
                        send(PhonePayloads.ACTION_SAY, field.getValue());
                        field.setValue("");
                    }
                }).bounds(left + W - 72, bottom - 25, 60, 20).build());
                this.addRenderableWidget(Button.builder(Component.translatable("gui.techcore.phone.hang_up"),
                        b -> send(PhonePayloads.ACTION_HANG_UP, "")).bounds(x, bottom, W - 24, 20).build());
            }
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractBackground(context, mouseX, mouseY, delta);
        GuiHelper.drawPanel(context, left, top, W, H, GuiHelper.Theme.ELECTRIC);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        int x = left + 12;
        String own = state.ownName().isEmpty() ? "?" : state.ownName();
        context.text(this.font, Component.translatable("gui.techcore.phone.title", own), x, top + 8,
                GuiHelper.COLOR_TITLE, true);
        Component info = switch (state.status()) {
            case PhonePayloads.STATUS_NEED_NAME -> Component.translatable("gui.techcore.phone.need_name");
            case PhonePayloads.STATUS_IDLE -> state.phones().isEmpty()
                    ? Component.translatable("gui.techcore.phone.no_phones")
                    : Component.translatable("gui.techcore.phone.book");
            case PhonePayloads.STATUS_CALLING -> Component.translatable("gui.techcore.phone.calling", state.partner());
            case PhonePayloads.STATUS_RINGING -> Component.translatable("gui.techcore.phone.ringing", state.partner());
            default -> Component.translatable("gui.techcore.phone.in_call", state.partner());
        };
        int color = state.status() == PhonePayloads.STATUS_RINGING ? GuiHelper.COLOR_ORANGE
                : state.status() == PhonePayloads.STATUS_IN_CALL ? GuiHelper.COLOR_GREEN : GuiHelper.COLOR_TEXT;
        context.text(this.font, info, x, top + 26, color, false);

        if (state.status() == PhonePayloads.STATUS_IN_CALL) {
            int lines = 9;
            int y = top + 42;
            for (int i = Math.max(0, LOG.size() - lines); i < LOG.size(); i++) {
                String line = this.font.plainSubstrByWidth(LOG.get(i), W - 24);
                context.text(this.font, Component.literal(line), x, y, GuiHelper.COLOR_SUBTLE, false);
                y += 11;
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
