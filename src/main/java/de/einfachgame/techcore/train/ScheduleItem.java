package de.einfachgame.techcore.train;

import de.einfachgame.techcore.rail.StationRailBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Fahrplan: Rechtsklick auf Stationsschienen nimmt sie der Reihe nach auf (nochmal = wieder herausnehmen, höchstens
 * 16). Rechtsklick auf eine Lok gibt ihr den Fahrplan: Im Automatikbetrieb hält sie dann nur an diesen Stationen,
 * in dieser Reihenfolge. Schleichen + Rechtsklick in die Luft löscht den Fahrplan.
 */
public class ScheduleItem extends Item {

    public ScheduleItem(Properties settings) {
        super(settings);
    }

    public static List<BlockPos> stops(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        List<BlockPos> out = new ArrayList<>();
        String s = tag.getStringOr("Halte", "");
        if (!s.isEmpty()) {
            for (String part : s.split(";")) {
                try {
                    out.add(BlockPos.of(Long.parseLong(part)));
                } catch (NumberFormatException ignored) {
                    // überspringen
                }
            }
        }
        return out;
    }

    private static void store(ItemStack stack, List<BlockPos> stops) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        StringBuilder b = new StringBuilder();
        for (BlockPos p : stops) {
            if (!b.isEmpty()) {
                b.append(';');
            }
            b.append(p.asLong());
        }
        tag.putString("Halte", b.toString());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        if (!(world.getBlockState(pos).getBlock() instanceof StationRailBlock)) {
            return InteractionResult.PASS;
        }
        if (!world.isClientSide() && player != null) {
            ItemStack stack = context.getItemInHand();
            List<BlockPos> stops = stops(stack);
            if (stops.remove(pos)) {
                player.sendOverlayMessage(Component.translatable("message.techcore.schedule.removed", stops.size())
                        .withStyle(ChatFormatting.YELLOW));
            } else if (stops.size() >= 16) {
                player.sendOverlayMessage(Component.translatable("message.techcore.schedule.full")
                        .withStyle(ChatFormatting.RED));
                return InteractionResult.SUCCESS;
            } else {
                stops.add(pos.immutable());
                player.sendOverlayMessage(Component.translatable("message.techcore.schedule.added", stops.size(),
                        pos.getX(), pos.getY(), pos.getZ()).withStyle(ChatFormatting.AQUA));
            }
            store(stack, stops);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        if (!world.isClientSide()) {
            ItemStack stack = player.getItemInHand(hand);
            if (player.isShiftKeyDown()) {
                store(stack, new ArrayList<>());
                player.sendOverlayMessage(Component.translatable("message.techcore.schedule.cleared")
                        .withStyle(ChatFormatting.YELLOW));
            } else {
                player.sendOverlayMessage(Component.translatable("message.techcore.schedule.count",
                        stops(stack).size()).withStyle(ChatFormatting.AQUA));
            }
        }
        return InteractionResult.SUCCESS;
    }
}
