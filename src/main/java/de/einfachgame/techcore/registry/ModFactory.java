package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.crafting.FurnaceRecipes;
import de.einfachgame.techcore.factory.AssemblerBlockEntity;
import de.einfachgame.techcore.factory.DeployerBlockEntity;
import de.einfachgame.techcore.factory.FactoryMachineBlock;
import de.einfachgame.techcore.factory.FactoryRecipes;
import de.einfachgame.techcore.factory.MixerBlockEntity;
import de.einfachgame.techcore.factory.PackageItem;
import de.einfachgame.techcore.factory.PackagerBlockEntity;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Produktion: Mischer, Montagemaschine, Verpackungsmaschine, Einsetzer und die Zwischenprodukte. */
public final class ModFactory {

    private ModFactory() {
    }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    private static Item item(String name) {
        return ModIndustry.registerItem(name, Item::new, new Item.Properties());
    }

    public static final Item STEEL_BLEND = item("steel_blend");
    public static final Item STEEL_INGOT = item("steel_ingot");
    public static final Item STEEL_SHEET = item("steel_sheet");
    public static final Item BRONZE_BLEND = item("bronze_blend");
    public static final Item BRONZE_INGOT = item("bronze_ingot");
    public static final Item BRONZE_GEAR = item("bronze_gear");
    public static final Item MACHINE_PART = item("machine_part");
    public static final Item CONTROL_BOARD = item("control_board");
    public static final Item PACKAGE = ModIndustry.registerItem("package", PackageItem::new,
            new Item.Properties().stacksTo(16));

    public static final Block MIXER = ModPipes.registerBlock("mixer",
            p -> new FactoryMachineBlock(p, MixerBlockEntity::new, () -> ModFactory.MIXER_ENTITY), machine());
    public static final Block ASSEMBLER = ModPipes.registerBlock("assembler",
            p -> new FactoryMachineBlock(p, AssemblerBlockEntity::new, () -> ModFactory.ASSEMBLER_ENTITY), machine());
    public static final Block PACKAGER = ModPipes.registerBlock("packager",
            p -> new FactoryMachineBlock(p, PackagerBlockEntity::new, () -> ModFactory.PACKAGER_ENTITY), machine());
    public static final Block DEPLOYER = ModPipes.registerBlock("deployer",
            p -> new FactoryMachineBlock(p, DeployerBlockEntity::new, () -> ModFactory.DEPLOYER_ENTITY), machine());

    public static final BlockEntityType<MixerBlockEntity> MIXER_ENTITY = ModSteam.be("mixer",
            FabricBlockEntityTypeBuilder.create(MixerBlockEntity::new, MIXER).build());
    public static final BlockEntityType<AssemblerBlockEntity> ASSEMBLER_ENTITY = ModSteam.be("assembler",
            FabricBlockEntityTypeBuilder.create(AssemblerBlockEntity::new, ASSEMBLER).build());
    public static final BlockEntityType<PackagerBlockEntity> PACKAGER_ENTITY = ModSteam.be("packager",
            FabricBlockEntityTypeBuilder.create(PackagerBlockEntity::new, PACKAGER).build());
    public static final BlockEntityType<DeployerBlockEntity> DEPLOYER_ENTITY = ModSteam.be("deployer",
            FabricBlockEntityTypeBuilder.create(DeployerBlockEntity::new, DEPLOYER).build());

    public static void init() {
        FactoryRecipes.init();
        FurnaceRecipes.register(STEEL_BLEND, STEEL_INGOT);
        FurnaceRecipes.register(BRONZE_BLEND, BRONZE_INGOT);
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    for (Block b : new Block[]{MIXER, ASSEMBLER, PACKAGER, DEPLOYER}) {
                        entries.accept(b);
                    }
                    for (Item i : new Item[]{STEEL_BLEND, STEEL_INGOT, STEEL_SHEET, BRONZE_BLEND, BRONZE_INGOT,
                            BRONZE_GEAR, MACHINE_PART, CONTROL_BOARD, PACKAGE}) {
                        entries.accept(i);
                    }
                });
    }
}
