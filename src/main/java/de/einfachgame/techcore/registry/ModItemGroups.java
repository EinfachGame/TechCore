package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModItemGroups {

    private ModItemGroups() {
    }

    public static final CreativeModeTab MAIN = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main"),
            FabricCreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.techcore.main"))
                    .icon(() -> new ItemStack(ModBlocks.GENERATOR))
                    .build());

    public static void init() {
        // Die ersten Einträge; alle weiteren fügen die anderen Register-Klassen selbst hinzu.
        CreativeModeTabEvents.modifyOutputEvent(
                net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.CREATIVE_MODE_TAB,
                        Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    entries.prepend(ModBlocks.CONTROL_PANEL);
                    entries.prepend(ModBlocks.CRUSHER);
                    entries.prepend(ModBlocks.CABLE);
                    entries.prepend(ModBlocks.GENERATOR);
                });
    }
}
