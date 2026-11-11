package de.einfachgame.techcore.item;

import de.einfachgame.techcore.entity.CarEntity;
import de.einfachgame.techcore.registry.ModCars;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Das Elektroauto als Gegenstand: Rechtsklick auf den Boden stellt es in Blickrichtung hin. */
public class CarItem extends Item {

    private final java.util.function.BiFunction<Level, Item, CarEntity> factory;

    public CarItem(Properties settings) {
        this(settings, (w, i) -> new CarEntity(ModCars.CAR_TYPE, w));
    }

    /** Für andere Autos (Sportwagen). */
    public CarItem(Properties settings, java.util.function.BiFunction<Level, Item, CarEntity> factory) {
        super(settings);
        this.factory = factory;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getClickedFace() != Direction.UP) {
            return InteractionResult.PASS;
        }
        Level world = context.getLevel();
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = context.getClickedPos().above();
        Player player = context.getPlayer();
        CarEntity car = factory.apply(world, this);
        float yaw = player != null ? player.getYRot() : 0.0f;
        car.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0.0f);
        if (!world.noCollision(car, car.getBoundingBox())) {
            return InteractionResult.FAIL;
        }
        world.addFreshEntity(car);
        if (player == null || !player.isCreative()) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.SUCCESS;
    }
}
