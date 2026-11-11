package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.block.entity.AnchorBlockEntity;
import de.einfachgame.techcore.screen.AnchorScreenHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Oberfläche des Bauwerksankers: Zustand, Zahlen und vier Tasten. Sie wird komplett im Code gezeichnet. */
public class AnchorScreen extends TechScreen<AnchorScreenHandler> {

    /** Namen der Richtungen in der Reihenfolge von Direction: unten, oben, Norden, Süden, Westen, Osten. */
    private static final String[] DIRECTION_KEYS = {
            "down", "up", "north", "south", "west", "east"
    };

    private Button startButton;

    public AnchorScreen(AnchorScreenHandler handler, Inventory inventory, Component title) {
        super(handler, inventory, title, GuiHelper.Theme.MOVER, 240);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        int left = this.leftPos;
        int top = this.topPos;
        startButton = this.addRenderableWidget(Button.builder(Component.translatable("gui.techcore.mover.start"),
                button -> press(0)).bounds(left + 8, top + 112, 76, 14).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.techcore.mover.reverse"),
                button -> press(1)).bounds(left + 92, top + 112, 76, 14).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.techcore.mover.distance"),
                button -> press(2)).bounds(left + 8, top + 130, 76, 14).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.techcore.mover.mode_button"),
                button -> press(3)).bounds(left + 92, top + 130, 76, 14).build());
    }

    /** Schickt den Tastendruck an den Server. */
    private void press(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractBackground(context, mouseX, mouseY, delta);
        int left = this.leftPos;
        int top = this.topPos;

        GuiHelper.drawPanel(context, left, top, this.imageWidth, this.imageHeight, this.theme);
        GuiHelper.drawSlots(context, this.menu, left, top);

        boolean running = this.menu.value(6) == 1;
        if (startButton != null) {
            startButton.setMessage(Component.translatable(running ? "gui.techcore.mover.stop" : "gui.techcore.mover.start"));
        }

        // Große Statusanzeige
        String key;
        int color;
        switch (this.menu.value(0)) {
            case AnchorBlockEntity.STATUS_RUNNING -> {
                key = "running";
                color = GuiHelper.COLOR_GREEN;
            }
            case AnchorBlockEntity.STATUS_BLOCKED -> {
                key = "blocked";
                color = GuiHelper.COLOR_ORANGE;
            }
            case AnchorBlockEntity.STATUS_TOO_BIG -> {
                key = "too_big";
                color = GuiHelper.COLOR_RED;
            }
            case AnchorBlockEntity.STATUS_UNLOADED -> {
                key = "unloaded";
                color = GuiHelper.COLOR_ORANGE;
            }
            case AnchorBlockEntity.STATUS_END -> {
                key = "end";
                color = GuiHelper.COLOR_GREEN;
            }
            case AnchorBlockEntity.STATUS_CONFLICT -> {
                key = "conflict";
                color = GuiHelper.COLOR_RED;
            }
            case AnchorBlockEntity.STATUS_NO_POWER -> {
                key = "no_power";
                color = GuiHelper.COLOR_RED;
            }
            default -> {
                key = "idle";
                color = GuiHelper.COLOR_GRAY;
            }
        }
        GuiHelper.drawStatus(context, this.font, left + 8, top + 18,
                Component.translatable("gui.techcore.mover.status." + key), color);

        // Zahlen
        int direction = Math.max(0, Math.min(DIRECTION_KEYS.length - 1, this.menu.value(4)));
        context.text(this.font,
                Component.translatable("gui.techcore.mover.blocks", this.menu.value(1), TechCoreConfig.MOVER_MAX_BLOCKS),
                left + 8, top + 34, GuiHelper.COLOR_TEXT, false);
        context.text(this.font,
                Component.translatable("gui.techcore.mover.step", this.menu.value(3), this.menu.value(2)),
                left + 8, top + 46, GuiHelper.COLOR_TEXT, false);
        context.text(this.font,
                Component.translatable("gui.techcore.mover.direction",
                        Component.translatable("gui.techcore.mover.dir." + DIRECTION_KEYS[direction])),
                left + 8, top + 58, GuiHelper.COLOR_TEXT, false);
        context.text(this.font,
                Component.translatable("gui.techcore.mover.mode", Component.translatable(this.menu.value(5) == 1
                        ? "gui.techcore.mover.mode.pendulum" : "gui.techcore.mover.mode.once")),
                left + 8, top + 70, GuiHelper.COLOR_TEXT, false);

        // Energie (als Zahl und als Balken)
        context.text(this.font,
                Component.translatable("gui.techcore.energy", this.menu.value(7), this.menu.value(8)),
                left + 8, top + 84, GuiHelper.COLOR_TEXT, false);
        GuiHelper.drawBar(context, left + 8, top + 94, 160, 10, this.menu.value(7),
                this.menu.value(8), 0xFF2FB34A);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        this.extractTooltip(context, mouseX, mouseY);
    }
}
