package de.einfachgame.techcore.client.os.apps;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.einfachgame.techcore.client.os.OsApp;
import de.einfachgame.techcore.client.os.OsUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Erzkurse: Was der Bankautomat für welches Erz, welchen Barren oder Edelstein zahlt. */
public class RatesApp extends OsApp {

    private static final int ROW = 18;
    private int scroll;

    @Override
    public void render(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int mx, int my) {
        ctx.fill(x, y, x + w, y + 16, 0xFFB7950B);
        OsUi.text(ctx, "Erzkurse (Groschen je Stück)", x + 5, y + 4, 0xFFFFFFFF);
        JsonObject e = os.economy();
        JsonArray rates = e.has("rates") ? e.getAsJsonArray("rates") : new JsonArray();
        int cols = w >= 200 ? 2 : 1;
        int cw = w / cols;
        int visible = Math.max(1, (h - 18) / ROW) * cols;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, rates.size() - visible)));
        int i = 0;
        for (int k = scroll; k < Math.min(rates.size(), scroll + visible); k++) {
            JsonArray r = rates.get(k).getAsJsonArray();
            String id = r.get(0).getAsString();
            int col = i % cols;
            int row = i / cols;
            int rx = x + col * cw;
            int ry = y + 18 + row * ROW;
            var item = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(id));
            ctx.item(new ItemStack(item), rx + 2, ry);
            String name = new ItemStack(item).getHoverName().getString();
            OsUi.text(ctx, OsUi.font().plainSubstrByWidth(name, cw - 52), rx + 21, ry + 5, OsUi.DARK_TEXT);
            String v = r.get(1).getAsInt() + " G";
            OsUi.text(ctx, v, rx + cw - 6 - OsUi.font().width(v), ry + 5, 0xFF1E8449);
            i++;
        }
    }

    @Override
    public boolean scroll(int amount) {
        scroll = Math.max(0, scroll + amount * 2);
        return true;
    }

}
