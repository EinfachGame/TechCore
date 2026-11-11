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

/** Holzfäller. Vorderseite zum Baumstamm. Rechtsklick: Inventar (Setzlinge hinein, Holz heraus). */
public class TreeCutterBlock extends IndustrialMachineBlock implements EnergyConnectable {


    public TreeCutterBlock(Properties settings) {
        super(settings);
    }


    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TreeCutterBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type, ModIndustry.TREE_CUTTER_ENTITY, IndustrialMachineBlockEntity::tick);
    }
}
