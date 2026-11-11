package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.block.entity.GeneratorBlockEntity;
import de.einfachgame.techcore.screen.GeneratorScreenHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Oberfläche des Generators. Hintergrund, Plätze und Balken kommen aus GuiHelper (wie bei allen anderen Maschinen).
 */
public class GeneratorScreen extends TechScreen<GeneratorScreenHandler> {

    public GeneratorScreen(GeneratorScreenHandler handler, Inventory inventory, Component title) {
        super(handler, inventory, title, GuiHelper.Theme.ELECTRIC, 176);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractBackground(context, mouseX, mouseY, delta);
        int left = this.leftPos;
        int top = this.topPos;

        GuiHelper.drawPanel(context, left, top, this.imageWidth, this.imageHeight, this.theme);
        GuiHelper.drawSlots(context, this.menu, left, top);
        GuiHelper.drawHints(context, this.menu, left, top, GuiHelper.Hint.FUEL);

        // Große Statusanzeige
        Component statusText;
        int statusColor;
        switch (this.menu.getStatus()) {
            case GeneratorBlockEntity.STATUS_RUNNING -> {
                statusText = Component.translatable("gui.techcore.status.running");
                statusColor = GuiHelper.COLOR_GREEN;
            }
            case GeneratorBlockEntity.STATUS_PAUSED -> {
                statusText = Component.translatable("gui.techcore.status.paused");
                statusColor = GuiHelper.COLOR_ORANGE;
            }
            default -> {
                statusText = Component.translatable("gui.techcore.status.no_fuel");
                statusColor = GuiHelper.COLOR_RED;
            }
        }
        GuiHelper.drawStatus(context, this.font, left + 8, top + 20, statusText, statusColor);

        // Brennzeit
        int seconds = (this.menu.getBurnTime() + 19) / 20;
        context.text(this.font, Component.translatable("gui.techcore.burn", seconds),
                left + 30, top + 33, GuiHelper.COLOR_TEXT, false);
        GuiHelper.drawBar(context, left + 30, top + 44, 138, 8, this.menu.getBurnTime(),
                this.menu.getBurnTotal(), 0xFFE07B00);

        // Energie (als Zahl und als Balken)
        context.text(this.font,
                Component.translatable("gui.techcore.energy", this.menu.getEnergy(), this.menu.getCapacity()),
                left + 8, top + 58, GuiHelper.COLOR_TEXT, false);
        GuiHelper.drawBar(context, left + 8, top + 68, 160, 10, this.menu.getEnergy(),
                this.menu.getCapacity(), 0xFF2FB34A);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        this.extractTooltip(context, mouseX, mouseY);
    }
}
