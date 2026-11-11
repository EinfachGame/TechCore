package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.block.CartBlock;
import de.einfachgame.techcore.entity.TechCartEntity;
import de.einfachgame.techcore.rail.ElectricRailBlock;
import de.einfachgame.techcore.rail.HaltRailBlock;
import de.einfachgame.techcore.rail.StationRailBlock;
import de.einfachgame.techcore.rail.TechRailBlock;
import de.einfachgame.techcore.block.EndStopBlock;
import de.einfachgame.techcore.block.entity.CartBlockEntity;
import de.einfachgame.techcore.block.entity.DriveRailBlockEntity;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Registrierung des Schienensystems (Phase 5): Schiene, Kurve, Weiche, Antriebsschiene, Haltepunkt,
 * Station, Endanschlag und Transportwagen.
 */
public final class ModRails {

    private ModRails() {
    }

    // Alle Schienen verhalten sich jetzt wie Vanilla-Schienen (jede Lore fährt darauf).
    public static final Block RAIL = registerBlock("rail", TechRailBlock::new, rail());
    public static final Block CURVE_RAIL = registerBlock("curve_rail", TechRailBlock::new, rail());
    public static final Block SWITCH_RAIL = registerBlock("switch_rail", TechRailBlock::new, rail());
    public static final Block DRIVE_RAIL = registerBlock("drive_rail", ElectricRailBlock::new, rail());
    public static final Block STOP_RAIL = registerBlock("stop_rail", HaltRailBlock::new, rail());
    public static final Block STATION = registerBlock("station", StationRailBlock::new, rail());
    public static final Block END_STOP = registerBlock("end_stop", EndStopBlock::new,
            BlockBehaviour.Properties.of().strength(2.0f).sound(SoundType.METAL).noOcclusion());

    /** Der alte Wagen-Block: nur noch, damit alte Welten laden (wird sofort zur Lore). Kein Gegenstand. */
    public static final Block CART = registerBlockWithoutItem("cart", CartBlock::new,
            BlockBehaviour.Properties.of().strength(2.0f).sound(SoundType.METAL).noOcclusion());

    public static final BlockEntityType<CartBlockEntity> CART_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "cart"),
            FabricBlockEntityTypeBuilder.create(CartBlockEntity::new, CART).build());

    public static final BlockEntityType<DriveRailBlockEntity> DRIVE_RAIL_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "drive_rail"),
            FabricBlockEntityTypeBuilder.create(DriveRailBlockEntity::new, DRIVE_RAIL).build());

    /** Der neue Transportwagen: eine echte Lore. */
    public static final ResourceKey<EntityType<?>> CART_KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "cart"));
    public static final EntityType<TechCartEntity> CART_TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, CART_KEY,
            EntityType.Builder.<TechCartEntity>of(TechCartEntity::new, MobCategory.MISC)
                    .sized(0.98f, 0.7f).clientTrackingRange(8).build(CART_KEY));

    public static final Item CART_ITEM = registerItem("cart",
            settings -> new MinecartItem(CART_TYPE, settings.stacksTo(1)));

    private static BlockBehaviour.Properties rail() {
        return BlockBehaviour.Properties.of().strength(1.5f).sound(SoundType.METAL).noOcclusion();
    }

    private static Item registerItem(String name, Function<Item.Properties, Item> factory) {
        Identifier id = Identifier.fromNamespaceAndPath(TechCore.MOD_ID, name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
    }

    private static Block registerBlockWithoutItem(String name, Function<BlockBehaviour.Properties, Block> factory,
                                                  BlockBehaviour.Properties settings) {
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, name));
        Block block = factory.apply(settings.setId(blockKey));
        return Registry.register(BuiltInRegistries.BLOCK, blockKey, block);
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
                    entries.accept(CART_ITEM);
                    entries.accept(RAIL);
                    entries.accept(CURVE_RAIL);
                    entries.accept(SWITCH_RAIL);
                    entries.accept(DRIVE_RAIL);
                    entries.accept(STOP_RAIL);
                    entries.accept(STATION);
                    entries.accept(END_STOP);
                });
    }
}
