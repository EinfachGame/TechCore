package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.registry.ModRails;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * Der Energiespeicher der Antriebsschiene. Alle 4 Ticks: Fährt eine Lore darüber, kostet das Strom. Die Schiene
 * ist "an" (beschleunigt), solange genug Strom da ist.
 */
public class DriveRailBlockEntity extends BlockEntity implements EnergyConsumer {

    private final EnergyBuffer energy = new EnergyBuffer(TechCoreConfig.DRIVE_RAIL_CAPACITY);
    private final EnergyMeter usedMeter = new EnergyMeter();
    private boolean starved = false;

    public DriveRailBlockEntity(BlockPos pos, BlockState state) {
        super(ModRails.DRIVE_RAIL_ENTITY, pos, state);
    }

    public static void tick(Level world, BlockPos pos, BlockState state, DriveRailBlockEntity be) {
        int used = 0;
        if (world.getGameTime() % 4 == 0) {
            int cost = 4; // 1 Strom pro Tick, solange eine Lore darüber fährt
            boolean cartHere = !world.getEntitiesOfClass(AbstractMinecart.class, new AABB(pos).inflate(0.2),
                    e -> true).isEmpty();
            boolean on;
            if (cartHere) {
                on = be.energy.getAmount() >= cost;
                if (on) {
                    be.energy.extract(cost);
                    used = cost;
                    be.setChanged();
                }
                be.starved = !on;
            } else {
                on = be.energy.getAmount() >= cost;
                be.starved = false;
            }
            if (state.hasProperty(PoweredRailBlock.POWERED) && state.getValue(PoweredRailBlock.POWERED) != on) {
                world.setBlock(pos, state.setValue(PoweredRailBlock.POWERED, on), Block.UPDATE_ALL);
            }
        }
        be.usedMeter.record(used);
    }

    @Override
    public EnergyBuffer getEnergyBuffer() {
        return energy;
    }

    @Override
    public int getUsedPerSecond() {
        return usedMeter.getPerSecond();
    }

    @Override
    public boolean isStarved() {
        return starved;
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Energie", energy.getAmount());
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        energy.setAmount(view.getIntOr("Energie", 0));
    }
}
