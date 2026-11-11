package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.block.entity.PoweredMachineBlockEntity;
import de.einfachgame.techcore.screen.SorterScreenHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Oberfläche der Sortiermaschine. Sie wird komplett im Code gezeichnet. */
public class SorterScreen extends TechScreen<SorterScreenHandler> {

    public SorterScreen(SorterScreenHandler handler, Inventory inventory, Component title) {
        super(handler, inventory, title, GuiHelper.Theme.ELECTRIC, 216);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractBackground(context, mouseX, mouseY, delta);
        int left = this.leftPos;
        int top = this.topPos;

        GuiHelper.drawPanel(context, left, top, this.imageWidth, this.imageHeight, this.theme);
        GuiHelper.drawSlots(context, this.menu, left, top);
        GuiHelper.drawHints(context, this.menu, left, top, GuiHelper.Hint.FILTER,
                GuiHelper.Hint.INPUT, GuiHelper.Hint.INPUT, GuiHelper.Hint.INPUT,
                GuiHelper.Hint.MATCH, GuiHelper.Hint.MATCH, GuiHelper.Hint.MATCH,
                GuiHelper.Hint.REST, GuiHelper.Hint.REST, GuiHelper.Hint.REST);

        // Große Statusanzeige
        Component statusText;
        int statusColor;
        switch (this.menu.getStatus()) {
            case PoweredMachineBlockEntity.STATUS_RUNNING -> {
                statusText = Component.translatable("gui.techcore.machine.running");
                statusColor = GuiHelper.COLOR_GREEN;
            }
            case PoweredMachineBlockEntity.STATUS_NO_POWER -> {
                statusText = Component.translatable("gui.techcore.machine.no_power");
                statusColor = GuiHelper.COLOR_RED;
            }
            case PoweredMachineBlockEntity.STATUS_OUTPUT_FULL -> {
                statusText = Component.translatable("gui.techcore.machine.output_full");
                statusColor = GuiHelper.COLOR_ORANGE;
            }
            case PoweredMachineBlockEntity.STATUS_NO_FILTER -> {
                statusText = Component.translatable("gui.techcore.machine.no_filter");
                statusColor = GuiHelper.COLOR_ORANGE;
            }
            default -> {
                statusText = Component.translatable("gui.techcore.sorter.idle");
                statusColor = GuiHelper.COLOR_GRAY;
            }
        }
        GuiHelper.drawStatus(context, this.font, left + 8, top + 18, statusText, statusColor);

        // Beschriftung der Plätze
        context.text(this.font, Component.translatable("gui.techcore.sorter.filter"),
                left + 8, top + 32, GuiHelper.COLOR_TEXT, false);
        context.text(this.font, Component.translatable("gui.techcore.sorter.input"),
                left + 40, top + 32, GuiHelper.COLOR_TEXT, false);
        context.text(this.font, Component.translatable("gui.techcore.sorter.match"),
                left + 116, top + 32, GuiHelper.COLOR_TEXT, false);
        context.text(this.font, Component.translatable("gui.techcore.sorter.rest"),
                left + 116, top + 62, GuiHelper.COLOR_TEXT, false);

        // Fortschritt
        GuiHelper.drawBar(context, left + 40, top + 64, 54, 8, this.menu.getProgress(),
                this.menu.getProgressMax(), 0xFFE07B00);

        // Energie (als Zahl und als Balken)
        context.text(this.font,
                Component.translatable("gui.techcore.energy", this.menu.getEnergy(), this.menu.getCapacity()),
                left + 8, top + 96, GuiHelper.COLOR_TEXT, false);
        GuiHelper.drawBar(context, left + 8, top + 106, 160, 10, this.menu.getEnergy(),
                this.menu.getCapacity(), 0xFF2FB34A);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        this.extractTooltip(context, mouseX, mouseY);
    }
}
