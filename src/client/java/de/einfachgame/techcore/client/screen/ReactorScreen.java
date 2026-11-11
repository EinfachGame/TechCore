package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.reactor.ReactorControllerBlockEntity;
import de.einfachgame.techcore.reactor.ReactorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Reaktor-Kontrollterminal: Temperatur (mit Warn- und Abschaltmarken), Steuerstäbe, Kühlwasser, Dampf, Wärme,
 * Aufbau-Prüfung mit Fehlerort, Start/Stopp, Not-Aus, automatische Abschaltung, Brennelemente.
 */
public class ReactorScreen extends TechScreen<ReactorMenu> {

    private Button start;
    private Button auto;

    public ReactorScreen(ReactorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GuiHelper.Theme.ELECTRIC, ReactorMenu.SLOT_Y + 112);
        this.inventoryLabelY = ReactorMenu.SLOT_Y + 24;
    }

    private Button add(String key, int id, int x, int y, int w) {
        return this.addRenderableWidget(Button.builder(Component.translatable(key), b -> press(id))
                .bounds(this.leftPos + x, this.topPos + y, w, 14).build());
    }

    @Override
    protected void init() {
        super.init();
        start = add("gui.techcore.reactor.start", ReactorControllerBlockEntity.BUTTON_START, 8, 98, 40);
        add("gui.techcore.reactor.scram", ReactorControllerBlockEntity.BUTTON_SCRAM, 50, 98, 44);
        auto = add("gui.techcore.reactor.auto_on", ReactorControllerBlockEntity.BUTTON_AUTO, 96, 98, 72);
        add("gui.techcore.reactor.rods_out", ReactorControllerBlockEntity.BUTTON_RODS_DOWN10, 120, 54, 22);
        add("gui.techcore.reactor.rods_in", ReactorControllerBlockEntity.BUTTON_RODS_UP10, 146, 54, 22);
        add("gui.techcore.reactor.check", ReactorControllerBlockEntity.BUTTON_CHECK, 8, ReactorMenu.SLOT_Y, 60);
    }

    private void press(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        super.extractBackground(ctx, mouseX, mouseY, delta);
        int l = this.leftPos;
        int t = this.topPos;
        GuiHelper.drawPanel(ctx, l, t, this.imageWidth, this.imageHeight, this.theme);
        GuiHelper.drawSlots(ctx, this.menu, l, t);
        int status = this.menu.value(6);
        int temp = this.menu.value(0);
        int statusColor = switch (status) {
            case 1 -> temp >= ReactorControllerBlockEntity.WARN ? GuiHelper.COLOR_RED : GuiHelper.COLOR_GREEN;
            case 2, 3, 5 -> GuiHelper.COLOR_RED;
            case 4 -> GuiHelper.COLOR_ORANGE;
            default -> GuiHelper.COLOR_GRAY;
        };
        GuiHelper.drawStatus(ctx, this.font, l + 8, t + 18, Component.translatable("gui.techcore.reactor.status." + status),
                statusColor);
        start.setMessage(Component.translatable(this.menu.value(16) == 1 ? "gui.techcore.reactor.stop"
                : "gui.techcore.reactor.start"));
        auto.setMessage(Component.translatable(this.menu.value(15) == 1 ? "gui.techcore.reactor.auto_on"
                : "gui.techcore.reactor.auto_off"));

        // Temperatur mit Marken
        int tempColor = temp >= ReactorControllerBlockEntity.SCRAM_TEMP ? 0xFFFF3030
                : temp >= ReactorControllerBlockEntity.WARN ? 0xFFFFA020 : 0xFF19C3C3;
        ctx.text(this.font, Component.translatable("gui.techcore.reactor.temp", temp), l + 8, t + 30,
                GuiHelper.COLOR_TEXT, false);
        GuiHelper.drawBar(ctx, l + 8, t + 40, 160, 6, temp, ReactorControllerBlockEntity.MELTDOWN, tempColor);
        for (int mark : new int[]{ReactorControllerBlockEntity.WARN, ReactorControllerBlockEntity.SCRAM_TEMP}) {
            int x = l + 8 + 160 * mark / ReactorControllerBlockEntity.MELTDOWN;
            ctx.fill(x, t + 38, x + 1, t + 48, 0xFFFF5050);
        }
        // Steuerstäbe
        int rods = this.menu.value(1);
        ctx.text(this.font, Component.translatable("gui.techcore.reactor.rods", rods), l + 8, t + 51,
                GuiHelper.COLOR_TEXT, false);
        GuiHelper.drawBar(ctx, l + 8, t + 61, 108, 5, rods, 100, 0xFF8E9BAD);
        // Wasser, Dampf, Wärme
        ctx.text(this.font, Component.translatable("gui.techcore.reactor.water", this.menu.value(2)), l + 8, t + 70,
                GuiHelper.COLOR_TEXT, false);
        GuiHelper.drawBar(ctx, l + 92, t + 71, 76, 5, this.menu.value(2), 32_000, 0xFF3F76E4);
        ctx.text(this.font, Component.translatable("gui.techcore.reactor.steam", this.menu.value(3) * 2,
                this.menu.value(17) * 10), l + 8, t + 79, GuiHelper.COLOR_TEXT, false);
        ctx.text(this.font, Component.translatable("gui.techcore.reactor.heat", this.menu.value(4), this.menu.value(5)),
                l + 8, t + 88, GuiHelper.COLOR_SUBTLE, false);
        // Aufbau
        int err = this.menu.value(7);
        Component line = err == 0
                ? Component.translatable("gui.techcore.reactor.parts", this.menu.value(11), this.menu.value(12),
                this.menu.value(13), this.menu.value(14))
                : Component.translatable("gui.techcore.reactor.error." + err, this.menu.value(8), this.menu.value(9),
                this.menu.value(10));
        ctx.text(this.font, this.font.plainSubstrByWidth(line.getString(), 160), l + 8, t + 115,
                err == 0 ? GuiHelper.COLOR_SUBTLE : GuiHelper.COLOR_RED, false);
        ctx.text(this.font, Component.translatable("gui.techcore.reactor.fuel", this.menu.value(19)), l + 8,
                t + ReactorMenu.SLOT_Y + 16, GuiHelper.COLOR_SUBTLE, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        super.extractRenderState(ctx, mouseX, mouseY, delta);
        this.extractTooltip(ctx, mouseX, mouseY);
    }
}
