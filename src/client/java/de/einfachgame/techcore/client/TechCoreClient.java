package de.einfachgame.techcore.client;

import de.einfachgame.techcore.client.screen.ControlPanelScreen;
import de.einfachgame.techcore.client.screen.CrusherScreen;
import de.einfachgame.techcore.client.screen.GeneratorScreen;
import de.einfachgame.techcore.registry.ModScreenHandlers;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;

public class TechCoreClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        MenuScreens.register(ModScreenHandlers.GENERATOR, GeneratorScreen::new);
        MenuScreens.register(ModScreenHandlers.CRUSHER, CrusherScreen::new);
        MenuScreens.register(ModScreenHandlers.CONTROL_PANEL, ControlPanelScreen::new);
    }
}
