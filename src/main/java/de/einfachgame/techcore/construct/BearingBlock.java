package de.einfachgame.techcore.construct;

import de.einfachgame.techcore.group.BlockGroup;
import de.einfachgame.techcore.mover.MovableBlock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Drehlager: dreht das Bauwerk aus Rahmen, das auf ihm steht, bei jedem Redstone-Impuls um 90 Grad (um die
 * senkrechte Achse durch das Lager). Für Drehtüren, Drehplattformen, Karussells. Rechtsklick wechselt die
 * Drehrichtung. Bis zu 64 Rahmenblöcke; Inhalte (z. B. Frachtrahmen) drehen mit, nichts geht verloren.
 */
public class BearingBlock extends Block {

    public static final BooleanProperty REVERSE = BooleanProperty.create("reverse");

    public BearingBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(BlockStateProperties.POWERED, false)
                .setValue(REVERSE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.POWERED, REVERSE);
    }

    @Override
    protected void neighborChanged(BlockState state, Level world, BlockPos pos, Block block, Orientation orientation,
                                   boolean moved) {
        if (world.isClientSide()) {
            return;
        }
        boolean powered = world.hasNeighborSignal(pos);
        if (powered == state.getValue(BlockStateProperties.POWERED)) {
            return;
        }
        world.setBlock(pos, state.setValue(BlockStateProperties.POWERED, powered), 3);
        if (powered) {
            String problem = rotate(world, pos, state.getValue(REVERSE));
            if (problem != null) {
                for (Player p : world.players()) {
                    if (p.distanceToSqr(pos.getX(), pos.getY(), pos.getZ()) < 256) {
                        p.sendOverlayMessage(Component.translatable(problem));
                    }
                }
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!world.isClientSide()) {
            BlockState ns = state.cycle(REVERSE);
            world.setBlock(pos, ns, 3);
            player.sendOverlayMessage(Component.translatable(ns.getValue(REVERSE)
                    ? "message.techcore.bearing.ccw" : "message.techcore.bearing.cw"));
        }
        return InteractionResult.SUCCESS;
    }

    private record Saved(BlockPos from, BlockPos to, BlockState state, CompoundTag data) {
    }

    /** Dreht das Bauwerk. Gibt null zurück oder den Sprachschlüssel des Problems. */
    public static String rotate(Level world, BlockPos bearing, boolean reverse) {
        BlockPos start = bearing.above();
        if (!(world.getBlockState(start).getBlock() instanceof MovableBlock)) {
            return "message.techcore.bearing.nothing";
        }
        List<BlockPos> group = BlockGroup.collect(world, start,
                (p, s) -> s.getBlock() instanceof MovableBlock && !p.equals(bearing));
        if (group.size() >= BlockGroup.MAX) {
            return "message.techcore.bearing.too_big";
        }
        Set<BlockPos> inGroup = new HashSet<>(group);
        List<Saved> saved = new ArrayList<>();
        for (BlockPos p : group) {
            int dx = p.getX() - bearing.getX();
            int dz = p.getZ() - bearing.getZ();
            BlockPos to = reverse ? new BlockPos(bearing.getX() + dz, p.getY(), bearing.getZ() - dx)
                    : new BlockPos(bearing.getX() - dz, p.getY(), bearing.getZ() + dx);
            if (!inGroup.contains(to)) {
                BlockState there = world.getBlockState(to);
                if (!world.hasChunkAt(to) || !(there.isAir() || there.canBeReplaced())) {
                    return "message.techcore.bearing.blocked";
                }
            }
            BlockState st = world.getBlockState(p);
            BlockEntity be = world.getBlockEntity(p);
            saved.add(new Saved(p, to, st, be == null ? null : be.saveWithoutMetadata(world.registryAccess())));
        }
        // alles entfernen (ohne Drops), dann gedreht neu setzen
        for (Saved s : saved) {
            if (s.data() != null) {
                world.removeBlockEntity(s.from());
            }
            world.setBlock(s.from(), Blocks.AIR.defaultBlockState(), BlockMoving.FLAGS);
        }
        Rotation rot = reverse ? Rotation.COUNTERCLOCKWISE_90 : Rotation.CLOCKWISE_90;
        for (Saved s : saved) {
            world.setBlock(s.to(), s.state().rotate(rot), BlockMoving.FLAGS);
            if (s.data() != null) {
                BlockEntity fresh = world.getBlockEntity(s.to());
                if (fresh != null) {
                    fresh.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(),
                            s.data()));
                    fresh.setChanged();
                }
            }
        }
        for (Saved s : saved) {
            BlockMoving.update(world, s.from());
            BlockMoving.update(world, s.to());
        }
        return null;
    }
}
