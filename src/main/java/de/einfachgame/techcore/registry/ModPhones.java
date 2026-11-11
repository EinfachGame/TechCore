package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.block.PhoneBlock;
import de.einfachgame.techcore.block.entity.PhoneBlockEntity;
import de.einfachgame.techcore.phone.PhoneManager;
import de.einfachgame.techcore.phone.PhonePayloads;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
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

/** Telefone: Block, Speicher, Netzwerk-Nachrichten und die Telefonzentrale. */
public final class ModPhones {

    private ModPhones() {
    }

    public static final Block PHONE = ModPipes.registerBlock("phone", PhoneBlock::new,
            BlockBehaviour.Properties.of().strength(1.0f).sound(SoundType.STONE).noOcclusion());

    public static final BlockEntityType<PhoneBlockEntity> PHONE_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "phone"),
            FabricBlockEntityTypeBuilder.create(PhoneBlockEntity::new, PHONE).build());

    public static void init() {
        PayloadTypeRegistry.serverboundPlay().register(PhonePayloads.Action.ID, PhonePayloads.Action.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(PhonePayloads.State.ID, PhonePayloads.State.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(PhonePayloads.Line.ID, PhonePayloads.Line.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PhonePayloads.Action.ID,
                (payload, context) -> {
                    try {
                        PhoneManager.handle(context.player(), payload);
                    } catch (RuntimeException e) {
                        // Ein Fehler bei einer Eingabe darf weder den Server noch den Spieler rauswerfen
                        de.einfachgame.techcore.TechCore.LOGGER.error("Fehler bei einer Eingabe (abgefangen)", e);
                    }
                });
        ServerTickEvents.END_SERVER_TICK.register(PhoneManager::tick);
        ServerLifecycleEvents.SERVER_STARTING.register(server -> PhoneManager.reset());

        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> entries.accept(PHONE));
    }
}
