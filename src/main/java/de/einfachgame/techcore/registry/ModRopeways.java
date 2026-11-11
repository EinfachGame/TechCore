package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.ropeway.CabinPartBlock;
import de.einfachgame.techcore.ropeway.RopewayCabinEntity;
import de.einfachgame.techcore.ropeway.RopewayMenu;
import de.einfachgame.techcore.ropeway.RopewayPylonBlock;
import de.einfachgame.techcore.ropeway.RopewayStationBlock;
import de.einfachgame.techcore.ropeway.RopewayStationBlockEntity;
import de.einfachgame.techcore.ropeway.RopewayToolItem;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Seilbahnen: Station, Stützenkopf, Bauwerkzeug und die Kabinen (0.15). */
public final class ModRopeways {

    private ModRopeways() {
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    public static final Block STATION = ModPipes.registerBlock("ropeway_station", RopewayStationBlock::new, metal());
    public static final Block PYLON = ModPipes.registerBlock("ropeway_pylon", RopewayPylonBlock::new,
            metal().noOcclusion());

    public static final BlockEntityType<RopewayStationBlockEntity> STATION_ENTITY = ModSteam.be("ropeway_station",
            FabricBlockEntityTypeBuilder.create(RopewayStationBlockEntity::new, STATION).build());

    public static final MenuType<RopewayMenu> STATION_MENU = Registry.register(BuiltInRegistries.MENU,
            Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "ropeway_station"),
            new MenuType<RopewayMenu>(RopewayMenu::new, FeatureFlags.VANILLA_SET));

    public static final Item TOOL = ModIndustry.registerItem("ropeway_tool", RopewayToolItem::new,
            new Item.Properties().stacksTo(1));

    /** Nur zum Zeichnen der Kabinen (kein Gegenstand, kommt nicht in der Welt vor). */
    public static final Block CABIN_PART;

    static {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK,
                Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "cabin_part"));
        CABIN_PART = Registry.register(BuiltInRegistries.BLOCK, key, new CabinPartBlock(BlockBehaviour.Properties.of()
                .setId(key).noOcclusion().noCollision().noLootTable()));
    }

    public static final ResourceKey<EntityType<?>> CABIN_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "ropeway_cabin"));
    public static final EntityType<RopewayCabinEntity> CABIN_TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            CABIN_KEY, EntityType.Builder.<RopewayCabinEntity>of(RopewayCabinEntity::new, MobCategory.MISC)
                    .sized(1.6f, 2.2f).clientTrackingRange(16).updateInterval(1).noSave().noSummon()
                    .build(CABIN_KEY));

    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    entries.accept(STATION);
                    entries.accept(PYLON);
                    entries.accept(TOOL);
                });
    }
}
