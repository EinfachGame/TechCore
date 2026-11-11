package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.MechanicalDrillBlockEntity;
import de.einfachgame.techcore.mechanical.MechanicalPart;
import de.einfachgame.techcore.registry.ModMachines;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Die Bohrmaschine. Die Bohrfläche (mit der Spirale) zeigt in die Bohrrichtung. Beim Setzen bohrt sie in den Block
 * hinein, den du anklickst: Auf den Boden gesetzt bohrt sie nach unten. Hocken und Rechtsklick dreht sie weiter,
 * Rechtsklick öffnet das Lager. Der Antrieb (Welle oder Zahnrad) kann an jeder Seite außer der Bohrfläche anliegen.
 * Sie braucht viel Leistung: Die Handkurbel reicht nicht, ein Elektromotor schon.
 */
public class MechanicalDrillBlock extends BaseEntityBlock implements MechanicalPart {

    /** Bohrt sie gerade? Dann dreht sich der Bohrkopf (eigenes Modell mit bewegter Textur). */
    public static final BooleanProperty RUNNING = BooleanProperty.create("running");

    /** Namen der Richtungen in der Reihenfolge von Direction: unten, oben, Norden, Süden, Westen, Osten. */
    private static final String[] DIRECTION_KEYS = {"down", "up", "north", "south", "west", "east"};

    public MechanicalDrillBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(BlockStateProperties.FACING, Direction.DOWN)
                .setValue(RUNNING, false));
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.FACING, RUNNING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(BlockStateProperties.FACING, context.getClickedFace().getOpposite());
    }

    @Override
    public boolean connects(Level world, BlockPos pos, BlockState state, Direction side) {
        // Die Antriebswelle kommt nur von hinten. Seitlich nur zu Nachbar-Bohrmaschinen des Bohrkopfs.
        Direction facing = state.getValue(BlockStateProperties.FACING);
        if (side == facing.getOpposite()) {
            return true;
        }
        BlockState neighbor = world.getBlockState(pos.relative(side));
        return side != facing && groupsWith(state, neighbor);
    }

    /** Bohrmaschinen nebeneinander mit gleicher Bohrrichtung teilen sich den Antrieb (ein Bohrkopf). */
    @Override
    public boolean groupsWith(BlockState state, BlockState other) {
        return other.getBlock() instanceof MechanicalDrillBlock
                && other.getValue(BlockStateProperties.FACING) == state.getValue(BlockStateProperties.FACING);
    }

    @Override
    public boolean isLeaf() {
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MechanicalDrillBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                 BlockHitResult hit) {
        if (!world.isClientSide()) {
            if (player.isShiftKeyDown()) {
                Direction[] all = Direction.values();
                Direction next = all[(state.getValue(BlockStateProperties.FACING).ordinal() + 1) % all.length];
                world.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.FACING, next));
                player.sendOverlayMessage(Component.translatable("message.techcore.drill.facing",
                        Component.translatable("gui.techcore.mover.dir." + DIRECTION_KEYS[next.ordinal()])));
            } else if (world.getBlockEntity(pos) instanceof MechanicalDrillBlockEntity drill) {
                player.openMenu(drill);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (world.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModMachines.DRILL_ENTITY, MechanicalDrillBlockEntity::tick);
    }
}
