package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.ropeway.CabinKind;
import de.einfachgame.techcore.ropeway.RopewayMenu;
import de.einfachgame.techcore.ropeway.RopewayStationBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Steuerung der Seilbahnstation: Zustand, Streckendaten, Energie und Tasten für alle Einstellungen. An Mittel- und
 * Endstationen gibt es nur die Fracht-Taste (die Bahn wird an der Antriebsstation eingestellt).
 */
public class RopewayScreen extends TechScreen<RopewayMenu> {

    private static final String[] STATUS = {"no_route", "off", "running", "no_power", "broken", "passive", "redstone"};
    private static final String[] CARGO = {"none", "load", "unload", "both"};
    private static final String[] COLORS = {"red", "blue", "green", "yellow", "white", "black", "orange", "purple"};

    private final List<Button> driveOnly = new ArrayList<>();
    private Button start;
    private Button kind;
    private Button color;
    private Button ropes;
    private Button cargo;
    private Button ticket;

    public RopewayScreen(RopewayMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GuiHelper.Theme.MOVER, RopewayMenu.STORE_Y + 130);
        this.inventoryLabelY = RopewayMenu.STORE_Y + 40;
    }

    private Button button(String text, int id, int x, int y, int w) {
        Button b = Button.builder(Component.literal(text), btn -> press(id))
                .bounds(this.leftPos + x, this.topPos + y, w, 14).build();
        return this.addRenderableWidget(b);
    }

    @Override
    protected void init() {
        super.init();
        driveOnly.clear();
        start = button("", RopewayStationBlockEntity.BUTTON_START, 8, 62, 50);
        kind = button("", RopewayStationBlockEntity.BUTTON_KIND, 60, 62, 108);
        driveOnly.add(start);
        driveOnly.add(kind);
        driveOnly.add(button("-", RopewayStationBlockEntity.BUTTON_CABINS_DOWN, 8, 78, 12));
        driveOnly.add(button("+", RopewayStationBlockEntity.BUTTON_CABINS_UP, 74, 78, 12));
        driveOnly.add(button("-", RopewayStationBlockEntity.BUTTON_SPEED_DOWN, 90, 78, 12));
        driveOnly.add(button("+", RopewayStationBlockEntity.BUTTON_SPEED_UP, 156, 78, 12));
        driveOnly.add(button("-", RopewayStationBlockEntity.BUTTON_DWELL_DOWN, 8, 94, 12));
        driveOnly.add(button("+", RopewayStationBlockEntity.BUTTON_DWELL_UP, 74, 94, 12));
        color = button("", RopewayStationBlockEntity.BUTTON_COLOR, 90, 94, 78);
        driveOnly.add(color);
        ropes = button("", RopewayStationBlockEntity.BUTTON_ROPES, 8, 110, 78);
        driveOnly.add(ropes);
        cargo = button("", RopewayStationBlockEntity.BUTTON_CARGO, 90, 110, 78);
        ticket = button("", RopewayStationBlockEntity.BUTTON_TICKET, 8, 126, 160);
        driveOnly.add(ticket);
    }

    private void press(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractBackground(context, mouseX, mouseY, delta);
        int left = this.leftPos;
        int top = this.topPos;
        GuiHelper.drawPanel(context, left, top, this.imageWidth, this.imageHeight, this.theme);
        GuiHelper.drawSlots(context, this.menu, left, top);

        boolean drive = this.menu.value(15) == 1;
        for (Button b : driveOnly) {
            b.visible = drive;
        }
        int status = Math.max(0, Math.min(STATUS.length - 1, this.menu.value(0)));
        boolean on = status == RopewayStationBlockEntity.STATUS_RUNNING
                || status == RopewayStationBlockEntity.STATUS_NO_POWER
                || status == RopewayStationBlockEntity.STATUS_REDSTONE;
        start.setMessage(Component.translatable(on ? "gui.techcore.mover.stop" : "gui.techcore.mover.start"));
        kind.setMessage(Component.translatable("gui.techcore.ropeway.kind." + CabinKind.byIndex(this.menu.value(1)).id));
        color.setMessage(Component.translatable("gui.techcore.ropeway.color",
                Component.translatable("gui.techcore.ropeway.color." + COLORS[Math.floorMod(this.menu.value(6), 8)])));
        ropes.setMessage(Component.translatable("gui.techcore.ropeway.ropes", this.menu.value(7)));
        ticket.setMessage(Component.translatable(this.menu.value(18) == 1 ? "gui.techcore.ropeway.ticket.on"
                : "gui.techcore.ropeway.ticket.off"));
        cargo.setMessage(Component.translatable("gui.techcore.ropeway.cargo." + CARGO[Math.floorMod(this.menu.value(8), 4)]));

        int statusColor = switch (status) {
            case RopewayStationBlockEntity.STATUS_RUNNING, RopewayStationBlockEntity.STATUS_PASSIVE -> GuiHelper.COLOR_GREEN;
            case RopewayStationBlockEntity.STATUS_NO_POWER, RopewayStationBlockEntity.STATUS_BROKEN -> GuiHelper.COLOR_RED;
            case RopewayStationBlockEntity.STATUS_REDSTONE -> GuiHelper.COLOR_ORANGE;
            default -> GuiHelper.COLOR_GRAY;
        };
        GuiHelper.drawStatus(context, this.font, left + 8, top + 18,
                Component.translatable("gui.techcore.ropeway.status." + STATUS[status]), statusColor);

        if (drive) {
            context.text(this.font, Component.translatable("gui.techcore.ropeway.line", this.menu.value(11),
                    this.menu.value(12), this.menu.value(13), this.menu.value(16)), left + 8, top + 32,
                    GuiHelper.COLOR_TEXT, false);
            context.text(this.font, Component.translatable("gui.techcore.ropeway.loop", this.menu.value(14),
                    this.menu.value(17)), left + 8, top + 42, GuiHelper.COLOR_TEXT, false);
            GuiHelper.drawBar(context, left + 8, top + 52, 160, 6, this.menu.value(9), this.menu.value(10),
                    0xFF2FB34A);
            int active = this.menu.value(2);
            int wanted = this.menu.value(3);
            context.text(this.font, Component.literal(active == wanted ? "" + active : active + "/" + wanted),
                    left + 24, top + 81, GuiHelper.COLOR_TEXT, false);
            context.text(this.font, Component.translatable("gui.techcore.ropeway.cabins_short"), left + 44, top + 81,
                    GuiHelper.COLOR_SUBTLE, false);
            context.text(this.font, Component.translatable("gui.techcore.ropeway.speed", this.menu.value(4)),
                    left + 106, top + 81, GuiHelper.COLOR_TEXT, false);
            context.text(this.font, Component.translatable("gui.techcore.ropeway.dwell", this.menu.value(5)),
                    left + 24, top + 97, GuiHelper.COLOR_TEXT, false);
        } else {
            context.text(this.font, Component.translatable("gui.techcore.ropeway.member_hint"), left + 8, top + 34,
                    GuiHelper.COLOR_SUBTLE, false);
        }
        context.text(this.font, Component.translatable("gui.techcore.ropeway.store"), left + 8,
                top + RopewayMenu.STORE_Y - 10 + 0, GuiHelper.COLOR_SUBTLE, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        this.extractTooltip(context, mouseX, mouseY);
    }
}
