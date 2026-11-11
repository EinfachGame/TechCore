package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.block.AnchorBlock;
import de.einfachgame.techcore.block.CargoFrameBlock;
import de.einfachgame.techcore.block.FrameBlock;
import de.einfachgame.techcore.block.entity.AnchorBlockEntity;
import de.einfachgame.techcore.block.entity.CargoBlockEntity;
import de.einfachgame.techcore.screen.AnchorScreenHandler;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Registrierung der beweglichen Bauwerke (Phase 6): Konstruktionsrahmen, Frachtrahmen und Bauwerksanker.
 */
public final class ModMovers {

    private ModMovers() {
    }

    public static final Block FRAME = registerBlock("frame", FrameBlock::new, frame());
    public static final Block CARGO_FRAME = registerBlock("cargo_frame", CargoFrameBlock::new, frame());
    public static final Block ANCHOR = registerBlock("anchor", AnchorBlock::new, frame());

    public static final BlockEntityType<CargoBlockEntity> CARGO_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "cargo_frame"),
            FabricBlockEntityTypeBuilder.create(CargoBlockEntity::new, CARGO_FRAME).build());

    public static final BlockEntityType<AnchorBlockEntity> ANCHOR_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "anchor"),
            FabricBlockEntityTypeBuilder.create(AnchorBlockEntity::new, ANCHOR).build());

    public static final MenuType<AnchorScreenHandler> ANCHOR_MENU = Registry.register(
            BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "anchor"),
            new MenuType<AnchorScreenHandler>(AnchorScreenHandler::new, FeatureFlags.VANILLA_SET));

    private static BlockBehaviour.Properties frame() {
        // nonOpaque: Rahmen sind ein offenes Gitter, man sieht hindurch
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
                    entries.accept(ANCHOR);
                    entries.accept(FRAME);
                    entries.accept(CARGO_FRAME);
                });
    }
}
