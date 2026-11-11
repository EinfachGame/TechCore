package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.block.entity.SolarGeneratorBlockEntity;
import de.einfachgame.techcore.screen.InfoScreenHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Oberfläche des Solargenerators. Sie wird komplett im Code gezeichnet. */
public class SolarScreen extends TechScreen<InfoScreenHandler> {

    public SolarScreen(InfoScreenHandler handler, Inventory inventory, Component title) {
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

        // Große Statusanzeige
        Component statusText;
        int statusColor;
        switch (this.menu.value(2)) {
            case SolarGeneratorBlockEntity.STATUS_SUN -> {
                statusText = Component.translatable("gui.techcore.solar.sun");
                statusColor = GuiHelper.COLOR_GREEN;
            }
            case SolarGeneratorBlockEntity.STATUS_RAIN -> {
                statusText = Component.translatable("gui.techcore.solar.rain");
                statusColor = GuiHelper.COLOR_ORANGE;
            }
            case SolarGeneratorBlockEntity.STATUS_BLOCKED -> {
                statusText = Component.translatable("gui.techcore.solar.blocked");
                statusColor = GuiHelper.COLOR_RED;
            }
            case SolarGeneratorBlockEntity.STATUS_FULL -> {
                statusText = Component.translatable("gui.techcore.solar.full");
                statusColor = GuiHelper.COLOR_ORANGE;
            }
            default -> {
                statusText = Component.translatable("gui.techcore.solar.night");
                statusColor = GuiHelper.COLOR_GRAY;
            }
        }
        GuiHelper.drawStatus(context, this.font, left + 8, top + 18, statusText, statusColor);

        // Erzeugte Energie (bei einem Solarfeld die Summe aller Platten)
        int count = this.menu.value(4);
        context.text(this.font,
                Component.translatable("gui.techcore.solar.produced", count > 1 ? this.menu.value(5) : this.menu.value(3)),
                left + 8, top + 38, GuiHelper.COLOR_TEXT, false);
        if (count > 1) {
            context.text(this.font, Component.translatable("gui.techcore.solar.group", count),
                    left + 8, top + 80, GuiHelper.COLOR_SUBTLE, false);
        }

        // Energie (als Zahl und als Balken)
        context.text(this.font,
                Component.translatable("gui.techcore.energy", this.menu.value(0), this.menu.value(1)),
                left + 8, top + 56, GuiHelper.COLOR_TEXT, false);
        GuiHelper.drawBar(context, left + 8, top + 66, 160, 10, this.menu.value(0),
                this.menu.value(1), 0xFF2FB34A);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        this.extractTooltip(context, mouseX, mouseY);
    }
}
