package de.einfachgame.techcore.block;

import de.einfachgame.techcore.energy.EnergyConductor;
import de.einfachgame.techcore.energy.EnergyConnectable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Das TechCore-Kabel. Es verbindet sich automatisch mit allen Nachbarn,
 * die Energie nutzen (Kabel, Generator, Crusher, Kontrollpult).
 * Jede Verbindung sieht man als Arm am Kabel.
 */
public class CableBlock extends Block implements EnergyConductor {


    private static final VoxelShape CORE = Block.box(6, 6, 6, 10, 10, 10);

    /** Reihenfolge wie bei Direction: DOWN, UP, NORTH, SOUTH, WEST, EAST. */
    private static final VoxelShape[] ARMS = {
            Block.box(6, 0, 6, 10, 6, 10),
            Block.box(6, 10, 6, 10, 16, 10),
            Block.box(6, 6, 0, 10, 10, 6),
            Block.box(6, 6, 10, 10, 10, 16),
            Block.box(0, 6, 6, 6, 10, 10),
            Block.box(10, 6, 6, 16, 10, 10)
    };

    /** Alle 64 möglichen Formen (jede Richtung verbunden oder nicht). */
    private static final VoxelShape[] SHAPES = new VoxelShape[64];

    static {
        for (int mask = 0; mask < SHAPES.length; mask++) {
            VoxelShape shape = CORE;
            for (Direction direction : Direction.values()) {
                if ((mask & (1 << direction.ordinal())) != 0) {
                    shape = Shapes.or(shape, ARMS[direction.ordinal()]);
                }
            }
            SHAPES[mask] = shape;
        }
    }

    public CableBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any()
                .setValue(BlockStateProperties.NORTH, false)
                .setValue(BlockStateProperties.EAST, false)
                .setValue(BlockStateProperties.SOUTH, false)
                .setValue(BlockStateProperties.WEST, false)
                .setValue(BlockStateProperties.UP, false)
                .setValue(BlockStateProperties.DOWN, false));
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH,
                BlockStateProperties.WEST, BlockStateProperties.UP, BlockStateProperties.DOWN);
    }

    private static BooleanProperty propertyOf(Direction direction) {
        return switch (direction) {
            case NORTH -> BlockStateProperties.NORTH;
            case EAST -> BlockStateProperties.EAST;
            case SOUTH -> BlockStateProperties.SOUTH;
            case WEST -> BlockStateProperties.WEST;
            case UP -> BlockStateProperties.UP;
            case DOWN -> BlockStateProperties.DOWN;
        };
    }

    /** Beim Platzieren: sofort mit allen passenden Nachbarn verbinden. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState();
        for (Direction direction : Direction.values()) {
            BlockState neighbor = context.getLevel().getBlockState(context.getClickedPos().relative(direction));
            state = state.setValue(propertyOf(direction), neighbor.getBlock() instanceof EnergyConnectable);
        }
        return state;
    }

    /** Wenn sich ein Nachbar ändert (gesetzt oder abgebaut), passt sich die Verbindung an. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader world,
                                                   ScheduledTickAccess tickView, BlockPos pos,
                                                   Direction direction, BlockPos neighborPos,
                                                   BlockState neighborState, RandomSource random) {
        return state.setValue(propertyOf(direction), neighborState.getBlock() instanceof EnergyConnectable);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos,
                                         CollisionContext context) {
        int mask = 0;
        for (Direction direction : Direction.values()) {
            if (state.getValue(propertyOf(direction))) {
                mask |= 1 << direction.ordinal();
            }
        }
        return SHAPES[mask];
    }

    @Override
    protected void onPlace(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.Level world,
                           net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState old,
                           boolean moved) {
        super.onPlace(state, world, pos, old, moved);
        if (!old.is(state.getBlock())) {
            de.einfachgame.techcore.energy.EnergyNetwork.invalidate();
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(net.minecraft.world.level.block.state.BlockState state,
                                               net.minecraft.server.level.ServerLevel world,
                                               net.minecraft.core.BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
        de.einfachgame.techcore.energy.EnergyNetwork.invalidate();
    }
}
