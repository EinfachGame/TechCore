package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.MotorWinchBlockEntity;
import de.einfachgame.techcore.energy.EnergyConnectable;
import de.einfachgame.techcore.registry.ModLifts;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Die Motorwinde: Winde mit eingebautem Elektromotor und Positionssteuerung. Sie braucht Strom aus dem Kabelnetz
 * (Energie je bewegtem Block). Rechtsklick öffnet die Steuerung mit Heben, Senken, Stopp und vier Haltepunkten
 * für den Aufzug.
 */
public class MotorWinchBlock extends AbstractWinchBlock implements EnergyConnectable {


    public MotorWinchBlock(Properties settings) {
        super(settings);
    }


    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MotorWinchBlockEntity(pos, state);
    }

    @Override
    protected void useWinch(Level world, BlockPos pos, Player player) {
        if (world.getBlockEntity(pos) instanceof MotorWinchBlockEntity winch) {
            player.openMenu(winch);
        }
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (world.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModLifts.MOTOR_WINCH_ENTITY, MotorWinchBlockEntity::tick);
    }
}
