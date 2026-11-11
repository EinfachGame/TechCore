package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.block.CarPartBlock;
import de.einfachgame.techcore.block.ChargerBlock;
import de.einfachgame.techcore.block.entity.ChargerBlockEntity;
import de.einfachgame.techcore.entity.CarEntity;
import de.einfachgame.techcore.item.CarItem;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Elektroauto und Ladesäule. */
public final class ModCars {

    private ModCars() {
    }

    public static final Block CHARGER = ModPipes.registerBlock("charger", ChargerBlock::new,
            BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL).noOcclusion());

    public static final BlockEntityType<ChargerBlockEntity> CHARGER_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "charger"),
            FabricBlockEntityTypeBuilder.create(ChargerBlockEntity::new, CHARGER).build());

    /** Nur zum Zeichnen des Autos (kein Gegenstand, kommt nicht in der Welt vor). */
    public static final Block CAR_PART;

    static {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "car_part"));
        CAR_PART = Registry.register(BuiltInRegistries.BLOCK, key, new CarPartBlock(BlockBehaviour.Properties.of()
                .setId(key).noOcclusion().noCollision().noLootTable()));
    }

    public static final ResourceKey<EntityType<?>> CAR_KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "car"));
    public static final EntityType<CarEntity> CAR_TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, CAR_KEY,
            EntityType.Builder.<CarEntity>of(CarEntity::new, MobCategory.MISC)
                    .sized(2.0f, 1.4f).clientTrackingRange(10).build(CAR_KEY));

    public static final Item CAR_ITEM;

    static {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "car"));
        CAR_ITEM = Registry.register(BuiltInRegistries.ITEM, key, new CarItem(new Item.Properties().setId(key).stacksTo(1)));
    }

    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    entries.accept(CAR_ITEM);
                    entries.accept(CHARGER);
                });
    }
}
