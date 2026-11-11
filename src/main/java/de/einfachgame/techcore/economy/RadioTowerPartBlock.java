package de.einfachgame.techcore.economy;

import de.einfachgame.techcore.block.RadioTowerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.BlockGetter;

/**
 * Oberer Teil des großen Funkmasts (Teil 1 = Mitte, Teil 2 = Spitze mit Antennen). Entsteht beim Setzen des Masts
 * von selbst. Wird ein Teil abgebaut, fällt der ganze Mast (der Mast selbst kommt als Item zurück).
 */
public class RadioTowerPartBlock extends Block {

    public static final IntegerProperty PART = IntegerProperty.create("part", 1, 2);
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 16, 14);

    public RadioTowerPartBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(PART, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader world, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighborPos, BlockState neighborState,
                                     RandomSource random) {
        if (direction == Direction.DOWN && !(neighborState.getBlock() instanceof RadioTowerBlock)
                && !(neighborState.getBlock() instanceof RadioTowerPartBlock)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    public BlockState playerWillDestroy(Level world, BlockPos pos, BlockState state, Player player) {
        // den Mast unten mit abbauen (dann gibt es das Item zurück)
        BlockPos base = pos.below(state.getValue(PART));
        if (!world.isClientSide() && world.getBlockState(base).getBlock() instanceof RadioTowerBlock) {
            world.destroyBlock(base, !player.isCreative());
        }
        return super.playerWillDestroy(world, pos, state, player);
    }
}
