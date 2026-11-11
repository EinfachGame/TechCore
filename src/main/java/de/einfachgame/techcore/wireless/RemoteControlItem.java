package de.einfachgame.techcore.wireless;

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
 * Funk-Fernbedienung. Schleichen + Rechtsklick auf Funksender/-empfänger: Kanal übernehmen. Rechtsklick in die Luft:
 * Kanal ein- oder ausschalten (wirkt auf alle Empfänger dieses Kanals in der Dimension).
 */
public class RemoteControlItem extends Item {

    public RemoteControlItem(Properties settings) {
        super(settings);
    }

    public static int channel(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0 : data.copyTag().getIntOr("Kanal", 0);
    }

    private static void setChannel(ItemStack stack, int channel) {
        CompoundTag nbt = new CompoundTag();
        nbt.putInt("Kanal", channel);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(nbt));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        Player player = context.getPlayer();
        if (player != null && world.getBlockEntity(context.getClickedPos()) instanceof WirelessBlockEntity be) {
            if (!world.isClientSide()) {
                setChannel(context.getItemInHand(), be.channel());
                player.sendOverlayMessage(Component.translatable("message.techcore.remote.set", be.channel()));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!world.isClientSide()) {
            int c = channel(stack);
            boolean on = WirelessNetwork.toggleRemote(world, c);
            user.sendOverlayMessage(Component.translatable(on ? "message.techcore.remote.on" : "message.techcore.remote.off", c));
        }
        return InteractionResult.SUCCESS;
    }
}
