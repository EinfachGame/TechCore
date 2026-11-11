package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.MechanicalSawBlockEntity;
import de.einfachgame.techcore.registry.ModMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Die Mechanische Säge: sägt Baumstämme zu Brettern und Bretter zu Stöcken. Braucht Drehung statt Strom. */
public class MechanicalSawBlock extends MechanicalRecipeMachineBlock {


    public MechanicalSawBlock(Properties settings) {
        super(settings);
    }


    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MechanicalSawBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (world.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModMachines.SAW_ENTITY, MechanicalSawBlockEntity::tick);
    }
}
