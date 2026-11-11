package de.einfachgame.techcore.farm;

import de.einfachgame.techcore.energy.EnergyConnectable;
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

/** Erntemaschine. Rechtsklick: Ernte-Inventar. Schleichen + Rechtsklick: Zustand. Redstone schaltet aus. */
public class HarvesterBlock extends IndustrialMachineBlock implements EnergyConnectable {


    public HarvesterBlock(Properties settings) {
        super(settings);
    }


    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HarvesterBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type, ModIndustry.HARVESTER_ENTITY, IndustrialMachineBlockEntity::tick);
    }
}
