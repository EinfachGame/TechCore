package de.einfachgame.techcore.steam;

import de.einfachgame.techcore.energy.EnergyConnectable;
import de.einfachgame.techcore.fluid.FluidConnectable;
import de.einfachgame.techcore.industry.IndustrialMachineBlock;
import de.einfachgame.techcore.industry.IndustrialMachineBlockEntity;
import de.einfachgame.techcore.registry.ModSteam;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Pumpe: über Wasser oder Lava setzen. Rechtsklick zeigt den Zustand. */
public class PumpBlock extends IndustrialMachineBlock implements EnergyConnectable, FluidConnectable {


    public PumpBlock(Properties settings) {
        super(settings);
    }


    @Override
    protected boolean hasMenu() {
        return false;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PumpBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type, ModSteam.PUMP_ENTITY, IndustrialMachineBlockEntity::tick);
    }
}
