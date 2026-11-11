package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.MotorBlockEntity;
import de.einfachgame.techcore.energy.EnergyConnectable;
import de.einfachgame.techcore.registry.ModMechanics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Der Elektromotor wandelt elektrische Energie in Drehung um (1 Energie pro Tick je Leistungseinheit
 * unter Last). Kabel verbinden sich mit ihm. Ein Redstone-Signal schaltet ihn aus.
 */
public class MotorBlock extends SourceBlock implements EnergyConnectable {


    public MotorBlock(Properties settings) {
        super(settings);
    }


    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MotorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (world.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModMechanics.MOTOR_ENTITY, MotorBlockEntity::tick);
    }
}
