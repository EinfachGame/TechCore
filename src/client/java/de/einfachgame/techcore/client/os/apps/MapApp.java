package de.einfachgame.techcore.client.os.apps;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import de.einfachgame.techcore.client.os.WebRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

/**
 * Karte: Draufsicht der Gegend um dich herum (wie eine Minecraft-Karte, mit Höhen-Schattierung), andere Spieler als
 * Punkte und eigene Markierungen mit Entfernung. Zoom mit + / - oder dem Mausrad.
 */
public class MapApp extends OsApp {

    private static final int[] RADIUS = {24, 48, 96, 160};
    private static final int RES = 72;
    private final int[] pixels = new int[RES * RES];
    private int zoom = 1;
    private int timer;
    private int centerX;
    private int centerZ;
    private boolean ready;

    @Override
    protected void onOpen() {
        refresh();
    }

    @Override
    public void tick() {
        if (++timer >= 20) {
            timer = 0;
            refresh();
        }
    }

    private void refresh() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Player p = mc.player;
        if (level == null || p == null) {
            return;
        }
        centerX = p.getBlockX();
        centerZ = p.getBlockZ();
        int r = RADIUS[zoom];
        double step = r * 2.0 / RES;
        int[] prevHeight = new int[RES];
        for (int j = 0; j < RES; j++) {
            for (int i = 0; i < RES; i++) {
                int x = (int) Math.floor(centerX - r + (i + 0.5) * step);
                int z = (int) Math.floor(centerZ - r + (j + 0.5) * step);
                if (!level.hasChunk(x >> 4, z >> 4)) {
                    pixels[j * RES + i] = 0xFF1A1E24;
                    prevHeight[i] = Integer.MIN_VALUE;
                    continue;
                }
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                BlockPos pos = new BlockPos(x, y, z);
                MapColor mc2 = level.getBlockState(pos).getMapColor(level, pos);
                MapColor.Brightness b = MapColor.Brightness.NORMAL;
                if (prevHeight[i] != Integer.MIN_VALUE && j > 0) {
                    if (y > prevHeight[i]) {
                        b = MapColor.Brightness.HIGH;
                    } else if (y < prevHeight[i]) {
                        b = MapColor.Brightness.LOW;
                    }
                }
                prevHeight[i] = y;
                int c = mc2 == MapColor.NONE ? 0xFF2A2F36 : mc2.calculateARGBColor(b);
                pixels[j * RES + i] = 0xFF000000 | (c & 0xFFFFFF);
            }
        }
        ready = true;
    }

    private JsonArray marks() {
        return WebRenderer.safeArray(os.storage().data, "mapMarks");
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + h, 0xFF101418);
        int size = Math.min(w - 8, h - 44);
        int ox = x + (w - size) / 2;
        int oy = y + 4;
        if (ready) {
            // Pixel zu Rechtecken zusammenfassen (Zeile für Zeile)
            for (int j = 0; j < RES; j++) {
                int y0 = oy + j * size / RES;
                int y1 = oy + (j + 1) * size / RES;
                int i = 0;
                while (i < RES) {
                    int c = pixels[j * RES + i];
                    int k = i + 1;
                    while (k < RES && pixels[j * RES + k] == c) {
                        k++;
                    }
                    ctx.fill(ox + i * size / RES, y0, ox + k * size / RES, y1, c);
                    i = k;
                }
            }
        }
        OsUi.border(ctx, ox - 1, oy - 1, size + 2, size + 2, 0xFF8C6E3C);
        int r = RADIUS[zoom];
        Minecraft mc = Minecraft.getInstance();
        // Markierungen
        for (JsonElement e : marks()) {
            JsonObject m = e.getAsJsonObject();
            int px = ox + (int) ((m.get("x").getAsInt() - centerX + r) * size / (2.0 * r));
            int py = oy + (int) ((m.get("z").getAsInt() - centerZ + r) * size / (2.0 * r));
            px = Math.max(ox, Math.min(ox + size - 3, px));
            py = Math.max(oy, Math.min(oy + size - 3, py));
            ctx.fill(px - 2, py - 2, px + 3, py + 3, 0xFF000000);
            ctx.fill(px - 1, py - 1, px + 2, py + 2, 0xFFF1C40F);
        }
        // andere Spieler
        if (mc.level != null) {
            for (AbstractClientPlayer p : mc.level.players()) {
                if (p == mc.player) {
                    continue;
                }
                int px = ox + (int) ((p.getX() - centerX + r) * size / (2.0 * r));
                int py = oy + (int) ((p.getZ() - centerZ + r) * size / (2.0 * r));
                if (px >= ox && py >= oy && px < ox + size && py < oy + size) {
                    ctx.fill(px - 2, py - 2, px + 2, py + 2, 0xFF1E88E5);
                    OsUi.text(ctx, p.getName().getString(), px + 3, py - 4, 0xFFFFFFFF);
                }
            }
        }
        // ich: Pfeil in Blickrichtung
        if (mc.player != null) {
            int cx = ox + size / 2;
            int cy = oy + size / 2;
            double a = Math.toRadians(mc.player.getYRot());
            for (int t = 0; t < 6; t++) {
                int px = cx + (int) Math.round(-Math.sin(a) * t);
                int py = cy + (int) Math.round(Math.cos(a) * t);
                ctx.fill(px - 1, py - 1, px + 1, py + 1, 0xFFFFFFFF);
            }
            ctx.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xFFE74C3C);
        }
        int by = oy + size + 4;
        OsUi.text(ctx, "X " + centerX + "  Z " + centerZ, x + 6, by, 0xFFE8EEF6);
        String zl = "Umkreis " + r;
        OsUi.text(ctx, zl, x + w - 6 - OsUi.font().width(zl), by, 0xFF8C99A8);
        int bw = (w - 16) / 3;
        String[] labels = {"−", "+", "◆ Markieren"};
        for (int i = 0; i < 3; i++) {
            int bx = x + 6 + i * (bw + 2);
            OsUi.button(ctx, bx, by + 12, bw, 14, labels[i], OsUi.inside(mx, my, bx, by + 12, bw, 14), 0xFF16A085);
        }
        // nächste Markierung
        JsonObject near = null;
        double best = Double.MAX_VALUE;
        for (JsonElement e : marks()) {
            JsonObject m = e.getAsJsonObject();
            double d = Math.hypot(m.get("x").getAsInt() - centerX, m.get("z").getAsInt() - centerZ);
            if (d < best) {
                best = d;
                near = m;
            }
        }
        if (near != null && by + 30 < y + h) {
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(near.get("n").getAsString() + ": " + (int) best + " m",
                    w - 12), x + 6, by + 30, 0xFFF1C40F);
        }
    }

    @Override
    public boolean click(int x, int y, int button, boolean doubled) {
        int w = window.contentWidth();
        int h = window.contentHeight();
        int size = Math.min(w - 8, h - 44);
        int by = 4 + size + 4 + 12;
        int bw = (w - 16) / 3;
        if (y >= by && y < by + 14) {
            int i = (x - 6) / (bw + 2);
            if (i == 0) {
                zoom = Math.max(0, zoom - 1);
            } else if (i == 1) {
                zoom = Math.min(RADIUS.length - 1, zoom + 1);
            } else if (i == 2) {
                JsonArray marks = marks();
                // Klick auf vorhandene nahe Markierung = löschen
                JsonArray next = new JsonArray();
                boolean removed = false;
                for (JsonElement e : marks) {
                    JsonObject m = e.getAsJsonObject();
                    if (!removed && Math.hypot(m.get("x").getAsInt() - centerX, m.get("z").getAsInt() - centerZ) < 4) {
                        removed = true;
                    } else {
                        next.add(m);
                    }
                }
                if (!removed && next.size() < 12) {
                    JsonObject m = new JsonObject();
                    m.addProperty("x", centerX);
                    m.addProperty("z", centerZ);
                    m.addProperty("n", "Punkt " + (next.size() + 1));
                    next.add(m);
                }
                os.storage().data.add("mapMarks", next);
                os.save();
                os.toast(removed ? "Markierung gelöscht" : "Markierung gesetzt");
            }
            os.clickSound();
            refresh();
        }
        return true;
    }

    @Override
    public boolean scroll(int amount) {
        zoom = Math.max(0, Math.min(RADIUS.length - 1, zoom + (amount > 0 ? 1 : -1)));
        refresh();
        return true;
    }
}
