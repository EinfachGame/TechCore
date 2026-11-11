package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.entity.TechCartEntity;
import de.einfachgame.techcore.registry.ModRails;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Nur noch zum Umwandeln alter Welten: Der alte Wagen-Block wird beim ersten Tick zur neuen Lore. Der Inhalt
 * wandert in die Lore, der Block verschwindet. Nichts geht verloren und nichts wird verdoppelt.
 */
public class CartBlockEntity extends BlockEntity {

    private final NonNullList<ItemStack> items = NonNullList.withSize(9, ItemStack.EMPTY);

    public CartBlockEntity(BlockPos pos, BlockState state) {
        super(ModRails.CART_ENTITY, pos, state);
    }

    public static void tick(Level world, BlockPos pos, BlockState state, CartBlockEntity be) {
        TechCartEntity cart = new TechCartEntity(ModRails.CART_TYPE, world);
        cart.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0f, 0.0f);
        for (int i = 0; i < be.items.size(); i++) {
            cart.setItem(i, be.items.get(i));
            be.items.set(i, ItemStack.EMPTY);
        }
        world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        world.addFreshEntity(cart);
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        ContainerHelper.saveAllItems(view, items);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        ContainerHelper.loadAllItems(view, items);
    }
}
