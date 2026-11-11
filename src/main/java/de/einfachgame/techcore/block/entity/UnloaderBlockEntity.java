package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.registry.ModPipes;
import de.einfachgame.techcore.transport.TransportUtil;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * Entladeblock. Alle 4 Ticks bis zu 4 Gegenstände zwischen dem Wagen darüber und dem Inventar darunter
 * (oder daneben) verschieben. Je Gegenstand 1 Energie. Nichts geht verloren: Was nicht ins Ziel passt, bleibt.
 */
public class UnloaderBlockEntity extends BlockEntity implements EnergyConsumer {

    private static final int ITEMS_PER_STEP = 4;
    private static final Direction[] TARGET_SIDES = {Direction.DOWN, Direction.NORTH, Direction.SOUTH,
            Direction.WEST, Direction.EAST};

    private final EnergyBuffer energy = new EnergyBuffer(200);
    private final EnergyMeter usedMeter = new EnergyMeter();
    private boolean loading = false;
    private boolean starved = false;

    public UnloaderBlockEntity(BlockPos pos, BlockState state) {
        super(ModPipes.UNLOADER_ENTITY, pos, state);
    }

    public static void tick(Level world, BlockPos pos, BlockState state, UnloaderBlockEntity be) {
        int used = 0;
        if (world.getGameTime() % 4 == 0) {
            used = be.work(world, pos);
        }
        be.usedMeter.record(used);
    }

    private int work(Level world, BlockPos pos) {
        Container cart = findCart(world, pos);
        if (cart == null) {
            starved = false;
            return 0;
        }
        Direction side = null;
        Container store = null;
        for (Direction dir : TARGET_SIDES) {
            Container inv = TransportUtil.findInventory(world, pos.relative(dir));
            if (inv != null) {
                store = inv;
                side = dir;
                break;
            }
        }
        if (store == null) {
            return 0;
        }
        Container from = loading ? store : cart;
        Container to = loading ? cart : store;
        Direction fromSide = loading ? side.getOpposite() : Direction.DOWN;
        Direction toSide = loading ? Direction.DOWN : side.getOpposite();

        int moved = 0;
        while (moved < ITEMS_PER_STEP) {
            if (energy.getAmount() < 1) {
                starved = true;
                break;
            }
            ItemStack one = TransportUtil.extractOne(from, fromSide, s -> TransportUtil.canInsertOne(to, s, toSide));
            if (one.isEmpty()) {
                break;
            }
            ItemStack rest = TransportUtil.insert(to, one, toSide);
            if (!rest.isEmpty()) {
                ItemStack back = TransportUtil.insert(from, rest, fromSide); // zurücklegen, nichts geht verloren
                if (!back.isEmpty()) {
                    Containers.dropItemStack(world, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, back);
                }
                break;
            }
            energy.extract(1);
            moved++;
            starved = false;
        }
        if (moved > 0) {
            from.setChanged();
            to.setChanged();
            setChanged();
        }
        return moved;
    }

    /** Ein Wagen mit Inventar direkt über dem Block (dort liegt die Schiene). */
    private static Container findCart(Level world, BlockPos pos) {
        List<Entity> carts = world.getEntities((net.minecraft.world.entity.Entity) null, new AABB(pos.above()).inflate(0.25),
                e -> e instanceof Container && e.isAlive());
        return carts.isEmpty() ? null : (Container) carts.get(0);
    }

    public void toggleMode(Player player) {
        loading = !loading;
        setChanged();
        player.sendOverlayMessage(Component.translatable(loading ? "message.techcore.unloader.load"
                : "message.techcore.unloader.unload", energy.getAmount()));
    }

    @Override
    public EnergyBuffer getEnergyBuffer() {
        return energy;
    }

    @Override
    public int getUsedPerSecond() {
        return usedMeter.getPerSecond();
    }

    @Override
    public boolean isStarved() {
        return starved;
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Energie", energy.getAmount());
        view.putBoolean("Beladen", loading);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        energy.setAmount(view.getIntOr("Energie", 0));
        loading = view.getBooleanOr("Beladen", false);
    }
}
