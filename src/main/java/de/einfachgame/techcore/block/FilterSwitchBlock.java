package de.einfachgame.techcore.block;

import de.einfachgame.techcore.block.entity.BeltBlockEntity;
import de.einfachgame.techcore.transport.BeltKind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Filterweiche: Gegenstände wie der Filter gehen nach rechts, alle anderen geradeaus.
 * Rechtsklick mit einem Gegenstand in der Hand setzt den Filter (der Gegenstand bleibt in deiner Hand).
 * Schleichen und Rechtsklick mit leerer Hand entfernt den Filter. Mit leerer Hand dreht sie sich.
 */
public class FilterSwitchBlock extends BeltBlock {


    public FilterSwitchBlock(Properties settings) {
        super(settings, BeltKind.FILTER);
    }


    @Override
    protected InteractionResult interact(BlockState state, Level world, BlockPos pos, Player player) {
        if (world.getBlockEntity(pos) instanceof BeltBlockEntity belt) {
            ItemStack held = player.getMainHandItem();
            if (!held.isEmpty()) {
                if (!world.isClientSide()) {
                    belt.setFilter(held.getItem());
                    player.sendOverlayMessage(Component.translatable("message.techcore.filter.set", held.getHoverName()));
                }
                return InteractionResult.SUCCESS;
            }
            if (player.isShiftKeyDown()) {
                if (!world.isClientSide()) {
                    belt.setFilter(null);
                    player.sendOverlayMessage(Component.translatable("message.techcore.filter.cleared"));
                }
                return InteractionResult.SUCCESS;
            }
        }
        return super.interact(state, world, pos, player);
    }
}
