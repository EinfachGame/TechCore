package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.MechanicalArmBlockEntity;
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
import net.minecraft.world.phys.BlockHitResult;

/**
 * Der Mechanische Arm. Die gelbe Seite zeigt zum Ziel, die blaue Seite zur Quelle. Beim Setzen zeigt die gelbe Seite
 * von dem Block weg, den du anklickst: Klickst du auf eine Kiste, nimmt der Arm aus dieser Kiste. Hocken und
 * Rechtsklick dreht den Arm weiter. Rechtsklick zeigt den Zustand an. Der Antrieb (Welle oder Zahnrad) kann an
 * jeder Seite anliegen.
 */
public class MechanicalArmBlock extends BaseEntityBlock implements MechanicalPart {


    /** Namen der Richtungen in der Reihenfolge von Direction: unten, oben, Norden, Süden, Westen, Osten. */
    private static final String[] DIRECTION_KEYS = {"down", "up", "north", "south", "west", "east"};

    public MechanicalArmBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(BlockStateProperties.FACING, Direction.NORTH));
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
    public boolean connects(Level world, BlockPos pos, BlockState state, Direction side) {
        return true;
    }

    @Override
    public boolean isLeaf() {
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MechanicalArmBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /**
     * Mit Gegenstand in der Hand: Upgrade einbauen oder den Gegenstand in den Filter aufnehmen/entfernen.
     * (Das Verbindungswerkzeug regelt sich selbst.)
     */
    @Override
    protected InteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level world,
                                          BlockPos pos, Player player, net.minecraft.world.InteractionHand hand,
                                          BlockHitResult hit) {
        if (stack.getItem() instanceof de.einfachgame.techcore.item.LinkToolItem) {
            return InteractionResult.PASS; // das Werkzeug macht es selbst
        }
        if (stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!(world.getBlockEntity(pos) instanceof MechanicalArmBlockEntity arm)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!world.isClientSide()) {
            if (stack.getItem() instanceof de.einfachgame.techcore.industry.UpgradeItem up) {
                if (arm.addUpgrade(up.upgradeType())) {
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    player.sendOverlayMessage(Component.translatable("message.techcore.arm.upgrade",
                            stack.getHoverName(), arm.range()));
                } else {
                    player.sendOverlayMessage(Component.translatable("message.techcore.arm.upgrade_full"));
                }
            } else {
                int r = arm.toggleFilter(stack.getItem());
                player.sendOverlayMessage(Component.translatable(r > 0 ? "message.techcore.arm.filter_added"
                        : r == 0 ? "message.techcore.arm.filter_removed" : "message.techcore.arm.filter_full",
                        stack.getHoverName()));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                 BlockHitResult hit) {
        if (!world.isClientSide()) {
            if (player.isShiftKeyDown()) {
                Direction[] all = Direction.values();
                Direction next = all[(state.getValue(BlockStateProperties.FACING).ordinal() + 1) % all.length];
                world.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.FACING, next));
                player.sendOverlayMessage(Component.translatable("message.techcore.arm.facing",
                        Component.translatable("gui.techcore.mover.dir." + DIRECTION_KEYS[next.ordinal()])));
            } else if (world.getBlockEntity(pos) instanceof MechanicalArmBlockEntity arm) {
                player.sendOverlayMessage(arm.describe(state));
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
        return createTickerHelper(type, ModMachines.ARM_ENTITY, MechanicalArmBlockEntity::tick);
    }
}
