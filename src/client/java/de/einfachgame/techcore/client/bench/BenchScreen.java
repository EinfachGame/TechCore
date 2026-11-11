package de.einfachgame.techcore.client.bench;

import de.einfachgame.techcore.client.os.OsUi;
import de.einfachgame.techcore.client.os.TextBox;
import de.einfachgame.techcore.economy.SmartphoneItem;
import de.einfachgame.techcore.electronics.BenchLogic;
import de.einfachgame.techcore.electronics.BenchPayloads;
import de.einfachgame.techcore.electronics.PhoneDesign;
import java.util.HashMap;
import java.util.Map;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Elektronik-Werkbank: links Bauform, Bauteile und Farben, in der Mitte die Platine (Bauteile setzen, verschieben,
 * drehen), rechts das Gerät in 3D (mit der Maus drehen, Mausrad = Zoom), unten was gebraucht wird und "Bauen".
 */
public class BenchScreen extends Screen {

    private static PhoneDesign last;

    private static final String[] ITEM_IDS = {"cpu", "memory_chip", "battery_cell", "antenna_module", "speaker", "led"};
    private static final String[] GLYPHS = {"CPU", "RAM", "AKKU", "ANT", "LS", "LED"};
    private static final int[] PALETTE = {0xFFF9FFFE, 0xFF9D9D97, 0xFF474F52, 0xFF1D1D21, 0xFF835432, 0xFFB02E26,
            0xFFF9801D, 0xFFFED83D, 0xFF80C71F, 0xFF5E7C16, 0xFF169C9C, 0xFF3AB3DA, 0xFF3C44AA, 0xFF8932B8,
            0xFFC74EBD, 0xFFF38BAA, 0xFFC0C6CE, 0xFFD4AF37, 0xFFB76E79, 0xFF3B3F45, 0xFF98E2C6, 0xFF1F2A44,
            0xFF202124, 0xFF1E7A3C};
    private static final String[] TARGETS = {"Gehäuse", "Rahmen", "Platine", "Teil"};

    private final BlockPos pos;
    private PhoneDesign design;
    private int tool = -1; // -1 = auswählen, sonst Bauteil-Nummer zum Setzen
    private boolean placeRotated;
    private PhoneDesign.Part selected;
    private int target = 0;
    private int view = DeviceModel.VIEW_OPEN;
    private double explode = 0;
    private double yaw = 35;
    private double pitch = 38;
    private double zoom = 1;
    private boolean autoRotate = true;
    private boolean dragging3d;
    private boolean draggingPart;
    private double lastX;
    private double lastY;
    private boolean transfer = true;
    private final TextBox name = new TextBox("", PhoneDesign.MAX_NAME, false);
    private boolean nameFocus;
    private String message = "";
    private int messageTicks;
    private long ticks;
    private final Soft3D soft = new Soft3D();
    // Aufteilung
    private int lw, vx, vw, gx, gy, cell;
    private int rowH = 17;
    private int pal = 14;

    public BenchScreen(BlockPos pos) {
        super(Component.translatable("block.techcore.electronics_bench"));
        this.pos = pos;
        this.design = last != null ? last : PhoneDesign.starter(PhoneDesign.FORM_PHONE);
        this.name.set(design.name);
    }

    @Override
    protected void init() {
        Minecraft.getInstance().textInputManager().startTextInput(this);
        lw = 124;
        rowH = this.height < 300 ? 14 : 17;
        pal = this.height < 300 ? 11 : 14;
        vw = Math.max(110, Math.min(230, (this.width - lw - 30) / 2));
        vx = this.width - 6 - vw;
        layoutGrid();
    }

    private void layoutGrid() {
        int gx0 = 6 + lw + 8;
        int gx1 = vx - 8;
        int top = 34;
        int bottom = this.height - 40;
        cell = Math.max(5, Math.min(16, Math.min((gx1 - gx0) / design.boardW(), (bottom - top) / design.boardH())));
        gx = gx0 + (gx1 - gx0 - cell * design.boardW()) / 2;
        gy = top + (bottom - top - cell * design.boardH()) / 2;
    }

    private void info(String s) {
        message = s;
        messageTicks = 80;
    }

    private void click() {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.4f, 0.2f));
    }

    private static Item partItem(int i) {
        return BenchLogic.item(ITEM_IDS[i]);
    }

    private Map<Item, Integer> owned() {
        Map<Item, Integer> m = new HashMap<>();
        if (Minecraft.getInstance().player == null) {
            return m;
        }
        Inventory inv = Minecraft.getInstance().player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty()) {
                m.merge(s.getItem(), s.getCount(), Integer::sum);
            }
        }
        return m;
    }

    private boolean creative() {
        return Minecraft.getInstance().player != null && Minecraft.getInstance().player.getAbilities().instabuild;
    }

    private ItemStack heldPhone() {
        return Minecraft.getInstance().player == null ? ItemStack.EMPTY
                : SmartphoneItem.held(Minecraft.getInstance().player);
    }

    @Override
    public void tick() {
        ticks++;
        if (autoRotate && !dragging3d) {
            yaw += 0.8;
        }
        double targetExplode = view == DeviceModel.VIEW_EXPLODED ? 1 : 0;
        explode += (targetExplode - explode) * 0.2;
        if (messageTicks > 0) {
            messageTicks--;
        }
    }

    // ------------------------------------------------------------------ Zeichnen

    @Override
    public void extractBackground(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        ctx.fillGradient(0, 0, this.width, this.height, 0xF0151A21, 0xF00D1117);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
        // Kopf
        ctx.fill(0, 0, this.width, 18, 0xFF1F2933);
        ctx.fill(0, 18, this.width, 19, 0xFF16A085);
        OsUi.text(ctx, "⚙ Elektronik-Werkbank", 8, 5, 0xFFFFFFFF);
        String hint = "Platine: Klick = setzen/auswählen · Rechtsklick = entfernen · R = drehen · 3D: ziehen = drehen";
        OsUi.text(ctx, this.font.plainSubstrByWidth(hint, this.width - 150), 140, 5, 0xFF8C99A8);
        drawLeft(ctx, mx, my);
        drawGrid(ctx, mx, my);
        draw3d(ctx, mx, my, delta);
        drawBottom(ctx, mx, my);
        if (messageTicks > 0) {
            int tw = this.font.width(message) + 16;
            int tx = (this.width - tw) / 2;
            OsUi.roundRect(ctx, tx, 24, tw, 16, 6, 0xF02C3A4C);
            OsUi.centered(ctx, message, this.width / 2, 28, 0xFFFFFFFF);
        }
    }

    private void panel(GuiGraphicsExtractor ctx, int x, int y, int w, int h) {
        OsUi.roundRect(ctx, x, y, w, h, 6, 0xFF1C242E);
        OsUi.roundRect(ctx, x + 1, y + 1, w - 2, h - 2, 5, 0xFF222C38);
    }

    private boolean smallButton(GuiGraphicsExtractor ctx, int x, int y, int w, int h, String label, boolean active,
                                int mx, int my) {
        boolean hover = OsUi.inside(mx, my, x, y, w, h);
        OsUi.roundRect(ctx, x, y, w, h, 4, active ? 0xFF16A085 : hover ? 0xFF3A4A5E : 0xFF2E3B4B);
        OsUi.centered(ctx, this.font.plainSubstrByWidth(label, w - 4), x + w / 2, y + (h - 8) / 2,
                0xFFFFFFFF);
        return hover;
    }

    private void drawLeft(GuiGraphicsExtractor ctx, int mx, int my) {
        int x = 6;
        int y = 24;
        panel(ctx, x, y, lw, this.height - 64);
        OsUi.text(ctx, "Bauform", x + 6, y + 5, 0xFF8C99A8);
        int bw = (lw - 16) / 2;
        smallButton(ctx, x + 6, y + 15, bw, 13, "▯ Handy", design.form == PhoneDesign.FORM_PHONE, mx, my);
        smallButton(ctx, x + 10 + bw, y + 15, bw, 13, "▭ Tablet", design.form == PhoneDesign.FORM_TABLET, mx, my);
        y += 33;
        OsUi.text(ctx, "Bauteile (Inventar / verbaut)", x + 6, y, 0xFF8C99A8);
        y += 10;
        Map<Item, Integer> owned = owned();
        for (int i = 0; i < PhoneDesign.PARTS.length; i++) {
            int ry = y + i * rowH;
            boolean sel = tool == i;
            boolean hover = OsUi.inside(mx, my, x + 4, ry, lw - 8, rowH - 1);
            OsUi.roundRect(ctx, x + 4, ry, lw - 8, rowH - 1, 4, sel ? 0xFF16A085 : hover ? 0xFF2E3B4B : 0xFF1C242E);
            ctx.item(new ItemStack(partItem(i)), x + 6, ry + (rowH - 17) / 2);
            OsUi.text(ctx, PhoneDesign.PART_NAMES[i], x + 24, ry + (rowH - 8) / 2, 0xFFFFFFFF);
            int have = owned.getOrDefault(partItem(i), 0);
            int used = design.count(PhoneDesign.PARTS[i]);
            String c = have + "/" + used;
            OsUi.text(ctx, c, x + lw - 8 - this.font.width(c), ry + (rowH - 8) / 2,
                    creative() || have >= used ? 0xFF8FD19E : 0xFFE57373);
        }
        y += 6 * rowH + 4;
        OsUi.text(ctx, "Farbe für", x + 6, y, 0xFF8C99A8);
        y += 10;
        int tw = (lw - 12) / 4;
        for (int i = 0; i < 4; i++) {
            smallButton(ctx, x + 6 + i * tw, y, tw - 1, 12, TARGETS[i], target == i, mx, my);
        }
        y += 15;
        int current = currentColor();
        for (int i = 0; i < PALETTE.length; i++) {
            int px = x + 6 + (i % 8) * pal;
            int py = y + (i / 8) * pal;
            boolean hover = OsUi.inside(mx, my, px, py, pal - 1, pal - 1);
            if (PALETTE[i] == current) {
                ctx.fill(px - 1, py - 1, px + pal, py + pal, 0xFFFFFFFF);
            }
            ctx.fill(px, py, px + pal - 1, py + pal - 1, PALETTE[i]);
            if (hover) {
                OsUi.border(ctx, px, py, pal - 1, pal - 1, 0xFF16A085);
            }
        }
        y += 3 * pal + 4;
        OsUi.text(ctx, "Name", x + 6, y + 3, 0xFF8C99A8);
        name.render(ctx, this.font, x + 34, y, lw - 40, 13, nameFocus, OsUi.DARK_TEXT);
        if (name.text.isEmpty() && !nameFocus) {
            OsUi.text(ctx, "(optional)", x + 38, y + 3, OsUi.SUBTLE);
        }
    }

    private int currentColor() {
        return switch (target) {
            case 0 -> design.caseColor;
            case 1 -> design.frameColor;
            case 2 -> design.boardColor;
            default -> selected != null ? selected.color : 0;
        };
    }

    private int[] hoverCell(double mx, double my) {
        int cx = (int) Math.floor((mx - gx) / cell);
        int cy = (int) Math.floor((my - gy) / cell);
        if (cx < 0 || cy < 0 || cx >= design.boardW() || cy >= design.boardH()) {
            return null;
        }
        return new int[]{cx, cy};
    }

    private void drawGrid(GuiGraphicsExtractor ctx, int mx, int my) {
        int bw = design.boardW() * cell;
        int bh = design.boardH() * cell;
        OsUi.centered(ctx, "Platine " + design.boardW() + " x " + design.boardH(), gx + bw / 2, gy - 11, 0xFF8C99A8);
        // Gehäuse-Umriss
        OsUi.roundRect(ctx, gx - 5, gy - 5, bw + 10, bh + 10, 6, design.frameColor);
        ctx.fill(gx - 3, gy - 3, gx + bw + 3, gy + bh + 3, OsUi.darker(design.caseColor));
        ctx.fill(gx, gy, gx + bw, gy + bh, design.boardColor);
        // Raster
        for (int i = 0; i <= design.boardW(); i++) {
            ctx.fill(gx + i * cell, gy, gx + i * cell + 1, gy + bh, 0x22000000);
        }
        for (int j = 0; j <= design.boardH(); j++) {
            ctx.fill(gx, gy + j * cell, gx + bw, gy + j * cell + 1, 0x22000000);
        }
        // Lötpunkte
        for (int i = 0; i < design.boardW(); i++) {
            for (int j = 0; j < design.boardH(); j++) {
                int px = gx + i * cell + cell / 2;
                int py = gy + j * cell + cell / 2;
                ctx.fill(px, py, px + 1, py + 1, 0x50D4AF37);
            }
        }
        // Bauteile
        for (PhoneDesign.Part p : design.parts) {
            int x0 = gx + p.x * cell + 1;
            int y0 = gy + p.y * cell + 1;
            int w = p.w() * cell - 2;
            int h = p.h() * cell - 2;
            ctx.fill(x0 + 1, y0 + 1, x0 + w + 1, y0 + h + 1, 0x60000000);
            ctx.fill(x0, y0, x0 + w, y0 + h, p.color);
            ctx.fill(x0, y0, x0 + w, y0 + 1, OsUi.lighter(p.color, 0.3f));
            String g = GLYPHS[PhoneDesign.index(p.type)];
            if (this.font.width(g) <= w) {
                ctx.text(this.font, g, x0 + (w - this.font.width(g)) / 2, y0 + (h - 8) / 2,
                        brightness(p.color) > 140 ? 0xFF1B2330 : 0xFFFFFFFF, false);
            }
            if (p == selected && (ticks / 6) % 2 == 0) {
                OsUi.border(ctx, x0 - 1, y0 - 1, w + 2, h + 2, 0xFFFFFFFF);
            }
        }
        // Vorschau beim Setzen
        int[] hc = hoverCell(mx, my);
        if (hc != null && tool >= 0) {
            String type = PhoneDesign.PARTS[tool];
            int w = PhoneDesign.sizeW(type, placeRotated);
            int h = PhoneDesign.sizeH(type, placeRotated);
            boolean ok = design.fits(type, hc[0], hc[1], placeRotated, null);
            ctx.fill(gx + hc[0] * cell, gy + hc[1] * cell, gx + Math.min(design.boardW(), hc[0] + w) * cell,
                    gy + Math.min(design.boardH(), hc[1] + h) * cell, ok ? 0x8060E080 : 0x80E06060);
        }
        // Infos zum ausgewählten Teil
        if (selected != null) {
            String s = PhoneDesign.PART_NAMES[PhoneDesign.index(selected.type)] + " · R drehen · Entf löschen";
            OsUi.centered(ctx, this.font.plainSubstrByWidth(s, vx - gx), gx + bw / 2, gy + bh + 8, 0xFFFFFFFF);
        } else if (tool >= 0) {
            OsUi.centered(ctx, PhoneDesign.PART_NAMES[tool] + " setzen · R drehen", gx + bw / 2, gy + bh + 8,
                    0xFF8FD19E);
        }
    }

    private static int brightness(int c) {
        return (((c >> 16) & 0xFF) * 3 + ((c >> 8) & 0xFF) * 6 + (c & 0xFF)) / 10;
    }

    private void draw3d(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
        int y = 24;
        int h = this.height - 64;
        panel(ctx, vx, y, vw, h);
        ctx.fillGradient(vx + 2, y + 2, vx + vw - 2, y + h - 22, 0xFF2B3A4C, 0xFF121820);
        ctx.enableScissor(vx + 2, y + 2, vx + vw - 2, y + h - 22);
        double size = Math.max(design.boardW(), design.boardH()) + 3;
        double scale = Math.min(vw, h - 24) / size * 0.95 * zoom;
        double yy = yaw + (autoRotate && !dragging3d ? 0.8 * delta : 0);
        soft.begin(yy, pitch, scale, vx + vw / 2.0, y + (h - 22) / 2.0, vx + 2, y + 2, vw - 4, h - 24,
                Soft3D.detail());
        DeviceModel.build(soft, design, view, explode, selected, ticks);
        soft.render(ctx);
        ctx.disableScissor();
        String[] labels = {"Innen", "Zu", "Explosion", autoRotate ? "⟳ an" : "⟳ aus"};
        int bw = (vw - 10) / 4;
        for (int i = 0; i < 4; i++) {
            smallButton(ctx, vx + 4 + i * (bw + 1), y + h - 18, bw, 14, labels[i], i < 3 ? view == i : autoRotate,
                    mx, my);
        }
    }

    private void drawBottom(GuiGraphicsExtractor ctx, int mx, int my) {
        int y = this.height - 36;
        panel(ctx, 6, y, this.width - 12, 30);
        Map<Item, Integer> owned = owned();
        int x = 12;
        boolean enough = true;
        for (Map.Entry<String, Integer> e : design.cost().entrySet()) {
            Item item = BenchLogic.item(e.getKey());
            int have = owned.getOrDefault(item, 0);
            boolean ok = creative() || have >= e.getValue();
            enough &= ok;
            ctx.item(new ItemStack(item), x, y + 3);
            String t = have + "/" + e.getValue();
            OsUi.text(ctx, t, x + 17, y + 8, ok ? 0xFF8FD19E : 0xFFE57373);
            x += 20 + this.font.width(t) + 4;
        }
        String problem = design.problem();
        String stats = problem != null ? "⚠ " + problem
                : "Apps: " + design.maxApps() + " · Speicher: " + design.storageLimit() / 1000 + "k · Netz: "
                + (400 + design.rangeBonus()) + " m" + (design.hasSpeaker() ? " · ♪" : "")
                + (design.ledColor() != 0 ? " · ●" : "");
        OsUi.text(ctx, this.font.plainSubstrByWidth(stats, Math.max(40, this.width - x - 190)), x + 6, y + 8,
                problem != null ? 0xFFFFB74D : 0xFFE8EEF6);
        // Umbauen
        ItemStack held = heldPhone();
        int bx = this.width - 84;
        if (!held.isEmpty()) {
            boolean hover = OsUi.inside(mx, my, bx - 96, y + 4, 92, 22);
            OsUi.roundRect(ctx, bx - 96, y + 4, 92, 22, 4, hover ? 0xFF2E3B4B : 0xFF1C242E);
            ctx.fill(bx - 92, y + 9, bx - 84, y + 17, 0xFFFFFFFF);
            if (transfer) {
                ctx.fill(bx - 90, y + 11, bx - 86, y + 15, 0xFF16A085);
            }
            OsUi.text(ctx, "Handy umbauen", bx - 80, y + 6, 0xFFFFFFFF);
            OsUi.text(ctx, "(Daten bleiben)", bx - 80, y + 16, 0xFF8C99A8);
        }
        boolean can = problem == null && enough;
        boolean hover = OsUi.inside(mx, my, bx, y + 4, 72, 22);
        OsUi.roundRect(ctx, bx, y + 4, 72, 22, 6, can ? (hover ? 0xFF1ABC9C : 0xFF16A085) : 0xFF4A5563);
        OsUi.centered(ctx, "⚒ Bauen", bx + 36, y + 11, 0xFFFFFFFF);
    }

    // ------------------------------------------------------------------ Bedienung

    private boolean mouseClickedImpl(MouseButtonEvent event, boolean doubled) {
        double mx = event.x();
        double my = event.y();
        int button = event.button();
        lastX = mx;
        lastY = my;
        nameFocus = false;
        // Linke Seite
        int x = 6;
        int y = 24;
        int bw = (lw - 16) / 2;
        if (OsUi.inside(mx, my, x + 6, y + 15, bw, 13)) {
            setForm(PhoneDesign.FORM_PHONE);
            return true;
        }
        if (OsUi.inside(mx, my, x + 10 + bw, y + 15, bw, 13)) {
            setForm(PhoneDesign.FORM_TABLET);
            return true;
        }
        y += 43;
        for (int i = 0; i < PhoneDesign.PARTS.length; i++) {
            if (OsUi.inside(mx, my, x + 4, y + i * rowH, lw - 8, rowH - 1)) {
                tool = tool == i ? -1 : i;
                selected = null;
                click();
                return true;
            }
        }
        y += 6 * rowH + 14;
        int tw = (lw - 12) / 4;
        for (int i = 0; i < 4; i++) {
            if (OsUi.inside(mx, my, x + 6 + i * tw, y, tw - 1, 12)) {
                target = i;
                click();
                return true;
            }
        }
        y += 15;
        for (int i = 0; i < PALETTE.length; i++) {
            if (OsUi.inside(mx, my, x + 6 + (i % 8) * pal, y + (i / 8) * pal, pal - 1, pal - 1)) {
                paint(PALETTE[i]);
                return true;
            }
        }
        y += 3 * pal + 4;
        if (OsUi.inside(mx, my, x + 34, y, lw - 40, 13)) {
            nameFocus = true;
            name.clickAt(mx, my);
            return true;
        }
        // 3D-Ansicht
        int vy = 24;
        int vh = this.height - 64;
        if (OsUi.inside(mx, my, vx, vy, vw, vh)) {
            int b4 = (vw - 10) / 4;
            if (my >= vy + vh - 18) {
                int i = (int) ((mx - vx - 4) / (b4 + 1));
                if (i >= 0 && i < 3) {
                    view = i;
                } else if (i == 3) {
                    autoRotate = !autoRotate;
                }
                click();
                return true;
            }
            dragging3d = true;
            return true;
        }
        // Unten
        int by = this.height - 36;
        int bx = this.width - 84;
        if (OsUi.inside(mx, my, bx, by + 4, 72, 22)) {
            build();
            return true;
        }
        if (!heldPhone().isEmpty() && OsUi.inside(mx, my, bx - 96, by + 4, 92, 22)) {
            transfer = !transfer;
            click();
            return true;
        }
        // Platine
        int[] hc = hoverCell(mx, my);
        if (hc != null) {
            PhoneDesign.Part at = design.at(hc[0], hc[1]);
            if (button == 1) {
                if (at != null) {
                    design.parts.remove(at);
                    if (at == selected) {
                        selected = null;
                    }
                    click();
                }
                return true;
            }
            if (tool >= 0) {
                String type = PhoneDesign.PARTS[tool];
                if (design.fits(type, hc[0], hc[1], placeRotated, null)) {
                    design.parts.add(new PhoneDesign.Part(type, hc[0], hc[1], placeRotated,
                            PhoneDesign.PART_COLORS[tool]));
                    click();
                } else {
                    info("Passt da nicht hin");
                }
                return true;
            }
            selected = at;
            draggingPart = at != null;
            if (at != null) {
                target = 3;
                click();
            }
            return true;
        }
        selected = null;
        return true;
    }

    private void setForm(int form) {
        if (design.form == form) {
            return;
        }
        click();
        design.form = form;
        design.parts.removeIf(p -> !design.fits(p.type, p.x, p.y, p.rotated, p));
        if (design.parts.isEmpty()) {
            PhoneDesign s = PhoneDesign.starter(form);
            design.parts.addAll(s.parts);
        }
        selected = null;
        layoutGrid();
    }

    private void paint(int color) {
        click();
        switch (target) {
            case 0 -> design.caseColor = color;
            case 1 -> design.frameColor = color;
            case 2 -> design.boardColor = color;
            default -> {
                if (selected != null) {
                    selected.color = color;
                } else {
                    info("Erst ein Bauteil auf der Platine anklicken");
                }
            }
        }
    }

    private void build() {
        String problem = design.problem();
        if (problem != null) {
            info(problem);
            return;
        }
        design.name = name.text.trim();
        last = design;
        ClientPlayNetworking.send(new BenchPayloads.Build(pos, design.toJson(), transfer && !heldPhone().isEmpty()));
        this.onClose();
    }

    private boolean mouseDraggedImpl(MouseButtonEvent event, double dx, double dy) {
        double mx = event.x();
        double my = event.y();
        if (dragging3d) {
            yaw += (mx - lastX) * 1.2;
            pitch += (my - lastY) * 1.2;
            pitch = ((pitch + 180) % 360 + 360) % 360 - 180;
        } else if (draggingPart && selected != null) {
            int[] hc = hoverCell(mx, my);
            if (hc != null && (hc[0] != selected.x || hc[1] != selected.y)
                    && design.fits(selected.type, hc[0], hc[1], selected.rotated, selected)) {
                selected.x = hc[0];
                selected.y = hc[1];
            }
        }
        lastX = mx;
        lastY = my;
        return true;
    }

    private boolean mouseReleasedImpl(MouseButtonEvent event) {
        dragging3d = false;
        draggingPart = false;
        return true;
    }

    private boolean mouseScrolledImpl(double mx, double my, double h, double v) {
        if (OsUi.inside(mx, my, vx, 24, vw, this.height - 64)) {
            zoom = Math.max(0.5, Math.min(2.8, zoom + (v > 0 ? 0.1 : -0.1)));
        }
        return true;
    }

    private boolean keyPressedImpl(KeyEvent input) {
        int k = input.key();
        if (k == InputConstants.KEY_ESCAPE) {
            design.name = name.text.trim();
            last = design;
            this.onClose();
            return true;
        }
        if (nameFocus) {
            if (k == InputConstants.KEY_RETURN) {
                nameFocus = false;
                return true;
            }
            name.key(input);
            return true;
        }
        if (k == InputConstants.KEY_R) {
            if (selected != null) {
                if (design.fits(selected.type, selected.x, selected.y, !selected.rotated, selected)) {
                    selected.rotated = !selected.rotated;
                    click();
                } else {
                    info("Zum Drehen ist kein Platz");
                }
            } else {
                placeRotated = !placeRotated;
                click();
            }
            return true;
        }
        if ((k == InputConstants.KEY_DELETE || k == InputConstants.KEY_BACKSPACE) && selected != null) {
            design.parts.remove(selected);
            selected = null;
            click();
            return true;
        }
        return true;
    }

    private boolean charTypedImpl(CharacterEvent input) {
        if (nameFocus) {
            name.chr(input);
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        Minecraft.getInstance().textInputManager().stopTextInput(this);
        design.name = name.text.trim();
        last = design;
        super.removed();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        try {
            return mouseClickedImpl(event, doubled);
        } catch (RuntimeException e) {
            de.einfachgame.techcore.TechCore.LOGGER.error("Werkbank: Fehler bei einer Eingabe (abgefangen)", e);
            return true;
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        try {
            return mouseDraggedImpl(event, dx, dy);
        } catch (RuntimeException e) {
            de.einfachgame.techcore.TechCore.LOGGER.error("Werkbank: Fehler bei einer Eingabe (abgefangen)", e);
            return true;
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        try {
            return mouseReleasedImpl(event);
        } catch (RuntimeException e) {
            de.einfachgame.techcore.TechCore.LOGGER.error("Werkbank: Fehler bei einer Eingabe (abgefangen)", e);
            return true;
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        try {
            return mouseScrolledImpl(mx, my, h, v);
        } catch (RuntimeException e) {
            de.einfachgame.techcore.TechCore.LOGGER.error("Werkbank: Fehler bei einer Eingabe (abgefangen)", e);
            return true;
        }
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        try {
            return keyPressedImpl(input);
        } catch (RuntimeException e) {
            de.einfachgame.techcore.TechCore.LOGGER.error("Werkbank: Fehler bei einer Eingabe (abgefangen)", e);
            return true;
        }
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        try {
            return charTypedImpl(input);
        } catch (RuntimeException e) {
            de.einfachgame.techcore.TechCore.LOGGER.error("Werkbank: Fehler bei einer Eingabe (abgefangen)", e);
            return true;
        }
    }
}
