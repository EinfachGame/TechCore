package de.einfachgame.techcore.client.screen;

import de.einfachgame.techcore.lift.LiftController;
import de.einfachgame.techcore.lift.LiftStatus;
import de.einfachgame.techcore.lift.StopList;
import de.einfachgame.techcore.screen.LiftScreenHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Oberfläche von Motorwinde und Laufwagen (beide werden gleich bedient): Zustand, Zahlen, Energie und Tasten für
 * Bewegen, Stopp, vier Haltepunkte, Haltepunkt speichern und alle löschen. Sie wird komplett im Code gezeichnet.
 * Welches Gerät es ist, steht in der Anzeige-Zahl P_KIND (die erst kurz nach dem Öffnen vom Server kommt). Darum
 * werden die Beschriftungen der Tasten laufend nachgeführt.
 */
public class LiftScreen extends TechScreen<LiftScreenHandler> {

    /** Namen der Richtungen in der Reihenfolge von Direction: unten, oben, Norden, Süden, Westen, Osten. */
    private static final String[] DIRECTION_KEYS = {"down", "up", "north", "south", "west", "east"};

    private Button minusButton;
    private Button plusButton;
    private final Button[] stopButtons = new Button[StopList.MAX];
    private int shownKind = -1;

    public LiftScreen(LiftScreenHandler handler, Inventory inventory, Component title) {
        super(handler, inventory, title, GuiHelper.Theme.MOVER, 246);
        this.inventoryLabelY = 152;
    }

    @Override
    protected void init() {
        super.init();
        int left = this.leftPos;
        int top = this.topPos;
        shownKind = -1;

        minusButton = this.addRenderableWidget(Button.builder(Component.empty(),
                button -> press(LiftController.BUTTON_MINUS)).bounds(left + 8, top + 98, 52, 14).build());
        Button stop = this.addRenderableWidget(Button.builder(Component.translatable("gui.techcore.lift.button.stop"),
                button -> press(LiftController.BUTTON_STOP)).bounds(left + 62, top + 98, 52, 14).build());
        stop.setTooltip(Tooltip.create(Component.translatable("gui.techcore.lift.tip.stop")));
        plusButton = this.addRenderableWidget(Button.builder(Component.empty(),
                button -> press(LiftController.BUTTON_PLUS)).bounds(left + 116, top + 98, 52, 14).build());

        for (int i = 0; i < StopList.MAX; i++) {
            final int id = LiftController.BUTTON_GOTO_FIRST + i;
            stopButtons[i] = this.addRenderableWidget(Button.builder(Component.empty(), button -> press(id))
                    .bounds(left + 8 + i * 42, top + 114, 38, 14).build());
            stopButtons[i].setTooltip(Tooltip.create(Component.translatable("gui.techcore.lift.tip.goto", i + 1)));
        }

        Button save = this.addRenderableWidget(Button.builder(Component.translatable("gui.techcore.lift.button.save"),
                button -> press(LiftController.BUTTON_SAVE)).bounds(left + 8, top + 130, 76, 14).build());
        save.setTooltip(Tooltip.create(Component.translatable("gui.techcore.lift.tip.save")));
        Button clear = this.addRenderableWidget(Button.builder(Component.translatable("gui.techcore.lift.button.clear"),
                button -> press(LiftController.BUTTON_CLEAR)).bounds(left + 92, top + 130, 76, 14).build());
        clear.setTooltip(Tooltip.create(Component.translatable("gui.techcore.lift.tip.clear")));
    }

    /** Schickt den Tastendruck an den Server. */
    private void press(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    /** Führt Beschriftungen und Hilfetexte der Tasten nach (sie hängen davon ab, ob es Winde oder Wagen ist). */
    private void refreshButtons() {
        int kind = this.menu.value(LiftScreenHandler.P_KIND);
        if (kind != shownKind && minusButton != null && plusButton != null) {
            shownKind = kind;
            boolean trolley = kind == 1;
            minusButton.setMessage(Component.translatable(trolley
                    ? "gui.techcore.lift.button.back" : "gui.techcore.lift.button.up"));
            minusButton.setTooltip(Tooltip.create(Component.translatable(trolley
                    ? "gui.techcore.lift.tip.back" : "gui.techcore.lift.tip.up")));
            plusButton.setMessage(Component.translatable(trolley
                    ? "gui.techcore.lift.button.forward" : "gui.techcore.lift.button.down"));
            plusButton.setTooltip(Tooltip.create(Component.translatable(trolley
                    ? "gui.techcore.lift.tip.forward" : "gui.techcore.lift.tip.down")));
        }

        boolean trolley = kind == 1;
        int target = this.menu.value(LiftScreenHandler.P_TARGET);
        for (int i = 0; i < StopList.MAX; i++) {
            if (stopButtons[i] == null) {
                continue;
            }
            int value = this.menu.value(LiftScreenHandler.P_STOP0 + i);
            if (value < 0) {
                stopButtons[i].setMessage(Component.literal((i + 1) + ": -"));
                stopButtons[i].active = false;
            } else {
                String shown = (i + 1) + ": " + (trolley ? value + 1 : value);
                stopButtons[i].setMessage(value == target
                        ? Component.literal(shown).withStyle(ChatFormatting.GREEN) : Component.literal(shown));
                stopButtons[i].active = true;
            }
        }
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

        boolean trolley = this.menu.value(LiftScreenHandler.P_KIND) == 1;
        int status = this.menu.value(LiftScreenHandler.P_STATUS);

        // Große Statusanzeige
        GuiHelper.drawStatus(context, this.font, left + 8, top + 18,
                Component.translatable("gui.techcore.lift.status." + LiftStatus.key(status)),
                toneColor(LiftStatus.tone(status)));

        // Zahlen
        int position = this.menu.value(LiftScreenHandler.P_POSITION);
        int range = this.menu.value(LiftScreenHandler.P_RANGE);
        int direction = this.menu.value(LiftScreenHandler.P_DIRECTION);

        context.text(this.font,
                Component.translatable("gui.techcore.lift.load", this.menu.value(LiftScreenHandler.P_BLOCKS),
                        this.menu.value(LiftScreenHandler.P_LOAD_MAX)),
                left + 8, top + 31, GuiHelper.COLOR_TEXT, false);

        if (trolley) {
            context.text(this.font,
                    Component.translatable("gui.techcore.lift.arm", position + 1, range + 1),
                    left + 8, top + 42, GuiHelper.COLOR_TEXT, false);
            Component directionLine = direction >= 0 && direction < DIRECTION_KEYS.length
                    ? Component.translatable("gui.techcore.lift.forward_dir",
                            Component.translatable("gui.techcore.mover.dir." + DIRECTION_KEYS[direction]))
                    : Component.translatable("gui.techcore.lift.no_arm_line");
            context.text(this.font, directionLine, left + 8, top + 53, GuiHelper.COLOR_TEXT, false);
        } else {
            context.text(this.font,
                    Component.translatable("gui.techcore.lift.rope", position, range),
                    left + 8, top + 42, GuiHelper.COLOR_TEXT, false);
            int index = Math.max(0, Math.min(DIRECTION_KEYS.length - 1, direction));
            context.text(this.font,
                    Component.translatable("gui.techcore.lift.rope_dir",
                            Component.translatable("gui.techcore.mover.dir." + DIRECTION_KEYS[index])),
                    left + 8, top + 53, GuiHelper.COLOR_TEXT, false);
        }

        // Haltepunkte: Ziel der Fahrt oder Anzahl der gespeicherten
        int command = this.menu.value(LiftScreenHandler.P_COMMAND);
        int target = this.menu.value(LiftScreenHandler.P_TARGET);
        int count = 0;
        int targetNumber = 0;
        for (int i = 0; i < StopList.MAX; i++) {
            int value = this.menu.value(LiftScreenHandler.P_STOP0 + i);
            if (value >= 0) {
                count++;
                if (value == target) {
                    targetNumber = i + 1;
                }
            }
        }
        Component stopsLine = command == LiftController.CMD_GOTO && targetNumber > 0
                ? Component.translatable("gui.techcore.lift.going", targetNumber)
                : Component.translatable("gui.techcore.lift.stops", count, StopList.MAX);
        context.text(this.font, stopsLine, left + 8, top + 64, GuiHelper.COLOR_TEXT, false);

        // Energie (als Zahl und als Balken)
        context.text(this.font,
                Component.translatable("gui.techcore.energy", this.menu.value(LiftScreenHandler.P_ENERGY),
                        this.menu.value(LiftScreenHandler.P_CAPACITY)),
                left + 8, top + 76, GuiHelper.COLOR_TEXT, false);
        GuiHelper.drawBar(context, left + 8, top + 86, 160, 8, this.menu.value(LiftScreenHandler.P_ENERGY),
                this.menu.value(LiftScreenHandler.P_CAPACITY), 0xFF2FB34A);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        refreshButtons();
        super.extractRenderState(context, mouseX, mouseY, delta);
        this.extractTooltip(context, mouseX, mouseY);
    }
}
