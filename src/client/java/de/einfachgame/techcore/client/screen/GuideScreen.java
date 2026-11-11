package de.einfachgame.techcore.client.screen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * Das TechCore-Handbuch (Info-Menü).
 *
 * Links: die Kapitel. Rechts: entweder die Kapitel-Seite (Einführungstext + Symbole aller Blöcke des Kapitels)
 * oder die Seite eines Blocks (Erklärung + Werkbank-Rezept). Lange Texte werden auf Seiten verteilt (Pfeile unten).
 * Alles wird nur mit Knöpfen bedient, deshalb braucht der Bildschirm keine eigene Maus- oder Tastaturverarbeitung.
 */
public class GuideScreen extends Screen {

    private static final int W = 320;
    private static final int H = 240;
    private static final int LIST_W = 96;
    private static final int LINE = 10;

    private GuideData.Chapter chapter;
    private GuideData.Entry entry;      // null = Kapitel-Seite
    private int page;

    private int left;
    private int top;
    private final List<FormattedCharSequence> pageLines = new ArrayList<>();
    private int pageCount = 1;
    private final List<IconButton> icons = new ArrayList<>();

    private record IconButton(Button button, ItemLike item) {
    }

    /** @param entryId Block-Kennung der Seite, oder "" für die Startseite. */
    public GuideScreen(String entryId) {
        super(Component.translatable("guide.techcore.title"));
        GuideData.Entry found = GuideData.find(entryId);
        this.chapter = found != null ? GuideData.chapterOf(entryId) : GuideData.CHAPTERS.get(0);
        this.entry = found;
    }

    /** Welche Handbuch-Seite gehört zu diesem Maschinenmenü? (null = keine) */
    public static String entryForMenu(AbstractContainerMenu handler) {
        Identifier id;
        try {
            id = BuiltInRegistries.MENU.getKey(handler.getType());
        } catch (UnsupportedOperationException e) {
            return null;
        }
        if (id == null || !"techcore".equals(id.getNamespace())) {
            return null;
        }
        String path = "lift".equals(id.getPath()) ? "motor_winch" : id.getPath();
        return GuideData.find(path) != null ? path : null;
    }

    // ------------------------------------------------------------------ Aufbau

    @Override
    protected void init() {
        this.left = (this.width - W) / 2;
        this.top = (this.height - H) / 2;
        this.icons.clear();

        // Kapitel-Knöpfe
        int y = this.top + 22;
        int step = Math.min(11, (H - 30) / GuideData.CHAPTERS.size());   // viele Kapitel: enger
        for (GuideData.Chapter c : GuideData.CHAPTERS) {
            Button button = Button.builder(Component.translatable("guide.techcore.chapter." + c.id()),
                    b -> {
                        this.chapter = c;
                        this.entry = null;
                        this.page = 0;
                        this.rebuildWidgets();
                    }).bounds(this.left + 8, y, LIST_W, step - 1).build();
            button.active = c != this.chapter || this.entry != null;
            this.addRenderableWidget(button);
            y += step;
        }

        int contentX = this.left + LIST_W + 16;
        int contentW = W - LIST_W - 24;

        // Text vorbereiten und auf Seiten verteilen
        int textW;
        int textLines;
        if (this.entry == null) {
            textW = contentW;
            int iconRows = (this.chapter.entries().size() + 7) / 8;
            textLines = (H - 60 - iconRows * 22) / LINE;
            buildPage("guide.techcore.chapter." + this.chapter.id() + ".text", textW, textLines);
            // Symbole der Blöcke dieses Kapitels
            int i = 0;
            int iconsTop = this.top + H - 30 - iconRows * 22;
            for (GuideData.Entry e : this.chapter.entries()) {
                int bx = contentX + (i % 8) * 22;
                int by = iconsTop + (i / 8) * 22;
                ItemLike icon = e.icon();
                Button button = Button.builder(Component.empty(), b -> {
                            this.entry = e;
                            this.page = 0;
                            this.rebuildWidgets();
                        }).bounds(bx, by, 20, 20)
                        .tooltip(Tooltip.create(new net.minecraft.world.item.ItemStack(icon).getHoverName())).build();
                this.addRenderableWidget(button);
                this.icons.add(new IconButton(button, icon));
                i++;
            }
        } else {
            textW = contentW - 66;   // rechts ist Platz für das Rezept
            textLines = (H - 72) / LINE;
            buildPage("guide.techcore.entry." + this.entry.id(), textW, textLines);
            this.addRenderableWidget(Button.builder(Component.translatable("guide.techcore.back"), b -> {
                this.entry = null;
                this.page = 0;
                this.rebuildWidgets();
            }).bounds(this.left + W - 8 - 60, this.top + H - 26, 60, 18).build());
        }

        // Blättern
        if (this.pageCount > 1) {
            Button prev = Button.builder(Component.literal("<"), b -> {
                this.page--;
                this.rebuildWidgets();
            }).bounds(contentX, this.top + H - 26, 18, 18).build();
            Button next = Button.builder(Component.literal(">"), b -> {
                this.page++;
                this.rebuildWidgets();
            }).bounds(contentX + 72, this.top + H - 26, 18, 18).build();
            prev.active = this.page > 0;
            next.active = this.page < this.pageCount - 1;
            this.addRenderableWidget(prev);
            this.addRenderableWidget(next);
        }
    }

    /** Bricht den Text um und nimmt die Zeilen der aktuellen Seite. */
    private void buildPage(String key, int width, int linesPerPage) {
        List<FormattedCharSequence> all = new ArrayList<>();
        for (String paragraph : Component.translatable(key).getString().split("\n", -1)) {
            if (paragraph.isEmpty()) {
                all.add(FormattedCharSequence.EMPTY);
            } else {
                all.addAll(this.font.split(Component.literal(paragraph), width));
            }
        }
        int perPage = Math.max(1, linesPerPage);
        this.pageCount = Math.max(1, (all.size() + perPage - 1) / perPage);
        this.page = Math.max(0, Math.min(this.page, this.pageCount - 1));
        this.pageLines.clear();
        int from = this.page * perPage;
        for (int i = from; i < Math.min(all.size(), from + perPage); i++) {
            this.pageLines.add(all.get(i));
        }
    }

    // ------------------------------------------------------------------ Zeichnen

    @Override
    public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractBackground(context, mouseX, mouseY, delta);
        GuiHelper.drawPanel(context, this.left, this.top, W, H, GuiHelper.Theme.ELECTRIC);
        // Trennlinie zwischen Kapitelliste und Inhalt
        context.fill(this.left + LIST_W + 11, this.top + 22, this.left + LIST_W + 12, this.top + H - 8, 0xFF05070A);
        context.fill(this.left + LIST_W + 12, this.top + 22, this.left + LIST_W + 13, this.top + H - 8, 0xFF4A586C);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);

        context.text(this.font, this.title, this.left + 8, this.top + 7, GuiHelper.COLOR_TITLE, true);

        int x = this.left + LIST_W + 16;
        int y = this.top + 22;

        if (this.entry == null) {
            context.text(this.font, Component.translatable("guide.techcore.chapter." + this.chapter.id()),
                    x, y, GuiHelper.COLOR_ORANGE, true);
            y += 14;
        } else {
            context.item(new ItemStack(this.entry.icon()), x, y - 4);
            context.text(this.font, new ItemStack(this.entry.icon()).getHoverName(), x + 20, y,
                    GuiHelper.COLOR_ORANGE, true);
            y += 18;
            drawRecipe(context, this.left + W - 8 - 58, this.top + 40);
        }

        for (FormattedCharSequence line : this.pageLines) {
            context.text(this.font, line, x, y, GuiHelper.COLOR_TEXT, false);
            y += LINE;
        }

        if (this.pageCount > 1) {
            context.text(this.font, Component.translatable("guide.techcore.page", this.page + 1, this.pageCount),
                    x + 24, this.top + H - 21, GuiHelper.COLOR_SUBTLE, false);
        }

        for (IconButton icon : this.icons) {
            context.item(new ItemStack(icon.item()), icon.button().getX() + 2, icon.button().getY() + 2);
        }
    }

    /** Zeichnet das Werkbank-Rezept als 3x3-Raster mit Ergebnis darunter. */
    private void drawRecipe(GuiGraphicsExtractor context, int x, int y) {
        context.text(this.font, Component.translatable("guide.techcore.recipe"), x, y - 12,
                GuiHelper.COLOR_SUBTLE, false);
        GuideData.Recipe recipe = this.entry.recipe();
        if (recipe == null) {
            context.text(this.font, Component.translatable("guide.techcore.no_recipe"), x, y,
                    GuiHelper.COLOR_GRAY, false);
            return;
        }
        for (int i = 0; i < 9; i++) {
            int sx = x + (i % 3) * 19;
            int sy = y + (i / 3) * 19;
            slot(context, sx, sy);
            ItemLike item = recipe.grid()[i];
            if (item != null) {
                context.item(new ItemStack(item), sx + 1, sy + 1);
            }
        }
        int ry = y + 3 * 19 + 6;
        slot(context, x + 19, ry);
        ItemStack result = new ItemStack(this.entry.icon(), recipe.count());
        context.item(result, x + 20, ry + 1);
        context.itemDecorations(this.font, result, x + 20, ry + 1);
        if (recipe.shapeless()) {
            context.text(this.font, Component.translatable("guide.techcore.shapeless"), x - 6, ry + 22,
                    GuiHelper.COLOR_SUBTLE, false);
        }
    }

    private static void slot(GuiGraphicsExtractor context, int x, int y) {
        context.fill(x, y, x + 18, y + 18, 0xFF4A586C);
        context.fill(x, y, x + 17, y + 17, 0xFF05070A);
        context.fill(x + 1, y + 1, x + 17, y + 17, 0xFF161B22);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
