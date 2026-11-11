package de.einfachgame.techcore.train;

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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Blocksignal. Neben das Gleis stellen, Blick in Fahrtrichtung beim Setzen. Es überwacht die nächsten 24 Blöcke
 * geradeaus (Gleis neben dem Signal): Steht oder fährt dort ein Wagen, zeigt es Rot, sonst Grün. Ein
 * Redstone-Signal schaltet es von Hand auf Rot. TechCore-Loks halten vor Rot von selbst (Zugsicherung).
 * Mit mehreren Signalen hintereinander können mehrere Züge auf einer Strecke fahren, ohne zusammenzustoßen.
 */
public class SignalBlock extends Block {

    public static final BooleanProperty CLEAR = BooleanProperty.create("clear");
    public static final int LENGTH = 24;
    private static final VoxelShape SHAPE = Block.box(6, 0, 6, 10, 16, 10);

    public SignalBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH).setValue(CLEAR, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, CLEAR);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                context.getHorizontalDirection());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void onPlace(BlockState state, Level world, BlockPos pos, BlockState old, boolean moved) {
        world.scheduleTick(pos, this, 2);
    }

    @Override
    protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        boolean clear = !world.hasNeighborSignal(pos) && !occupied(world, pos,
                state.getValue(BlockStateProperties.HORIZONTAL_FACING));
        if (clear != state.getValue(CLEAR)) {
            world.setBlockAndUpdate(pos, state.setValue(CLEAR, clear));
        }
        world.scheduleTick(pos, this, 10);
    }

    private static boolean occupied(Level world, BlockPos pos, Direction facing) {
        BlockPos start = pos.relative(facing);
        BlockPos end = pos.relative(facing, LENGTH);
        double minX = Math.min(start.getX(), end.getX()) - (facing.getAxis() == Direction.Axis.X ? 0 : 1.5);
        double maxX = Math.max(start.getX(), end.getX()) + 1 + (facing.getAxis() == Direction.Axis.X ? 0 : 1.5);
        double minZ = Math.min(start.getZ(), end.getZ()) - (facing.getAxis() == Direction.Axis.Z ? 0 : 1.5);
        double maxZ = Math.max(start.getZ(), end.getZ()) + 1 + (facing.getAxis() == Direction.Axis.Z ? 0 : 1.5);
        AABB box = new AABB(minX, pos.getY() - 1, minZ, maxX, pos.getY() + 2, maxZ);
        return !world.getEntitiesOfClass(AbstractMinecart.class, box, AbstractMinecart::isAlive).isEmpty();
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    /** Gibt bei Rot ein Redstone-Signal nach unten ab (zum Beispiel für Weichen oder Haltepunkte). */
    @Override
    protected int getSignal(BlockState state, BlockGetter world, BlockPos pos, Direction direction) {
        return direction == Direction.UP && !state.getValue(CLEAR) ? 15 : 0;
    }
}
