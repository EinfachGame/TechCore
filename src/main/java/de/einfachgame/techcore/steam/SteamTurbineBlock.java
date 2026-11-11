package de.einfachgame.techcore.steam;

import de.einfachgame.techcore.energy.EnergyConnectable;
import de.einfachgame.techcore.fluid.FluidConnectable;
import de.einfachgame.techcore.registry.ModSteam;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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

/** Dampfturbine: Dampf rein, Strom raus (Kabel an jeder Seite). */
public class SteamTurbineBlock extends BaseEntityBlock implements EnergyConnectable, FluidConnectable {


    public SteamTurbineBlock(Properties settings) {
        super(settings);
    }


    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof SteamTurbineBlockEntity be) {
            java.util.List<Component> lines = new java.util.ArrayList<>();
            be.appendDiagnosis(lines);
            player.sendSystemMessage(Component.empty().append(getName()).append(": ").append(be.machineStatus().text()));
            lines.forEach(l -> player.sendSystemMessage(Component.literal("  ").append(l)));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SteamTurbineBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type, ModSteam.STEAM_TURBINE_ENTITY, SteamTurbineBlockEntity::tick);
    }
}
