package de.einfachgame.techcore.client.os.apps;

import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;

/** Wetter am PC: Regen/Gewitter, Temperatur des Bioms, Uhrzeit, Tag/Nacht, Mondphase. */
public class WeatherApp extends OsApp {

    static final String[] MOON = {"Vollmond", "abnehmender Dreiviertelmond", "abnehmender Halbmond",
            "abnehmende Sichel", "Neumond", "zunehmende Sichel", "zunehmender Halbmond", "zunehmender Dreiviertelmond"};

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ClientLevel world = Minecraft.getInstance().level;
        if (world == null) {
            return;
        }
        BlockPos pos = os.state().pos();
        long time = world.getOverworldClockTime();
        long t = time % 24000;
        boolean day = t < 12300 || t > 23850;
        boolean thunder = world.isThundering();
        boolean rain = world.isRaining();
        int top = day ? 0xFF4FC3F7 : 0xFF0D1B3E;
        int bottom = day ? 0xFFB3E5FC : 0xFF283A6B;
        if (rain) {
            top = day ? 0xFF607D8B : 0xFF1C262B;
            bottom = day ? 0xFF90A4AE : 0xFF37474F;
        }
        ctx.fillGradient(x, y, x + w, y + h, top, bottom);
        // Symbol
        int sx = x + 14;
        int sy = y + 14;
        if (!rain) {
            ctx.fill(sx, sy, sx + 26, sy + 26, day ? 0xFFFFEB3B : 0xFFECEFF1);
        } else {
            ctx.fill(sx, sy + 6, sx + 30, sy + 20, 0xFFCFD8DC);
            ctx.fill(sx + 6, sy, sx + 22, sy + 8, 0xFFCFD8DC);
            int drop = (int) (System.currentTimeMillis() / 120 % 6);
            for (int i = 0; i < 4; i++) {
                ctx.fill(sx + 3 + i * 7, sy + 22 + drop, sx + 4 + i * 7, sy + 26 + drop, 0xFF4FC3F7);
            }
            if (thunder) {
                ctx.fill(sx + 14, sy + 20, sx + 17, sy + 30, 0xFFFFEB3B);
            }
        }
        float temp = world.getBiome(pos).value().getBaseTemperature();
        int celsius = Math.round(temp * 25 - 5 + (day ? 3 : -3) + (rain ? -4 : 0));
        String state = thunder ? "Gewitter" : rain ? (temp < 0.15f ? "Schnee" : "Regen") : day ? "Sonnig" : "Klare Nacht";
        OsUi.text(ctx, celsius + " °C", x + 52, y + 14, 0xFFFFFFFF);
        OsUi.text(ctx, state, x + 52, y + 26, 0xFFFFFFFF);
        String biome = world.getBiome(pos).unwrapKey().map(k -> k.identifier().getPath().replace('_', ' ')).orElse("?");
        OsUi.text(ctx, "Biom: " + biome, x + 8, y + 50, 0xFFFFFFFF);
        OsUi.text(ctx, "Uhrzeit: " + os.clock() + (day ? "  (Tag)" : "  (Nacht)"), x + 8, y + 62, 0xFFFFFFFF);
        OsUi.text(ctx, "Mond: " + MOON[(int) ((time / 24000) % 8)], x + 8, y + 74, 0xFFFFFFFF);
        long untilChange = day ? (12300 - t + 24000) % 24000 : (23850 - t + 24000) % 24000;
        OsUi.text(ctx, (day ? "Nacht in " : "Morgen in ") + untilChange / 20 / 60 + " min " + untilChange / 20 % 60 + " s",
                x + 8, y + 86, 0xFFE0F7FA);
        OsUi.text(ctx, "Tag " + (time / 24000 + 1), x + 8, y + 98, 0xFFE0F7FA);
    }
}
