package de.einfachgame.techcore.block;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.block.entity.CableConnectorBlockEntity;
import de.einfachgame.techcore.energy.EnergyConductor;
import de.einfachgame.techcore.registry.ModCables;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Kabelanschluss: ein kleiner Isolator, an den man mit der Kabeltrommel ein frei hängendes Kabel zu einem
 * anderen Anschluss legt. Er verbindet sich wie ein normales Kabel mit Nachbarn (Maschinen, Kabel), und über das
 * hängende Kabel mit dem anderen Anschluss. Der Isolator zeigt von der Fläche weg, auf die man ihn setzt.
 */
public class CableConnectorBlock extends BaseEntityBlock implements EnergyConductor {


    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        SHAPES.put(Direction.UP, Block.box(6, 0, 6, 10, 7, 10));
        SHAPES.put(Direction.DOWN, Block.box(6, 9, 6, 10, 16, 10));
        SHAPES.put(Direction.NORTH, Block.box(6, 6, 9, 10, 10, 16));
        SHAPES.put(Direction.SOUTH, Block.box(6, 6, 0, 10, 10, 7));
        SHAPES.put(Direction.WEST, Block.box(9, 6, 6, 16, 10, 10));
        SHAPES.put(Direction.EAST, Block.box(0, 6, 6, 7, 10, 10));
    }

    public CableConnectorBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(BlockStateProperties.FACING, Direction.UP));
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(BlockStateProperties.FACING, context.getClickedFace());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(BlockStateProperties.FACING));
    }

    @Override
    public int getTransferPerTick() {
        return TechCoreConfig.STRONG_CABLE_TRANSFER_PER_TICK;
    }

    /** Wo das Kabel am Isolator hängt (Spitze des Isolators). */
    public static Vec3 tip(BlockPos pos, Direction facing) {
        double out = -0.1; // Spitze des Isolators liegt unterhalb der Blockmitte
        return new Vec3(pos.getX() + 0.5 + facing.getStepX() * out,
                pos.getY() + 0.5 + facing.getStepY() * out,
                pos.getZ() + 0.5 + facing.getStepZ() * out);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CableConnectorBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (world.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModCables.CONNECTOR_ENTITY, CableConnectorBlockEntity::tick);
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
