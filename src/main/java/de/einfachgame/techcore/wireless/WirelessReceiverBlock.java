package de.einfachgame.techcore.wireless;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Funkempfänger: gibt ein Redstone-Signal (Stärke 15) aus, solange sein Kanal eingeschaltet ist. */
public class WirelessReceiverBlock extends WirelessBlock {


    public WirelessReceiverBlock(Properties settings) {
        super(settings);
    }


    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter world, BlockPos pos, Direction direction) {
        return state.getValue(BlockStateProperties.POWERED) ? 15 : 0;
    }
}
