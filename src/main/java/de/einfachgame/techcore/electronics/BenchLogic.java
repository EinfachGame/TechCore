package de.einfachgame.techcore.electronics;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.economy.SmartphoneItem;
import de.einfachgame.techcore.registry.ModEconomy;
import de.einfachgame.techcore.registry.ModElectronics;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Baut auf dem Server ein Handy oder Tablet nach dem Bauplan aus der Werkbank. */
public final class BenchLogic {

    private BenchLogic() {
    }

    public static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(TechCore.MOD_ID, id));
    }

    private static int countInInventory(Inventory inv, Item item) {
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) {
                n += s.getCount();
            }
        }
        return n;
    }

    private static void removeFromInventory(Inventory inv, Item item, int amount) {
        for (int i = 0; i < inv.getContainerSize() && amount > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) {
                int take = Math.min(amount, s.getCount());
                s.shrink(take);
                amount -= take;
            }
        }
        inv.setChanged();
    }

    public static void build(ServerPlayer player, BenchPayloads.Build payload) {
        if (player.distanceToSqr(Vec3.atCenterOf(payload.pos())) > 64
                || !player.level().getBlockState(payload.pos()).is(ModElectronics.ELECTRONICS_BENCH)) {
            return;
        }
        if (payload.design().length() > 8000) {
            return;
        }
        PhoneDesign design = PhoneDesign.parse(payload.design());
        String problem = design.problem();
        if (problem != null) {
            player.sendOverlayMessage(Component.literal(problem).withStyle(ChatFormatting.RED));
            return;
        }
        Inventory inv = player.getInventory();
        ItemStack old = payload.transfer() ? SmartphoneItem.held(player) : ItemStack.EMPTY;
        boolean free = player.getAbilities().instabuild;
        Map<String, Integer> cost = design.cost();
        if (!free) {
            for (Map.Entry<String, Integer> e : cost.entrySet()) {
                Item it = item(e.getKey());
                if (countInInventory(inv, it) < e.getValue()) {
                    player.sendOverlayMessage(Component.translatable("message.techcore.bench.missing",
                            e.getValue(), new ItemStack(it).getHoverName()).withStyle(ChatFormatting.RED));
                    return;
                }
            }
            for (Map.Entry<String, Integer> e : cost.entrySet()) {
                removeFromInventory(inv, item(e.getKey()), e.getValue());
            }
        }
        ItemStack phone = new ItemStack(ModEconomy.SMARTPHONE);
        SmartphoneItem.setDesign(phone, design);
        if (!old.isEmpty()) {
            // Umbau: Daten und Kennung übernehmen, alte Bauteile zurückgeben
            SmartphoneItem.copyData(old, phone);
            PhoneDesign before = SmartphoneItem.design(old);
            old.setCount(0);
            if (before != null && !free) {
                for (Map.Entry<String, Integer> e : before.cost().entrySet()) {
                    inv.placeItemBackInInventory(new ItemStack(item(e.getKey()), e.getValue()),
                            net.minecraft.util.Prediction.SERVER_ONLY);
                }
            }
        }
        inv.placeItemBackInInventory(phone, net.minecraft.util.Prediction.SERVER_ONLY);
        player.level().playSound(null, payload.pos(), SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1.0f, 1.2f);
        player.sendOverlayMessage(Component.translatable(design.form == PhoneDesign.FORM_TABLET
                ? "message.techcore.bench.built_tablet" : "message.techcore.bench.built_phone")
                .withStyle(ChatFormatting.GREEN));
    }
}
