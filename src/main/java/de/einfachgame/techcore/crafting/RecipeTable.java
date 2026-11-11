package de.einfachgame.techcore.crafting;

import de.einfachgame.techcore.TechCore;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Eine Rezepttabelle für die mechanischen Maschinen (Presse, Säge, Mühle). Die Gegenstände werden über ihren
 * Vanilla-Namen eingetragen (zum Beispiel "clay_ball"). Kennt das Spiel einen Namen nicht (etwa weil eine
 * Minecraft-Version ihn nicht hat), wird nur dieses eine Rezept übersprungen und im Protokoll vermerkt.
 * So kann ein falsch geschriebener Name nie das ganze Spiel zum Absturz bringen.
 *
 * <p>Regel für alle Tabellen: Es entsteht nie mehr, als beim Craften oder Abbauen herauskommt. Wo ein Rezept
 * die Umkehrung eines anderen ist, ist das Verhältnis genau gleich (4 Sand zu 1 Sandstein und zurück).
 */
public final class RecipeTable implements RecipeBook {

    private final String name;
    private final Map<Item, MachineRecipe> recipes = new LinkedHashMap<>();

    public RecipeTable(String name) {
        this.name = name;
    }

    /** Trägt ein Rezept ein: "inputCount" mal "input" ergibt "outputCount" mal "output". Gibt die Tabelle zurück. */
    public RecipeTable add(String input, int inputCount, String output, int outputCount) {
        Item in = lookup(input);
        Item out = lookup(output);
        if (in == null || out == null || inputCount < 1 || outputCount < 1) {
            TechCore.LOGGER.warn("TechCore ({}): Rezept {} -> {} wurde übersprungen (unbekannter Gegenstand).",
                    name, input, output);
            return this;
        }
        recipes.put(in, new MachineRecipe(inputCount, out, outputCount));
        return this;
    }

    private static Item lookup(String path) {
        Identifier id = path.contains(":") ? Identifier.tryParse(path) : Identifier.fromNamespaceAndPath("minecraft", path);
        if (id == null) {
            return null;
        }
        return BuiltInRegistries.ITEM.containsKey(id) ? BuiltInRegistries.ITEM.getValue(id) : null;
    }

    @Override
    public MachineRecipe find(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        return recipes.get(stack.getItem());
    }

    /** Anzahl der gültigen Rezepte (für das Protokoll). */
    public int size() {
        return recipes.size();
    }
}
