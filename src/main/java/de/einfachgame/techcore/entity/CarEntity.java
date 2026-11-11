package de.einfachgame.techcore.entity;

import de.einfachgame.techcore.car.CarControls;
import de.einfachgame.techcore.registry.ModCars;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Das Elektroauto. Rechtsklick: einsteigen (Fahrer, dann Beifahrer). W/S: Gas und Bremse/Rückwärts, A/D: lenken,
 * Leertaste: Handbremse, Schleichen: aussteigen. Fährt über Stufen bis 1 Block hoch.
 *
 * <p>Akku: 20.000 Energie, 2 Energie je gefahrenem Block (also etwa 10.000 Blöcke Reichweite). Geladen wird an der
 * Ladesäule. Ist der Akku leer, rollt das Auto nur noch aus. Ein Schlag (ohne Fahrer) baut das Auto ab; die
 * Ladung bleibt dabei nicht erhalten.
 *
 * <p>Gesteuert wird auf dem Rechner des Fahrers (wie beim Boot), der Server zählt die gefahrene Strecke und bucht
 * die Energie ab.
 */
public class CarEntity extends Entity implements Chargeable {

    public static final int CAPACITY = 20_000;
    private static final EntityDataAccessor<Integer> ENERGY =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.INT);

    private static final double MAX_SPEED = 0.9;       // Blöcke pro Tick (= 18 Blöcke/s)
    private static final double MAX_REVERSE = 0.2;
    private static final double ACCEL = 0.018;
    private static final double BRAKE = 0.05;

    private double speed = 0;
    private float steer = 0;
    private float wheelRotation = 0;
    private float lastWheelRotation = 0;
    private double distanceBuffer = 0;
    private Vec3 lastServerPos = null;
    private int hudCooldown = 0;

    public CarEntity(EntityType<? extends CarEntity> type, Level world) {
        super(type, world);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ENERGY, 0);
    }

    public int getEnergy() {
        return this.entityData.get(ENERGY);
    }

    public void setEnergy(int value) {
        this.entityData.set(ENERGY, Math.max(0, Math.min(tankSize(), value)));
    }

    /** Lädt das Auto; gibt zurück, wie viel wirklich aufgenommen wurde. */
    @Override
    public int charge(int amount) {
        int free = tankSize() - getEnergy();
        int taken = Math.min(free, Math.max(0, amount));
        setEnergy(getEnergy() + taken);
        return taken;
    }

    @Override
    public int storedEnergy() {
        return getEnergy();
    }

    @Override
    public int energyCapacity() {
        return CAPACITY;
    }

    // ---------- Werte, die andere Fahrzeuge (Sportwagen) ändern ----------

    protected double maxSpeed() {
        return MAX_SPEED;
    }

    protected double accel() {
        return ACCEL;
    }

    /** Akku bzw. Tank (Energie bzw. mB). */
    public int tankSize() {
        return CAPACITY;
    }

    /** Verbrauch je gefahrenem Block. */
    protected double costPerBlock() {
        return 2.0;
    }

    protected net.minecraft.world.item.Item dropItem() {
        return ModCars.CAR_ITEM;
    }

    protected String hudKey() {
        return "message.techcore.car.hud";
    }

    protected String infoKey() {
        return "message.techcore.car.info";
    }

    /** Fahrgeräusch (Elektroauto: leise). */
    protected void drivingSound(double distancePerTick) {
    }

    public float getSteer() {
        return steer;
    }

    public float getWheelRotation(float tickProgress) {
        return Mth.lerp(tickProgress, lastWheelRotation, wheelRotation);
    }

    @Override
    public void tick() {
        double startX = this.getX();
        double startZ = this.getZ();
        super.tick();
        float lastYawValue = this.getYRot();
        if (this.isLocalInstanceAuthoritative()) {
            int input = this.getControllingPassenger() != null && this.level().isClientSide()
                    ? CarControls.read() : 0;
            drive(input);
        } else {
            this.setDeltaMovement(Vec3.ZERO);
        }
        // Räder drehen sich mit der Strecke (nur für die Anzeige)
        double moved = Math.sqrt(Mth.square(this.getX() - startX) + Mth.square(this.getZ() - startZ));
        Vec3 forward = Vec3.directionFromRotation(0, this.getYRot());
        double sign = Math.signum((this.getX() - startX) * forward.x + (this.getZ() - startZ) * forward.z);
        lastWheelRotation = wheelRotation;
        wheelRotation += (float) (moved * sign / 0.375); // Radius 0,375 Blöcke

        if (!this.level().isClientSide()) {
            serverTick();
        }
        if (this.getFirstPassenger() != null && this.isLocalInstanceAuthoritative()) {
            float delta = this.getYRot() - lastYawValue;
            for (Entity passenger : this.getPassengers()) {
                passenger.setYRot(passenger.getYRot() + delta);
                passenger.setYHeadRot(passenger.getYHeadRot() + delta);
            }
        }
    }

    private void drive(int input) {
        boolean hasEnergy = getEnergy() > 0;
        boolean fwd = (input & CarControls.FORWARD) != 0;
        boolean back = (input & CarControls.BACK) != 0;
        boolean left = (input & CarControls.LEFT) != 0;
        boolean right = (input & CarControls.RIGHT) != 0;
        boolean handbrake = (input & CarControls.BRAKE) != 0;

        if (fwd && hasEnergy) {
            speed = speed < 0 ? speed + BRAKE : Math.min(maxSpeed(), speed + accel() * (1.0 - speed / maxSpeed() * 0.6));
        } else if (back) {
            speed = speed > 0 ? Math.max(0, speed - BRAKE) : (hasEnergy ? Math.max(-MAX_REVERSE, speed - accel()) : speed);
        } else {
            speed *= this.onGround() ? 0.985 : 0.995; // ausrollen
        }
        if (handbrake) {
            speed *= 0.85;
        }
        if (Math.abs(speed) < 0.002) {
            speed = 0;
        }

        float targetSteer = left ? -1 : right ? 1 : 0;
        steer += (targetSteer - steer) * 0.3f;
        double turnRate = 3.2 * Math.min(1.0, Math.abs(speed) * 4) * Math.signum(speed);
        this.setYRot(this.getYRot() + (float) (steer * turnRate));

        Vec3 dir = Vec3.directionFromRotation(0, this.getYRot());
        double vy = this.getDeltaMovement().y;
        vy = this.onGround() ? -0.04 : vy - 0.08;
        this.setDeltaMovement(dir.x * speed, vy, dir.z * speed);
        this.move(MoverType.SELF, this.getDeltaMovement());
        if (this.horizontalCollision) {
            speed *= 0.3; // gegen eine Wand gefahren
        }
    }

    private void serverTick() {
        Vec3 now = new Vec3(this.getX(), this.getY(), this.getZ());
        if (lastServerPos != null) {
            double dx = now.x - lastServerPos.x;
            double dz = now.z - lastServerPos.z;
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist < 5) {
                distanceBuffer += dist;
            }
            int cost = (int) (distanceBuffer * costPerBlock());
            if (cost > 0) {
                distanceBuffer -= cost / costPerBlock();
                setEnergy(getEnergy() - cost);
            }
            if (dist > 0.02) {
                drivingSound(dist);
            }
            // Anzeige für den Fahrer
            if (--hudCooldown <= 0 && this.getControllingPassenger() instanceof ServerPlayer driver) {
                hudCooldown = 10;
                int kmh = (int) Math.round(dist * 20 * 3.6);
                int percent = (int) Math.round(getEnergy() * 100.0 / tankSize());
                driver.sendOverlayMessage(Component.translatable(hudKey(), kmh, percent));
            }
        }
        lastServerPos = now;
    }

    // ---------- Einsteigen und Sitze ----------

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, net.minecraft.world.phys.Vec3 location) {
        if (player.isShiftKeyDown()) {
            if (!this.level().isClientSide()) {
                player.sendOverlayMessage(Component.translatable(infoKey(), getEnergy(), tankSize()));
            }
            return InteractionResult.SUCCESS;
        }
        if (!this.level().isClientSide() && this.getPassengers().size() < 2) {
            player.startRiding(this);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().size() < 2;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return this.getFirstPassenger() instanceof Player player ? player : null;
    }

    /** Fahrer links vorne, Beifahrer rechts vorne. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scaleFactor) {
        int index = this.getPassengers().indexOf(passenger);
        double side = index == 0 ? 0.42 : -0.42;
        return new Vec3(side, 0.25, -0.2).yRot(-this.getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean canBeCollidedWith(Entity entity) {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public float maxUpStep() {
        return 1.0f;
    }

    /** Ein Schlag ohne Fahrer baut das Auto ab (es fällt als Gegenstand heraus). */
    @Override
    public boolean hurtServer(ServerLevel world, DamageSource source, float amount) {
        if (this.isRemoved() || this.isVehicle()) {
            return false;
        }
        if (source.getEntity() instanceof Player player) {
            if (!player.isCreative()) {
                this.spawnAtLocation(world, dropItem());
            }
            this.discard();
            return true;
        }
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput view) {
        setEnergy(view.getIntOr("Energie", 0));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput view) {
        view.putInt("Energie", getEnergy());
    }
}
