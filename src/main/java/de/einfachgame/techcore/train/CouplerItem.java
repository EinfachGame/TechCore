package de.einfachgame.techcore.train;

import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Kupplung (Werkzeug): erst das vordere Fahrzeug anklicken (Lok oder Wagen), dann das hintere. Das hintere fährt
 * ab jetzt hinter dem vorderen her. Schleichen + Klick auf einen Wagen löst seine Kupplung.
 * Gekuppelt werden können TechCore-Wagen und -Loks; vorne darf auch eine normale Lore sein.
 */
public class CouplerItem extends Item {

    public CouplerItem(Properties settings) {
        super(settings);
    }

    public static void clickCart(Player player, ItemStack stack, Entity cart) {
        if (!(cart.level() instanceof ServerLevel server)) {
            return;
        }
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (player.isShiftKeyDown()) {
            if (cart instanceof Coupleable c && c.coupledTo() != null) {
                c.setCoupledTo(null);
                say(player, "message.techcore.coupler.released", ChatFormatting.YELLOW);
            }
            tag.remove("Vorne");
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            return;
        }
        String first = tag.getStringOr("Vorne", "");
        Entity leader = null;
        if (!first.isEmpty()) {
            try {
                leader = server.getEntity(UUID.fromString(first));
            } catch (IllegalArgumentException ignored) {
                leader = null;
            }
        }
        if (leader == null || leader == cart || !(leader instanceof AbstractMinecart)) {
            tag.putString("Vorne", cart.getUUID().toString());
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            say(player, "message.techcore.coupler.first", ChatFormatting.AQUA);
            return;
        }
        tag.remove("Vorne");
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        if (!(cart instanceof Coupleable follower)) {
            say(player, "message.techcore.coupler.not_coupleable", ChatFormatting.RED);
            return;
        }
        if (leader.distanceTo(cart) > 3.5) {
            say(player, "message.techcore.coupler.too_far", ChatFormatting.RED);
            return;
        }
        if (Couplings.wouldLoop(server, cart, leader)) {
            say(player, "message.techcore.coupler.loop", ChatFormatting.RED);
            return;
        }
        follower.setCoupledTo(leader.getUUID());
        say(player, "message.techcore.coupler.done", ChatFormatting.GREEN);
    }

    private static void say(Player player, String key, ChatFormatting color) {
        player.sendOverlayMessage(Component.translatable(key).withStyle(color));
    }
}
