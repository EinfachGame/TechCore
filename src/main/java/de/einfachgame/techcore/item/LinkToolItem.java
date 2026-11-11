package de.einfachgame.techcore.item;

import de.einfachgame.techcore.block.entity.MechanicalArmBlockEntity;
import de.einfachgame.techcore.transport.TransportUtil;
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
 * Verbindungswerkzeug für den Mechanischen Arm:
 * Rechtsklick auf einen Arm = auswählen. Schleichen + Rechtsklick auf den Arm = Verteilung umschalten
 * (reihum / Priorität). Schleichen + Rechtsklick auf eine Kiste oder Maschine = als Ziel verknüpfen, nochmal = als
 * Quelle, nochmal = lösen. Schleichen + Rechtsklick in die Luft = alle Verknüpfungen des Arms löschen.
 */
public class LinkToolItem extends Item {

    public LinkToolItem(Properties settings) {
        super(settings);
    }

    private static BlockPos selected(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        String s = tag.getStringOr("Arm", "");
        String[] c = s.split(",");
        if (c.length != 3) {
            return null;
        }
        try {
            return new BlockPos(Integer.parseInt(c[0]), Integer.parseInt(c[1]), Integer.parseInt(c[2]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static void select(ItemStack stack, BlockPos pos) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putString("Arm", pos.getX() + "," + pos.getY() + "," + pos.getZ());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        ItemStack stack = context.getItemInHand();
        if (world.isClientSide() || player == null) {
            return InteractionResult.SUCCESS;
        }
        if (world.getBlockEntity(pos) instanceof MechanicalArmBlockEntity arm) {
            if (player.isShiftKeyDown()) {
                int mode = arm.cycleMode();
                player.sendOverlayMessage(Component.translatable("message.techcore.link.mode",
                        Component.translatable(mode == MechanicalArmBlockEntity.MODE_PRIORITY
                                ? "gui.techcore.arm.mode.priority" : "gui.techcore.arm.mode.round_robin"))
                        .withStyle(ChatFormatting.AQUA));
            } else {
                select(stack, pos);
                player.sendOverlayMessage(Component.translatable("message.techcore.link.selected",
                        arm.sources().size(), arm.targets().size(), arm.range()).withStyle(ChatFormatting.AQUA));
            }
            return InteractionResult.SUCCESS;
        }
        BlockPos armPos = selected(stack);
        if (armPos == null || !(world.getBlockEntity(armPos) instanceof MechanicalArmBlockEntity arm)) {
            player.sendOverlayMessage(Component.translatable("message.techcore.link.no_arm")
                    .withStyle(ChatFormatting.RED));
            return InteractionResult.SUCCESS;
        }
        if (TransportUtil.findInventory(world, pos) == null) {
            player.sendOverlayMessage(Component.translatable("message.techcore.link.no_inventory")
                    .withStyle(ChatFormatting.RED));
            return InteractionResult.SUCCESS;
        }
        String key = arm.cycleLink(pos);
        player.sendOverlayMessage(Component.translatable(key, arm.sources().size(), arm.targets().size())
                .withStyle(ChatFormatting.AQUA));
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!world.isClientSide() && player.isShiftKeyDown()) {
            BlockPos armPos = selected(stack);
            if (armPos != null && world.getBlockEntity(armPos) instanceof MechanicalArmBlockEntity arm) {
                arm.clearLinks();
                player.sendOverlayMessage(Component.translatable("message.techcore.link.cleared")
                        .withStyle(ChatFormatting.AQUA));
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }
}
