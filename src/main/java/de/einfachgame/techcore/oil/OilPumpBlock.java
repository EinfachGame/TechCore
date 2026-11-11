package de.einfachgame.techcore.oil;

import de.einfachgame.techcore.registry.ModOil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Öl-Pumpe (klein, 150 mB/0,5 s) und Ölbohrturm (groß, 400 mB/0,5 s). Rechtsklick: Zustand und Restmenge. */
public class OilPumpBlock extends OilMachineBlock {

    public final boolean big;

    public OilPumpBlock(boolean big, Properties settings) {
        super(settings);
        this.big = big;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OilPumpBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult use(Level world, BlockPos pos, Player player) {
        if (world instanceof ServerLevel server && world.getBlockEntity(pos) instanceof OilPumpBlockEntity be) {
            player.sendOverlayMessage(be.describe(server).copy().withStyle(ChatFormatting.GOLD));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        return ticker(world, type, ModOil.PUMP_ENTITY, OilPumpBlockEntity::tick);
    }
}
