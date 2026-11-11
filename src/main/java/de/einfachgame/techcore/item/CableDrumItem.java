package de.einfachgame.techcore.item;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.block.entity.CableConnectorBlockEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Kabeltrommel: Damit legt man hängende Kabel zwischen zwei Kabelanschlüssen.
 * Rechtsklick auf den ersten Anschluss, dann auf den zweiten. Die Länge wird von der Trommel abgewickelt
 * (die Haltbarkeitsleiste zeigt, wie viel Kabel noch drauf ist). Hocken und Rechtsklick auf einen Anschluss
 * nimmt alle seine Kabel ab und wickelt sie wieder auf diese Trommel.
 */
public class CableDrumItem extends Item {

    /** Der erste angeklickte Anschluss je Spieler (nur auf dem Server). */
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private record Pending(ResourceKey<Level> world, BlockPos pos) {
    }

    public CableDrumItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (!(world.getBlockEntity(pos) instanceof CableConnectorBlockEntity connector) || player == null) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = context.getItemInHand();

        // Hocken: alle Kabel dieses Anschlusses abnehmen und aufwickeln
        if (player.isShiftKeyDown()) {
            int total = 0;
            for (BlockPos other : connector.getLinks().toArray(new BlockPos[0])) {
                if (world.getBlockEntity(other) instanceof CableConnectorBlockEntity partner) {
                    partner.removeLink(pos);
                }
                connector.removeLink(other);
                total += CableConnectorBlockEntity.length(pos, other);
            }
            if (!player.isCreative()) {
                stack.setDamageValue(Math.max(0, stack.getDamageValue() - total));
            }
            player.sendOverlayMessage(Component.translatable("message.techcore.drum.removed", total));
            PENDING.remove(player.getUUID());
            return InteractionResult.SUCCESS;
        }

        Pending first = PENDING.get(player.getUUID());
        if (first == null || !first.world().equals(world.dimension()) || first.pos().equals(pos)) {
            PENDING.put(player.getUUID(), new Pending(world.dimension(), pos.immutable()));
            player.sendOverlayMessage(Component.translatable("message.techcore.drum.start"));
            return InteractionResult.SUCCESS;
        }
        PENDING.remove(player.getUUID());

        BlockPos start = first.pos();
        if (!(world.getBlockEntity(start) instanceof CableConnectorBlockEntity startConnector)) {
            player.sendOverlayMessage(Component.translatable("message.techcore.drum.gone"));
            return InteractionResult.SUCCESS;
        }
        int length = CableConnectorBlockEntity.length(start, pos);
        if (length > TechCoreConfig.CABLE_MAX_LENGTH) {
            player.sendOverlayMessage(Component.translatable("message.techcore.drum.too_far", length,
                    TechCoreConfig.CABLE_MAX_LENGTH));
            return InteractionResult.SUCCESS;
        }
        if (startConnector.isLinkedTo(pos)) {
            player.sendOverlayMessage(Component.translatable("message.techcore.drum.already"));
            return InteractionResult.SUCCESS;
        }
        if (startConnector.isFull() || connector.isFull()) {
            player.sendOverlayMessage(Component.translatable("message.techcore.drum.full", TechCoreConfig.CABLE_MAX_LINKS));
            return InteractionResult.SUCCESS;
        }
        int left = stack.getMaxDamage() - stack.getDamageValue();
        if (!player.isCreative() && length > left) {
            player.sendOverlayMessage(Component.translatable("message.techcore.drum.not_enough", length, left));
            return InteractionResult.SUCCESS;
        }

        startConnector.addLink(pos);
        connector.addLink(start);
        if (!player.isCreative()) {
            stack.setDamageValue(stack.getDamageValue() + length);
            if (stack.getDamageValue() >= stack.getMaxDamage()) {
                stack.shrink(1); // Trommel ist leer
            }
        }
        player.sendOverlayMessage(Component.translatable("message.techcore.drum.done", length));
        return InteractionResult.SUCCESS;
    }
}
