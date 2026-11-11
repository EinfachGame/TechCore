package de.einfachgame.techcore.ropeway;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Eine Gondel, ein Sessel, ein Schleppbügel oder ein Frachtkorb einer Seilbahn.
 *
 * <p>Die Kabine steuert sich nicht selbst: Ihre Antriebsstation sagt ihr jeden Tick, wo sie ist (siehe
 * {@link RopewayStationBlockEntity#updateCabin}). Was zur Kabine gehört (Fracht, Platz in der Reihe) speichert die
 * Station, darum wird die Kabine selbst nie gespeichert: Ist die Gegend nicht geladen, verschwindet sie und die
 * Station setzt sie wieder ein, sobald die Stelle geladen ist. So kann es keine doppelten Kabinen geben und keine
 * Fracht verloren gehen.
 */
public class RopewayCabinEntity extends Entity {

    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(RopewayCabinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLOR =
            SynchedEntityData.defineId(RopewayCabinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DOOR =
            SynchedEntityData.defineId(RopewayCabinEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HANG =
            SynchedEntityData.defineId(RopewayCabinEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> LOADED =
            SynchedEntityData.defineId(RopewayCabinEntity.class, EntityDataSerializers.BOOLEAN);

    private BlockPos station = BlockPos.ZERO;
    private int slot = -1;
    private float doorOld;
    private float swing;
    private float swingOld;
    private double lastSpeed;
    private Vec3 lastPos;

    public RopewayCabinEntity(EntityType<? extends RopewayCabinEntity> type, Level world) {
        super(type, world);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(COLOR, 0);
        builder.define(DOOR, 0f);
        builder.define(HANG, 3f);
        builder.define(LOADED, false);
    }

    public void setup(BlockPos stationPos, int slotIndex, CabinKind kind, int color) {
        this.station = stationPos.immutable();
        this.slot = slotIndex;
        this.entityData.set(KIND, kind.ordinal());
        this.entityData.set(COLOR, color);
    }

    public BlockPos station() {
        return station;
    }

    public int slot() {
        return slot;
    }

    public CabinKind kind() {
        return CabinKind.byIndex(this.entityData.get(KIND));
    }

    public int color() {
        return this.entityData.get(COLOR);
    }

    public void setDoor(float open) {
        if (Math.abs(this.entityData.get(DOOR) - open) > 0.001f) {
            this.entityData.set(DOOR, open);
        }
    }

    public float door(float tickProgress) {
        return Mth.lerp(tickProgress, doorOld, this.entityData.get(DOOR));
    }

    public void setHang(float hang) {
        if (Math.abs(this.entityData.get(HANG) - hang) > 0.01f) {
            this.entityData.set(HANG, hang);
        }
    }

    /** Abstand vom Kabinenboden bis zum Seil (für das Gehänge). */
    public float hang() {
        return this.entityData.get(HANG);
    }

    public void setLoaded(boolean loaded) {
        if (this.entityData.get(LOADED) != loaded) {
            this.entityData.set(LOADED, loaded);
        }
    }

    public boolean loaded() {
        return this.entityData.get(LOADED);
    }

    /** Pendeln beim Anfahren und Bremsen (nur Anzeige, in Grad). */
    public float swing(float tickProgress) {
        return Mth.lerp(tickProgress, swingOld, swing);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            doorOld = this.entityData.get(DOOR);
            // Pendeln aus der Beschleunigung längs der Fahrtrichtung
            Vec3 now = this.position();
            double speed = lastPos == null ? 0 : now.subtract(lastPos).horizontalDistance();
            double accel = speed - lastSpeed;
            lastSpeed = speed;
            lastPos = now;
            swingOld = swing;
            float target = (float) Mth.clamp(-accel * 600.0, -8.0, 8.0);
            swing += (target - swing) * 0.08f;
            swing *= 0.985f;
            return;
        }
        if (!(this.level() instanceof ServerLevel server)
                || !server.isLoaded(station)
                || !(server.getBlockEntity(station) instanceof RopewayStationBlockEntity drive)
                || !drive.updateCabin(this)) {
            this.ejectPassengers();
            this.discard();
        }
    }

    // ---------- Einsteigen ----------

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        CabinKind kind = kind();
        if (kind.cargo) {
            if (!this.level().isClientSide()
                    && this.level().getBlockEntity(station) instanceof RopewayStationBlockEntity drive) {
                player.sendOverlayMessage(Component.translatable("message.techcore.ropeway.cargo",
                        drive.cargoCount(slot)));
            }
            return InteractionResult.SUCCESS;
        }
        if (!this.level().isClientSide() && this.getPassengers().size() < kind.seats && !player.isPassenger()) {
            if (this.level().getBlockEntity(station) instanceof RopewayStationBlockEntity drive && drive.needsTicket()
                    && !player.isCreative() && !hasTicket(player)) {
                player.sendOverlayMessage(Component.translatable("message.techcore.ropeway.ticket")
                        .withStyle(net.minecraft.ChatFormatting.RED));
                return InteractionResult.SUCCESS;
            }
            player.startRiding(this);
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean hasTicket(Player player) {
        net.minecraft.world.entity.player.Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(de.einfachgame.techcore.registry.ModWinter.LIFT_PASS)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().size() < kind().seats;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scaleFactor) {
        int index = Math.max(0, this.getPassengers().indexOf(passenger));
        double[] s = kind().seat(index);
        float scale = kind().scale;
        return new Vec3(s[0] * scale, s[1], s[2] * scale).yRot(-this.getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith(Entity entity) {
        return false;
    }

    /** Kabinen lassen sich nicht zerschlagen (sie gehören zur Station). */
    @Override
    public boolean hurtServer(ServerLevel world, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput view) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput view) {
    }
}
