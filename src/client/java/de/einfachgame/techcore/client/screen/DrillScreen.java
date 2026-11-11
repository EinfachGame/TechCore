package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.block.entity.MechanicalDrillBlockEntity;
import de.einfachgame.techcore.screen.DrillScreenHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Oberfläche der Bohrmaschine: Zustand als farbige Lampe, neun Lagerplätze, Fortschritt, Entfernung zum Ziel,
 * Drehzahl (als Zahl und als Balken) und Leistungsbedarf. Sie wird komplett im Code gezeichnet.
 */
public class DrillScreen extends TechScreen<DrillScreenHandler> {

    public DrillScreen(DrillScreenHandler handler, Inventory inventory, Component title) {
        super(handler, inventory, title, GuiHelper.Theme.MECHANICAL, 216);
        this.inventoryLabelY = 122;
    }

    private static int toneColor(int tone) {
        return switch (tone) {
            case 1 -> GuiHelper.COLOR_GREEN;
            case 2 -> GuiHelper.COLOR_ORANGE;
            case 3 -> GuiHelper.COLOR_RED;
            default -> GuiHelper.COLOR_GRAY;
        };
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractBackground(context, mouseX, mouseY, delta);
        int left = this.leftPos;
        int top = this.topPos;

        GuiHelper.drawPanel(context, left, top, this.imageWidth, this.imageHeight, this.theme);
        GuiHelper.drawSlots(context, this.menu, left, top);
        GuiHelper.drawHints(context, this.menu, left, top, GuiHelper.Hint.OUTPUT);

        // Große Statusanzeige
        int status = this.menu.getStatus();
        GuiHelper.drawStatus(context, this.font, left + 8, top + 18,
                Component.translatable("gui.techcore.drill.status." + MechanicalDrillBlockEntity.statusKey(status)),
                toneColor(MechanicalDrillBlockEntity.statusTone(status)));

        // Fortschritt für den aktuellen Block
        int progress = this.menu.getProgress();
        int work = this.menu.getWork();
        int percent = work > 0 ? Math.min(100, progress * 100 / work) : 0;
        GuiHelper.drawBar(context, left + 8, top + 56, 160, 8, progress, work, 0xFFE07B00);
        context.text(this.font, Component.translatable("gui.techcore.drill.progress", percent),
                left + 8, top + 67, GuiHelper.COLOR_TEXT, false);

        // Entfernung zum Ziel
        int distance = this.menu.getDistance();
        context.text(this.font,
                distance > 0 ? Component.translatable("gui.techcore.drill.depth", distance)
                        : Component.translatable("gui.techcore.drill.no_target"),
                left + 8, top + 78, GuiHelper.COLOR_TEXT, false);

        // Drehzahl (als Zahl und als Balken)
        context.text(this.font,
                Component.translatable("gui.techcore.mech.speed", this.menu.getSpeed(), this.menu.getMinSpeed()),
                left + 8, top + 89, GuiHelper.COLOR_TEXT, false);
        GuiHelper.drawBar(context, left + 8, top + 99, 160, 8, this.menu.getSpeed(),
                TechCoreConfig.MOTOR_SPEED, 0xFF4A90E2);

        // Leistungsbedarf
        context.text(this.font,
                Component.translatable("gui.techcore.mech.demand", this.menu.getDemand()),
                left + 8, top + 110, GuiHelper.COLOR_TEXT, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        this.extractTooltip(context, mouseX, mouseY);
    }
}
