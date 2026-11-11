package de.einfachgame.techcore.control;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/**
 * Gleisbelegtmelder (Streckensignal): überwacht 16 Blöcke Strecke in Pfeilrichtung (3 breit). Solange dort ein Wagen
 * ist, gibt er Redstone. An eine Haltestelle davor angeschlossen hält er nachfolgende Züge an, bis der Abschnitt
 * frei ist - so fahren mehrere Züge auf einer Strecke, ohne zusammenzustoßen.
 */
public class TrackDetectorBlock extends Block {

    public static final int LENGTH = 16;

    public TrackDetectorBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(BlockStateProperties.POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                context.getHorizontalDirection());
    }

    @Override
    protected void onPlace(BlockState state, Level world, BlockPos pos, BlockState old, boolean moved) {
        world.scheduleTick(pos, this, 5);
    }

    @Override
    protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        world.scheduleTick(pos, this, 5);
        Direction d = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        BlockPos a = pos.relative(d).relative(d.getClockWise()).below();
        BlockPos b = pos.relative(d, LENGTH).relative(d.getCounterClockWise()).above(2);
        AABB box = new AABB(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ()).expandTowards(1, 1, 1);
        boolean occupied = !world.getEntitiesOfClass(AbstractMinecart.class, box, e -> e.isAlive()).isEmpty();
        if (occupied != state.getValue(BlockStateProperties.POWERED)) {
            world.setBlock(pos, state.setValue(BlockStateProperties.POWERED, occupied), 3);
        }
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
