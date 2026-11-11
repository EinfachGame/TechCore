package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.block.entity.MechanicalCrusherBlockEntity;
import de.einfachgame.techcore.block.entity.MechanicalRecipeMachineBlockEntity;
import de.einfachgame.techcore.screen.RecipeMachineScreenHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Oberfläche der mechanischen Maschinen. Die Zahlen des Screen-Handlers bedeuten hier:
 * "Energie" = Drehzahl, "Kapazität" = Mindestdrehzahl, "Verbrauch" = Leistungsbedarf.
 */
public class MechanicalMachineScreen extends TechScreen<RecipeMachineScreenHandler> {

    public MechanicalMachineScreen(RecipeMachineScreenHandler handler, Inventory inventory, Component title) {
        super(handler, inventory, title, GuiHelper.Theme.MECHANICAL, 196);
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
        String key;
        int color;
        switch (this.menu.getStatus()) {
            case MechanicalCrusherBlockEntity.STATUS_RUNNING -> {
                key = "running";
                color = GuiHelper.COLOR_GREEN;
            }
            case MechanicalCrusherBlockEntity.STATUS_NO_DRIVE -> {
                key = "no_drive";
                color = GuiHelper.COLOR_RED;
            }
            case MechanicalCrusherBlockEntity.STATUS_OUTPUT_FULL -> {
                key = "output_full";
                color = GuiHelper.COLOR_ORANGE;
            }
            case MechanicalCrusherBlockEntity.STATUS_DONE -> {
                key = "done";
                color = GuiHelper.COLOR_GREEN;
            }
            case MechanicalCrusherBlockEntity.STATUS_OVERLOADED -> {
                key = "overloaded";
                color = GuiHelper.COLOR_RED;
            }
            case MechanicalCrusherBlockEntity.STATUS_JAMMED -> {
                key = "jammed";
                color = GuiHelper.COLOR_RED;
            }
            case MechanicalCrusherBlockEntity.STATUS_TOO_SLOW -> {
                key = "too_slow";
                color = GuiHelper.COLOR_ORANGE;
            }
            case MechanicalRecipeMachineBlockEntity.STATUS_NEED_MORE -> {
                key = "need_more";
                color = GuiHelper.COLOR_ORANGE;
            }
            default -> {
                key = "idle";
                color = GuiHelper.COLOR_GRAY;
            }
        }
        GuiHelper.drawStatus(context, this.font, left + 8, top + 18,
                Component.translatable("gui.techcore.mech." + key), color);

        // Fortschritt zwischen Eingabe und Ausgabe
        int progress = this.menu.getProgress();
        int progressMax = this.menu.getProgressMax();
        int percent = progressMax > 0 ? progress * 100 / progressMax : 0;
        GuiHelper.drawBar(context, left + 50, top + 38, 64, 8, progress, progressMax, 0xFFE07B00);
        context.text(this.font, Component.translatable("gui.techcore.mech.progress", percent),
                left + 50, top + 53, GuiHelper.COLOR_TEXT, false);

        // Drehzahl (als Zahl und als Balken)
        context.text(this.font,
                Component.translatable("gui.techcore.mech.speed", this.menu.getEnergy(), this.menu.getCapacity()),
                left + 8, top + 64, GuiHelper.COLOR_TEXT, false);
        GuiHelper.drawBar(context, left + 8, top + 74, 160, 10, this.menu.getEnergy(),
                TechCoreConfig.MOTOR_SPEED, 0xFF4A90E2);

        // Leistungsbedarf
        context.text(this.font,
                Component.translatable("gui.techcore.mech.demand", this.menu.getUsedPerTick()),
                left + 8, top + 88, GuiHelper.COLOR_TEXT, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        this.extractTooltip(context, mouseX, mouseY);
    }
}
