package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.block.entity.ControlPanelBlockEntity;
import de.einfachgame.techcore.block.entity.CrusherBlockEntity;
import de.einfachgame.techcore.block.entity.GeneratorBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {

    private ModBlockEntities() {
    }

    public static final BlockEntityType<GeneratorBlockEntity> GENERATOR = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "generator"),
            FabricBlockEntityTypeBuilder.create(GeneratorBlockEntity::new, ModBlocks.GENERATOR).build());

    public static final BlockEntityType<CrusherBlockEntity> CRUSHER = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "crusher"),
            FabricBlockEntityTypeBuilder.create(CrusherBlockEntity::new, ModBlocks.CRUSHER).build());

    public static final BlockEntityType<ControlPanelBlockEntity> CONTROL_PANEL = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "control_panel"),
            FabricBlockEntityTypeBuilder.create(ControlPanelBlockEntity::new, ModBlocks.CONTROL_PANEL).build());

    public static void init() {
    }
}
