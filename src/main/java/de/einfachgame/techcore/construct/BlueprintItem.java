package de.einfachgame.techcore.construct;

import java.util.Map;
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
 * Blaupause. Rechtsklick auf Block: erste Ecke, zweiter Rechtsklick auf Block: zweite Ecke -> das Bauwerk dazwischen
 * wird gespeichert (bis 16x16x16). Rechtsklick in die Luft: Materialliste. Schleichen + Rechtsklick in die Luft:
 * Blaupause leeren.
 */
public class BlueprintItem extends Item {

    public BlueprintItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = context.getItemInHand();
        BlockPos pos = context.getClickedPos();
        CompoundTag all = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!all.contains("Ecke")) {
            all.putIntArray("Ecke", new int[]{pos.getX(), pos.getY(), pos.getZ()});
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(all));
            player.sendOverlayMessage(Component.translatable("message.techcore.blueprint.corner1", pos.getX(), pos.getY(), pos.getZ()));
            return InteractionResult.SUCCESS;
        }
        int[] c = all.getIntArray("Ecke").orElse(new int[]{pos.getX(), pos.getY(), pos.getZ()});
        BlockPos first = new BlockPos(c[0], c[1], c[2]);
        int sx = Math.abs(first.getX() - pos.getX()) + 1;
        int sy = Math.abs(first.getY() - pos.getY()) + 1;
        int sz = Math.abs(first.getZ() - pos.getZ()) + 1;
        if (sx > Blueprint.MAX_SIZE || sy > Blueprint.MAX_SIZE || sz > Blueprint.MAX_SIZE) {
            player.sendOverlayMessage(Component.translatable("message.techcore.blueprint.too_big", sx, sy, sz, Blueprint.MAX_SIZE)
                    .withStyle(ChatFormatting.RED));
            all.remove("Ecke");
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(all));
            return InteractionResult.SUCCESS;
        }
        Blueprint bp = Blueprint.capture(world, first, pos);
        bp.write(stack);
        player.sendOverlayMessage(Component.translatable("message.techcore.blueprint.saved", sx, sy, sz, bp.blockCount()));
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (user.isShiftKeyDown()) {
            stack.remove(DataComponents.CUSTOM_DATA);
            user.sendOverlayMessage(Component.translatable("message.techcore.blueprint.cleared"));
            return InteractionResult.SUCCESS;
        }
        Blueprint bp = Blueprint.read(stack);
        if (bp == null) {
            user.sendOverlayMessage(Component.translatable("message.techcore.blueprint.empty"));
            return InteractionResult.SUCCESS;
        }
        user.sendSystemMessage(Component.translatable("message.techcore.blueprint.materials", bp.size.getX(), bp.size.getY(),
                bp.size.getZ(), bp.blockCount()).withStyle(ChatFormatting.AQUA));
        int shown = 0;
        for (Map.Entry<Item, Integer> e : bp.materials().entrySet()) {
            if (shown++ >= 20) {
                user.sendSystemMessage(Component.literal("  ..."));
                break;
            }
            user.sendSystemMessage(Component.literal("  " + e.getValue() + "x ").append(new ItemStack(e.getKey()).getHoverName()));
        }
        return InteractionResult.SUCCESS;
    }

    public static boolean hasBlueprint(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().contains("Blaupause");
    }
}
