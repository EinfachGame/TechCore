package de.einfachgame.techcore.block;

import de.einfachgame.techcore.transport.BeltKind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Steuerband: wie das Förderband, aber mit 3 Geschwindigkeitsstufen. Rechtsklick mit leerer Hand
 * schaltet die Stufe um, Schleichen und Rechtsklick dreht das Band. Ein Redstone-Signal stoppt es.
 */
public class ControlConveyorBlock extends BeltBlock {

    public static final IntegerProperty SPEED = IntegerProperty.create("speed", 1, 3);

    public ControlConveyorBlock(Properties settings) {
        super(settings, BeltKind.CONTROL);
        this.registerDefaultState(this.defaultBlockState().setValue(SPEED, 1));
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SPEED);
    }

    @Override
    protected InteractionResult interact(BlockState state, Level world, BlockPos pos, Player player) {
        if (player.getMainHandItem().isEmpty() && !player.isShiftKeyDown()) {
            if (!world.isClientSide()) {
                BlockState next = state.cycle(SPEED);
                world.setBlockAndUpdate(pos, next);
                player.sendOverlayMessage(Component.translatable("message.techcore.speed", next.getValue(SPEED)));
            }
            return InteractionResult.SUCCESS;
        }
        return super.interact(state, world, pos, player);
    }
}
