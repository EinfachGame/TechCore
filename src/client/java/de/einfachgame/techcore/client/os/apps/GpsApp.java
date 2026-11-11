package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;

/** GPS: deine Position, Blickrichtung, Höhe, Biom, und wie weit du vom PC weg bist. Mit Kompass. */
public class GpsApp extends OsApp {

    private static final String[] DIRS = {"Süden", "Südwesten", "Westen", "Nordwesten", "Norden", "Nordosten", "Osten",
            "Südosten"};

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        ctx.fill(x, y, x + w, y + h, 0xFF0F2A26);
        if (p == null || mc.level == null) {
            return;
        }
        BlockPos pos = p.blockPosition();
        float yaw = p.getYRot();
        int dir = Math.floorMod(Math.round(yaw / 45f), 8);
        int ly = y + 6;
        OsUi.text(ctx, "X " + pos.getX() + "   Y " + pos.getY() + "   Z " + pos.getZ(), x + 6, ly, 0xFF80CBC4);
        ly += 13;
        OsUi.text(ctx, "Richtung: " + DIRS[dir], x + 6, ly, 0xFFFFFFFF);
        ly += 11;
        String dim = mc.level.dimension().identifier().getPath().replace('_', ' ');
        OsUi.text(ctx, "Welt: " + dim, x + 6, ly, 0xFFFFFFFF);
        ly += 11;
        String biome = mc.level.getBiome(pos).unwrapKey().map(k -> k.identifier().getPath().replace('_', ' ')).orElse("?");
        OsUi.text(ctx, OsUi.font().plainSubstrByWidth("Biom: " + biome, w - 70), x + 6, ly, 0xFFFFFFFF);
        ly += 11;
        BlockPos pc = os.state().pos();
        int dist = (int) Math.sqrt(pc.distSqr(pos));
        OsUi.text(ctx, "Zum PC: " + dist + " Blöcke", x + 6, ly, 0xFFFFFFFF);
        ly += 11;
        int tower = os.state().towerDistance();
        OsUi.text(ctx, "Funkmast: " + (tower >= 0 ? tower + " Blöcke vom PC" : "keiner"), x + 6, ly, 0xFFFFFFFF);
        // Kompass
        int r = 24;
        int cx = x + w - r - 10;
        int cy = y + r + 10;
        for (int a = 0; a < 64; a++) {
            double ang = a * Math.PI * 2 / 64;
            int ox = (int) Math.round(Math.cos(ang) * r);
            int oy = (int) Math.round(Math.sin(ang) * r);
            ctx.fill(cx + ox, cy + oy, cx + ox + 1, cy + oy + 1, 0xFF80CBC4);
        }
        // Norden liegt bei Blickrichtung yaw=180; Nadel zeigt nach Norden relativ zur Blickrichtung
        double north = Math.toRadians(180 - yaw) - Math.PI / 2;
        for (int i = 0; i < r - 3; i++) {
            int nx = (int) Math.round(Math.cos(north) * i);
            int ny = (int) Math.round(Math.sin(north) * i);
            ctx.fill(cx + nx, cy + ny, cx + nx + 2, cy + ny + 2, 0xFFE53935);
            ctx.fill(cx - nx, cy - ny, cx - nx + 2, cy - ny + 2, 0xFFECEFF1);
        }
        OsUi.centered(ctx, "N", cx + (int) Math.round(Math.cos(north) * (r + 7)) + 1,
                cy + (int) Math.round(Math.sin(north) * (r + 7)) - 3, 0xFFE53935);
    }
}
