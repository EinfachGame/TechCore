package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.block.BatteryBlock;
import de.einfachgame.techcore.block.CompressorBlock;
import de.einfachgame.techcore.block.ConveyorBlock;
import de.einfachgame.techcore.block.ElectricFurnaceBlock;
import de.einfachgame.techcore.block.SolarGeneratorBlock;
import de.einfachgame.techcore.block.SorterBlock;
import de.einfachgame.techcore.block.StrongCableBlock;
import de.einfachgame.techcore.block.TerminalBlock;
import de.einfachgame.techcore.block.entity.BatteryBlockEntity;
import de.einfachgame.techcore.block.entity.CompressorBlockEntity;
import de.einfachgame.techcore.block.entity.ConveyorBlockEntity;
import de.einfachgame.techcore.block.entity.ElectricFurnaceBlockEntity;
import de.einfachgame.techcore.block.entity.SolarGeneratorBlockEntity;
import de.einfachgame.techcore.block.entity.SorterBlockEntity;
import de.einfachgame.techcore.block.entity.TerminalBlockEntity;
import de.einfachgame.techcore.crafting.CompressorRecipes;
import de.einfachgame.techcore.crafting.FurnaceRecipes;
import de.einfachgame.techcore.screen.InfoScreenHandler;
import de.einfachgame.techcore.screen.RecipeMachineScreenHandler;
import de.einfachgame.techcore.screen.SorterScreenHandler;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Alle Erweiterungen an einer Stelle: verstärktes Kabel, Solargenerator, Akku,
 * Kontrollterminal, Sortiermaschine, Elektroofen, Kompressor und Förderband.
 */
public final class ModExtras {

    private ModExtras() {
    }

    // ---------- Blöcke ----------

    public static final Block STRONG_CABLE = registerBlock("strong_cable", StrongCableBlock::new,
            BlockBehaviour.Properties.of().strength(1.5f).sound(SoundType.COPPER).noOcclusion());
    public static final Block SOLAR_GENERATOR = registerBlock("solar_generator", SolarGeneratorBlock::new, metal());
    public static final Block BATTERY = registerBlock("battery", BatteryBlock::new, metal());
    public static final Block TERMINAL = registerBlock("terminal", TerminalBlock::new, metal());
    public static final Block SORTER = registerBlock("sorter", SorterBlock::new, metal());
    public static final Block ELECTRIC_FURNACE = registerBlock("electric_furnace", ElectricFurnaceBlock::new, metal());
    public static final Block COMPRESSOR = registerBlock("compressor", CompressorBlock::new, metal());
    public static final Block CONVEYOR = registerBlock("conveyor", ConveyorBlock::new,
            BlockBehaviour.Properties.of().strength(1.5f).sound(SoundType.METAL).noOcclusion());

    // ---------- Block-Speicher ----------

    public static final BlockEntityType<SolarGeneratorBlockEntity> SOLAR_GENERATOR_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "solar_generator"),
            FabricBlockEntityTypeBuilder.create(SolarGeneratorBlockEntity::new, SOLAR_GENERATOR).build());

    public static final BlockEntityType<BatteryBlockEntity> BATTERY_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "battery"),
            FabricBlockEntityTypeBuilder.create(BatteryBlockEntity::new, BATTERY).build());

    public static final BlockEntityType<TerminalBlockEntity> TERMINAL_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "terminal"),
            FabricBlockEntityTypeBuilder.create(TerminalBlockEntity::new, TERMINAL).build());

    public static final BlockEntityType<SorterBlockEntity> SORTER_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "sorter"),
            FabricBlockEntityTypeBuilder.create(SorterBlockEntity::new, SORTER).build());

    public static final BlockEntityType<ElectricFurnaceBlockEntity> ELECTRIC_FURNACE_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "electric_furnace"),
            FabricBlockEntityTypeBuilder.create(ElectricFurnaceBlockEntity::new, ELECTRIC_FURNACE).build());

    public static final BlockEntityType<CompressorBlockEntity> COMPRESSOR_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "compressor"),
            FabricBlockEntityTypeBuilder.create(CompressorBlockEntity::new, COMPRESSOR).build());

    public static final BlockEntityType<ConveyorBlockEntity> CONVEYOR_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "conveyor"),
            FabricBlockEntityTypeBuilder.create(ConveyorBlockEntity::new, CONVEYOR).build());

    // ---------- Oberflächen ----------

    public static final MenuType<InfoScreenHandler> SOLAR_MENU = Registry.register(
            BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "solar_generator"),
            new MenuType<InfoScreenHandler>((syncId, inventory) -> new InfoScreenHandler(
                    ModExtras.SOLAR_MENU, syncId, inventory,
                    new SimpleContainerData(SolarGeneratorBlockEntity.PROPERTY_COUNT),
                    ContainerLevelAccess.NULL, ModExtras.SOLAR_GENERATOR), FeatureFlags.VANILLA_SET));

    public static final MenuType<InfoScreenHandler> BATTERY_MENU = Registry.register(
            BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "battery"),
            new MenuType<InfoScreenHandler>((syncId, inventory) -> new InfoScreenHandler(
                    ModExtras.BATTERY_MENU, syncId, inventory,
                    new SimpleContainerData(BatteryBlockEntity.PROPERTY_COUNT),
                    ContainerLevelAccess.NULL, ModExtras.BATTERY), FeatureFlags.VANILLA_SET));

    public static final MenuType<InfoScreenHandler> TERMINAL_MENU = Registry.register(
            BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "terminal"),
            new MenuType<InfoScreenHandler>((syncId, inventory) -> new InfoScreenHandler(
                    ModExtras.TERMINAL_MENU, syncId, inventory,
                    new SimpleContainerData(TerminalBlockEntity.PROPERTY_COUNT),
                    ContainerLevelAccess.NULL, ModExtras.TERMINAL), FeatureFlags.VANILLA_SET));

    public static final MenuType<RecipeMachineScreenHandler> FURNACE_MENU = Registry.register(
            BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "electric_furnace"),
            new MenuType<RecipeMachineScreenHandler>((syncId, inventory) -> new RecipeMachineScreenHandler(
                    ModExtras.FURNACE_MENU, syncId, inventory, FurnaceRecipes::find), FeatureFlags.VANILLA_SET));

    public static final MenuType<RecipeMachineScreenHandler> COMPRESSOR_MENU = Registry.register(
            BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "compressor"),
            new MenuType<RecipeMachineScreenHandler>((syncId, inventory) -> new RecipeMachineScreenHandler(
                    ModExtras.COMPRESSOR_MENU, syncId, inventory, CompressorRecipes::find),
                    FeatureFlags.VANILLA_SET));

    public static final MenuType<SorterScreenHandler> SORTER_MENU = Registry.register(
            BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "sorter"),
            new MenuType<SorterScreenHandler>(SorterScreenHandler::new, FeatureFlags.VANILLA_SET));

    private static BlockBehaviour.Properties metal() {
        // nonOpaque: eigene 3D-Form, Nachbarflächen dürfen nicht ausgeblendet werden
        return BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL).noOcclusion();
    }

    /** Registriert einen Block und gleichzeitig den passenden Gegenstand (BlockItem). */
    private static Block registerBlock(String name, Function<BlockBehaviour.Properties, Block> factory,
                                       BlockBehaviour.Properties settings) {
        Identifier id = Identifier.fromNamespaceAndPath(TechCore.MOD_ID, name);

        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        Block block = factory.apply(settings.setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        BlockItem item = new BlockItem(block,
                new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
        Registry.register(BuiltInRegistries.ITEM, itemKey, item);

        return block;
    }

    /** Wird beim Start aufgerufen: registriert alles und trägt die neuen Blöcke in den TechCore-Tab ein. */
    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    entries.accept(STRONG_CABLE);
                    entries.accept(SOLAR_GENERATOR);
                    entries.accept(BATTERY);
                    entries.accept(TERMINAL);
                    entries.accept(SORTER);
                    entries.accept(ELECTRIC_FURNACE);
                    entries.accept(COMPRESSOR);
                    entries.accept(CONVEYOR);
                });
    }
}
