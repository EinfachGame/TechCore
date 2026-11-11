package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.ConveyorBlockEntity;
import de.einfachgame.techcore.registry.ModExtras;
import de.einfachgame.techcore.transport.BeltSegment;
import de.einfachgame.techcore.transport.Slope;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Das Förderband. Es schiebt Gegenstände, die darauf liegen, in Pfeilrichtung.
 * Es braucht keinen Strom. Am Ende gibt es die Gegenstände an eine Kiste oder
 * Maschine weiter, falls dort eine steht. Rechtsklick mit leerer Hand dreht es.
 *
 * Schräge (wie Vanilla-Schienen): Liegt eine Ebene höher direkt vor dem Band ein weiteres Band, wird dieses
 * Band zur Rampe nach oben. Liegt eine Ebene höher direkt dahinter ein Band, das hierher läuft, wird es zur
 * Rampe nach unten. Das prüft das Band selbst beim Setzen und danach regelmäßig.
 */
public class ConveyorBlock extends BaseEntityBlock implements BeltSegment {


    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 4, 16);
    public static final EnumProperty<Slope> SLOPE = EnumProperty.create("slope", Slope.class);

    public ConveyorBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH).setValue(SLOPE, Slope.FLAT));
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, SLOPE);
    }

    /** Das Band läuft in die Richtung, in die der Spieler beim Setzen schaut. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        return this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
                .setValue(SLOPE, computeSlope(context.getLevel(), context.getClickedPos(), facing));
    }

    /** Welche Schräge passt an dieser Stelle? (siehe Beschreibung oben) */
    public static Slope computeSlope(BlockGetter world, BlockPos pos, Direction facing) {
        if (world.getBlockState(pos.above()).getBlock() instanceof BeltSegment) {
            return Slope.FLAT; // kein Platz für eine Rampe
        }
        BlockState ahead = world.getBlockState(pos.relative(facing).above());
        if (ahead.getBlock() instanceof BeltSegment segment && segment.getFlow(ahead) != facing.getOpposite()) {
            return Slope.UP;
        }
        BlockState behind = world.getBlockState(pos.relative(facing.getOpposite()).above());
        if (behind.getBlock() instanceof BeltSegment segment && segment.getFlow(behind) == facing) {
            return Slope.DOWN;
        }
        return Slope.FLAT;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos,
                                         CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConveyorBlockEntity(pos, state);
    }

    /** Rechtsklick mit leerer Hand dreht das Band um eine Vierteldrehung. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                 BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!world.isClientSide()) {
            BlockState turned = state.cycle(BlockStateProperties.HORIZONTAL_FACING);
            world.setBlockAndUpdate(pos, turned.setValue(SLOPE,
                    computeSlope(world, pos, turned.getValue(BlockStateProperties.HORIZONTAL_FACING))));
        }
        return InteractionResult.SUCCESS;
    }

    /** Das Band rechnet nur auf dem Server. */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (world.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModExtras.CONVEYOR_ENTITY, ConveyorBlockEntity::tick);
    }

    @Override
    public Direction getFlow(BlockState state) {
        return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
    }
}
