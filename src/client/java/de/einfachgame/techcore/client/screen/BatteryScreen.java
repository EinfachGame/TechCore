package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.block.entity.BatteryBlockEntity;
import de.einfachgame.techcore.group.BlockGroup;
import de.einfachgame.techcore.screen.InfoScreenHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Oberfläche des Akkus. Sie wird komplett im Code gezeichnet. */
public class BatteryScreen extends TechScreen<InfoScreenHandler> {

    public BatteryScreen(InfoScreenHandler handler, Inventory inventory, Component title) {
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
            case BatteryBlockEntity.STATUS_CHARGING -> {
                statusText = Component.translatable("gui.techcore.battery.charging");
                statusColor = GuiHelper.COLOR_GREEN;
            }
            case BatteryBlockEntity.STATUS_DISCHARGING -> {
                statusText = Component.translatable("gui.techcore.battery.discharging");
                statusColor = GuiHelper.COLOR_GREEN;
            }
            case BatteryBlockEntity.STATUS_FULL -> {
                statusText = Component.translatable("gui.techcore.battery.full");
                statusColor = GuiHelper.COLOR_GREEN;
            }
            case BatteryBlockEntity.STATUS_READY -> {
                statusText = Component.translatable("gui.techcore.battery.ready");
                statusColor = GuiHelper.COLOR_GRAY;
            }
            default -> {
                statusText = Component.translatable("gui.techcore.battery.empty");
                statusColor = GuiHelper.COLOR_ORANGE;
            }
        }
        GuiHelper.drawStatus(context, this.font, left + 8, top + 18, statusText, statusColor);

        // Was hinein- und herausfließt
        context.text(this.font,
                Component.translatable("gui.techcore.battery.in", this.menu.value(3)),
                left + 8, top + 38, GuiHelper.COLOR_TEXT, false);
        context.text(this.font,
                Component.translatable("gui.techcore.battery.out", this.menu.value(4)),
                left + 8, top + 50, GuiHelper.COLOR_TEXT, false);

        // Energie (als Zahl und als Balken). Bei einer Akku-Gruppe die Summe aller Akkus.
        int count = this.menu.value(5);
        int energy = this.menu.value(0);
        int capacity = this.menu.value(1);
        if (count > 1) {
            energy = BlockGroup.join(this.menu.value(6), this.menu.value(7));
            capacity = BlockGroup.join(this.menu.value(8), this.menu.value(9));
        }
        context.text(this.font, Component.translatable("gui.techcore.energy", energy, capacity),
                left + 8, top + 66, GuiHelper.COLOR_TEXT, false);
        GuiHelper.drawBar(context, left + 8, top + 76, 160, 10, energy, capacity, 0xFF2FB34A);
        if (count > 1) {
            context.text(this.font, Component.translatable("gui.techcore.battery.group", count),
                    left + 8, top + 89, GuiHelper.COLOR_SUBTLE, false);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        this.extractTooltip(context, mouseX, mouseY);
    }
}
