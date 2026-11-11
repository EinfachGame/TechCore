package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.farm.HarvesterBlock;
import de.einfachgame.techcore.farm.HarvesterBlockEntity;
import de.einfachgame.techcore.farm.PlanterBlock;
import de.einfachgame.techcore.farm.PlanterBlockEntity;
import de.einfachgame.techcore.farm.SprinklerBlock;
import de.einfachgame.techcore.farm.SprinklerBlockEntity;
import de.einfachgame.techcore.farm.TreeCutterBlock;
import de.einfachgame.techcore.farm.TreeCutterBlockEntity;
import de.einfachgame.techcore.industry.AutoCrafterBlock;
import de.einfachgame.techcore.industry.AutoCrafterBlockEntity;
import de.einfachgame.techcore.industry.ScannerItem;
import de.einfachgame.techcore.industry.UpgradeItem;
import de.einfachgame.techcore.industry.UpgradeType;
import de.einfachgame.techcore.wireless.RemoteControlItem;
import de.einfachgame.techcore.wireless.WirelessBlockEntity;
import de.einfachgame.techcore.wireless.WirelessNetwork;
import de.einfachgame.techcore.wireless.WirelessReceiverBlock;
import de.einfachgame.techcore.wireless.WirelessSenderBlock;
import java.util.function.Function;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Industrie: Landwirtschaft, Auto-Werkbank, Upgrades, Scanner, Funksteuerung. */
public final class ModIndustry {

    private ModIndustry() {
    }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    public static final Block HARVESTER = ModPipes.registerBlock("harvester", HarvesterBlock::new, machine());
    public static final Block PLANTER = ModPipes.registerBlock("planter", PlanterBlock::new, machine());
    public static final Block TREE_CUTTER = ModPipes.registerBlock("tree_cutter", TreeCutterBlock::new, machine());
    public static final Block SPRINKLER = ModPipes.registerBlock("sprinkler", SprinklerBlock::new,
            BlockBehaviour.Properties.of().strength(1.5f).sound(SoundType.COPPER).noOcclusion());
    public static final Block AUTO_CRAFTER = ModPipes.registerBlock("auto_crafter", AutoCrafterBlock::new, machine());
    public static final Block WIRELESS_SENDER = ModPipes.registerBlock("wireless_sender", WirelessSenderBlock::new,
            machine());
    public static final Block WIRELESS_RECEIVER = ModPipes.registerBlock("wireless_receiver", WirelessReceiverBlock::new,
            machine());

    public static final Item SPEED_UPGRADE = registerItem("speed_upgrade",
            s -> new UpgradeItem(UpgradeType.SPEED, s), new Item.Properties().stacksTo(16));
    public static final Item EFFICIENCY_UPGRADE = registerItem("efficiency_upgrade",
            s -> new UpgradeItem(UpgradeType.EFFICIENCY, s), new Item.Properties().stacksTo(16));
    public static final Item CAPACITY_UPGRADE = registerItem("capacity_upgrade",
            s -> new UpgradeItem(UpgradeType.CAPACITY, s), new Item.Properties().stacksTo(16));
    public static final Item RANGE_UPGRADE = registerItem("range_upgrade",
            s -> new UpgradeItem(UpgradeType.RANGE, s), new Item.Properties().stacksTo(16));
    public static final Item PRODUCTION_UPGRADE = registerItem("production_upgrade",
            s -> new UpgradeItem(UpgradeType.PRODUCTION, s), new Item.Properties().stacksTo(16));
    public static final Item AUTOMATION_UPGRADE = registerItem("automation_upgrade",
            s -> new UpgradeItem(UpgradeType.AUTOMATION, s), new Item.Properties().stacksTo(16));
    public static final Item CONTROL_UPGRADE = registerItem("control_upgrade",
            s -> new UpgradeItem(UpgradeType.CONTROL, s), new Item.Properties().stacksTo(16));
    public static final Item SCANNER = registerItem("scanner", ScannerItem::new, new Item.Properties().stacksTo(1));
    public static final Item REMOTE_CONTROL = registerItem("remote_control", RemoteControlItem::new,
            new Item.Properties().stacksTo(1));

    public static final BlockEntityType<HarvesterBlockEntity> HARVESTER_ENTITY = ModSteam.be("harvester",
            FabricBlockEntityTypeBuilder.create(HarvesterBlockEntity::new, HARVESTER).build());
    public static final BlockEntityType<PlanterBlockEntity> PLANTER_ENTITY = ModSteam.be("planter",
            FabricBlockEntityTypeBuilder.create(PlanterBlockEntity::new, PLANTER).build());
    public static final BlockEntityType<TreeCutterBlockEntity> TREE_CUTTER_ENTITY = ModSteam.be("tree_cutter",
            FabricBlockEntityTypeBuilder.create(TreeCutterBlockEntity::new, TREE_CUTTER).build());
    public static final BlockEntityType<SprinklerBlockEntity> SPRINKLER_ENTITY = ModSteam.be("sprinkler",
            FabricBlockEntityTypeBuilder.create(SprinklerBlockEntity::new, SPRINKLER).build());
    public static final BlockEntityType<AutoCrafterBlockEntity> AUTO_CRAFTER_ENTITY = ModSteam.be("auto_crafter",
            FabricBlockEntityTypeBuilder.create(AutoCrafterBlockEntity::new, AUTO_CRAFTER).build());
    public static final BlockEntityType<WirelessBlockEntity> WIRELESS_ENTITY = ModSteam.be("wireless",
            FabricBlockEntityTypeBuilder.create(WirelessBlockEntity::new, WIRELESS_SENDER, WIRELESS_RECEIVER).build());

    static Item registerItem(String name, Function<Item.Properties, Item> factory, Item.Properties settings) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(settings.setId(key)));
    }

    public static Item upgradeItem(UpgradeType type) {
        return switch (type) {
            case SPEED -> SPEED_UPGRADE;
            case EFFICIENCY -> EFFICIENCY_UPGRADE;
            case CAPACITY -> CAPACITY_UPGRADE;
            case RANGE -> RANGE_UPGRADE;
            case PRODUCTION -> PRODUCTION_UPGRADE;
            case AUTOMATION -> AUTOMATION_UPGRADE;
            case CONTROL -> CONTROL_UPGRADE;
        };
    }

    public static void init() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> WirelessNetwork.clear());
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    entries.accept(HARVESTER);
                    entries.accept(PLANTER);
                    entries.accept(TREE_CUTTER);
                    entries.accept(SPRINKLER);
                    entries.accept(AUTO_CRAFTER);
                    entries.accept(SPEED_UPGRADE);
                    entries.accept(EFFICIENCY_UPGRADE);
                    entries.accept(CAPACITY_UPGRADE);
                    entries.accept(RANGE_UPGRADE);
                    entries.accept(PRODUCTION_UPGRADE);
                    entries.accept(AUTOMATION_UPGRADE);
                    entries.accept(CONTROL_UPGRADE);
                    entries.accept(SCANNER);
                    entries.accept(WIRELESS_SENDER);
                    entries.accept(WIRELESS_RECEIVER);
                    entries.accept(REMOTE_CONTROL);
                });
    }
}
