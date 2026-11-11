package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.MechanicalMillBlockEntity;
import de.einfachgame.techcore.registry.ModMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Die Mechanische Mühle: mahlt Knochen, Pflanzen und Stein. Braucht Drehung statt Strom. */
public class MechanicalMillBlock extends MechanicalRecipeMachineBlock {


    public MechanicalMillBlock(Properties settings) {
        super(settings);
    }


    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MechanicalMillBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (world.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModMachines.MILL_ENTITY, MechanicalMillBlockEntity::tick);
    }
}
