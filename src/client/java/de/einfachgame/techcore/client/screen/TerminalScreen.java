package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.block.entity.TerminalBlockEntity;
import de.einfachgame.techcore.screen.InfoScreenHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Oberfläche des Kontrollterminals: Gesamtstatus und eine Zeile je Maschine. */
public class TerminalScreen extends TechScreen<InfoScreenHandler> {

    /** Namen der Maschinen, in der Reihenfolge der KIND-Zahlen des Terminals. */
    private static final String[] KIND_KEYS = {
            "gui.techcore.terminal.unknown",
            "block.techcore.generator",
            "block.techcore.solar_generator",
            "block.techcore.battery",
            "block.techcore.crusher",
            "block.techcore.sorter",
            "block.techcore.electric_furnace",
            "block.techcore.compressor",
            "block.techcore.motor",
            "block.techcore.drive_rail",
            "block.techcore.anchor",
            "block.techcore.motor_winch",
            "block.techcore.trolley"
    };

    private static final String[] STATE_KEYS = {
            "gui.techcore.terminal.state.ready",
            "gui.techcore.terminal.state.active",
            "gui.techcore.terminal.state.no_power"
    };

    private static final int[] STATE_COLORS = {
            GuiHelper.COLOR_GRAY, GuiHelper.COLOR_GREEN, GuiHelper.COLOR_RED
    };

    public TerminalScreen(InfoScreenHandler handler, Inventory inventory, Component title) {
        super(handler, inventory, title, GuiHelper.Theme.ELECTRIC, 196);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractBackground(context, mouseX, mouseY, delta);
        int left = this.leftPos;
        int top = this.topPos;

        GuiHelper.drawPanel(context, left, top, this.imageWidth, this.imageHeight, this.theme);
        GuiHelper.drawSlots(context, this.menu, left, top);

        // Große Statusanzeige des ganzen Systems
        Component statusText;
        int statusColor;
        switch (this.menu.value(0)) {
            case TerminalBlockEntity.STATUS_OK -> {
                statusText = Component.translatable("gui.techcore.panel.ok");
                statusColor = GuiHelper.COLOR_GREEN;
            }
            case TerminalBlockEntity.STATUS_NO_POWER -> {
                statusText = Component.translatable("gui.techcore.panel.no_power");
                statusColor = GuiHelper.COLOR_RED;
            }
            case TerminalBlockEntity.STATUS_NO_GENERATOR -> {
                statusText = Component.translatable("gui.techcore.panel.no_generator");
                statusColor = GuiHelper.COLOR_ORANGE;
            }
            default -> {
                statusText = Component.translatable("gui.techcore.panel.nothing");
                statusColor = GuiHelper.COLOR_GRAY;
            }
        }
        GuiHelper.drawStatus(context, this.font, left + 8, top + 18, statusText, statusColor);

        // Anzahl der Erzeuger und Maschinen
        context.text(this.font,
                Component.translatable("gui.techcore.panel.generators", this.menu.value(1)),
                left + 8, top + 32, GuiHelper.COLOR_TEXT, false);
        context.text(this.font,
                Component.translatable("gui.techcore.panel.machines", this.menu.value(2)),
                left + 92, top + 32, GuiHelper.COLOR_TEXT, false);

        // Eine Zeile je Maschine
        for (int row = 0; row < TerminalBlockEntity.ROWS; row++) {
            int kind = this.menu.value(3 + row * 2);
            int state = this.menu.value(4 + row * 2);
            if (kind <= 0 || kind >= KIND_KEYS.length || state < 0 || state >= STATE_KEYS.length) {
                continue;
            }
            Component line = Component.translatable("gui.techcore.terminal.row",
                    Component.translatable(KIND_KEYS[kind]), Component.translatable(STATE_KEYS[state]));
            context.text(this.font, line, left + 8, top + 46 + row * 11, STATE_COLORS[state], false);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        this.extractTooltip(context, mouseX, mouseY);
    }
}
