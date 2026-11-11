package de.einfachgame.techcore.train;

import de.einfachgame.techcore.fluid.FluidHolder;
import de.einfachgame.techcore.fluid.FluidTank;
import de.einfachgame.techcore.fluid.FluidType;
import de.einfachgame.techcore.registry.ModTrains;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Kesselwagen für Flüssigkeiten (16.000 mB, eine Sorte). Steht er still, tauscht er Flüssigkeit mit einem Tank,
 * einer Pumpe oder einem Rohr direkt unter der Schiene oder neben der Schiene aus: beladen oder entladen
 * (Schleichen + Rechtsklick wechselt). Rechtsklick zeigt den Inhalt.
 */
public class TankWagonEntity extends TrainCartEntity {

    public static final int CAPACITY = 16_000;
    private static final int RATE = 250;

    private final FluidTank tank = new FluidTank(CAPACITY);
    private boolean unload;

    public TankWagonEntity(EntityType<?> type, Level world) {
        super(type, world, () -> ModTrains.TANK_WAGON_ITEM);
    }

    @Override
    public boolean isRideable() {
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (player.getItemInHand(hand).is(ModTrains.COUPLER)) {
            return super.interact(player, hand, location);
        }
        if (!this.level().isClientSide()) {
            if (player.isShiftKeyDown()) {
                unload = !unload;
            }
            player.sendOverlayMessage(Component.translatable("message.techcore.tank_wagon.info", tank.describe(),
                    Component.translatable(unload ? "message.techcore.tank_wagon.unload"
                            : "message.techcore.tank_wagon.load")).withStyle(ChatFormatting.AQUA));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel server && this.tickCount % 5 == 0
                && this.getDeltaMovement().horizontalDistanceSqr() < 1e-4) {
            BlockPos rail = this.getCurrentBlockPosOrRailBelow();
            for (BlockPos p : new BlockPos[]{rail.below(), rail.north(), rail.south(), rail.east(), rail.west()}) {
                if (server.getBlockEntity(p) instanceof FluidHolder holder) {
                    exchange(holder);
                }
            }
        }
    }

    private void exchange(FluidHolder holder) {
        if (unload) {
            if (tank.amount() <= 0) {
                return;
            }
            int moved = holder.acceptFluid(tank.type(), Math.min(RATE, tank.amount()), Direction.UP, false);
            tank.extract(tank.type(), moved, false);
        } else {
            for (FluidTank other : holder.fluidTanks()) {
                FluidType t = other.type();
                if (t == FluidType.NONE || other.amount() <= 0 || !tank.accepts(t)) {
                    continue;
                }
                int room = tank.insert(t, RATE, true);
                int moved = holder.drainFluid(t, room, Direction.UP, false);
                tank.insert(t, moved, false);
                return;
            }
        }
    }

    @Override
    public BlockState getDefaultDisplayBlockState() {
        return ModTrains.TRAIN_PART.defaultBlockState().setValue(TrainPartBlock.PART, 5);
    }

    @Override
    public int getDefaultDisplayOffset() {
        return 4;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput view) {
        super.addAdditionalSaveData(view);
        tank.write(view, "Kessel");
        view.putInt("Entladen", unload ? 1 : 0);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput view) {
        super.readAdditionalSaveData(view);
        tank.read(view, "Kessel");
        unload = view.getIntOr("Entladen", 0) == 1;
    }
}
