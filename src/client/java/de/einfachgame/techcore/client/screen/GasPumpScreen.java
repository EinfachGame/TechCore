package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.oil.GasPumpBlockEntity;
import de.einfachgame.techcore.oil.GasPumpMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Zapfsäule: Vorrat, Fahrzeug in der Nähe mit Tankanzeige, Tanken starten/abbrechen, Kanister füllen. */
public class GasPumpScreen extends TechScreen<GasPumpMenu> {

    private Button fill;
    private Button canister;

    public GasPumpScreen(GasPumpMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GuiHelper.Theme.ELECTRIC, 186);
        this.inventoryLabelY = 93;
    }

    @Override
    protected void init() {
        super.init();
        fill = this.addRenderableWidget(Button.builder(Component.empty(),
                b -> press(GasPumpBlockEntity.BUTTON_START)).bounds(this.leftPos + 8, this.topPos + 68, 70, 16).build());
        canister = this.addRenderableWidget(Button.builder(Component.empty(),
                b -> press(GasPumpBlockEntity.BUTTON_CANISTER)).bounds(this.leftPos + 80, this.topPos + 68, 68, 16)
                .build());
    }

    private void press(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractBackground(context, mouseX, mouseY, delta);
        int l = this.leftPos;
        int t = this.topPos;
        GuiHelper.drawPanel(context, l, t, this.imageWidth, this.imageHeight, this.theme);
        GuiHelper.drawSlots(context, this.menu, l, t);
        boolean diesel = this.menu.value(7) == 1;
        int fuelColor = diesel ? 0xFFB5793A : 0xFFE8C547;
        int mode = this.menu.value(4);
        fill.setMessage(Component.translatable(mode == 1 ? "gui.techcore.gas_pump.stop" : "gui.techcore.gas_pump.fill"));
        canister.setMessage(Component.translatable(mode == 2 ? "gui.techcore.gas_pump.stop"
                : "gui.techcore.gas_pump.canister"));
        GuiHelper.drawStatus(context, this.font, l + 8, t + 18, Component.translatable(mode > 0
                ? "gui.techcore.gas_pump.filling" : "gui.techcore.gas_pump.ready", this.menu.value(5)),
                mode > 0 ? GuiHelper.COLOR_GREEN : GuiHelper.COLOR_GRAY);
        context.text(this.font, Component.translatable("gui.techcore.gas_pump.stock", this.menu.value(0),
                this.menu.value(1)), l + 8, t + 30, GuiHelper.COLOR_TEXT, false);
        GuiHelper.drawBar(context, l + 8, t + 40, 160, 5, this.menu.value(0), Math.max(1, this.menu.value(1)), fuelColor);
        int fuel = this.menu.value(2);
        if (fuel < 0) {
            context.text(this.font, Component.translatable(diesel ? "gui.techcore.gas_pump.no_loco"
                    : "gui.techcore.gas_pump.no_car"), l + 8, t + 50, GuiHelper.COLOR_SUBTLE, false);
        } else {
            context.text(this.font, Component.translatable("gui.techcore.gas_pump.vehicle", fuel, this.menu.value(3)),
                    l + 8, t + 50, GuiHelper.COLOR_TEXT, false);
            GuiHelper.drawBar(context, l + 8, t + 60, 160, 5, fuel, Math.max(1, this.menu.value(3)), fuelColor);
        }
        context.text(this.font, Component.translatable("gui.techcore.gas_pump.total", this.menu.value(6)), l + 8,
                t + 86, GuiHelper.COLOR_SUBTLE, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        this.extractTooltip(context, mouseX, mouseY);
    }
}
