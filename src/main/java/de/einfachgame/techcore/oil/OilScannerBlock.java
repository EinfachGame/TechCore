package de.einfachgame.techcore.oil;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Öl-Erkennungsmaschine. Rechtsklick (kostet 2.000 Energie): Messung im Umkreis von 5 Chunks. Sie zeigt das Öl
 * im eigenen Chunk, das größte Vorkommen in der Nähe mit Richtung und Entfernung und wie viele Chunks Öl haben.
 * Ein Komparator liest das Öl im eigenen Chunk (0-15).
 */
public class OilScannerBlock extends OilMachineBlock {

    public static final int COST = 2_000;
    public static final int RADIUS = 5;

    public OilScannerBlock(Properties settings) {
        super(settings);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OilScannerBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult use(Level world, BlockPos pos, Player player) {
        if (!(world instanceof ServerLevel server) || !(world.getBlockEntity(pos) instanceof OilScannerBlockEntity be)) {
            return InteractionResult.SUCCESS;
        }
        if (be.getEnergyBuffer().getAmount() < COST) {
            player.sendOverlayMessage(Component.translatable("message.techcore.oil_scanner.no_power", COST)
                    .withStyle(ChatFormatting.RED));
            return InteractionResult.SUCCESS;
        }
        be.getEnergyBuffer().extract(COST);
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        int here = OilDeposits.remaining(server, cx, cz);
        int best = 0;
        int bx = 0;
        int bz = 0;
        int withOil = 0;
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                int v = OilDeposits.remaining(server, cx + dx, cz + dz);
                if (v > 0) {
                    withOil++;
                }
                if (v > best) {
                    best = v;
                    bx = dx;
                    bz = dz;
                }
            }
        }
        be.setReading(here);
        server.playSound(null, pos, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.8f, 1.6f);
        player.sendSystemMessage(Component.translatable("message.techcore.oil_scanner.here", here / 1000)
                .withStyle(here > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        if (best > 0) {
            int blocksX = bx * 16;
            int blocksZ = bz * 16;
            String dir = (blocksZ < 0 ? "N" : blocksZ > 0 ? "S" : "") + (blocksX > 0 ? "O" : blocksX < 0 ? "W" : "");
            player.sendSystemMessage(Component.translatable("message.techcore.oil_scanner.best", best / 1000,
                    (int) Math.round(Math.sqrt(blocksX * blocksX + blocksZ * blocksZ)), dir.isEmpty() ? "-" : dir,
                    (cx + bx) * 16 + 8, (cz + bz) * 16 + 8).withStyle(ChatFormatting.YELLOW));
        }
        player.sendSystemMessage(Component.translatable("message.techcore.oil_scanner.count", withOil,
                (2 * RADIUS + 1) * (2 * RADIUS + 1)).withStyle(ChatFormatting.GRAY));
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos,
                                        net.minecraft.core.Direction direction) {
        return world.getBlockEntity(pos) instanceof OilScannerBlockEntity be
                ? Math.min(15, (int) Math.ceil(be.reading() * 15.0 / OilDeposits.MAX_PER_CHUNK)) : 0;
    }

}
