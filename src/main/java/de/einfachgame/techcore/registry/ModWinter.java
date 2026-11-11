package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.winter.PisteMarkerBlock;
import de.einfachgame.techcore.winter.SkiPartBlock;
import de.einfachgame.techcore.winter.SnowCannonBlock;
import de.einfachgame.techcore.winter.SnowCannonBlockEntity;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Wintersport: Ski, Snowboard, Skistöcke, Liftkarte, Schneekanone, Pistenmarkierungen (0.16). */
public final class ModWinter {

    private ModWinter() {
    }

    /** Ski und Snowboard trägt man an den Füßen (Rechtsklick zieht sie an). */
    public static final Item SKI = ModIndustry.registerItem("ski", Item::new,
            new Item.Properties().stacksTo(1).equippable(EquipmentSlot.FEET));
    public static final Item SNOWBOARD = ModIndustry.registerItem("snowboard", Item::new,
            new Item.Properties().stacksTo(1).equippable(EquipmentSlot.FEET));
    public static final Item SKI_POLES = ModIndustry.registerItem("ski_poles", Item::new,
            new Item.Properties().stacksTo(1));
    public static final Item LIFT_PASS = ModIndustry.registerItem("lift_pass", Item::new,
            new Item.Properties().stacksTo(16));

    public static final Block SNOW_CANNON = ModPipes.registerBlock("snow_cannon", SnowCannonBlock::new,
            BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL).noOcclusion()
                    .requiresCorrectToolForDrops());
    public static final BlockEntityType<SnowCannonBlockEntity> SNOW_CANNON_ENTITY = ModSteam.be("snow_cannon",
            FabricBlockEntityTypeBuilder.create(SnowCannonBlockEntity::new, SNOW_CANNON).build());

    private static BlockBehaviour.Properties pole() {
        return BlockBehaviour.Properties.of().strength(0.5f).sound(SoundType.WOOD).noOcclusion();
    }

    public static final Block PISTE_MARKER_BLUE = ModPipes.registerBlock("piste_marker_blue",
            p -> new PisteMarkerBlock(0, p), pole());
    public static final Block PISTE_MARKER_RED = ModPipes.registerBlock("piste_marker_red",
            p -> new PisteMarkerBlock(1, p), pole());
    public static final Block PISTE_MARKER_BLACK = ModPipes.registerBlock("piste_marker_black",
            p -> new PisteMarkerBlock(2, p), pole());

    /** Nur zum Zeichnen der Ski und Snowboards (kein Gegenstand). */
    public static final Block SKI_PART;

    static {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK,
                Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "ski_part"));
        SKI_PART = Registry.register(BuiltInRegistries.BLOCK, key, new SkiPartBlock(BlockBehaviour.Properties.of()
                .setId(key).noOcclusion().noCollision().noLootTable()));
    }

    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    entries.accept(SKI);
                    entries.accept(SNOWBOARD);
                    entries.accept(SKI_POLES);
                    entries.accept(LIFT_PASS);
                    entries.accept(SNOW_CANNON);
                    entries.accept(PISTE_MARKER_BLUE);
                    entries.accept(PISTE_MARKER_RED);
                    entries.accept(PISTE_MARKER_BLACK);
                });
    }
}
