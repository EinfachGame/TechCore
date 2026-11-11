package de.einfachgame.techcore.oil;

import de.einfachgame.techcore.fluid.FluidHolder;
import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.fluid.FluidType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Kanister (10 Eimer = 10.000 mB) für Benzin, Diesel, Schmieröl oder Rohöl.
 * Schleichen + Rechtsklick auf Tank, Speicher, Raffinerie oder Zapfsäule: füllen. Rechtsklick ohne Schleichen:
 * in den Block ausgießen. Rechtsklick auf Sportwagen bzw. Diesellok: tanken. Der Balken zeigt den Füllstand.
 */
public class CanisterItem extends Item {

    public static final int CAPACITY = 10_000;

    public CanisterItem(Properties settings) {
        super(settings);
    }

    public static FluidType fluid(ItemStack stack) {
        CompoundTag t = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return FluidType.byKey(t.getStringOr("Fluessigkeit", "none"));
    }

    public static int amount(ItemStack stack) {
        CompoundTag t = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return Math.max(0, Math.min(CAPACITY, t.getIntOr("Menge", 0)));
    }

    private static void set(ItemStack stack, FluidType type, int amount) {
        CompoundTag t = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (amount <= 0) {
            t.remove("Fluessigkeit");
            t.remove("Menge");
        } else {
            t.putString("Fluessigkeit", type.key());
            t.putInt("Menge", amount);
        }
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
    }

    /** Gießt bis zu "max" mB der Sorte "type" aus; gibt die Menge zurück. */
    public static int pour(ItemStack stack, FluidType type, int max) {
        if (fluid(stack) != type) {
            return 0;
        }
        int n = Math.max(0, Math.min(max, amount(stack)));
        set(stack, type, amount(stack) - n);
        return n;
    }

    /** Füllt bis zu "max" mB ein; gibt die Menge zurück. */
    public static int fill(ItemStack stack, FluidType type, int max) {
        FluidType now = fluid(stack);
        if (now != FluidType.NONE && now != type) {
            return 0;
        }
        int n = Math.max(0, Math.min(max, CAPACITY - amount(stack)));
        set(stack, type, amount(stack) + n);
        return n;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        Player player = context.getPlayer();
        if (!(world.getBlockEntity(context.getClickedPos()) instanceof FluidHolder holder) || player == null) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = context.getItemInHand();
        int moved = 0;
        if (player.isShiftKeyDown()) {
            FluidType want = fluid(stack);
            for (FluidTank t : holder.fluidTanks()) {
                FluidType type = t.type();
                if (type == FluidType.NONE || type == FluidType.STEAM || t.amount() <= 0
                        || want != FluidType.NONE && want != type) {
                    continue;
                }
                int room = CAPACITY - amount(stack);
                int got = holder.drainFluid(type, room, context.getClickedFace(), false);
                moved = fill(stack, type, got);
                break;
            }
        } else if (amount(stack) > 0) {
            FluidType type = fluid(stack);
            int put = holder.acceptFluid(type, amount(stack), context.getClickedFace(), false);
            moved = pour(stack, type, put);
        }
        player.sendOverlayMessage(Component.translatable("message.techcore.canister.info",
                Component.translatable(fluid(stack).translationKey()), amount(stack), CAPACITY)
                .withStyle(moved > 0 ? ChatFormatting.AQUA : ChatFormatting.GRAY));
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return amount(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * amount(stack) / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return fluid(stack).color() & 0xFFFFFF;
    }
}
