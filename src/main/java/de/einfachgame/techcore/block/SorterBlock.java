package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.SorterBlockEntity;
import de.einfachgame.techcore.block.entity.PoweredMachineBlockEntity;
import de.einfachgame.techcore.registry.ModExtras;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Die Sortiermaschine trennt Gegenstände nach einem Filter. */
public class SorterBlock extends MachineBlock {


    public SorterBlock(Properties settings) {
        super(settings);
    }


    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SorterBlockEntity(pos, state);
    }

    /** Rechnet nur auf dem Server. */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (world.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModExtras.SORTER_ENTITY, PoweredMachineBlockEntity::tickMachine);
    }
}
