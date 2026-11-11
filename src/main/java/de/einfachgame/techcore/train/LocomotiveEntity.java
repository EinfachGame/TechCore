package de.einfachgame.techcore.train;

import de.einfachgame.techcore.block.EndStopBlock;
import de.einfachgame.techcore.entity.Chargeable;
import de.einfachgame.techcore.rail.ElectricRailBlock;
import de.einfachgame.techcore.rail.StationRailBlock;
import de.einfachgame.techcore.registry.ModTrains;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Lokomotive (Dampf, Diesel, Elektro, Rangierlok). Sie ist eine Lore mit eigenem Antrieb.
 *
 * <p>Fahren von Hand: einsteigen (Rechtsklick), W = Fahrregler auf, S = Fahrregler zu bzw. rückwärts,
 * Leertaste = Schnellbremse, Schleichen = aussteigen. Oben stehen Tempo, Regler, Brennstoff/Akku und der nächste
 * Halt. Automatik: Schleichen + Rechtsklick mit leerer Hand. Dann fährt die Lok allein, hält an jeder Station
 * (bzw. nur an denen im Fahrplan) für die Haltezeit, wendet am Prellbock oder am Streckenende.
 *
 * <p>Zugsicherung: Vor einem roten Signal (in Fahrtrichtung) bremst die Lok immer bis zum Halt, auch von Hand.
 * Brennstoff: Rechtsklick mit Kohle, Holzkohle, Kohleblock, Lohenrute oder Lavaeimer. Elektroloks laden auf
 * Stromschienen (Antriebsschiene mit Strom) und an der Ladesäule.
 */
public class LocomotiveEntity extends TrainCartEntity implements Chargeable {

    private static final EntityDataAccessor<Boolean> WORKING =
            SynchedEntityData.defineId(LocomotiveEntity.class, EntityDataSerializers.BOOLEAN);

    public static final int BATTERY = 40_000;
    private static final int MAX_FUEL = 36_000;
    private static final int MAX_SCHEDULE = 16;

    private final LocoKind kind;
    private Vec3 forward = new Vec3(0, 0, 1);
    private double throttle;
    private int fuel;
    private int battery;
    private boolean auto;
    private int autoDir = 1;
    private int dwell = 10;
    private int dwellLeft;
    private BlockPos lastStation;
    private final List<BlockPos> schedule = new ArrayList<>();
    private int nextStop;
    private int stuck;
    private int hud;
    private boolean redSignal;
    private double desired;

    public LocomotiveEntity(EntityType<?> type, Level world, LocoKind kind, Supplier<Item> drop) {
        super(type, world, drop);
        this.kind = kind;
    }

    public LocoKind kind() {
        return kind;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(WORKING, false);
    }

    // ------------------------------------------------------------------ Energie

    @Override
    public int charge(int amount) {
        if (!kind.electric) {
            return 0;
        }
        int taken = Math.max(0, Math.min(amount, BATTERY - battery));
        battery += taken;
        return taken;
    }

    @Override
    public int storedEnergy() {
        return kind.electric ? battery : 0;
    }

    @Override
    public int energyCapacity() {
        return kind.electric ? BATTERY : 0;
    }

    private static int burnTicks(ItemStack stack) {
        if (stack.is(Items.COAL) || stack.is(Items.CHARCOAL)) {
            return 3_600;
        }
        if (stack.is(Items.COAL_BLOCK)) {
            return 32_400;
        }
        if (stack.is(Items.BLAZE_ROD)) {
            return 2_400;
        }
        if (stack.is(Items.LAVA_BUCKET)) {
            return 12_000;
        }
        return 0;
    }

    /** Diesellok: Tankgröße in mB Diesel (1 mB = 4 Ticks Fahrt). */
    public static final int DIESEL_TANK = MAX_FUEL / 4;

    public int dieselEquivalent() {
        return fuel / 4;
    }

    /** Diesel tanken (nur Diesellok); gibt die aufgenommene Menge in mB zurück. */
    public int refuelDiesel(int mb) {
        if (kind != LocoKind.DIESEL) {
            return 0;
        }
        int n = Math.max(0, Math.min(mb, (MAX_FUEL - fuel) / 4));
        fuel += n * 4;
        return n;
    }

    private boolean hasPower() {
        return kind.electric ? battery > 0 : fuel > 0;
    }

    // ------------------------------------------------------------------ Bedienung

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(ModTrains.COUPLER)) {
            return super.interact(player, hand, location);
        }
        if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (stack.getItem() instanceof de.einfachgame.techcore.oil.CanisterItem && kind == LocoKind.DIESEL) {
            int poured = de.einfachgame.techcore.oil.CanisterItem.pour(stack,
                    de.einfachgame.techcore.fluid.FluidType.DIESEL, (MAX_FUEL - fuel) / 4);
            fuel += poured * 4;
            say(player, Component.translatable("message.techcore.loco.fuel", fuel / 1200, fuel / 20 % 60));
            return InteractionResult.SUCCESS;
        }
        int burn = burnTicks(stack);
        if (!kind.electric && burn > 0) {
            if (fuel + burn <= MAX_FUEL) {
                fuel += burn;
                if (!player.isCreative()) {
                    if (stack.is(Items.LAVA_BUCKET)) {
                        player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                    } else {
                        stack.shrink(1);
                    }
                }
            }
            say(player, Component.translatable("message.techcore.loco.fuel", fuel / 1200, fuel / 20 % 60));
            return InteractionResult.SUCCESS;
        }
        if (stack.is(ModTrains.SCHEDULE)) {
            schedule.clear();
            schedule.addAll(ScheduleItem.stops(stack));
            nextStop = 0;
            lastStation = null;
            say(player, Component.translatable("message.techcore.loco.schedule", schedule.size()));
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown() && stack.isEmpty()) {
            auto = !auto;
            dwellLeft = 0;
            if (auto && Math.abs(throttle) < 0.05) {
                throttle = 0;
            }
            say(player, Component.translatable(auto ? "message.techcore.loco.auto" : "message.techcore.loco.manual"));
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown() && stack.is(Items.CLOCK)) {
            dwell = dwell >= 60 ? 5 : dwell + 5;
            say(player, Component.translatable("message.techcore.loco.dwell", dwell));
            return InteractionResult.SUCCESS;
        }
        return super.interact(player, hand, location);
    }

    private static void say(Player player, Component text) {
        player.sendOverlayMessage(text.copy().withStyle(ChatFormatting.AQUA));
    }

    // ------------------------------------------------------------------ Fahren

    @Override
    public void tick() {
        if (this.level() instanceof ServerLevel server) {
            serverTick(server);
        } else if (this.entityData.get(WORKING) && this.random.nextInt(kind == LocoKind.STEAM ? 2 : 5) == 0) {
            Vec3 p = this.position();
            this.level().addParticle(kind == LocoKind.STEAM ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE,
                    p.x, p.y + 1.3, p.z, 0, 0.05, 0);
        }
        super.tick();
    }

    private void serverTick(ServerLevel server) {
        Vec3 m = this.getDeltaMovement();
        Vec3 flat = new Vec3(m.x, 0, m.z);
        double speed = flat.length();
        if (speed > 0.01) {
            Vec3 axis = flat.scale(1.0 / speed);
            forward = forward.dot(axis) >= 0 ? axis : axis.scale(-1);
        }
        boolean brake = false;
        if (this.getControllingPassenger() instanceof ServerPlayer driver) {
            Input in = driver.getLastClientInput();
            if (in.forward()) {
                throttle = Math.min(1.0, throttle + 0.02);
            }
            if (in.backward()) {
                throttle = Math.max(-1.0, throttle - 0.02);
            }
            if (in.jump()) {
                throttle = 0;
                brake = true;
            }
            if (in.forward() || in.backward()) {
                auto = false;
            }
        }
        double target = auto ? autoTarget(server, speed) : throttle;

        // Zugsicherung: rotes Signal voraus
        int dirSign = target >= 0 ? 1 : -1;
        Vec3 travel = forward.scale(dirSign);
        double limit = kind.maxSpeed;
        double signal = distanceToRedSignal(server, travel);
        redSignal = signal >= 0;
        if (redSignal) {
            limit = Math.min(limit, Math.sqrt(2 * kind.accel * 2 * Math.max(0, signal - 1.5)));
        }
        if (auto) {
            double station = distanceToStop(server, travel);
            if (station >= 0) {
                limit = Math.min(limit, Math.max(0.03, Math.sqrt(2 * kind.accel * 2 * Math.max(0, station))));
            }
        }

        // Energie
        boolean wantsToMove = Math.abs(target) > 0.02 && limit > 0.001;
        if (wantsToMove && hasPower()) {
            if (kind.electric) {
                battery = Math.max(0, battery - (2 + (int) Math.round(Math.abs(target) * 6)));
            } else {
                fuel = Math.max(0, fuel - 1);
            }
        }
        if (kind.electric) {
            chargeFromRail(server);
        }
        boolean powered = wantsToMove && hasPower();
        desired = powered ? Math.signum(target) * Math.min(Math.abs(target) * kind.maxSpeed, limit) : 0;
        if (brake || (redSignal && limit < 0.01)) {
            desired = 0;
        }
        boolean working = powered && Math.abs(desired) > 0.001;
        if (this.entityData.get(WORKING) != working) {
            this.entityData.set(WORKING, working);
        }
        if (working && this.tickCount % 80 == 0 && kind == LocoKind.STEAM) {
            server.playSound(null, this.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.3f, 0.7f);
        }
        hud(speed);
    }

    /** Ziel-Regler im Automatikbetrieb (-1 .. 1). */
    private double autoTarget(ServerLevel server, double speed) {
        BlockPos here = this.getCurrentBlockPosOrRailBelow();
        BlockState rail = server.getBlockState(here);
        if (dwellLeft > 0) {
            dwellLeft--;
            if (dwellLeft == 0) {
                lastStation = here.immutable();
                if (!schedule.isEmpty()) {
                    nextStop = (nextStop + 1) % schedule.size();
                }
                server.playSound(null, here, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 0.6f, 1.2f);
            }
            return 0;
        }
        if (rail.getBlock() instanceof StationRailBlock && isMyStop(here) && !here.equals(lastStation)) {
            if (speed < 0.02) {
                dwellLeft = dwell * 20;
            }
            return 0; // anhalten
        }
        if (lastStation != null && here.distManhattan(lastStation) > 8) {
            lastStation = null; // weit genug weg: beim nächsten Mal hier wieder halten
        }
        // Wenden: Prellbock voraus, Wand oder lange stehen geblieben
        BlockPos ahead = BlockPos.containing(this.position().add(forward.scale(autoDir * 1.2)));
        boolean endStop = server.getBlockState(ahead).getBlock() instanceof EndStopBlock
                || server.getBlockState(ahead.above()).getBlock() instanceof EndStopBlock;
        if (this.horizontalCollision || endStop || (speed < 0.005 && !redSignal && ++stuck > 60)) {
            autoDir = -autoDir;
            stuck = 0;
            lastStation = null;
        } else if (speed > 0.02) {
            stuck = 0;
        }
        return 0.85 * autoDir;
    }

    private boolean isMyStop(BlockPos pos) {
        return schedule.isEmpty() || schedule.get(Math.floorMod(nextStop, schedule.size())).equals(pos);
    }

    /** Abstand zur nächsten Station, an der gehalten wird (geradeaus voraus, bis 14 Blöcke), sonst -1. */
    private double distanceToStop(ServerLevel server, Vec3 travel) {
        Vec3 p = this.position();
        for (int k = 1; k <= 14; k++) {
            BlockPos pos = BlockPos.containing(p.add(travel.scale(k)));
            for (BlockPos q : new BlockPos[]{pos, pos.below(), pos.above()}) {
                if (server.getBlockState(q).getBlock() instanceof StationRailBlock && isMyStop(q)
                        && !q.equals(lastStation)) {
                    return k - 0.5;
                }
            }
        }
        return -1;
    }

    /** Abstand zum nächsten roten Signal neben dem Gleis, das in Fahrtrichtung zeigt (bis 10 Blöcke), sonst -1. */
    private double distanceToRedSignal(ServerLevel server, Vec3 travel) {
        Direction dir = Direction.getApproximateNearest(travel.x, 0, travel.z);
        Vec3 p = this.position();
        Vec3 side = new Vec3(-travel.z, 0, travel.x);
        for (int k = 1; k <= 10; k++) {
            Vec3 c = p.add(travel.scale(k));
            for (int s = -1; s <= 1; s += 2) {
                for (int dy = 0; dy <= 1; dy++) {
                    BlockPos q = BlockPos.containing(c.add(side.scale(s))).above(dy);
                    BlockState st = server.getBlockState(q);
                    if (st.getBlock() instanceof SignalBlock && st.getValue(BlockStateProperties.HORIZONTAL_FACING) == dir
                            && !st.getValue(SignalBlock.CLEAR)) {
                        return k;
                    }
                }
            }
        }
        return -1;
    }

    private void chargeFromRail(ServerLevel server) {
        BlockPos here = this.getCurrentBlockPosOrRailBelow();
        if (battery < BATTERY && server.getBlockState(here).getBlock() instanceof ElectricRailBlock
                && server.getBlockEntity(here) instanceof de.einfachgame.techcore.energy.EnergyConsumer rail) {
            // Etwas Strom in der Schiene lassen, sonst schaltet sie ab und bremst den Zug
            int spare = rail.getEnergyBuffer().getAmount() - 100;
            int taken = spare <= 0 ? 0 : rail.getEnergyBuffer().extract(Math.min(Math.min(60, spare), BATTERY - battery));
            battery += taken;
        }
    }

    @Override
    protected double getMaxSpeed(ServerLevel level) {
        return this.isInWater() ? 0.15 : kind.maxSpeed;
    }

    /** Antrieb: Tempo zum gewünschten Tempo hin ändern (statt einfach auszurollen). */
    @Override
    protected Vec3 applyNaturalSlowdown(Vec3 motion) {
        if (!(this.level() instanceof ServerLevel)) {
            return super.applyNaturalSlowdown(motion);
        }
        boolean active = this.entityData.get(WORKING) || Math.abs(desired) < 1e-4 && (redSignal || auto);
        if (!active) {
            return super.applyNaturalSlowdown(motion);
        }
        Vec3 flat = new Vec3(motion.x, 0, motion.z);
        double along = flat.dot(forward);
        double step = desired - along;
        double max = Math.abs(desired) < Math.abs(along) ? kind.accel * 3 : kind.accel;
        step = Math.max(-max, Math.min(max, step));
        double v = along + step;
        return new Vec3(forward.x * v, motion.y, forward.z * v);
    }

    private void hud(double speed) {
        if (--hud > 0 || !(this.getControllingPassenger() instanceof ServerPlayer driver)) {
            return;
        }
        hud = 10;
        int kmh = (int) Math.round(speed * 20 * 3.6);
        Component energy = kind.electric
                ? Component.translatable("message.techcore.loco.battery", battery * 100 / BATTERY)
                : Component.translatable("message.techcore.loco.fuel_short", fuel / 1200, fuel / 20 % 60);
        Component mode = auto ? Component.translatable("message.techcore.loco.mode_auto")
                : Component.translatable("message.techcore.loco.throttle", (int) Math.round(throttle * 100));
        Component text = Component.translatable("message.techcore.loco.hud", kmh, mode, energy);
        if (redSignal) {
            text = text.copy().append(Component.translatable("message.techcore.loco.red"));
        }
        if (dwellLeft > 0) {
            text = text.copy().append(Component.translatable("message.techcore.loco.waiting", dwellLeft / 20 + 1));
        }
        driver.sendOverlayMessage(text.copy().withStyle(redSignal ? ChatFormatting.RED : ChatFormatting.YELLOW));
    }

    // ------------------------------------------------------------------ Speichern

    @Override
    protected void addAdditionalSaveData(ValueOutput view) {
        super.addAdditionalSaveData(view);
        view.putDouble("VorX", forward.x);
        view.putDouble("VorZ", forward.z);
        view.putDouble("Regler", throttle);
        view.putInt("Brennstoff", fuel);
        view.putInt("Akku", battery);
        view.putInt("Automatik", auto ? 1 : 0);
        view.putInt("Richtung", autoDir);
        view.putInt("Halt", dwell);
        view.putInt("Halte", schedule.size());
        for (int i = 0; i < schedule.size(); i++) {
            view.putLong("H" + i, schedule.get(i).asLong());
        }
        view.putInt("Naechster", nextStop);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput view) {
        super.readAdditionalSaveData(view);
        double fx = view.getDoubleOr("VorX", 0);
        double fz = view.getDoubleOr("VorZ", 1);
        Vec3 f = new Vec3(fx, 0, fz);
        forward = f.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f.normalize();
        throttle = Math.max(-1, Math.min(1, view.getDoubleOr("Regler", 0)));
        fuel = Math.max(0, Math.min(MAX_FUEL, view.getIntOr("Brennstoff", 0)));
        battery = Math.max(0, Math.min(BATTERY, view.getIntOr("Akku", 0)));
        auto = view.getIntOr("Automatik", 0) == 1;
        autoDir = view.getIntOr("Richtung", 1) >= 0 ? 1 : -1;
        dwell = Math.max(5, Math.min(60, view.getIntOr("Halt", 10)));
        schedule.clear();
        int n = Math.max(0, Math.min(MAX_SCHEDULE, view.getIntOr("Halte", 0)));
        for (int i = 0; i < n; i++) {
            schedule.add(BlockPos.of(view.getLongOr("H" + i, 0L)));
        }
        nextStop = Math.max(0, view.getIntOr("Naechster", 0));
    }

    @Override
    public BlockState getDefaultDisplayBlockState() {
        return ModTrains.TRAIN_PART.defaultBlockState().setValue(TrainPartBlock.PART, kind.ordinal());
    }

    @Override
    public int getDefaultDisplayOffset() {
        return 6;
    }

    /** Für den Scanner/Terminal. */
    public Component describe() {
        return Component.translatable("message.techcore.loco.info",
                Component.translatable("entity.techcore.loco_" + kind.id),
                Component.translatable(auto ? "message.techcore.loco.mode_auto" : "message.techcore.loco.mode_manual"),
                kind.electric ? battery * 100 / BATTERY + " %" : fuel / 20 + " s", schedule.size());
    }

}
