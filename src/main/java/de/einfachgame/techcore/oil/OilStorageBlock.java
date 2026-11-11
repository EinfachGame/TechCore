package de.einfachgame.techcore.oil;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Flüssigkeitsspeicher (Öl-Speicher 128 Eimer, Benzintank 32 Eimer, Ölfass 4 Eimer; eine Sorte) für Öl, Benzin, Diesel, Schmieröl oder Wasser. Wird über
 * Rohre gefüllt und geleert; Zapfsäulen nehmen ihr Benzin hieraus. Komparator zeigt den Füllstand.
 */
public class OilStorageBlock extends OilMachineBlock {

    public final int capacity;

    public OilStorageBlock(int capacity, Properties settings) {
        super(settings);
        this.capacity = capacity;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OilStorageBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult use(Level world, BlockPos pos, Player player) {
        if (world.getBlockEntity(pos) instanceof OilStorageBlockEntity be) {
            player.sendOverlayMessage(Component.translatable("message.techcore.oil_storage.info",
                    be.fluidTanks()[0].describe()).withStyle(ChatFormatting.AQUA));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos, Direction direction) {
        return world.getBlockEntity(pos) instanceof OilStorageBlockEntity be
                ? Math.round(be.fluidTanks()[0].fill() * 15) : 0;
    }
}
