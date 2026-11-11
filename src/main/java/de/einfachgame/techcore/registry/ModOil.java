package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.entity.SportsCarEntity;
import de.einfachgame.techcore.item.CarItem;
import de.einfachgame.techcore.oil.CanisterItem;
import de.einfachgame.techcore.oil.GasPumpBlock;
import de.einfachgame.techcore.oil.GasPumpBlockEntity;
import de.einfachgame.techcore.oil.GasPumpMenu;
import de.einfachgame.techcore.oil.MonitorTerminalBlock;
import de.einfachgame.techcore.oil.OilPumpBlock;
import de.einfachgame.techcore.oil.OilPumpBlockEntity;
import de.einfachgame.techcore.oil.OilScannerBlock;
import de.einfachgame.techcore.oil.OilScannerBlockEntity;
import de.einfachgame.techcore.oil.OilStorageBlock;
import de.einfachgame.techcore.oil.OilStorageBlockEntity;
import de.einfachgame.techcore.oil.RefineryBlock;
import de.einfachgame.techcore.oil.RefineryBlockEntity;
import de.einfachgame.techcore.oil.RefineryMenu;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Ölindustrie, Benzin, Sportwagen und Tankstelle (0.18). */
public final class ModOil {

    private ModOil() {
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().strength(3.5f).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    private static SoundEvent sound(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(TechCore.MOD_ID, name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static final SoundEvent ENGINE_SOUND = sound("car_engine");
    public static final SoundEvent PUMP_SOUND = sound("gas_pump");

    // ---------- Items ----------
    public static final Item PLASTIC = ModIndustry.registerItem("plastic", Item::new, new Item.Properties());
    public static final Item TAR = ModIndustry.registerItem("tar", Item::new, new Item.Properties());
    public static final Item CANISTER = ModIndustry.registerItem("canister", CanisterItem::new,
            new Item.Properties().stacksTo(1));

    // ---------- Blöcke ----------
    public static final Block OIL_PUMP = ModPipes.registerBlock("oil_pump", s -> new OilPumpBlock(false, s),
            metal().noOcclusion());
    public static final Block OIL_DERRICK = ModPipes.registerBlock("oil_derrick", s -> new OilPumpBlock(true, s),
            metal().noOcclusion());
    public static final Block OIL_SCANNER = ModPipes.registerBlock("oil_scanner", OilScannerBlock::new, metal());
    public static final Block OIL_STORAGE = ModPipes.registerBlock("oil_storage",
            s -> new OilStorageBlock(128_000, s), metal());
    public static final Block GAS_STATION_TANK = ModPipes.registerBlock("gas_station_tank",
            s -> new OilStorageBlock(32_000, s), metal());
    public static final Block OIL_BARREL = ModPipes.registerBlock("oil_barrel",
            s -> new OilStorageBlock(4_000, s), metal().noOcclusion());
    public static final Block REFINERY = ModPipes.registerBlock("refinery", RefineryBlock::new, metal());
    public static final Block GAS_PUMP = ModPipes.registerBlock("gas_pump", s -> new GasPumpBlock(false, s),
            metal().noOcclusion());
    public static final Block DIESEL_PUMP = ModPipes.registerBlock("diesel_pump", s -> new GasPumpBlock(true, s),
            metal().noOcclusion());
    public static final Block OIL_TERMINAL = ModPipes.registerBlock("oil_terminal", MonitorTerminalBlock::new,
            metal());
    public static final Block STATION_TERMINAL = ModPipes.registerBlock("station_terminal", MonitorTerminalBlock::new,
            metal());
    public static final Block STATION_ROOF = ModPipes.registerBlock("station_roof", Block::new,
            metal().lightLevel(s -> 15));
    public static final Block STATION_SIGN = ModPipes.registerBlock("station_sign", Block::new,
            metal().lightLevel(s -> 12));
    public static final Block ASPHALT = ModPipes.registerBlock("asphalt", Block::new,
            BlockBehaviour.Properties.of().strength(1.5f, 6f).sound(SoundType.STONE).speedFactor(1.3f)
                    .requiresCorrectToolForDrops());

    // ---------- Block-Entities und Menüs ----------
    public static final BlockEntityType<OilPumpBlockEntity> PUMP_ENTITY = ModSteam.be("oil_pump",
            FabricBlockEntityTypeBuilder.create(OilPumpBlockEntity::new, OIL_PUMP, OIL_DERRICK).build());
    public static final BlockEntityType<OilScannerBlockEntity> SCANNER_ENTITY = ModSteam.be("oil_scanner",
            FabricBlockEntityTypeBuilder.create(OilScannerBlockEntity::new, OIL_SCANNER).build());
    public static final BlockEntityType<OilStorageBlockEntity> STORAGE_ENTITY = ModSteam.be("oil_storage",
            FabricBlockEntityTypeBuilder.create(OilStorageBlockEntity::new, OIL_STORAGE, GAS_STATION_TANK, OIL_BARREL)
                    .build());
    public static final BlockEntityType<RefineryBlockEntity> REFINERY_ENTITY = ModSteam.be("refinery",
            FabricBlockEntityTypeBuilder.create(RefineryBlockEntity::new, REFINERY).build());
    public static final BlockEntityType<GasPumpBlockEntity> GAS_PUMP_ENTITY = ModSteam.be("gas_pump",
            FabricBlockEntityTypeBuilder.create(GasPumpBlockEntity::new, GAS_PUMP, DIESEL_PUMP).build());

    public static final MenuType<RefineryMenu> REFINERY_MENU = Registry.register(BuiltInRegistries.MENU,
            Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "refinery"),
            new MenuType<RefineryMenu>(RefineryMenu::new, FeatureFlags.VANILLA_SET));
    public static final MenuType<GasPumpMenu> GAS_PUMP_MENU = Registry.register(BuiltInRegistries.MENU,
            Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "gas_pump"),
            new MenuType<GasPumpMenu>(GasPumpMenu::new, FeatureFlags.VANILLA_SET));

    // ---------- Sportwagen ----------
    public static final ResourceKey<EntityType<?>> SPORTS_CAR_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "sports_car"));
    public static final EntityType<SportsCarEntity> SPORTS_CAR_TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            SPORTS_CAR_KEY, EntityType.Builder.<SportsCarEntity>of(SportsCarEntity::new, MobCategory.MISC)
                    .sized(1.6f, 1.0f).clientTrackingRange(10).build(SPORTS_CAR_KEY));
    public static final Item SPORTS_CAR_ITEM = ModIndustry.registerItem("sports_car",
            s -> new CarItem(s, (w, i) -> new SportsCarEntity(SPORTS_CAR_TYPE, w)), new Item.Properties().stacksTo(1));

    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    for (Block b : new Block[]{OIL_SCANNER, OIL_PUMP, OIL_DERRICK, OIL_STORAGE, REFINERY, OIL_TERMINAL,
                            GAS_STATION_TANK, GAS_PUMP, DIESEL_PUMP, STATION_TERMINAL, STATION_ROOF, STATION_SIGN,
                            OIL_BARREL, ASPHALT}) {
                        entries.accept(b);
                    }
                    for (Item i : new Item[]{CANISTER, PLASTIC, TAR, SPORTS_CAR_ITEM}) {
                        entries.accept(i);
                    }
                });
    }
}
