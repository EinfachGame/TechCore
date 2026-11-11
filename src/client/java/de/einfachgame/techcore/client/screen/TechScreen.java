package de.einfachgame.techcore.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * Gemeinsame Grundlage aller TechCore-Oberflächen. Sie kennt das Farbthema und schreibt die Titel in heller
 * Schrift, weil der Hintergrund dunkel ist (die Standardschrift von Minecraft wäre darauf nicht lesbar).
 */
public abstract class TechScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {

    protected final GuiHelper.Theme theme;

    protected TechScreen(T handler, Inventory inventory, Component title, GuiHelper.Theme theme) {
        this(handler, inventory, title, theme, 166);
    }

    /** @param height Höhe des Fensters (Breite immer 176, wie bei Vanilla). */
    protected TechScreen(T handler, Inventory inventory, Component title, GuiHelper.Theme theme, int height) {
        super(handler, inventory, title, 176, height);
        this.theme = theme;
    }

    /** Fügt oben rechts den ?-Knopf hinzu, der die passende Handbuch-Seite öffnet. */
    @Override
    protected void init() {
        super.init();
        String entry = GuideScreen.entryForMenu(this.menu);
        if (entry != null) {
            this.addRenderableWidget(Button.builder(Component.literal("?"), b -> openGuide(entry))
                    .bounds(this.leftPos + this.imageWidth - 17, this.topPos + 4, 12, 12)
                    .tooltip(Tooltip.create(Component.translatable("guide.techcore.help")))
                    .build());
        }
    }

    private void openGuide(String entry) {
        if (this.minecraft == null || this.minecraft.player == null) {
            return;
        }
        // Erst das Maschinenmenü richtig schließen (auch auf dem Server), dann das Handbuch öffnen.
        this.minecraft.player.closeContainer();
        this.minecraft.gui.setScreen(new GuideScreen(entry));
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        context.text(this.font, this.title, this.titleLabelX, this.titleLabelY, GuiHelper.COLOR_TITLE, true);
        context.text(this.font, this.playerInventoryTitle, this.inventoryLabelX,
                this.inventoryLabelY, GuiHelper.COLOR_SUBTLE, false);
    }
}
