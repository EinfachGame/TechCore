package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.MechanicalCrusherBlockEntity;
import de.einfachgame.techcore.mechanical.MechanicalPart;
import de.einfachgame.techcore.registry.ModMechanics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Der Mechanische Zerkleinerer: dieselben Rezepte wie der Erzzerkleinerer, aber angetrieben von Drehung statt Strom. */
public class MechanicalCrusherBlock extends BaseEntityBlock implements MechanicalPart {


    public MechanicalCrusherBlock(Properties settings) {
        super(settings);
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
        return new MechanicalCrusherBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                 BlockHitResult hit) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof MechanicalCrusherBlockEntity crusher) {
            player.openMenu(crusher);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (world.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModMechanics.MECH_CRUSHER_ENTITY, MechanicalCrusherBlockEntity::tick);
    }
}
