package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.security.CodeChestBlock;
import de.einfachgame.techcore.security.CodeChestBlockEntity;
import de.einfachgame.techcore.security.CodeDoorBlock;
import de.einfachgame.techcore.security.CodeDoorBlockEntity;
import de.einfachgame.techcore.security.KeypadNet;
import de.einfachgame.techcore.security.KeypadPayloads;
import de.einfachgame.techcore.security.NukeBlock;
import de.einfachgame.techcore.security.NukeBlockEntity;
import de.einfachgame.techcore.security.NukeExplosion;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.PushReaction;

/** Sicherheit: Zahlencode-Kisten, Zahlencode-Türen, Atombombe (0.18). */
public final class ModSecurity {

    private ModSecurity() {
    }

    private static BlockBehaviour.Properties safe(float resistance) {
        return BlockBehaviour.Properties.of().strength(5.0f, resistance).sound(SoundType.METAL)
                .requiresCorrectToolForDrops().pushReaction(PushReaction.IMMOVEABLE);
    }

    public static final Block CODE_CHEST = ModPipes.registerBlock("code_chest", s -> new CodeChestBlock(27, s),
            safe(1200f).noOcclusion());
    public static final Block INDUSTRIAL_CODE_CHEST = ModPipes.registerBlock("industrial_code_chest",
            s -> new CodeChestBlock(54, s), safe(1200f).noOcclusion());

    private static Block door(String name, boolean factory, float resistance) {
        Identifier id = Identifier.fromNamespaceAndPath(TechCore.MOD_ID, name);
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
        Block block = new CodeDoorBlock(BlockSetType.IRON, factory, safe(resistance).noOcclusion().setId(key));
        Registry.register(BuiltInRegistries.BLOCK, key, block);
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Registry.register(BuiltInRegistries.ITEM, itemKey,
                new DoubleHighBlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        return block;
    }

    public static final Block CODE_DOOR = door("code_door", false, 600f);
    public static final Block INDUSTRIAL_CODE_DOOR = door("industrial_code_door", false, 1200f);
    public static final Block REINFORCED_CODE_DOOR = door("reinforced_code_door", false, 3600f);
    public static final Block FACTORY_CODE_DOOR = door("factory_code_door", true, 1200f);

    public static final Block NUKE = ModPipes.registerBlock("nuke", NukeBlock::new, safe(1200f));

    public static final BlockEntityType<CodeChestBlockEntity> CODE_CHEST_ENTITY = ModSteam.be("code_chest",
            FabricBlockEntityTypeBuilder.create(CodeChestBlockEntity::new, CODE_CHEST, INDUSTRIAL_CODE_CHEST).build());
    public static final BlockEntityType<CodeDoorBlockEntity> CODE_DOOR_ENTITY = ModSteam.be("code_door",
            FabricBlockEntityTypeBuilder.create(CodeDoorBlockEntity::new, CODE_DOOR, INDUSTRIAL_CODE_DOOR,
                    REINFORCED_CODE_DOOR, FACTORY_CODE_DOOR).build());
    public static final BlockEntityType<NukeBlockEntity> NUKE_ENTITY = ModSteam.be("nuke",
            FabricBlockEntityTypeBuilder.create(NukeBlockEntity::new, NUKE).build());

    public static void init() {
        PayloadTypeRegistry.clientboundPlay().register(KeypadPayloads.Open.ID, KeypadPayloads.Open.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(KeypadPayloads.Action.ID, KeypadPayloads.Action.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(KeypadPayloads.Action.ID, (payload, context) -> {
            try {
                KeypadNet.handle(context.player(), payload);
            } catch (RuntimeException e) {
                TechCore.LOGGER.error("Zahlenschloss: Fehler bei einer Eingabe (abgefangen)", e);
            }
        });
        ServerTickEvents.END_LEVEL_TICK.register(NukeExplosion::tickAll);
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    for (Block b : new Block[]{CODE_CHEST, INDUSTRIAL_CODE_CHEST, CODE_DOOR, INDUSTRIAL_CODE_DOOR,
                            REINFORCED_CODE_DOOR, FACTORY_CODE_DOOR, NUKE}) {
                        entries.accept(b);
                    }
                });
    }
}
