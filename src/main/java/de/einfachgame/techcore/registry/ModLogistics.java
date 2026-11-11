package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.item.LinkToolItem;
import de.einfachgame.techcore.logistics.ChuteBlock;
import de.einfachgame.techcore.logistics.ChuteBlockEntity;
import de.einfachgame.techcore.logistics.ControlBlockEntity;
import de.einfachgame.techcore.logistics.ItemCollectorBlock;
import de.einfachgame.techcore.logistics.ItemCollectorBlockEntity;
import de.einfachgame.techcore.logistics.LevelSwitchBlock;
import de.einfachgame.techcore.logistics.RedstoneTimerBlock;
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

/** Logistik und Steuerung: Item-Sammler, Rutsche, Taktgeber, Füllstandsschalter, Verbindungswerkzeug. */
public final class ModLogistics {

    private ModLogistics() {
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().strength(2.5f).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    public static final Block ITEM_COLLECTOR = ModPipes.registerBlock("item_collector", ItemCollectorBlock::new,
            metal().noOcclusion());
    public static final Block CHUTE = ModPipes.registerBlock("chute", ChuteBlock::new, metal().noOcclusion());
    public static final Block REDSTONE_TIMER = ModPipes.registerBlock("redstone_timer", RedstoneTimerBlock::new,
            BlockBehaviour.Properties.of().strength(1.0f).sound(SoundType.STONE));
    public static final Block LEVEL_SWITCH = ModPipes.registerBlock("level_switch", LevelSwitchBlock::new, metal());

    public static final Item LINK_TOOL = ModIndustry.registerItem("link_tool", LinkToolItem::new,
            new Item.Properties().stacksTo(1));

    public static final BlockEntityType<ItemCollectorBlockEntity> COLLECTOR_ENTITY = ModSteam.be("item_collector",
            FabricBlockEntityTypeBuilder.create(ItemCollectorBlockEntity::new, ITEM_COLLECTOR).build());
    public static final BlockEntityType<ChuteBlockEntity> CHUTE_ENTITY = ModSteam.be("chute",
            FabricBlockEntityTypeBuilder.create(ChuteBlockEntity::new, CHUTE).build());
    public static final BlockEntityType<ControlBlockEntity> CONTROL_ENTITY = ModSteam.be("control",
            FabricBlockEntityTypeBuilder.create(ControlBlockEntity::new, REDSTONE_TIMER, LEVEL_SWITCH).build());

    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    entries.accept(LINK_TOOL);
                    entries.accept(ITEM_COLLECTOR);
                    entries.accept(CHUTE);
                    entries.accept(REDSTONE_TIMER);
                    entries.accept(LEVEL_SWITCH);
                });
    }
}
