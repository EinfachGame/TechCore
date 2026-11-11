package de.einfachgame.techcore.registry;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.block.GearshiftBlock;
import de.einfachgame.techcore.control.CartLoaderBlock;
import de.einfachgame.techcore.control.CounterBlock;
import de.einfachgame.techcore.control.CounterBlockEntity;
import de.einfachgame.techcore.control.LogicGateBlock;
import de.einfachgame.techcore.control.MotionSensorBlock;
import de.einfachgame.techcore.control.TrackDetectorBlock;
import de.einfachgame.techcore.factory.CondenserBlockEntity;
import de.einfachgame.techcore.factory.FlowMeterBlockEntity;
import de.einfachgame.techcore.factory.FluidMachineBlock;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Steuerung, Messen, Züge und Flüssigkeiten (Erweiterung 0.14). */
public final class ModControl {

    private ModControl() {
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().strength(2.5f).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    public static final Block GEARSHIFT = ModPipes.registerBlock("gearshift", GearshiftBlock::new,
            metal().noOcclusion());
    public static final Block LOGIC_GATE = ModPipes.registerBlock("logic_gate", LogicGateBlock::new,
            BlockBehaviour.Properties.of().strength(0.5f).sound(SoundType.STONE));
    public static final Block MOTION_SENSOR = ModPipes.registerBlock("motion_sensor", MotionSensorBlock::new, metal());
    public static final Block ITEM_COUNTER = ModPipes.registerBlock("item_counter", CounterBlock::new, metal());
    public static final Block CART_LOADER = ModPipes.registerBlock("cart_loader", CartLoaderBlock::new, metal());
    public static final Block TRACK_DETECTOR = ModPipes.registerBlock("track_detector", TrackDetectorBlock::new,
            metal());
    public static final Block CONDENSER = ModPipes.registerBlock("condenser",
            p -> new FluidMachineBlock(p, CondenserBlockEntity::new, () -> ModControl.CONDENSER_ENTITY), metal());
    public static final Block BEARING = ModPipes.registerBlock("bearing", de.einfachgame.techcore.construct.BearingBlock::new, metal());
    public static final Block FLOW_METER = ModPipes.registerBlock("flow_meter",
            p -> new FluidMachineBlock(p, FlowMeterBlockEntity::new, () -> ModControl.FLOW_METER_ENTITY), metal());

    public static final BlockEntityType<CounterBlockEntity> COUNTER_ENTITY = ModSteam.be("item_counter",
            FabricBlockEntityTypeBuilder.create(CounterBlockEntity::new, ITEM_COUNTER).build());
    public static final BlockEntityType<CondenserBlockEntity> CONDENSER_ENTITY = ModSteam.be("condenser",
            FabricBlockEntityTypeBuilder.create(CondenserBlockEntity::new, CONDENSER).build());
    public static final BlockEntityType<FlowMeterBlockEntity> FLOW_METER_ENTITY = ModSteam.be("flow_meter",
            FabricBlockEntityTypeBuilder.create(FlowMeterBlockEntity::new, FLOW_METER).build());

    public static void init() {
        CreativeModeTabEvents.modifyOutputEvent(
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "main")))
                .register(entries -> {
                    for (Block b : new Block[]{GEARSHIFT, LOGIC_GATE, MOTION_SENSOR, ITEM_COUNTER, CART_LOADER,
                            TRACK_DETECTOR, CONDENSER, FLOW_METER, BEARING}) {
                        entries.accept(b);
                    }
                });
    }
}
