package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.block.ClutchBlock;
import de.einfachgame.techcore.block.GearboxBlock;
import de.einfachgame.techcore.block.HandCrankBlock;
import de.einfachgame.techcore.block.LargeGearBlock;
import de.einfachgame.techcore.block.MechanicalCrusherBlock;
import de.einfachgame.techcore.block.MotorBlock;
import de.einfachgame.techcore.block.ReverserBlock;
import de.einfachgame.techcore.block.ShaftBlock;
import de.einfachgame.techcore.block.SmallGearBlock;
import de.einfachgame.techcore.block.SpeedometerBlock;
import de.einfachgame.techcore.block.entity.HandCrankBlockEntity;
import de.einfachgame.techcore.block.entity.MechanicalCrusherBlockEntity;
import de.einfachgame.techcore.block.entity.MotorBlockEntity;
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
 * Registrierung des mechanischen Antriebs (Phase 4): Antriebe (Elektromotor, Handkurbel), Übertragung
 * (Welle, Zahnräder, Getriebe, Kupplung, Richtungsumkehr), Drehzahlmesser und der Mechanische Zerkleinerer.
 */
public final class ModMechanics {

    private ModMechanics() {
    }

    // ---------- Blöcke ----------

    public static final Block SHAFT = registerBlock("shaft", ShaftBlock::new, part());
    public static final Block CLUTCH = registerBlock("clutch", ClutchBlock::new, part());
    public static final Block REVERSER = registerBlock("reverser", ReverserBlock::new, part());
    public static final Block SPEEDOMETER = registerBlock("speedometer", SpeedometerBlock::new, part());
    public static final Block GEAR_SMALL = registerBlock("gear_small", SmallGearBlock::new, part());
    public static final Block GEAR_LARGE = registerBlock("gear_large", LargeGearBlock::new, part());
    // nonOpaque: eigene 3D-Form, Nachbarflächen dürfen nicht ausgeblendet werden
    public static final Block GEARBOX = registerBlock("gearbox", GearboxBlock::new,
            BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL).noOcclusion());
    public static final Block HAND_CRANK = registerBlock("hand_crank", HandCrankBlock::new,
            BlockBehaviour.Properties.of().strength(2.0f).sound(SoundType.METAL).noOcclusion());
    public static final Block MOTOR = registerBlock("motor", MotorBlock::new,
            BlockBehaviour.Properties.of().strength(3.5f).sound(SoundType.METAL).noOcclusion());
    public static final Block MECHANICAL_CRUSHER = registerBlock("mechanical_crusher", MechanicalCrusherBlock::new,
            BlockBehaviour.Properties.of().strength(3.5f).sound(SoundType.METAL).noOcclusion());

    // ---------- Block-Speicher ----------

    public static final BlockEntityType<HandCrankBlockEntity> HAND_CRANK_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "hand_crank"),
            FabricBlockEntityTypeBuilder.create(HandCrankBlockEntity::new, HAND_CRANK).build());

    public static final BlockEntityType<MotorBlockEntity> MOTOR_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "motor"),
            FabricBlockEntityTypeBuilder.create(MotorBlockEntity::new, MOTOR).build());

    public static final BlockEntityType<MechanicalCrusherBlockEntity> MECH_CRUSHER_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "mechanical_crusher"),
            FabricBlockEntityTypeBuilder.create(MechanicalCrusherBlockEntity::new, MECHANICAL_CRUSHER).build());

    // ---------- Oberfläche ----------

    public static final MenuType<RecipeMachineScreenHandler> CRUSHER_MENU = Registry.register(
            BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "mechanical_crusher"),
            new MenuType<RecipeMachineScreenHandler>((syncId, inventory) -> new RecipeMachineScreenHandler(
                    ModMechanics.CRUSHER_MENU, syncId, inventory, MechanicalCrusherBlockEntity.INPUT_CHECK),
                    FeatureFlags.VANILLA_SET));

    private static BlockBehaviour.Properties part() {
        return BlockBehaviour.Properties.of().strength(2.0f).sound(SoundType.METAL).noOcclusion();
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
                    entries.accept(MOTOR);
                    entries.accept(HAND_CRANK);
                    entries.accept(SHAFT);
                    entries.accept(GEAR_SMALL);
                    entries.accept(GEAR_LARGE);
                    entries.accept(GEARBOX);
                    entries.accept(CLUTCH);
                    entries.accept(REVERSER);
                    entries.accept(SPEEDOMETER);
                    entries.accept(MECHANICAL_CRUSHER);
                });
    }
}
