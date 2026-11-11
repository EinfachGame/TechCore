package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.block.ComputerBlock;
import de.einfachgame.techcore.block.RadioTowerBlock;
import de.einfachgame.techcore.block.entity.ComputerBlockEntity;
import de.einfachgame.techcore.block.entity.RadioTowerBlockEntity;
import de.einfachgame.techcore.computer.PcNetwork;
import de.einfachgame.techcore.computer.PcPayloads;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** PC und Funkmast. */
public final class ModComputers {

    private ModComputers() {
    }

    public static final Block COMPUTER = ModPipes.registerBlock("computer", ComputerBlock::new,
            BlockBehaviour.Properties.of().strength(2.0f).sound(SoundType.METAL).noOcclusion());
    public static final Block RADIO_TOWER = ModPipes.registerBlock("radio_tower", RadioTowerBlock::new,
            BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL).noOcclusion());

    public static final BlockEntityType<ComputerBlockEntity> COMPUTER_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "computer"),
            FabricBlockEntityTypeBuilder.create(ComputerBlockEntity::new, COMPUTER).build());
    public static final BlockEntityType<RadioTowerBlockEntity> TOWER_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "radio_tower"),
            FabricBlockEntityTypeBuilder.create(RadioTowerBlockEntity::new, RADIO_TOWER).build());

    public static void init() {
        PayloadTypeRegistry.serverboundPlay().register(PcPayloads.Action.ID, PcPayloads.Action.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(PcPayloads.State.ID, PcPayloads.State.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PcPayloads.Action.ID,
                (payload, context) -> {
                    try {
                        PcNetwork.handle(context.player(), payload);
                    } catch (RuntimeException e) {
                        // Ein Fehler bei einer Eingabe darf weder den Server noch den Spieler rauswerfen
                        de.einfachgame.techcore.TechCore.LOGGER.error("Fehler bei einer Eingabe (abgefangen)", e);
                    }
                });
        ServerLifecycleEvents.SERVER_STARTING.register(server -> PcNetwork.reset());
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    entries.accept(COMPUTER);
                    entries.accept(RADIO_TOWER);
                });
    }
}
