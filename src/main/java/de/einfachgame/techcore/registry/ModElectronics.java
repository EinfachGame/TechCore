package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.computer.PcPayloads;
import de.einfachgame.techcore.electronics.BenchLogic;
import de.einfachgame.techcore.electronics.BenchPayloads;
import de.einfachgame.techcore.electronics.ElectronicsBenchBlock;
import de.einfachgame.techcore.web.WebServerBlock;
import de.einfachgame.techcore.web.WebServerBlockEntity;
import de.einfachgame.techcore.web.WebStore;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Elektronik: Bauteile, Elektronik-Werkbank (eigene Handys und Tablets) und Webserver (TechNet). */
public final class ModElectronics {

    private ModElectronics() {
    }

    private static Item part(String name) {
        return ModIndustry.registerItem(name, Item::new, new Item.Properties());
    }

    public static final Item PCB = part("pcb");
    public static final Item CPU = part("cpu");
    public static final Item MEMORY_CHIP = part("memory_chip");
    public static final Item BATTERY_CELL = part("battery_cell");
    public static final Item ANTENNA_MODULE = part("antenna_module");
    public static final Item DISPLAY_PANEL = part("display_panel");
    public static final Item SPEAKER = part("speaker");
    public static final Item LED = part("led");
    public static final Item PHONE_CASE = part("phone_case");

    public static final Block ELECTRONICS_BENCH = ModPipes.registerBlock("electronics_bench", ElectronicsBenchBlock::new,
            BlockBehaviour.Properties.of().strength(2.5f).sound(SoundType.METAL).noOcclusion());
    public static final Block WEB_SERVER = ModPipes.registerBlock("web_server", WebServerBlock::new,
            BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL).requiresCorrectToolForDrops());

    public static final BlockEntityType<WebServerBlockEntity> WEB_SERVER_ENTITY = ModSteam.be("web_server",
            FabricBlockEntityTypeBuilder.create(WebServerBlockEntity::new, WEB_SERVER).build());

    public static void init() {
        WebStore.init();
        PayloadTypeRegistry.clientboundPlay().register(PcPayloads.WebPage.ID, PcPayloads.WebPage.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(BenchPayloads.Open.ID, BenchPayloads.Open.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(BenchPayloads.Build.ID, BenchPayloads.Build.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(BenchPayloads.Build.ID,
                (payload, context) -> {
                    try {
                        BenchLogic.build(context.player(), payload);
                    } catch (RuntimeException e) {
                        // Ein Fehler bei einer Eingabe darf weder den Server noch den Spieler rauswerfen
                        de.einfachgame.techcore.TechCore.LOGGER.error("Fehler bei einer Eingabe (abgefangen)", e);
                    }
                });
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    entries.accept(ELECTRONICS_BENCH);
                    entries.accept(WEB_SERVER);
                    for (Item i : new Item[]{PCB, CPU, MEMORY_CHIP, BATTERY_CELL, ANTENNA_MODULE, DISPLAY_PANEL, SPEAKER,
                            LED, PHONE_CASE}) {
                        entries.accept(i);
                    }
                });
    }
}
