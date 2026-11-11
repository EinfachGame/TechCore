package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.screen.ControlPanelScreenHandler;
import de.einfachgame.techcore.screen.CrusherScreenHandler;
import de.einfachgame.techcore.screen.GeneratorScreenHandler;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public final class ModScreenHandlers {

    private ModScreenHandlers() {
    }

    public static final MenuType<GeneratorScreenHandler> GENERATOR = Registry.register(
            BuiltInRegistries.MENU,
            Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "generator"),
            new MenuType<>(GeneratorScreenHandler::new, FeatureFlags.VANILLA_SET));

    public static final MenuType<CrusherScreenHandler> CRUSHER = Registry.register(
            BuiltInRegistries.MENU,
            Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "crusher"),
            new MenuType<>(CrusherScreenHandler::new, FeatureFlags.VANILLA_SET));

    public static final MenuType<ControlPanelScreenHandler> CONTROL_PANEL = Registry.register(
            BuiltInRegistries.MENU,
            Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "control_panel"),
            new MenuType<>(ControlPanelScreenHandler::new, FeatureFlags.VANILLA_SET));

    public static void init() {
    }
}
