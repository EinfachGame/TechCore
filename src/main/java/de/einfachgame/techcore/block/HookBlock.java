package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.MotorWinchBlockEntity;
import de.einfachgame.techcore.lift.RopeLift;
import de.einfachgame.techcore.mover.MovableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Der Haken: das Ende des Seils und der Anker der Last. Alles, was über bewegliche Blöcke (Rahmen, Plattformen ...)
 * mit dem Haken verbunden ist, hängt am Seil und wird von der Winde gehoben und gesenkt. Eine Last darf genau
 * einen Haken haben. Man kann durch den Haken hindurchgehen. Ein Rechtsklick ruft den Aufzug: Hängt der Haken an
 * einer Motorwinde mit Haltepunkten, fährt der Aufzug zum nächsten Haltepunkt.
 */
public class HookBlock extends Block implements MovableBlock {


    public HookBlock(Properties settings) {
        super(settings);
    }


    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return Block.box(4, 4, 4, 12, 12, 12);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                 BlockHitResult hit) {
        if (!world.isClientSide()) {
            BlockPos winchPos = RopeLift.findWinch(world, pos);
            if (winchPos == null) {
                player.sendOverlayMessage(Component.translatable("message.techcore.hook.free"));
            } else if (world.getBlockEntity(winchPos) instanceof MotorWinchBlockEntity winch) {
                winch.callFromHook(player);
            } else {
                player.sendOverlayMessage(Component.translatable("message.techcore.hook.mechanical"));
            }
        }
        return InteractionResult.SUCCESS;
    }
}
