package de.einfachgame.techcore.farm;

import de.einfachgame.techcore.fluid.FluidConnectable;
import de.einfachgame.techcore.industry.IndustrialMachineBlock;
import de.einfachgame.techcore.industry.IndustrialMachineBlockEntity;
import de.einfachgame.techcore.registry.ModIndustry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Sprinkler. Wasser über Rohr oder Wasserquelle daneben. Rechtsklick: Zustand. */
public class SprinklerBlock extends IndustrialMachineBlock implements FluidConnectable {


    public SprinklerBlock(Properties settings) {
        super(settings);
    }


    @Override
    protected boolean hasMenu() {
        return false;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SprinklerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type, ModIndustry.SPRINKLER_ENTITY, IndustrialMachineBlockEntity::tick);
    }
}
