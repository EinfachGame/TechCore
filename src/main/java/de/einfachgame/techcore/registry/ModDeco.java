package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.deco.IndustrialDoorBlock;
import de.einfachgame.techcore.deco.IndustrialGlassBlock;
import de.einfachgame.techcore.deco.ValveBlock;
import java.util.List;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Industrielle Deko-Blöcke. */
public final class ModDeco {

    private ModDeco() {
    }

    private static BlockBehaviour.Properties steel() {
        return BlockBehaviour.Properties.of().strength(4.0f, 6.0f).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    public static final Block STEEL_PLATE = ModPipes.registerBlock("steel_plate", Block::new, steel());
    public static final Block STEEL_GRATE = ModPipes.registerBlock("steel_grate", Block::new,
            steel().noOcclusion().isValidSpawn((s, l, p, e) -> false).isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false)
                    .isViewBlocking((s, l, p, a) -> false));
    public static final Block MACHINE_CASING = ModPipes.registerBlock("machine_casing", Block::new, steel());
    public static final Block HAZARD_STRIPES = ModPipes.registerBlock("hazard_stripes", Block::new, steel());
    public static final Block INDUSTRIAL_LAMP = ModPipes.registerBlock("industrial_lamp", Block::new,
            BlockBehaviour.Properties.of().strength(2.0f).sound(SoundType.GLASS).lightLevel(s -> 15));
    public static final Block INDUSTRIAL_GLASS = ModPipes.registerBlock("industrial_glass", IndustrialGlassBlock::new,
            BlockBehaviour.Properties.of().strength(2.0f).sound(SoundType.GLASS).noOcclusion()
                    .isValidSpawn((s, l, p, e) -> false).isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false)
                    .isViewBlocking((s, l, p, a) -> false));
    public static final Block METAL_FLOOR = ModPipes.registerBlock("metal_floor", Block::new, steel());
    public static final Block TECH_WALL = ModPipes.registerBlock("tech_wall", Block::new, steel());
    public static final Block CABLE_DUCT = ModPipes.registerBlock("cable_duct", RotatedPillarBlock::new, steel());
    public static final Block VALVE = ModPipes.registerBlock("valve", ValveBlock::new, steel().noOcclusion());
    public static final Block INDUSTRIAL_FAN = ModPipes.registerBlock("industrial_fan", Block::new, steel());
    public static final Block INDUSTRIAL_DOOR = registerDoor("industrial_door");

    private static Block registerDoor(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(TechCore.MOD_ID, name);
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        Block block = new IndustrialDoorBlock(steel().noOcclusion().setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Registry.register(BuiltInRegistries.ITEM, itemKey,
                new DoubleHighBlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        return block;
    }

    public static final List<Block> ALL = List.of(STEEL_PLATE, STEEL_GRATE, MACHINE_CASING, HAZARD_STRIPES,
            INDUSTRIAL_LAMP, INDUSTRIAL_GLASS, METAL_FLOOR, TECH_WALL, CABLE_DUCT, VALVE, INDUSTRIAL_FAN, INDUSTRIAL_DOOR);

    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> ALL.forEach(entries::accept));
    }
}
