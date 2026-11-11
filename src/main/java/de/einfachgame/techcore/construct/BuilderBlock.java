package de.einfachgame.techcore.construct;

import de.einfachgame.techcore.energy.EnergyConnectable;
import de.einfachgame.techcore.industry.IndustrialMachineBlock;
import de.einfachgame.techcore.industry.IndustrialMachineBlockEntity;
import de.einfachgame.techcore.registry.ModConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Bauroboter: Blaupause + Material hinein, er baut vor sich. Schleichen + Rechtsklick: Fortschritt. */
public class BuilderBlock extends IndustrialMachineBlock implements EnergyConnectable {


    public BuilderBlock(Properties settings) {
        super(settings);
    }


    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BuilderBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type, ModConstruct.BUILDER_ENTITY, IndustrialMachineBlockEntity::tick);
    }
}
