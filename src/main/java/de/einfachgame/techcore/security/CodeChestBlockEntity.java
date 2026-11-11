package de.einfachgame.techcore.security;

import de.einfachgame.techcore.registry.ModSecurity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Inhalt und Schloss einer Codekiste. Absichtlich KEIN Container: So können Trichter, Rohre und Arme nichts
 * herausholen. Das Kisteninventar bekommt nur, wer entsperrt hat.
 */
public class CodeChestBlockEntity extends BlockEntity implements LockedBlock {

    private final CodeLock lock = new CodeLock();
    private final NonNullList<ItemStack> items;
    private int viewers;

    public CodeChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModSecurity.CODE_CHEST_ENTITY, pos, state);
        int size = state.getBlock() instanceof CodeChestBlock b ? b.slots : 27;
        this.items = NonNullList.withSize(size, ItemStack.EMPTY);
    }

    @Override
    public CodeLock lock() {
        return lock;
    }

    @Override
    public int lockKind() {
        return 0;
    }

    @Override
    public Component lockTitle() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public void lockChanged() {
        setChanged();
    }

    /** Ein Container nur für das geöffnete Menü (schreibt direkt in die Liste der Kiste). */
    private SimpleContainer view() {
        BlockEntity self = this;
        SimpleContainer c = new SimpleContainer(items.size()) {
            @Override
            public ItemStack getItem(int slot) {
                return items.get(slot);
            }

            @Override
            public void setItem(int slot, ItemStack stack) {
                items.set(slot, stack);
                self.setChanged();
            }

            @Override
            public ItemStack removeItem(int slot, int amount) {
                ItemStack r = ContainerHelper.removeItem(items, slot, amount);
                self.setChanged();
                return r;
            }

            @Override
            public ItemStack removeItemNoUpdate(int slot) {
                return ContainerHelper.takeItem(items, slot);
            }

            @Override
            public boolean isEmpty() {
                return items.stream().allMatch(ItemStack::isEmpty);
            }

            @Override
            public void setChanged() {
                self.setChanged();
            }

            @Override
            public boolean stillValid(Player player) {
                return !self.isRemoved() && player.distanceToSqr(worldPosition.getX() + 0.5,
                        worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64;
            }

            @Override
            public void startOpen(net.minecraft.world.entity.ContainerUser user) {
                viewers++;
                updateLid();
            }

            @Override
            public void stopOpen(net.minecraft.world.entity.ContainerUser user) {
                viewers = Math.max(0, viewers - 1);
                updateLid();
            }
        };
        return c;
    }

    private void updateLid() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        boolean open = viewers > 0;
        if (state.hasProperty(BlockStateProperties.OPEN) && state.getValue(BlockStateProperties.OPEN) != open) {
            level.setBlock(worldPosition, state.setValue(BlockStateProperties.OPEN, open), 3);
            level.playSound(null, worldPosition, open ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE,
                    SoundSource.BLOCKS, 0.6f, open ? 1.0f : 0.9f);
        }
    }

    @Override
    public void onUnlocked(ServerPlayer player) {
        int rows = items.size() / 9;
        SimpleContainer container = view();
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> rows >= 6 ? ChestMenu.sixRows(id, inv, container)
                : ChestMenu.threeRows(id, inv, container), lockTitle()));
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        ContainerHelper.saveAllItems(view, items);
        lock.save(view);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        for (int i = 0; i < items.size(); i++) {
            items.set(i, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(view, items);
        lock.load(view);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        if (level != null) {
            for (ItemStack s : items) {
                if (!s.isEmpty()) {
                    Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, s);
                }
            }
            items.replaceAll(s -> ItemStack.EMPTY);
        }
        super.preRemoveSideEffects(pos, oldState);
    }
}
