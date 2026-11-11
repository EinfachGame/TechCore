package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.BeltBlockEntity;
import de.einfachgame.techcore.registry.ModTransport;
import de.einfachgame.techcore.transport.BeltKind;
import de.einfachgame.techcore.transport.BeltSegment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Grundlage aller neuen Förder-Bausteine. Alle haben eine Richtung (Pfeil), sind flach wie das
 * Förderband und teilen sich einen Block-Speicher. Rechtsklick mit leerer Hand dreht den Block.
 */
public abstract class BeltBlock extends BaseEntityBlock implements BeltSegment {

    private static final VoxelShape SLAB = Block.box(0, 0, 0, 16, 4, 16);

    private final BeltKind kind;

    protected BeltBlock(Properties settings, BeltKind kind) {
        super(settings);
        this.kind = kind;
        this.registerDefaultState(this.getStateDefinition().any()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    public BeltKind getKind() {
        return kind;
    }

    @Override
    public Direction getFlow(BlockState state) {
        return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }

    /** Der Pfeil zeigt in die Richtung, in die der Spieler beim Setzen schaut. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SLAB;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BeltBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                 BlockHitResult hit) {
        return interact(state, world, pos, player);
    }

    /** Rechtsklick. Standard: Mit leerer Hand drehen. Mit Gegenstand in der Hand normal weiterplatzieren. */
    protected InteractionResult interact(BlockState state, Level world, BlockPos pos, Player player) {
        if (!player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!world.isClientSide()) {
            world.setBlockAndUpdate(pos, state.cycle(BlockStateProperties.HORIZONTAL_FACING));
        }
        return InteractionResult.SUCCESS;
    }

    /** Alle Förder-Bausteine rechnen nur auf dem Server. */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (world.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModTransport.BELT_ENTITY, BeltBlockEntity::tick);
    }
}
