package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.RadioTowerBlockEntity;
import de.einfachgame.techcore.computer.PcNetwork;
import de.einfachgame.techcore.energy.EnergyConnectable;
import de.einfachgame.techcore.registry.ModComputers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Funkmast (3 Blöcke hoch): Mit Strom (40 pro Sekunde) haben alle PCs und Handys in 400 Blöcken Netz. Rechtsklick zeigt den Zustand. */
public class RadioTowerBlock extends BaseEntityBlock implements EnergyConnectable {

    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

    public RadioTowerBlock(Properties settings) {
        super(settings);
    }


    /** Der Mast ist 3 Blöcke hoch: oben muss Platz sein. */
    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level world = context.getLevel();
        for (int i = 1; i <= 2; i++) {
            if (pos.getY() + i > world.getMaxY() || !world.getBlockState(pos.above(i)).canBeReplaced(context)) {
                return null;
            }
        }
        return this.defaultBlockState();
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity placer,
                            net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (!world.isClientSide()) {
            for (int i = 1; i <= 2; i++) {
                world.setBlock(pos.above(i), de.einfachgame.techcore.registry.ModEconomy.RADIO_TOWER_PART
                        .defaultBlockState().setValue(de.einfachgame.techcore.economy.RadioTowerPartBlock.PART, i), 3);
            }
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                 BlockHitResult hit) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof RadioTowerBlockEntity tower) {
            player.sendOverlayMessage(Component.translatable(tower.isRunning() ? "message.techcore.tower.on"
                    : "message.techcore.tower.off", PcNetwork.RANGE, tower.getEnergyBuffer().getAmount()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RadioTowerBlockEntity(pos, state);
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
        return createTickerHelper(type, ModComputers.TOWER_ENTITY, RadioTowerBlockEntity::tick);
    }
}
