package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.train.CouplerItem;
import de.einfachgame.techcore.train.LocoKind;
import de.einfachgame.techcore.train.LocomotiveEntity;
import de.einfachgame.techcore.train.PassengerWagonEntity;
import de.einfachgame.techcore.train.ScheduleItem;
import de.einfachgame.techcore.train.SignalBlock;
import de.einfachgame.techcore.train.TankWagonEntity;
import de.einfachgame.techcore.train.TrainPartBlock;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Züge: Lokomotiven, Personen- und Kesselwagen, Kupplung, Fahrplan, Blocksignal (0.17). */
public final class ModTrains {

    private ModTrains() {
    }

    private static <T extends AbstractMinecart> EntityType<T> cart(String name, EntityType.EntityFactory<T> factory) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE,
                Identifier.fromNamespaceAndPath(TechCore.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.of(factory, MobCategory.MISC)
                .sized(0.98f, 0.7f).clientTrackingRange(10).build(key));
    }

    private static Item cartItem(String name, EntityType<? extends AbstractMinecart> type) {
        return ModIndustry.registerItem(name, s -> new MinecartItem(type, s), new Item.Properties().stacksTo(1));
    }

    public static final EntityType<LocomotiveEntity> LOCO_STEAM = cart("loco_steam",
            (t, w) -> new LocomotiveEntity(t, w, LocoKind.STEAM, () -> ModTrains.LOCO_STEAM_ITEM));
    public static final EntityType<LocomotiveEntity> LOCO_DIESEL = cart("loco_diesel",
            (t, w) -> new LocomotiveEntity(t, w, LocoKind.DIESEL, () -> ModTrains.LOCO_DIESEL_ITEM));
    public static final EntityType<LocomotiveEntity> LOCO_ELECTRIC = cart("loco_electric",
            (t, w) -> new LocomotiveEntity(t, w, LocoKind.ELECTRIC, () -> ModTrains.LOCO_ELECTRIC_ITEM));
    public static final EntityType<LocomotiveEntity> LOCO_SHUNTER = cart("loco_shunter",
            (t, w) -> new LocomotiveEntity(t, w, LocoKind.SHUNTER, () -> ModTrains.LOCO_SHUNTER_ITEM));
    public static final EntityType<PassengerWagonEntity> PASSENGER_WAGON = cart("passenger_wagon",
            PassengerWagonEntity::new);
    public static final EntityType<TankWagonEntity> TANK_WAGON = cart("tank_wagon", TankWagonEntity::new);

    public static final Item LOCO_STEAM_ITEM = cartItem("loco_steam", LOCO_STEAM);
    public static final Item LOCO_DIESEL_ITEM = cartItem("loco_diesel", LOCO_DIESEL);
    public static final Item LOCO_ELECTRIC_ITEM = cartItem("loco_electric", LOCO_ELECTRIC);
    public static final Item LOCO_SHUNTER_ITEM = cartItem("loco_shunter", LOCO_SHUNTER);
    public static final Item PASSENGER_WAGON_ITEM = cartItem("passenger_wagon", PASSENGER_WAGON);
    public static final Item TANK_WAGON_ITEM = cartItem("tank_wagon", TANK_WAGON);

    public static final Item COUPLER = ModIndustry.registerItem("coupler", CouplerItem::new,
            new Item.Properties().stacksTo(1));
    public static final Item SCHEDULE = ModIndustry.registerItem("schedule", ScheduleItem::new,
            new Item.Properties().stacksTo(1));

    public static final Block SIGNAL = ModPipes.registerBlock("rail_signal", SignalBlock::new,
            BlockBehaviour.Properties.of().strength(1.5f).sound(SoundType.METAL).noOcclusion()
                    .lightLevel(s -> 6));

    /** Nur zum Zeichnen der Aufbauten (kein Gegenstand). */
    public static final Block TRAIN_PART;

    static {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK,
                Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "train_part"));
        TRAIN_PART = Registry.register(BuiltInRegistries.BLOCK, key, new TrainPartBlock(BlockBehaviour.Properties.of()
                .setId(key).noOcclusion().noCollision().noLootTable()));
    }

    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    for (Item i : new Item[]{LOCO_STEAM_ITEM, LOCO_DIESEL_ITEM, LOCO_ELECTRIC_ITEM, LOCO_SHUNTER_ITEM,
                            PASSENGER_WAGON_ITEM, TANK_WAGON_ITEM, COUPLER, SCHEDULE}) {
                        entries.accept(i);
                    }
                    entries.accept(SIGNAL);
                });
    }
}
