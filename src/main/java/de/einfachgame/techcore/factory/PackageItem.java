package de.einfachgame.techcore.factory;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

/**
 * Paket aus der Verpackungsmaschine: enthält bis zu 9 Stapel. Rechtsklick packt es aus (Inhalt ins Inventar,
 * was nicht passt, fällt auf den Boden). So lassen sich viele verschiedene Sachen als ein Gegenstand verschicken.
 */
public class PackageItem extends Item {

    public PackageItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!world.isClientSide()) {
            ItemContainerContents contents = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
            contents.nonEmptyItemCopyStream().forEach(s -> {
                player.getInventory().placeItemBackInInventory(s, net.minecraft.util.Prediction.SERVER_ONLY);
            });
            stack.shrink(1);
        }
        return InteractionResult.SUCCESS;
    }
}
