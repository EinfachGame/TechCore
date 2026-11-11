package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.block.entity.ControlPanelBlockEntity;
import de.einfachgame.techcore.screen.ControlPanelScreenHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Oberfläche des Kontrollpults. Sie wird komplett im Code gezeichnet. */
public class ControlPanelScreen extends TechScreen<ControlPanelScreenHandler> {

    public ControlPanelScreen(ControlPanelScreenHandler handler, Inventory inventory, Component title) {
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
        switch (this.menu.getStatus()) {
            case ControlPanelBlockEntity.STATUS_OK -> {
                statusText = Component.translatable("gui.techcore.panel.ok");
                statusColor = GuiHelper.COLOR_GREEN;
            }
            case ControlPanelBlockEntity.STATUS_NO_POWER -> {
                statusText = Component.translatable("gui.techcore.panel.no_power");
                statusColor = GuiHelper.COLOR_RED;
            }
            case ControlPanelBlockEntity.STATUS_NO_GENERATOR -> {
                statusText = Component.translatable("gui.techcore.panel.no_generator");
                statusColor = GuiHelper.COLOR_ORANGE;
            }
            default -> {
                statusText = Component.translatable("gui.techcore.panel.nothing");
                statusColor = GuiHelper.COLOR_GRAY;
            }
        }
        GuiHelper.drawStatus(context, this.font, left + 8, top + 18, statusText, statusColor);

        // Erzeugte und verbrauchte Energie
        context.text(this.font,
                Component.translatable("gui.techcore.panel.produced", this.menu.getProduced()),
                left + 8, top + 36, GuiHelper.COLOR_TEXT, false);
        context.text(this.font,
                Component.translatable("gui.techcore.panel.used", this.menu.getUsed()),
                left + 8, top + 48, GuiHelper.COLOR_TEXT, false);

        // Angeschlossene Maschinen
        context.text(this.font,
                Component.translatable("gui.techcore.panel.generators", this.menu.getGenerators()),
                left + 8, top + 62, GuiHelper.COLOR_TEXT, false);
        context.text(this.font,
                Component.translatable("gui.techcore.panel.machines", this.menu.getMachines()),
                left + 92, top + 62, GuiHelper.COLOR_TEXT, false);

        // Gespeicherte Energie im ganzen Netz (als Zahl und als Balken)
        context.text(this.font,
                Component.translatable("gui.techcore.panel.stored", this.menu.getStored(), this.menu.getCapacity()),
                left + 8, top + 76, GuiHelper.COLOR_TEXT, false);
        GuiHelper.drawBar(context, left + 8, top + 86, 160, 10, this.menu.getStored(),
                this.menu.getCapacity(), 0xFF2FB34A);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        this.extractTooltip(context, mouseX, mouseY);
    }
}
