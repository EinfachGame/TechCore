package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.block.CraneArmBlock;
import de.einfachgame.techcore.block.HookBlock;
import de.einfachgame.techcore.block.LiftStopBlock;
import de.einfachgame.techcore.block.LoadPlatformBlock;
import de.einfachgame.techcore.block.MotorWinchBlock;
import de.einfachgame.techcore.block.RopeBlock;
import de.einfachgame.techcore.block.TrolleyBlock;
import de.einfachgame.techcore.block.WinchBlock;
import de.einfachgame.techcore.block.entity.MotorWinchBlockEntity;
import de.einfachgame.techcore.block.entity.TrolleyBlockEntity;
import de.einfachgame.techcore.block.entity.WinchBlockEntity;
import de.einfachgame.techcore.screen.LiftScreenHandler;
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
 * Registrierung der Seilzüge, Kräne und Aufzüge (Phase 7): Seil, Haken, Lastplattform, Winde, Motorwinde,
 * Kranarm, Laufwagen und Endanschlag.
 */
public final class ModLifts {

    private ModLifts() {
    }

    public static final Block ROPE = registerBlock("rope", RopeBlock::new,
            BlockBehaviour.Properties.of().strength(0.5f).sound(SoundType.WOOL).noCollision().noOcclusion());
    public static final Block HOOK = registerBlock("hook", HookBlock::new,
            BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL).noCollision().noOcclusion());
    public static final Block LOAD_PLATFORM = registerBlock("load_platform", LoadPlatformBlock::new,
            metal().noOcclusion());
    public static final Block WINCH = registerBlock("winch", WinchBlock::new, metal());
    public static final Block MOTOR_WINCH = registerBlock("motor_winch", MotorWinchBlock::new, metal());
    public static final Block CRANE_ARM = registerBlock("crane_arm", CraneArmBlock::new, metal().noOcclusion());
    public static final Block TROLLEY = registerBlock("trolley", TrolleyBlock::new, metal().noOcclusion());
    public static final Block LIFT_STOP = registerBlock("lift_stop", LiftStopBlock::new, metal());

    public static final BlockEntityType<WinchBlockEntity> WINCH_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "winch"),
            FabricBlockEntityTypeBuilder.create(WinchBlockEntity::new, WINCH).build());

    public static final BlockEntityType<MotorWinchBlockEntity> MOTOR_WINCH_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "motor_winch"),
            FabricBlockEntityTypeBuilder.create(MotorWinchBlockEntity::new, MOTOR_WINCH).build());

    public static final BlockEntityType<TrolleyBlockEntity> TROLLEY_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "trolley"),
            FabricBlockEntityTypeBuilder.create(TrolleyBlockEntity::new, TROLLEY).build());

    /** Die gemeinsame Oberfläche von Motorwinde und Laufwagen. */
    public static final MenuType<LiftScreenHandler> LIFT_MENU = Registry.register(
            BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "lift"),
            new MenuType<LiftScreenHandler>(LiftScreenHandler::new, FeatureFlags.VANILLA_SET));

    private static BlockBehaviour.Properties metal() {
        // nonOpaque: eigene 3D-Form, Nachbarflächen dürfen nicht ausgeblendet werden
        return BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL).noOcclusion();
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
                    entries.accept(ROPE);
                    entries.accept(HOOK);
                    entries.accept(LOAD_PLATFORM);
                    entries.accept(WINCH);
                    entries.accept(MOTOR_WINCH);
                    entries.accept(CRANE_ARM);
                    entries.accept(TROLLEY);
                    entries.accept(LIFT_STOP);
                });
    }
}
