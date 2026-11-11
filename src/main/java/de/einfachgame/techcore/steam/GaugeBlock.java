package de.einfachgame.techcore.steam;

import de.einfachgame.techcore.fluid.FluidHolder;
import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.fluid.FluidUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Manometer: neben Kessel, Tank, Rohr oder Turbine setzen. Rechtsklick zeigt Temperatur, Druck und Füllstände
 * aller Flüssigkeitsblöcke daneben.
 */
public class GaugeBlock extends Block {


    public GaugeBlock(Properties settings) {
        super(settings);
    }


    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit) {
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        boolean any = false;
        for (Direction d : Direction.values()) {
            BlockPos p = pos.relative(d);
            FluidHolder h = FluidUtil.holderAt(world, p);
            if (h == null) {
                continue;
            }
            any = true;
            Component name = world.getBlockState(p).getBlock().getName();
            if (h instanceof BoilerBlockEntity boiler) {
                player.sendSystemMessage(Component.translatable("message.techcore.gauge.boiler", name,
                        Math.round(boiler.temperature()), String.format("%.1f", boiler.pressure())));
            } else {
                player.sendSystemMessage(name);
            }
            for (FluidTank t : h.fluidTanks()) {
                if (t.amount() > 0 || h.fluidTanks().length == 1) {
                    player.sendSystemMessage(Component.literal("  ").append(t.describe()));
                }
            }
        }
        if (!any) {
            player.sendOverlayMessage(Component.translatable("message.techcore.gauge.nothing"));
        }
        return InteractionResult.SUCCESS;
    }
}
