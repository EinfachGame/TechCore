package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.block.CableBlock;
import de.einfachgame.techcore.block.ControlPanelBlock;
import de.einfachgame.techcore.block.CrusherBlock;
import de.einfachgame.techcore.block.GeneratorBlock;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ModBlocks {

    private ModBlocks() {
    }

    public static final Block GENERATOR = register(
            "generator",
            GeneratorBlock::new,
            BlockBehaviour.Properties.of().strength(3.5f).sound(SoundType.METAL).noOcclusion());

    public static final Block CABLE = register(
            "cable",
            CableBlock::new,
            BlockBehaviour.Properties.of().strength(1.0f).sound(SoundType.COPPER).noOcclusion());

    public static final Block CRUSHER = register(
            "crusher",
            CrusherBlock::new,
            BlockBehaviour.Properties.of().strength(3.5f).sound(SoundType.METAL).noOcclusion());

    public static final Block CONTROL_PANEL = register(
            "control_panel",
            ControlPanelBlock::new,
            BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL).noOcclusion());

    /** Registriert einen Block und gleichzeitig den passenden Gegenstand (BlockItem). */
    private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory,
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

    /** Wird beim Start aufgerufen, damit die Blöcke sicher registriert werden. */
    public static void init() {
    }
}
