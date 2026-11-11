package de.einfachgame.techcore.control;

import de.einfachgame.techcore.transport.TransportUtil;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Verladestation für Züge: steht neben dem Gleis, auf ihr (oben) steht eine Kiste. Hält ein Wagen mit Inventar
 * daneben (z. B. an einer Haltestelle), lädt sie ihn aus der Kiste voll (Modus Beladen) oder leert ihn in die
 * Kiste (Modus Entladen). Rechtsklick wechselt den Modus. Sie gibt Redstone, sobald sie fertig ist (Wagen voll
 * bzw. leer) - damit kann man die Haltestelle freigeben und den Zug weiterfahren lassen.
 */
public class CartLoaderBlock extends Block {

    public static final BooleanProperty UNLOAD = BooleanProperty.create("unload");

    public CartLoaderBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.getStateDefinition().any().setValue(BlockStateProperties.POWERED, false)
                .setValue(UNLOAD, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.POWERED, UNLOAD);
    }

    @Override
    protected void onPlace(BlockState state, Level world, BlockPos pos, BlockState old, boolean moved) {
        world.scheduleTick(pos, this, 10);
    }

    @Override
    protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        world.scheduleTick(pos, this, 10);
        Container chest = TransportUtil.findInventory(world, pos.above());
        List<Entity> carts = world.getEntities((Entity) null, new AABB(pos).inflate(1.2, 0.5, 1.2),
                e -> e instanceof AbstractMinecart && e instanceof Container && e.isAlive());
        boolean done = false;
        if (chest != null && !carts.isEmpty()) {
            Container cart = (Container) carts.get(0);
            boolean unload = state.getValue(UNLOAD);
            Container from = unload ? cart : chest;
            Container to = unload ? chest : cart;
            Direction fromSide = unload ? Direction.UP : Direction.DOWN;
            Direction toSide = unload ? Direction.DOWN : Direction.UP;
            int moved = 0;
            for (int i = 0; i < 32; i++) {
                ItemStack taken = TransportUtil.extractOne(from, fromSide, s -> TransportUtil.canInsertOne(to, s, toSide));
                if (taken.isEmpty()) {
                    break;
                }
                ItemStack rest = TransportUtil.insert(to, taken, toSide);
                if (!rest.isEmpty()) {
                    TransportUtil.insert(from, rest, fromSide);
                    break;
                }
                moved++;
            }
            done = moved == 0;
        }
        if (done != state.getValue(BlockStateProperties.POWERED)) {
            world.setBlock(pos, state.setValue(BlockStateProperties.POWERED, done), 3);
        }
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter world, BlockPos pos, Direction direction) {
        return state.getValue(BlockStateProperties.POWERED) ? 15 : 0;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!world.isClientSide()) {
            BlockState ns = state.cycle(UNLOAD);
            world.setBlock(pos, ns, 3);
            player.sendOverlayMessage(Component.translatable(ns.getValue(UNLOAD) ? "message.techcore.loader.unload"
                    : "message.techcore.loader.load"));
        }
        return InteractionResult.SUCCESS;
    }
}
