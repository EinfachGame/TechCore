package de.einfachgame.techcore.construct;

import de.einfachgame.techcore.mechanical.MechanicalPart;
import de.einfachgame.techcore.registry.ModConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/** Mechanischer Kolben: Kopf zeigt vom Spieler weg (wie ein Vanilla-Kolben), Welle kommt von hinten. */
public class MechanicalPistonBlock extends BaseEntityBlock implements MechanicalPart {


    public MechanicalPistonBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(BlockStateProperties.FACING, Direction.NORTH));
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(BlockStateProperties.FACING, context.getNearestLookingDirection());
    }

    @Override
    public boolean connects(Level world, BlockPos pos, BlockState state, Direction side) {
        return side == state.getValue(BlockStateProperties.FACING).getOpposite();
    }

    @Override
    public boolean isLeaf() {
        return true;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof MechanicalPistonBlockEntity be) {
            java.util.List<Component> lines = new java.util.ArrayList<>();
            be.appendDiagnosis(lines);
            player.sendOverlayMessage(Component.empty().append(getName()).append(": ").append(be.machineStatus().text())
                    .append(" – ").append(lines.get(0)));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MechanicalPistonBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type, ModConstruct.PISTON_ENTITY, MechanicalPistonBlockEntity::tick);
    }
}
