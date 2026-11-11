package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.economy.AtmBlock;
import de.einfachgame.techcore.economy.Economy;
import de.einfachgame.techcore.economy.RadioTowerPartBlock;
import de.einfachgame.techcore.economy.SmartphoneItem;
import de.einfachgame.techcore.economy.UtilityMeterBlock;
import de.einfachgame.techcore.economy.UtilityMeterBlockEntity;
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

/** Wirtschaft: Bankautomat, Strom-/Wasserzähler, Smartphone, und der obere Teil des großen Funkmasts. */
public final class ModEconomy {

    private ModEconomy() {
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    public static final Block ATM = ModPipes.registerBlock("atm", AtmBlock::new, metal());
    public static final Block POWER_METER = ModPipes.registerBlock("power_meter", UtilityMeterBlock.Power::new, metal());
    public static final Block WATER_METER = ModPipes.registerBlock("water_meter", UtilityMeterBlock.Water::new, metal());
    public static final Block RADIO_TOWER_PART = ModConstruct.registerPlainBlock("radio_tower_part",
            RadioTowerPartBlock::new, BlockBehaviour.Properties.of().strength(3.0f).sound(SoundType.METAL)
                    .noOcclusion().noLootTable());

    public static final Item SMARTPHONE = ModIndustry.registerItem("smartphone", SmartphoneItem::new,
            new Item.Properties().stacksTo(1));

    public static final BlockEntityType<UtilityMeterBlockEntity> METER_ENTITY = ModSteam.be("utility_meter",
            FabricBlockEntityTypeBuilder.create(UtilityMeterBlockEntity::new, POWER_METER, WATER_METER).build());

    public static void init() {
        Economy.init();
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    entries.accept(SMARTPHONE);
                    entries.accept(ATM);
                    entries.accept(POWER_METER);
                    entries.accept(WATER_METER);
                });
    }
}
