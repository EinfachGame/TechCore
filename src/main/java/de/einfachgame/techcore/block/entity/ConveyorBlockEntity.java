package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.block.ConveyorBlock;
import de.einfachgame.techcore.registry.ModExtras;
import de.einfachgame.techcore.transport.BeltLogic;
import de.einfachgame.techcore.transport.BeltSegment;
import de.einfachgame.techcore.transport.Slope;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Schiebt Gegenstände, die auf dem Förderband liegen, in Pfeilrichtung. Am Ende des Bandes
 * werden sie in eine Kiste oder Maschine gelegt, die dort steht. Gegenstände auf dem Band
 * verschwinden nicht von selbst. Kurven entstehen, indem das nächste Band eine andere Richtung hat.
 */
public class ConveyorBlockEntity extends BlockEntity {

    private int idle;

    public ConveyorBlockEntity(BlockPos pos, BlockState state) {
        super(ModExtras.CONVEYOR_ENTITY, pos, state);
    }

    /** Wird jeden Tick auf dem Server aufgerufen. */
    public static void tick(Level world, BlockPos pos, BlockState state, ConveyorBlockEntity be) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        Slope slope = state.getValue(ConveyorBlock.SLOPE);

        // Alle halbe Sekunde prüfen, ob die Schräge noch passt (Nachbarband gesetzt oder abgebaut).
        if ((world.getGameTime() + pos.asLong()) % 10 == 0) {
            Slope wanted = ConveyorBlock.computeSlope(world, pos, facing);
            if (wanted != slope) {
                world.setBlockAndUpdate(pos, state.setValue(ConveyorBlock.SLOPE, wanted));
                return;
            }
        }

        if (slope == Slope.FLAT) {
            // Leistung: Ein leeres Band schaut nur jeden zweiten Tick nach Gegenständen.
            if (be.idle > 0) {
                be.idle--;
                return;
            }
            List<ItemEntity> found = BeltLogic.itemsIn(world, pos);
            if (found.isEmpty()) {
                be.idle = 1;
                return;
            }
            for (ItemEntity item : found) {
                BeltLogic.push(item, pos, facing, BeltLogic.baseSpeed());
                BeltLogic.deliver(world, pos, item, facing);
            }
            return;
        }

        // Rampe: Die Gegenstände gleiten auf der schrägen Fläche. Sie können dabei schon in der Zelle
        // darüber sein (die gehört zur Rampe, solange dort kein anderes Band liegt).
        List<ItemEntity> items = new ArrayList<>(BeltLogic.itemsIn(world, pos));
        if (!(world.getBlockState(pos.above()).getBlock() instanceof BeltSegment)) {
            items.addAll(BeltLogic.itemsIn(world, pos.above()));
        }
        for (ItemEntity item : items) {
            double along = Math.max(-0.5, Math.min(0.5, BeltLogic.along(item, pos, facing)));
            double rise = slope == Slope.UP ? along + 0.5 : 0.5 - along;
            double y = pos.getY() + 0.2 + rise;
            if (item.getY() < y + 0.5) {          // nur, was auf der Rampe liegt (nicht, was darüber fliegt)
                item.setPos(item.getX(), y, item.getZ());
                BeltLogic.push(item, pos, facing, BeltLogic.baseSpeed());
                item.setDeltaMovement(item.getDeltaMovement().x, 0.0, item.getDeltaMovement().z);
            }
        }
    }
}
