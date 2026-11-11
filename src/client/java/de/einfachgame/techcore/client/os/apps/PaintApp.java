package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsStorage;
import de.einfachgame.techcore.client.os.OsUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Paint: auf 24x16 Pixeln malen (16 Farben, Linksklick malt, Rechtsklick radiert), als .bild-Datei speichern. */
public class PaintApp extends OsApp {

    public static final int W = 24;
    public static final int H = 16;
    private static final int[] PALETTE = {
            0xFFFFFFFF, 0xFFC0C0C0, 0xFF808080, 0xFF000000, 0xFFE53935, 0xFFFF9800, 0xFFFFEB3B, 0xFF8BC34A,
            0xFF2E7D32, 0xFF00BCD4, 0xFF1E88E5, 0xFF3F51B5, 0xFF9C27B0, 0xFFE91E63, 0xFF795548, 0xFFFFCCBC};
    private final byte[] pixels = new byte[W * H];
    private int color = 3;
    private String fileName;
    private int cell = 8;
    private int ox;
    private int oy;
    private boolean fill;

    public PaintApp() {
        this(null);
    }

    public PaintApp(String fileName) {
        this.fileName = fileName;
    }

    @Override
    protected void onOpen() {
        if (fileName != null) {
            String data = os.storage().files.getOrDefault(fileName, "");
            for (int i = 0; i < Math.min(data.length(), pixels.length); i++) {
                pixels[i] = (byte) Math.max(0, Character.digit(data.charAt(i), 16));
            }
            window.setTitle(fileName + " - Paint");
        } else {
            java.util.Arrays.fill(pixels, (byte) 0);
        }
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + h, 0xFFD5DCE4);
        // Werkzeugleiste
        OsUi.button(ctx, x + 2, y + 2, 52, 12, "Speichern", OsUi.inside(mx, my, x + 2, y + 2, 52, 12), os.accent());
        OsUi.button(ctx, x + 56, y + 2, 34, 12, "Neu", OsUi.inside(mx, my, x + 56, y + 2, 34, 12), os.accent());
        OsUi.button(ctx, x + 92, y + 2, 40, 12, fill ? "■ Füllen" : "✎ Stift", OsUi.inside(mx, my, x + 92, y + 2, 40, 12),
                os.accent());
        // Palette
        for (int i = 0; i < PALETTE.length; i++) {
            int px = x + 2 + (i % 2) * 10;
            int py = y + 18 + (i / 2) * 10;
            ctx.fill(px, py, px + 9, py + 9, PALETTE[i]);
            if (i == color) {
                OsUi.border(ctx, px - 1, py - 1, 11, 11, 0xFFE53935);
            }
        }
        // Leinwand
        cell = Math.max(2, Math.min((w - 28) / W, (h - 20) / H));
        ox = 26 + ((w - 28) - cell * W) / 2;
        oy = 17;
        for (int i = 0; i < pixels.length; i++) {
            int px = x + ox + (i % W) * cell;
            int py = y + oy + (i / W) * cell;
            ctx.fill(px, py, px + cell, py + cell, PALETTE[pixels[i]]);
        }
        OsUi.border(ctx, x + ox - 1, y + oy - 1, cell * W + 2, cell * H + 2, 0xFF5A6675);
        int hx = (mx - x - ox) / cell;
        int hy = (my - y - oy) / cell;
        if (mx >= x + ox && hx < W && my >= y + oy && hy < H) {
            OsUi.border(ctx, x + ox + hx * cell, y + oy + hy * cell, cell, cell, 0x80000000);
        }
    }

    private void paint(int x, int y, int button) {
        if (x < ox || y < oy) {
            return;
        }
        int cx = (x - ox) / cell;
        int cy = (y - oy) / cell;
        if (cx >= W || cy >= H) {
            return;
        }
        byte c = (byte) (button == 1 ? 0 : color);
        if (fill) {
            flood(cx, cy, pixels[cy * W + cx], c);
        } else {
            pixels[cy * W + cx] = c;
        }
    }

    private void flood(int sx, int sy, byte from, byte to) {
        if (from == to) {
            return;
        }
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
        q.add(new int[]{sx, sy});
        while (!q.isEmpty()) {
            int[] p = q.poll();
            if (p[0] < 0 || p[1] < 0 || p[0] >= W || p[1] >= H || pixels[p[1] * W + p[0]] != from) {
                continue;
            }
            pixels[p[1] * W + p[0]] = to;
            q.add(new int[]{p[0] + 1, p[1]});
            q.add(new int[]{p[0] - 1, p[1]});
            q.add(new int[]{p[0], p[1] + 1});
            q.add(new int[]{p[0], p[1] - 1});
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        if (y < 16) {
            if (x >= 2 && x < 54) {
                save();
            } else if (x >= 56 && x < 90) {
                java.util.Arrays.fill(pixels, (byte) 0);
            } else if (x >= 92 && x < 132) {
                fill = !fill;
            }
            return true;
        }
        if (x < 24) {
            int i = ((y - 18) / 10) * 2 + (x - 2) / 10;
            if (y >= 18 && i >= 0 && i < PALETTE.length) {
                color = i;
            }
            return true;
        }
        paint(x, y, button);
        return true;
    }

    @Override
    public void drag(int x, int y, int button) {
        if (!fill) {
            paint(x, y, button);
        }
    }

    private void save() {
        OsStorage s = os.storage();
        if (fileName == null) {
            if (s.files.size() >= OsStorage.MAX_FILES) {
                os.toast("Zu viele Dateien");
                return;
            }
            fileName = s.freeName("Bild", ".bild");
        }
        StringBuilder b = new StringBuilder();
        for (byte p : pixels) {
            b.append(Character.forDigit(p, 16));
        }
        s.files.put(fileName, b.toString());
        if (!os.checkSpace()) {
            return;
        }
        os.save();
        window.setTitle(fileName + " - Paint");
        os.toast("Gespeichert: " + fileName);
    }
}
