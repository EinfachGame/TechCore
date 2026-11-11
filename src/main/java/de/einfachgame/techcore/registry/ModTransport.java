package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.block.BeltInletBlock;
import de.einfachgame.techcore.block.BeltOutletBlock;
import de.einfachgame.techcore.block.ControlConveyorBlock;
import de.einfachgame.techcore.block.FilterSwitchBlock;
import de.einfachgame.techcore.block.ItemShaftBlock;
import de.einfachgame.techcore.block.SplitterBlock;
import de.einfachgame.techcore.block.entity.BeltBlockEntity;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Registrierung der Fördertechnik (Phase 3): Steuerband, Verteiler, Filterweiche, Itemschacht,
 * Einlass und Auslass. Alle sechs teilen sich einen Block-Speicher-Typ.
 */
public final class ModTransport {

    private ModTransport() {
    }

    public static final Block CONTROL_CONVEYOR = registerBlock("control_conveyor", ControlConveyorBlock::new, belt());
    public static final Block SPLITTER = registerBlock("splitter", SplitterBlock::new, belt());
    public static final Block FILTER_SWITCH = registerBlock("filter_switch", FilterSwitchBlock::new, belt());
    public static final Block ITEM_SHAFT = registerBlock("item_shaft", ItemShaftBlock::new,
            BlockBehaviour.Properties.of().strength(1.5f).sound(SoundType.METAL).noOcclusion().noCollision());
    public static final Block BELT_INLET = registerBlock("belt_inlet", BeltInletBlock::new, belt());
    public static final Block BELT_OUTLET = registerBlock("belt_outlet", BeltOutletBlock::new, belt());

    public static final BlockEntityType<BeltBlockEntity> BELT_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "belt_machine"),
            FabricBlockEntityTypeBuilder.create(BeltBlockEntity::new,
                    CONTROL_CONVEYOR, SPLITTER, FILTER_SWITCH, ITEM_SHAFT, BELT_INLET, BELT_OUTLET).build());

    private static BlockBehaviour.Properties belt() {
        return BlockBehaviour.Properties.of().strength(1.5f).sound(SoundType.METAL).noOcclusion();
    }

    /** Registriert einen Block und gleichzeitig den passenden Gegenstand (BlockItem). */
    private static Block registerBlock(String name, Function<BlockBehaviour.Properties, Block> factory,
                                       BlockBehaviour.Properties settings) {
        Identifier id = Identifier.fromNamespaceAndPath(TechCore.MOD_ID, name);

        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        Block block = factory.apply(settings.setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        BlockItem item = new BlockItem(block,
                new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
        Registry.register(BuiltInRegistries.ITEM, itemKey, item);

        return block;
    }

    /** Wird beim Start aufgerufen: registriert alles und trägt die neuen Blöcke in den TechCore-Tab ein. */
    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    entries.accept(CONTROL_CONVEYOR);
                    entries.accept(SPLITTER);
                    entries.accept(FILTER_SWITCH);
                    entries.accept(ITEM_SHAFT);
                    entries.accept(BELT_INLET);
                    entries.accept(BELT_OUTLET);
                });
    }
}
