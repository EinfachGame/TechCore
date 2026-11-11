package de.einfachgame.techcore.train;

import de.einfachgame.techcore.registry.ModTrains;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Personenwagen: eine Lore mit zwei Sitzen hintereinander, zum Ankuppeln an eine Lok. */
public class PassengerWagonEntity extends TrainCartEntity {

    public PassengerWagonEntity(EntityType<?> type, Level world) {
        super(type, world, () -> ModTrains.PASSENGER_WAGON_ITEM);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().size() < 2;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scaleFactor) {
        Vec3 base = super.getPassengerAttachmentPoint(passenger, dimensions, scaleFactor);
        if (this.getPassengers().size() < 2) {
            return base;
        }
        double z = this.getPassengers().indexOf(passenger) == 0 ? 0.3 : -0.3;
        return base.add(new Vec3(0, 0, z).yRot(-this.getYRot() * Mth.DEG_TO_RAD));
    }

    @Override
    public BlockState getDefaultDisplayBlockState() {
        return ModTrains.TRAIN_PART.defaultBlockState().setValue(TrainPartBlock.PART, 4);
    }

    @Override
    public int getDefaultDisplayOffset() {
        return 4;
    }
}
