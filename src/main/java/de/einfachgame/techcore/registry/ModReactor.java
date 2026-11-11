package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.reactor.ReactorControllerBlock;
import de.einfachgame.techcore.reactor.ReactorControllerBlockEntity;
import de.einfachgame.techcore.reactor.ReactorMenu;
import de.einfachgame.techcore.reactor.ReactorPartBlock;
import de.einfachgame.techcore.reactor.ReactorPortBlock;
import de.einfachgame.techcore.reactor.ReactorPortBlockEntity;
import de.einfachgame.techcore.reactor.ReactorTerminalBlock;
import de.einfachgame.techcore.reactor.ReactorTurbineBlock;
import de.einfachgame.techcore.reactor.ReactorTurbineBlockEntity;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** Kernreaktor (fiktive Spielmechanik) und Reaktorkristall (0.18). */
public final class ModReactor {

    private ModReactor() {
    }

    private static BlockBehaviour.Properties metal(float resistance) {
        return BlockBehaviour.Properties.of().strength(4.0f, resistance).sound(SoundType.METAL)
                .requiresCorrectToolForDrops();
    }

    private static Block part(String name, ReactorPartBlock.Role role, BlockBehaviour.Properties p) {
        return ModPipes.registerBlock(name, s -> new ReactorPartBlock(role, s), p);
    }

    private static SoundEvent sound(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(TechCore.MOD_ID, name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static final SoundEvent ALARM_SOUND = sound("reactor_alarm");
    public static final SoundEvent TURBINE_SOUND = sound("reactor_turbine");

    public static final Item REACTOR_CRYSTAL = ModIndustry.registerItem("reactor_crystal", Item::new,
            new Item.Properties());
    public static final Item FUEL_CELL = ModIndustry.registerItem("reactor_fuel_cell", Item::new,
            new Item.Properties().durability(100));

    public static final Block CRYSTAL_ORE = ModPipes.registerBlock("reactor_crystal_ore", Block::new,
            BlockBehaviour.Properties.of().strength(6.0f, 9f).sound(SoundType.DEEPSLATE).lightLevel(s -> 5)
                    .requiresCorrectToolForDrops());

    public static final Block CASING = part("reactor_casing", ReactorPartBlock.Role.CASING, metal(30f));
    public static final Block REINFORCED = part("reactor_reinforced", ReactorPartBlock.Role.REINFORCED, metal(1200f));
    public static final Block CORE = part("reactor_core", ReactorPartBlock.Role.CORE, metal(30f).lightLevel(s -> 9));
    public static final Block ROD = part("reactor_control_rod", ReactorPartBlock.Role.ROD, metal(30f).noOcclusion());
    public static final Block TUBE = part("reactor_coolant_tube", ReactorPartBlock.Role.TUBE, metal(30f).noOcclusion());
    public static final Block EXCHANGER = part("reactor_heat_exchanger", ReactorPartBlock.Role.EXCHANGER, metal(30f));
    public static final Block EMERGENCY = part("reactor_emergency_stop", ReactorPartBlock.Role.EMERGENCY, metal(30f));
    public static final Block DEBRIS = part("reactor_debris", ReactorPartBlock.Role.DEBRIS,
            BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.BASALT).lightLevel(s -> 7)
                    .requiresCorrectToolForDrops());

    public static final Block CONTROLLER = ModPipes.registerBlock("reactor_controller", ReactorControllerBlock::new,
            metal(30f));
    public static final Block INLET = ModPipes.registerBlock("reactor_inlet", s -> new ReactorPortBlock(true, s),
            metal(30f));
    public static final Block OUTLET = ModPipes.registerBlock("reactor_outlet", s -> new ReactorPortBlock(false, s),
            metal(30f));
    public static final Block TURBINE = ModPipes.registerBlock("reactor_turbine", ReactorTurbineBlock::new,
            metal(30f));
    public static final Block TERMINAL = ModPipes.registerBlock("reactor_terminal", ReactorTerminalBlock::new,
            metal(30f));

    public static final BlockEntityType<ReactorControllerBlockEntity> CONTROLLER_ENTITY = ModSteam.be(
            "reactor_controller", FabricBlockEntityTypeBuilder.create(ReactorControllerBlockEntity::new, CONTROLLER)
                    .build());
    public static final BlockEntityType<ReactorPortBlockEntity> PORT_ENTITY = ModSteam.be("reactor_port",
            FabricBlockEntityTypeBuilder.create(ReactorPortBlockEntity::new, INLET, OUTLET).build());
    public static final BlockEntityType<ReactorTurbineBlockEntity> TURBINE_ENTITY = ModSteam.be("reactor_turbine",
            FabricBlockEntityTypeBuilder.create(ReactorTurbineBlockEntity::new, TURBINE).build());

    public static final MenuType<ReactorMenu> REACTOR_MENU = Registry.register(BuiltInRegistries.MENU,
            Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "reactor"),
            new MenuType<ReactorMenu>(ReactorMenu::new, FeatureFlags.VANILLA_SET));

    public static final ResourceKey<PlacedFeature> CRYSTAL_FEATURE = ResourceKey.create(Registries.PLACED_FEATURE,
            Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "reactor_crystal_ore"));

    public static void init() {
        // Sehr selten, tief unten (Tiefenschiefer, unter Y -40), nur in der Oberwelt
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_ORES,
                CRYSTAL_FEATURE);
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    for (Block b : new Block[]{CRYSTAL_ORE, CONTROLLER, CASING, REINFORCED, CORE, ROD, TUBE, EXCHANGER,
                            INLET, OUTLET, EMERGENCY, TURBINE, TERMINAL}) {
                        entries.accept(b);
                    }
                    entries.accept(REACTOR_CRYSTAL);
                    entries.accept(FUEL_CELL);
                });
    }
}
