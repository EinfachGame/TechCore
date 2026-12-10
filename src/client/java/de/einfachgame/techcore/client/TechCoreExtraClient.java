package de.einfachgame.techcore.client;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.client.screen.AnchorScreen;
import de.einfachgame.techcore.client.screen.BatteryScreen;
import de.einfachgame.techcore.client.screen.DrillScreen;
import de.einfachgame.techcore.client.screen.LiftScreen;
import de.einfachgame.techcore.client.screen.MechanicalMachineScreen;
import de.einfachgame.techcore.client.screen.RecipeMachineScreen;
import de.einfachgame.techcore.client.screen.SolarScreen;
import de.einfachgame.techcore.client.screen.SorterScreen;
import de.einfachgame.techcore.client.screen.TerminalScreen;
import de.einfachgame.techcore.registry.ModExtras;
import de.einfachgame.techcore.registry.ModLifts;
import de.einfachgame.techcore.registry.ModMachines;
import de.einfachgame.techcore.registry.ModMechanics;
import de.einfachgame.techcore.registry.ModMovers;
import net.fabricmc.api.ClientModInitializer;
import de.einfachgame.techcore.client.screen.GuideScreen;
import de.einfachgame.techcore.client.os.TechOsScreen;
import de.einfachgame.techcore.client.screen.PhoneScreen;
import de.einfachgame.techcore.computer.PcPayloads;
import de.einfachgame.techcore.phone.PhonePayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import de.einfachgame.techcore.guide.GuideOpener;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import de.einfachgame.techcore.car.CarControls;
import de.einfachgame.techcore.client.render.CarRenderer;
import de.einfachgame.techcore.registry.ModCars;
import de.einfachgame.techcore.registry.ModRails;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;

/** Meldet die Oberflächen der Erweiterungen an (zweiter Client-Einstieg neben TechCoreClient). */
public class TechCoreExtraClient implements ClientModInitializer {

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addSkiLayer(net.minecraft.world.entity.EntityType<?> type,
                                    net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?, ?> renderer,
                                    net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback.RegistrationHelper helper,
                                    net.minecraft.client.renderer.entity.EntityRendererProvider.Context context) {
        if (type == net.minecraft.world.entity.EntityTypes.PLAYER) {
            helper.register(new de.einfachgame.techcore.client.winter.SkiLayer(
                    (net.minecraft.client.renderer.entity.RenderLayerParent) renderer));
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onInitializeClient() {
        de.einfachgame.techcore.client.sound.CarEngineSound.register();
        MenuScreens.register(ModExtras.SOLAR_MENU, SolarScreen::new);
        MenuScreens.register(ModExtras.BATTERY_MENU, BatteryScreen::new);
        MenuScreens.register(ModExtras.TERMINAL_MENU, TerminalScreen::new);
        MenuScreens.register(ModExtras.FURNACE_MENU, RecipeMachineScreen::new);
        MenuScreens.register(ModExtras.COMPRESSOR_MENU, RecipeMachineScreen::new);
        MenuScreens.register(ModExtras.SORTER_MENU, SorterScreen::new);
        MenuScreens.register(ModMechanics.CRUSHER_MENU, MechanicalMachineScreen::new);
        MenuScreens.register(ModMovers.ANCHOR_MENU, AnchorScreen::new);
        MenuScreens.register(ModLifts.LIFT_MENU, LiftScreen::new);
        MenuScreens.register(ModMachines.PRESS_MENU, MechanicalMachineScreen::new);
        MenuScreens.register(ModMachines.SAW_MENU, MechanicalMachineScreen::new);
        MenuScreens.register(ModMachines.MILL_MENU, MechanicalMachineScreen::new);
        MenuScreens.register(ModMachines.DRILL_MENU, DrillScreen::new);

        // Telefone: Bildschirm öffnen oder aktualisieren, Gesprächszeilen merken
        ClientPlayNetworking.registerGlobalReceiver(PhonePayloads.State.ID, (payload, context) -> {
            if (context.client().gui.screen() instanceof PhoneScreen screen
                    && screen.getState().pos().equals(payload.pos())) {
                screen.update(payload);
            } else {
                context.client().gui.setScreen(new PhoneScreen(payload));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(PhonePayloads.Line.ID,
                (payload, context) -> PhoneScreen.addLine(payload.text()));

        // PC: Bildschirm öffnen oder aktualisieren
        ClientPlayNetworking.registerGlobalReceiver(PcPayloads.State.ID, (payload, context) -> {
            if (context.client().gui.screen() instanceof TechOsScreen screen
                    && screen.getState().pos().equals(payload.pos())) {
                screen.update(payload);
            } else if (payload.pos().equals(PcPayloads.PHONE_POS)) {
                de.einfachgame.techcore.client.os.PhoneOsScreen.show(payload);
            } else {
                context.client().gui.setScreen(new TechOsScreen(payload));
            }
        });
        // TechNet-Antworten an den offenen PC bzw. das Handy
        ClientPlayNetworking.registerGlobalReceiver(PcPayloads.WebPage.ID, (payload, context) -> {
            if (context.client().gui.screen() instanceof TechOsScreen screen) {
                screen.webResponse(payload);
            }
        });
        // Öl, Tankstelle, Sportwagen
        MenuScreens.register(de.einfachgame.techcore.registry.ModOil.REFINERY_MENU,
                de.einfachgame.techcore.client.screen.RefineryScreen::new);
        MenuScreens.register(de.einfachgame.techcore.registry.ModOil.GAS_PUMP_MENU,
                de.einfachgame.techcore.client.screen.GasPumpScreen::new);
        EntityRendererRegistry.register(de.einfachgame.techcore.registry.ModOil.SPORTS_CAR_TYPE,
                ctx -> (net.minecraft.client.renderer.entity.EntityRenderer) new CarRenderer(ctx));

        MenuScreens.register(de.einfachgame.techcore.registry.ModReactor.REACTOR_MENU,
                de.einfachgame.techcore.client.screen.ReactorScreen::new);

        // Zahlenschloss (Codekisten, Codetüren, Atombombe)
        ClientPlayNetworking.registerGlobalReceiver(de.einfachgame.techcore.security.KeypadPayloads.Open.ID,
                (payload, context) -> {
                    var current = context.client().gui.screen();
                    if ("#close".equals(payload.message())) {
                        if (current instanceof de.einfachgame.techcore.client.security.KeypadScreen) {
                            context.client().gui.setScreen(null);
                        }
                    } else if (current instanceof de.einfachgame.techcore.client.security.KeypadScreen k
                            && k.shows(payload)) {
                        k.update(payload);
                    } else {
                        context.client().gui.setScreen(new de.einfachgame.techcore.client.security.KeypadScreen(payload));
                    }
                });
        // Elektronik-Werkbank
        ClientPlayNetworking.registerGlobalReceiver(de.einfachgame.techcore.electronics.BenchPayloads.Open.ID,
                (payload, context) -> context.client().gui.setScreen(
                        new de.einfachgame.techcore.client.bench.BenchScreen(payload.pos())));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) -> de.einfachgame.techcore.client.os.PhoneOsScreen.forget());

        // Transportwagen: wie eine Kistenlore zeichnen
        EntityRendererRegistry.<AbstractMinecart>register(ModRails.CART_TYPE,
                ctx -> new net.minecraft.client.renderer.entity.MinecartRenderer(ctx, net.minecraft.client.model.geom.ModelLayers.CHEST_MINECART));

        // Elektroauto: zeichnen und Tasten lesen (W/S/A/D, Leertaste = Handbremse)
        EntityRendererRegistry.register(ModCars.CAR_TYPE, CarRenderer::new);
        CarControls.setInput(() -> {
            net.minecraft.client.Minecraft client = net.minecraft.client.Minecraft.getInstance();
            if (client.player == null) {
                return 0;
            }
            net.minecraft.world.entity.player.Input in = client.player.input.keyPresses;
            return (in.forward() ? CarControls.FORWARD : 0) | (in.backward() ? CarControls.BACK : 0)
                    | (in.left() ? CarControls.LEFT : 0) | (in.right() ? CarControls.RIGHT : 0)
                    | (in.jump() ? CarControls.BRAKE : 0);
        });

        // Hängende Kabel zeichnen
        CableRenderer.register();

        // Seilbahnen: Steuerung, Kabinen und Seile
        MenuScreens.register(de.einfachgame.techcore.registry.ModRopeways.STATION_MENU,
                de.einfachgame.techcore.client.screen.RopewayScreen::new);
        EntityRendererRegistry.register(de.einfachgame.techcore.registry.ModRopeways.CABIN_TYPE,
                de.einfachgame.techcore.client.ropeway.CabinRenderer::new);
        de.einfachgame.techcore.client.ropeway.RopewayRenderer.register();

        // Züge: Loks und Wagen wie Loren zeichnen (mit Aufbau aus dem Hilfsblock train_part)
        for (net.minecraft.world.entity.EntityType<? extends AbstractMinecart> t : java.util.List.of(
                de.einfachgame.techcore.registry.ModTrains.LOCO_STEAM, de.einfachgame.techcore.registry.ModTrains.LOCO_DIESEL,
                de.einfachgame.techcore.registry.ModTrains.LOCO_ELECTRIC, de.einfachgame.techcore.registry.ModTrains.LOCO_SHUNTER,
                de.einfachgame.techcore.registry.ModTrains.PASSENGER_WAGON, de.einfachgame.techcore.registry.ModTrains.TANK_WAGON)) {
            EntityRendererRegistry.<AbstractMinecart>register((net.minecraft.world.entity.EntityType<AbstractMinecart>) t,
                    ctx -> new net.minecraft.client.renderer.entity.MinecartRenderer(ctx,
                            net.minecraft.client.model.geom.ModelLayers.MINECART));
        }

        // Wintersport: Ski-Physik und Ski/Snowboard unter den Füßen zeichnen
        de.einfachgame.techcore.client.winter.SkiPhysics.register();
        net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback.EVENT.register(
                TechCoreExtraClient::addSkiLayer);

        // Handbuch: Das Item und die ?-Knöpfe öffnen diesen Bildschirm.
        GuideOpener.setOpener(entry -> net.minecraft.client.Minecraft.getInstance().gui.setScreen(new GuideScreen(entry)));

        // Durchsichtige Teile (Gitter, Fenster, Tankglas): Ab Minecraft 26 erkennt das Spiel das selbst an den Texturen.

        // Hilfetexte: Zu jedem TechCore-Gegenstand mit einem Eintrag "tooltip.techcore.<name>" in den Sprachdateien
        // erscheint eine graue Zeile in der Beschreibung.
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            net.minecraft.resources.Identifier id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (TechCore.MOD_ID.equals(id.getNamespace())) {
                String key = "tooltip.techcore." + id.getPath();
                if (net.minecraft.locale.Language.getInstance().has(key)) {
                    lines.add(net.minecraft.network.chat.Component.translatable(key).withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            }
        });
    }
}
