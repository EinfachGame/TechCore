package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.MechanicalPressBlockEntity;
import de.einfachgame.techcore.registry.ModMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Die Mechanische Presse: presst viele kleine Teile zu einem größeren Gegenstand. Braucht Drehung statt Strom. */
public class MechanicalPressBlock extends MechanicalRecipeMachineBlock {


    public MechanicalPressBlock(Properties settings) {
        super(settings);
    }


    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MechanicalPressBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (world.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModMachines.PRESS_ENTITY, MechanicalPressBlockEntity::tick);
    }
}
