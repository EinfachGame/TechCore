package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.item.GuideBookItem;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/** Das Handbuch-Item (Info-Menü mit Anleitungen zu allen Blöcken). */
public final class ModGuide {

    private ModGuide() {
    }

    public static final Item GUIDE_BOOK = register("guide_book");

    private static Item register(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(TechCore.MOD_ID, name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        return Registry.register(BuiltInRegistries.ITEM, key,
                new GuideBookItem(new Item.Properties().setId(key).stacksTo(1)));
    }

    /** Wird beim Start aufgerufen: registriert das Item und trägt es in den TechCore-Tab ein. */
    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> entries.accept(GUIDE_BOOK));
    }
}
