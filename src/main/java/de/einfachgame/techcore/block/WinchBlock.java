package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.WinchBlockEntity;
import de.einfachgame.techcore.mechanical.MechanicalPart;
import de.einfachgame.techcore.registry.ModLifts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Die Winde mit mechanischem Antrieb. Sie hängt an einer Welle oder einem Zahnrad. Die Drehrichtung bestimmt:
 * "rechts" holt das Seil ein (hebt), "links" gibt Seil aus (senkt). Je mehr Last, desto mehr Leistung braucht sie.
 * Rechtsklick zeigt den Zustand an. Ein Redstone-Signal wirkt als Bremse.
 */
public class WinchBlock extends AbstractWinchBlock implements MechanicalPart {


    public WinchBlock(Properties settings) {
        super(settings);
    }


    @Override
    public boolean connects(Level world, BlockPos pos, BlockState state, Direction side) {
        return true;
    }

    @Override
    public boolean isLeaf() {
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WinchBlockEntity(pos, state);
    }

    @Override
    protected void useWinch(Level world, BlockPos pos, Player player) {
        if (world.getBlockEntity(pos) instanceof WinchBlockEntity winch) {
            player.sendOverlayMessage(winch.describe());
        }
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (world.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModLifts.WINCH_ENTITY, WinchBlockEntity::tick);
    }
}
