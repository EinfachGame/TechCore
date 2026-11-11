package de.einfachgame.techcore.economy;

import de.einfachgame.techcore.computer.PcNetwork;
import de.einfachgame.techcore.electronics.PhoneDesign;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Smartphone (oder Tablet): TechOS für die Hosentasche. Rechtsklick öffnet es. Braucht Netz (ein Funkmast mit Strom
 * in Reichweite), aber keinen Strom. Apps, Dateien und Einstellungen sind im Gerät selbst gespeichert.
 * Geräte aus der Elektronik-Werkbank haben einen Bauplan ("Design") mit Farben und Bauteilen.
 */
public class SmartphoneItem extends Item {

    public static final int MAX_STORAGE = 30000;

    public SmartphoneItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        if (user instanceof ServerPlayer sp) {
            PcNetwork.sendPhoneState(sp);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> out, TooltipFlag flag) {
        PhoneDesign d = design(stack);
        if (d == null) {
            return;
        }
        out.accept(Component.translatable(d.form == PhoneDesign.FORM_TABLET ? "tip.techcore.device.tablet"
                : "tip.techcore.device.phone").withStyle(ChatFormatting.AQUA));
        out.accept(Component.translatable("tip.techcore.device.specs", d.count("cpu"), d.maxApps(),
                d.storageLimit() / 1000, PcNetwork.RANGE + d.rangeBonus()).withStyle(ChatFormatting.GRAY));
        if (d.hasSpeaker() || d.ledColor() != 0) {
            out.accept(Component.translatable("tip.techcore.device.extras",
                    d.hasSpeaker() ? "♪" : "-", d.ledColor() != 0 ? "●" : "-").withStyle(ChatFormatting.GRAY));
        }
    }

    private static CompoundTag tag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    public static String storage(ItemStack stack) {
        return tag(stack).getStringOr("OS", "{}");
    }

    public static void setStorage(ItemStack stack, String json) {
        CompoundTag tag = tag(stack);
        tag.putString("OS", json);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    /** Bauplan des Geräts, oder null bei einem normalen (gecrafteten) Handy. */
    public static PhoneDesign design(ItemStack stack) {
        String s = tag(stack).getStringOr("Design", "");
        return s.isEmpty() ? null : PhoneDesign.parse(s);
    }

    public static void setDesign(ItemStack stack, PhoneDesign design) {
        CompoundTag tag = tag(stack);
        tag.putString("Design", design.toJson());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        // Farben und Form für das Item-Modell (Gehäusefarbe wird eingefärbt)
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(),
                List.of(design.form == PhoneDesign.FORM_TABLET ? "tablet" : "phone"),
                List.of(design.caseColor & 0xFFFFFF, design.frameColor & 0xFFFFFF)));
        if (!design.name.isBlank()) {
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(design.name));
        }
    }

    /** Speicher und Kennung von einem Gerät auf ein anderes übertragen (beim Umbau). */
    public static void copyData(ItemStack from, ItemStack to) {
        CompoundTag src = tag(from);
        CompoundTag tag = tag(to);
        tag.putString("OS", src.getStringOr("OS", "{}"));
        tag.putString("Id", src.getStringOr("Id", UUID.randomUUID().toString()));
        to.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    /** Feste Kennung des Geräts (damit der Bildschirm beim nächsten Öffnen weiß, dass es dasselbe Gerät ist). */
    public static String phoneId(ItemStack stack) {
        CompoundTag tag = tag(stack);
        String id = tag.getStringOr("Id", "");
        if (id.isEmpty()) {
            id = UUID.randomUUID().toString();
            tag.putString("Id", id);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
        return id;
    }

    public static int storageLimit(ItemStack stack) {
        PhoneDesign d = design(stack);
        return d == null ? MAX_STORAGE : Math.min(MAX_STORAGE, d.storageLimit());
    }

    public static int range(ItemStack stack) {
        PhoneDesign d = design(stack);
        return PcNetwork.RANGE + (d == null ? 0 : d.rangeBonus());
    }

    /** Das Handy in einer der Hände (Haupthand zuerst), sonst ein leerer Stapel. */
    public static ItemStack held(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack s = player.getItemInHand(hand);
            if (s.getItem() instanceof SmartphoneItem) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }
}
