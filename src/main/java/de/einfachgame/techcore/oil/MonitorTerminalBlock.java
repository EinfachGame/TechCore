package de.einfachgame.techcore.oil;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Überwachungs-Terminal (Öl-Transportterminal bzw. Tankstellen-Terminal). Rechtsklick listet alle passenden
 * Anlagen im Umkreis von 24 Blöcken mit ihrem Zustand: Pumpen (Fördermenge, Rest im Vorkommen), Raffinerien,
 * Speicher, Zapfsäulen (Vorrat, insgesamt getankt) und Reaktoren.
 */
public class MonitorTerminalBlock extends Block {

    public static final int RANGE = 24;

    public MonitorTerminalBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                context.getHorizontalDirection().getOpposite());
    }

    /** Weitere Anlagen (z. B. Reaktoren) können sich hier eintragen. */
    public interface Reporter {
        Component report(ServerLevel level);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(world instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        List<Component> lines = new ArrayList<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int r = RANGE;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                for (int y = -8; y <= 8; y++) {
                    p.set(pos.getX() + x, pos.getY() + y, pos.getZ() + z);
                    if (!server.hasChunkAt(p)) {
                        continue;
                    }
                    BlockEntity be = server.getBlockEntity(p);
                    Component line = null;
                    if (be instanceof OilPumpBlockEntity pump) {
                        line = pump.describe(server);
                    } else if (be instanceof RefineryBlockEntity ref) {
                        line = ref.describe();
                    } else if (be instanceof OilStorageBlockEntity st) {
                        line = Component.translatable("message.techcore.oil_storage.info", st.fluidTanks()[0].describe());
                    } else if (be instanceof GasPumpBlockEntity gp) {
                        line = Component.translatable("message.techcore.gas_pump.info", gp.fluidTanks()[0].describe(),
                                gp.dispensed() / 1000);
                    } else if (be instanceof Reporter rep) {
                        line = rep.report(server);
                    }
                    if (line != null && lines.size() < 24) {
                        lines.add(Component.literal("[" + p.getX() + " " + p.getY() + " " + p.getZ() + "] ")
                                .withStyle(ChatFormatting.DARK_GRAY).append(line.copy().withStyle(ChatFormatting.AQUA)));
                    }
                }
            }
        }
        server.playSound(null, pos, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.6f, 1.8f);
        player.sendSystemMessage(Component.translatable("message.techcore.terminal.header", lines.size(), RANGE)
                .withStyle(ChatFormatting.GOLD));
        for (Component c : lines) {
            player.sendSystemMessage(c);
        }
        return InteractionResult.SUCCESS;
    }
}
