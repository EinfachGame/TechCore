package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.block.CableConnectorBlock;
import de.einfachgame.techcore.block.entity.CableConnectorBlockEntity;
import de.einfachgame.techcore.item.CableDrumItem;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Hängende Kabel: Kabelanschluss (Block) und Kabeltrommel (Item zum Verlegen). */
public final class ModCables {

    private ModCables() {
    }

    public static final Block CABLE_CONNECTOR = registerBlock("cable_connector", CableConnectorBlock::new,
            BlockBehaviour.Properties.of().strength(1.0f).sound(SoundType.COPPER).noOcclusion());

    public static final BlockEntityType<CableConnectorBlockEntity> CONNECTOR_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "cable_connector"),
            FabricBlockEntityTypeBuilder.create(CableConnectorBlockEntity::new, CABLE_CONNECTOR).build());

    public static final Item CABLE_DRUM = register("cable_drum",
            settings -> new CableDrumItem(settings.durability(TechCoreConfig.CABLE_DRUM_LENGTH)));

    private static Item register(String name, Function<Item.Properties, Item> factory) {
        Identifier id = Identifier.fromNamespaceAndPath(TechCore.MOD_ID, name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
    }

    private static Block registerBlock(String name, Function<BlockBehaviour.Properties, Block> factory,
                                       BlockBehaviour.Properties settings) {
        Identifier id = Identifier.fromNamespaceAndPath(TechCore.MOD_ID, name);
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        Block block = factory.apply(settings.setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Registry.register(BuiltInRegistries.ITEM, itemKey,
                new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        return block;
    }

    /** Wird beim Start aufgerufen: registriert alles und trägt es in den TechCore-Tab ein. */
    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    entries.accept(CABLE_CONNECTOR);
                    entries.accept(CABLE_DRUM);
                });
    }
}
