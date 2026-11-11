package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.block.entity.PoweredMachineBlockEntity;
import de.einfachgame.techcore.screen.RecipeMachineScreenHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Oberfläche für Maschinen mit Eingabe und Ausgabe (Elektroofen, Kompressor). */
public class RecipeMachineScreen extends TechScreen<RecipeMachineScreenHandler> {

    public RecipeMachineScreen(RecipeMachineScreenHandler handler, Inventory inventory, Component title) {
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
        GuiHelper.drawHints(context, this.menu, left, top, GuiHelper.Hint.INPUT, GuiHelper.Hint.OUTPUT);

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
            case PoweredMachineBlockEntity.STATUS_DONE -> {
                statusText = Component.translatable("gui.techcore.machine.done");
                statusColor = GuiHelper.COLOR_GREEN;
            }
            default -> {
                statusText = Component.translatable("gui.techcore.machine.idle");
                statusColor = GuiHelper.COLOR_GRAY;
            }
        }
        GuiHelper.drawStatus(context, this.font, left + 8, top + 18, statusText, statusColor);

        // Fortschritt zwischen Eingabe und Ausgabe
        int progress = this.menu.getProgress();
        int progressMax = this.menu.getProgressMax();
        int percent = progressMax > 0 ? progress * 100 / progressMax : 0;
        GuiHelper.drawBar(context, left + 50, top + 38, 64, 8, progress, progressMax, 0xFFE07B00);
        context.text(this.font, Component.translatable("gui.techcore.machine.progress", percent),
                left + 50, top + 53, GuiHelper.COLOR_TEXT, false);

        // Energie (als Zahl und als Balken)
        context.text(this.font,
                Component.translatable("gui.techcore.energy", this.menu.getEnergy(), this.menu.getCapacity()),
                left + 8, top + 64, GuiHelper.COLOR_TEXT, false);
        GuiHelper.drawBar(context, left + 8, top + 74, 160, 10, this.menu.getEnergy(),
                this.menu.getCapacity(), 0xFF2FB34A);

        // Stromverbrauch
        context.text(this.font,
                Component.translatable("gui.techcore.machine.usage", this.menu.getUsedPerTick()),
                left + 8, top + 88, GuiHelper.COLOR_TEXT, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        this.extractTooltip(context, mouseX, mouseY);
    }
}
