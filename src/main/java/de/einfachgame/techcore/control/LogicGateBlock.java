package de.einfachgame.techcore.control;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SignalGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Logikmodul (digitale Steuerung): Eingänge links, rechts und hinten, Ausgang vorne (Pfeilrichtung).
 * Rechtsklick wechselt die Funktion: UND, ODER, XODER, NICHT (hinten), NUND, Speicher (links setzt, rechts löscht).
 */
public class LogicGateBlock extends Block {

    public enum Mode implements StringRepresentable {
        AND("and"), OR("or"), XOR("xor"), NOT("not"), NAND("nand"), LATCH("latch");

        private final String name;

        Mode(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final EnumProperty<Mode> MODE = EnumProperty.create("mode", Mode.class);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 3, 16);

    public LogicGateBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(BlockStateProperties.POWERED, false).setValue(MODE, Mode.AND));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.POWERED, MODE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // Wie ein Verstärker: Ausgang zeigt vom Spieler weg
        return this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader world, BlockPos pos) {
        return world.getBlockState(pos.below()).isFaceSturdy(world, pos.below(), Direction.UP);
    }

    /** Signal, das von der Seite "side" (vom Modul aus gesehen) hereinkommt. */
    private static int input(SignalGetter world, BlockPos pos, Direction side) {
        return world.getSignal(pos.relative(side), side);
    }

    private static boolean compute(BlockState state, Level world, BlockPos pos) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        // "facing" zeigt wie beim Verstärker zum Eingang; der Ausgang ist die Gegenseite
        boolean back = input(world, pos, facing) > 0;
        boolean left = input(world, pos, facing.getClockWise()) > 0;
        boolean right = input(world, pos, facing.getCounterClockWise()) > 0;
        boolean old = state.getValue(BlockStateProperties.POWERED);
        return switch (state.getValue(MODE)) {
            case AND -> left && right;
            case OR -> left || right || back;
            case XOR -> left ^ right;
            case NOT -> !back;
            case NAND -> !(left && right);
            case LATCH -> left || (old && !right);
        };
    }

    private void refresh(BlockState state, Level world, BlockPos pos) {
        boolean want = compute(state, world, pos);
        if (want != state.getValue(BlockStateProperties.POWERED)) {
            world.setBlock(pos, state.setValue(BlockStateProperties.POWERED, want), 3);
            Direction out = state.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite();
            world.updateNeighborsAt(pos.relative(out), this);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level world, BlockPos pos, Block block, Orientation orientation,
                                   boolean moved) {
        if (!state.canSurvive(world, pos)) {
            world.destroyBlock(pos, true);
            return;
        }
        refresh(state, world, pos);
    }

    @Override
    protected void onPlace(BlockState state, Level world, BlockPos pos, BlockState old, boolean moved) {
        refresh(state, world, pos);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter world, BlockPos pos, Direction direction) {
        return state.getValue(BlockStateProperties.POWERED)
                && state.getValue(BlockStateProperties.HORIZONTAL_FACING) == direction ? 15 : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter world, BlockPos pos, Direction direction) {
        return getSignal(state, world, pos, direction);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!world.isClientSide()) {
            Mode next = Mode.values()[(state.getValue(MODE).ordinal() + 1) % Mode.values().length];
            BlockState ns = state.setValue(MODE, next);
            world.setBlock(pos, ns, 3);
            refresh(ns, world, pos);
            player.sendOverlayMessage(Component.translatable("message.techcore.logic.mode",
                    Component.translatable("gui.techcore.logic." + next.getSerializedName())));
        }
        return InteractionResult.SUCCESS;
    }
}
