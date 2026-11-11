package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.block.MechanicalArmBlock;
import de.einfachgame.techcore.block.DrillAdvancerBlock;
import de.einfachgame.techcore.block.MechanicalDrillBlock;
import de.einfachgame.techcore.block.MechanicalMillBlock;
import de.einfachgame.techcore.block.MechanicalPressBlock;
import de.einfachgame.techcore.block.MechanicalSawBlock;
import de.einfachgame.techcore.block.entity.MechanicalArmBlockEntity;
import de.einfachgame.techcore.block.entity.DrillAdvancerBlockEntity;
import de.einfachgame.techcore.block.entity.MechanicalDrillBlockEntity;
import de.einfachgame.techcore.block.entity.MechanicalMillBlockEntity;
import de.einfachgame.techcore.block.entity.MechanicalPressBlockEntity;
import de.einfachgame.techcore.block.entity.MechanicalSawBlockEntity;
import de.einfachgame.techcore.screen.DrillScreenHandler;
import de.einfachgame.techcore.screen.RecipeMachineScreenHandler;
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
 * Registrierung der weiteren Maschinen (Phase 8): Mechanische Presse, Säge, Mühle, Mechanischer Arm und
 * Bohrmaschine. Alle hängen am mechanischen Antriebsnetz (Welle, Zahnrad) und brauchen keinen Strom.
 */
public final class ModMachines {

    private ModMachines() {
    }

    // ---------- Blöcke ----------

    // nonOpaque: eigene 3D-Form, Nachbarflächen dürfen nicht ausgeblendet werden
    public static final Block MECHANICAL_PRESS = registerBlock("mechanical_press", MechanicalPressBlock::new,
            machine().noOcclusion());
    public static final Block MECHANICAL_SAW = registerBlock("mechanical_saw", MechanicalSawBlock::new,
            machine().noOcclusion());
    public static final Block MECHANICAL_MILL = registerBlock("mechanical_mill", MechanicalMillBlock::new,
            machine().noOcclusion());
    public static final Block MECHANICAL_ARM = registerBlock("mechanical_arm", MechanicalArmBlock::new, machine());
    public static final Block MECHANICAL_DRILL = registerBlock("mechanical_drill", MechanicalDrillBlock::new, machine());
    public static final Block DRILL_ADVANCER = registerBlock("drill_advancer", DrillAdvancerBlock::new, machine());

    // ---------- Block-Speicher ----------

    public static final BlockEntityType<MechanicalPressBlockEntity> PRESS_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "mechanical_press"),
            FabricBlockEntityTypeBuilder.create(MechanicalPressBlockEntity::new, MECHANICAL_PRESS).build());

    public static final BlockEntityType<MechanicalSawBlockEntity> SAW_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "mechanical_saw"),
            FabricBlockEntityTypeBuilder.create(MechanicalSawBlockEntity::new, MECHANICAL_SAW).build());

    public static final BlockEntityType<MechanicalMillBlockEntity> MILL_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "mechanical_mill"),
            FabricBlockEntityTypeBuilder.create(MechanicalMillBlockEntity::new, MECHANICAL_MILL).build());

    public static final BlockEntityType<MechanicalArmBlockEntity> ARM_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "mechanical_arm"),
            FabricBlockEntityTypeBuilder.create(MechanicalArmBlockEntity::new, MECHANICAL_ARM).build());

    public static final BlockEntityType<MechanicalDrillBlockEntity> DRILL_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "mechanical_drill"),
            FabricBlockEntityTypeBuilder.create(MechanicalDrillBlockEntity::new, MECHANICAL_DRILL).build());

    // ---------- Oberflächen ----------

    public static final MenuType<RecipeMachineScreenHandler> PRESS_MENU = Registry.register(
            BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "mechanical_press"),
            new MenuType<RecipeMachineScreenHandler>((syncId, inventory) -> new RecipeMachineScreenHandler(
                    ModMachines.PRESS_MENU, syncId, inventory, MechanicalPressBlockEntity.INPUT_CHECK),
                    FeatureFlags.VANILLA_SET));

    public static final MenuType<RecipeMachineScreenHandler> SAW_MENU = Registry.register(
            BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "mechanical_saw"),
            new MenuType<RecipeMachineScreenHandler>((syncId, inventory) -> new RecipeMachineScreenHandler(
                    ModMachines.SAW_MENU, syncId, inventory, MechanicalSawBlockEntity.INPUT_CHECK),
                    FeatureFlags.VANILLA_SET));

    public static final MenuType<RecipeMachineScreenHandler> MILL_MENU = Registry.register(
            BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "mechanical_mill"),
            new MenuType<RecipeMachineScreenHandler>((syncId, inventory) -> new RecipeMachineScreenHandler(
                    ModMachines.MILL_MENU, syncId, inventory, MechanicalMillBlockEntity.INPUT_CHECK),
                    FeatureFlags.VANILLA_SET));

    public static final BlockEntityType<DrillAdvancerBlockEntity> ADVANCER_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "drill_advancer"),
            FabricBlockEntityTypeBuilder.create(DrillAdvancerBlockEntity::new, DRILL_ADVANCER).build());

    public static final MenuType<DrillScreenHandler> DRILL_MENU = Registry.register(
            BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "mechanical_drill"),
            new MenuType<DrillScreenHandler>(DrillScreenHandler::new, FeatureFlags.VANILLA_SET));

    private static BlockBehaviour.Properties machine() {
        // nonOpaque: eigene 3D-Form, Nachbarflächen dürfen nicht ausgeblendet werden
        return BlockBehaviour.Properties.of().strength(3.5f).sound(SoundType.METAL).noOcclusion();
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
                    entries.accept(MECHANICAL_PRESS);
                    entries.accept(MECHANICAL_SAW);
                    entries.accept(MECHANICAL_MILL);
                    entries.accept(MECHANICAL_ARM);
                    entries.accept(MECHANICAL_DRILL);
                    entries.accept(DRILL_ADVANCER);
                });
    }
}
