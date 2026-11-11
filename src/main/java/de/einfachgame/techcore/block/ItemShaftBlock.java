package de.einfachgame.techcore.block;

import de.einfachgame.techcore.transport.BeltKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Itemschacht: ein Rahmen ohne Boden, durch den Gegenstände nach oben (oder unten) wandern.
 * Rechtsklick mit leerer Hand schaltet zwischen oben und unten um, Schleichen und Rechtsklick dreht
 * den Ausgang. Der Ausgang liegt am obersten (oder untersten) Schachtblock in Pfeilrichtung.
 */
public class ItemShaftBlock extends BeltBlock {


    private static final VoxelShape FRAME = Block.box(2, 0, 2, 14, 16, 14);

    public ItemShaftBlock(Properties settings) {
        super(settings, BeltKind.SHAFT);
        this.registerDefaultState(this.defaultBlockState().setValue(BlockStateProperties.UP, true));
    }


    /** Für Bänder, die auf einen Schacht zulaufen, gilt der Schacht als "nach oben": Er nimmt von allen Seiten an. */
    @Override
    public Direction getFlow(BlockState state) {
        return Direction.UP;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlockStateProperties.UP);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return FRAME;
    }

    @Override
    protected InteractionResult interact(BlockState state, Level world, BlockPos pos, Player player) {
        if (player.getMainHandItem().isEmpty() && !player.isShiftKeyDown()) {
            if (!world.isClientSide()) {
                BlockState next = state.cycle(BlockStateProperties.UP);
                world.setBlockAndUpdate(pos, next);
                player.sendOverlayMessage(Component.translatable(next.getValue(BlockStateProperties.UP)
                        ? "message.techcore.shaft.up" : "message.techcore.shaft.down"));
            }
            return InteractionResult.SUCCESS;
        }
        return super.interact(state, world, pos, player);
    }
}
