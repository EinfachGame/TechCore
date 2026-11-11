package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.construct.BlueprintItem;
import de.einfachgame.techcore.construct.BuilderBlock;
import de.einfachgame.techcore.construct.BuilderBlockEntity;
import de.einfachgame.techcore.construct.MechanicalPistonBlock;
import de.einfachgame.techcore.construct.MechanicalPistonBlockEntity;
import de.einfachgame.techcore.construct.PistonPoleBlock;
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
import net.minecraft.world.level.material.PushReaction;

/** Bauen: Mechanischer Kolben, Blaupause, Bauroboter. */
public final class ModConstruct {

    private ModConstruct() {
    }

    public static final Block MECHANICAL_PISTON = ModPipes.registerBlock("mechanical_piston", MechanicalPistonBlock::new,
            BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL).requiresCorrectToolForDrops()
                    .pushReaction(PushReaction.IMMOVEABLE));
    public static final Block PISTON_POLE = registerPlainBlock("piston_pole", PistonPoleBlock::new,
            BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL).noOcclusion()
                    .pushReaction(PushReaction.IMMOVEABLE).noLootTable());
    public static final Block BUILDER = ModPipes.registerBlock("builder", BuilderBlock::new,
            BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL).requiresCorrectToolForDrops());

    public static final Item BLUEPRINT = ModIndustry.registerItem("blueprint", BlueprintItem::new,
            new Item.Properties().stacksTo(1));

    public static final BlockEntityType<MechanicalPistonBlockEntity> PISTON_ENTITY = ModSteam.be("mechanical_piston",
            FabricBlockEntityTypeBuilder.create(MechanicalPistonBlockEntity::new, MECHANICAL_PISTON).build());
    public static final BlockEntityType<BuilderBlockEntity> BUILDER_ENTITY = ModSteam.be("builder",
            FabricBlockEntityTypeBuilder.create(BuilderBlockEntity::new, BUILDER).build());

    static Block registerPlainBlock(String name, java.util.function.Function<BlockBehaviour.Properties, Block> f,
                                            BlockBehaviour.Properties settings) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, name));
        return Registry.register(BuiltInRegistries.BLOCK, key, f.apply(settings.setId(key)));
    }

    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    entries.accept(MECHANICAL_PISTON);
                    entries.accept(BLUEPRINT);
                    entries.accept(BUILDER);
                });
    }
}
