package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.oil.RefineryBlockEntity;
import de.einfachgame.techcore.oil.RefineryMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Raffinerie: Zustand, Energie, Fortschritt und vier Flüssigkeitsbalken (Rohöl, Benzin, Diesel, Schmieröl). */
public class RefineryScreen extends TechScreen<RefineryMenu> {

    public RefineryScreen(RefineryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GuiHelper.Theme.ELECTRIC, 206);
        this.inventoryLabelY = 113;
    }

    private Button modeButton;

    @Override
    protected void init() {
        super.init();
        modeButton = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            if (this.minecraft != null && this.minecraft.gameMode != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
            }
        }).bounds(this.leftPos + 92, this.topPos + 14, 78, 14).build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractBackground(context, mouseX, mouseY, delta);
        int l = this.leftPos;
        int t = this.topPos;
        GuiHelper.drawPanel(context, l, t, this.imageWidth, this.imageHeight, this.theme);
        GuiHelper.drawSlots(context, this.menu, l, t);
        int status = this.menu.value(7);
        int color = switch (status) {
            case 1 -> GuiHelper.COLOR_GREEN;
            case 2, 3, 4 -> GuiHelper.COLOR_RED;
            case 5 -> GuiHelper.COLOR_ORANGE;
            default -> GuiHelper.COLOR_GRAY;
        };
        GuiHelper.drawStatus(context, this.font, l + 8, t + 18,
                Component.translatable("gui.techcore.refinery.status." + status), color);
        context.text(this.font, Component.translatable("gui.techcore.refinery.energy", this.menu.value(0) * 10,
                this.menu.value(9)), l + 8, t + 30, GuiHelper.COLOR_TEXT, false);
        GuiHelper.drawBar(context, l + 8, t + 40, 160, 5, this.menu.value(0), Math.max(1, this.menu.value(1)), 0xFF2FB34A);
        context.text(this.font, Component.translatable("gui.techcore.refinery.progress"), l + 8, t + 49,
                GuiHelper.COLOR_SUBTLE, false);
        GuiHelper.drawBar(context, l + 60, t + 50, 108, 5, this.menu.value(6), RefineryBlockEntity.CYCLE, 0xFF19C3C3);
        String[] names = {"oil", "gasoline", "diesel", "lubricant"};
        int[] colors = {0xFF3A322B, 0xFFE8C547, 0xFFB5793A, 0xFF6E8F3A};
        int[] caps = {16_000, 16_000, 16_000, 8_000};
        for (int i = 0; i < 4; i++) {
            int y = t + 60 + i * 11;
            int v = this.menu.value(2 + i);
            context.text(this.font, Component.translatable("fluid.techcore." + names[i]), l + 8, y, GuiHelper.COLOR_TEXT,
                    false);
            GuiHelper.drawBar(context, l + 60, y + 1, 64, 6, v, caps[i], colors[i]);
            context.text(this.font, Component.literal(v + " mB"), l + 128, y, GuiHelper.COLOR_SUBTLE, false);
        }
        context.text(this.font, Component.translatable("gui.techcore.refinery.produced", this.menu.value(8)), l + 8,
                t + 104, GuiHelper.COLOR_SUBTLE, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        if (modeButton != null) {
            modeButton.setMessage(Component.translatable("gui.techcore.refinery.mode." + this.menu.value(10)));
        }
        super.extractRenderState(context, mouseX, mouseY, delta);
        this.extractTooltip(context, mouseX, mouseY);
    }
}
