package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.block.PipeBlock;
import de.einfachgame.techcore.block.UnloaderBlock;
import de.einfachgame.techcore.block.entity.PipeBlockEntity;
import de.einfachgame.techcore.block.entity.UnloaderBlockEntity;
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

/** Item-Rohre und der Entladeblock. */
public final class ModPipes {

    private ModPipes() {
    }

    public static final Block PIPE = registerBlock("pipe", PipeBlock::new,
            BlockBehaviour.Properties.of().strength(1.5f).sound(SoundType.COPPER).noOcclusion());
    public static final Block UNLOADER = registerBlock("unloader", UnloaderBlock::new,
            BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL));

    public static final BlockEntityType<PipeBlockEntity> PIPE_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "pipe"),
            FabricBlockEntityTypeBuilder.create(PipeBlockEntity::new, PIPE).build());
    public static final BlockEntityType<UnloaderBlockEntity> UNLOADER_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "unloader"),
            FabricBlockEntityTypeBuilder.create(UnloaderBlockEntity::new, UNLOADER).build());

    static Block registerBlock(String name, Function<BlockBehaviour.Properties, Block> factory,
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

    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    entries.accept(PIPE);
                    entries.accept(UNLOADER);
                });
    }
}
