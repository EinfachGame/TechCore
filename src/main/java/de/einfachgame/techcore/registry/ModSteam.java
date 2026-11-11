package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.fluid.FluidPipeBlock;
import de.einfachgame.techcore.fluid.FluidPipeBlockEntity;
import de.einfachgame.techcore.fluid.TankBlock;
import de.einfachgame.techcore.fluid.TankBlockEntity;
import de.einfachgame.techcore.steam.BoilerBlock;
import de.einfachgame.techcore.steam.BoilerBlockEntity;
import de.einfachgame.techcore.steam.GaugeBlock;
import de.einfachgame.techcore.steam.HeaterBlock;
import de.einfachgame.techcore.steam.HeaterBlockEntity;
import de.einfachgame.techcore.steam.PumpBlock;
import de.einfachgame.techcore.steam.PumpBlockEntity;
import de.einfachgame.techcore.steam.SteamEngineBlock;
import de.einfachgame.techcore.steam.SteamEngineBlockEntity;
import de.einfachgame.techcore.steam.SteamTurbineBlock;
import de.einfachgame.techcore.steam.SteamTurbineBlockEntity;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Flüssigkeiten und Dampf: Rohre, Tank, Pumpe, Kessel, Dampfmaschine, Turbine, Heizung, Manometer. */
public final class ModSteam {

    private ModSteam() {
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    public static final Block FLUID_PIPE = ModPipes.registerBlock("fluid_pipe", FluidPipeBlock::new,
            BlockBehaviour.Properties.of().strength(1.5f).sound(SoundType.COPPER).noOcclusion());
    public static final Block TANK = ModPipes.registerBlock("tank", TankBlock::new,
            metal().noOcclusion().isValidSpawn((s, l, p, e) -> false).isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false)
                    .isViewBlocking((s, l, p, a) -> false));
    public static final Block PUMP = ModPipes.registerBlock("pump", PumpBlock::new, metal());
    public static final Block BOILER = ModPipes.registerBlock("boiler", BoilerBlock::new,
            metal().lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 13 : 0));
    public static final Block STEAM_ENGINE = ModPipes.registerBlock("steam_engine", SteamEngineBlock::new, metal());
    public static final Block STEAM_TURBINE = ModPipes.registerBlock("steam_turbine", SteamTurbineBlock::new, metal());
    public static final Block HEATER = ModPipes.registerBlock("heater", HeaterBlock::new, metal());
    public static final Block GAUGE = ModPipes.registerBlock("gauge", GaugeBlock::new,
            BlockBehaviour.Properties.of().strength(1.5f).sound(SoundType.COPPER).noOcclusion());

    public static final BlockEntityType<FluidPipeBlockEntity> FLUID_PIPE_ENTITY = be("fluid_pipe",
            FabricBlockEntityTypeBuilder.create(FluidPipeBlockEntity::new, FLUID_PIPE).build());
    public static final BlockEntityType<TankBlockEntity> TANK_ENTITY = be("tank",
            FabricBlockEntityTypeBuilder.create(TankBlockEntity::new, TANK).build());
    public static final BlockEntityType<PumpBlockEntity> PUMP_ENTITY = be("pump",
            FabricBlockEntityTypeBuilder.create(PumpBlockEntity::new, PUMP).build());
    public static final BlockEntityType<BoilerBlockEntity> BOILER_ENTITY = be("boiler",
            FabricBlockEntityTypeBuilder.create(BoilerBlockEntity::new, BOILER).build());
    public static final BlockEntityType<SteamEngineBlockEntity> STEAM_ENGINE_ENTITY = be("steam_engine",
            FabricBlockEntityTypeBuilder.create(SteamEngineBlockEntity::new, STEAM_ENGINE).build());
    public static final BlockEntityType<SteamTurbineBlockEntity> STEAM_TURBINE_ENTITY = be("steam_turbine",
            FabricBlockEntityTypeBuilder.create(SteamTurbineBlockEntity::new, STEAM_TURBINE).build());
    public static final BlockEntityType<HeaterBlockEntity> HEATER_ENTITY = be("heater",
            FabricBlockEntityTypeBuilder.create(HeaterBlockEntity::new, HEATER).build());

    static <T extends BlockEntity> BlockEntityType<T> be(String name, BlockEntityType<T> type) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, name), type);
    }

    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    entries.accept(FLUID_PIPE);
                    entries.accept(TANK);
                    entries.accept(PUMP);
                    entries.accept(BOILER);
                    entries.accept(HEATER);
                    entries.accept(STEAM_ENGINE);
                    entries.accept(STEAM_TURBINE);
                    entries.accept(GAUGE);
                });
    }
}
