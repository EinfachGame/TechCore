package de.einfachgame.techcore.ropeway;

import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.logistics.SimpleInventoryBlockEntity;
import de.einfachgame.techcore.registry.ModRopeways;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Seilbahnstation. Die Station, an der eine Strecke mit dem Seilbahn-Bauwerkzeug angefangen wurde, ist die
 * Antriebsstation: Sie hat Motor, Uhr und Einstellungen der ganzen Bahn und lenkt alle Kabinen. Alle anderen
 * Stationen der Strecke sind Mittel- oder Endstationen; sie haben nur ihr Lager (18 Plätze) und die Einstellung,
 * ob Frachtkörbe dort be- oder entladen werden.
 *
 * <p>Die Antriebsstation hält ihren eigenen Chunk geladen, solange die Bahn eingeschaltet ist; so läuft die Bahn
 * gleichmäßig weiter, auch wenn niemand in der Nähe ist. Kabinen gibt es nur in geladenen Gegenden (siehe
 * {@link RopewayCabinEntity}). Was in den Frachtkörben liegt, speichert die Station.
 */
public class RopewayStationBlockEntity extends SimpleInventoryBlockEntity implements EnergyConsumer {

    /** Nur auf dem Client: alle geladenen Stationen (zum Zeichnen der Seile). */
    public static final Set<RopewayStationBlockEntity> CLIENT_LOADED = ConcurrentHashMap.newKeySet();

    public static final int MAX_POINTS = 32;
    public static final int MAX_SPAN = 96;
    public static final int MAX_CABINS = 48;
    public static final int CARGO_SLOTS = 9;
    /** Seilhöhe über dem Stationsblock bzw. über dem Stützenkopf. */
    public static final double STATION_ROPE = 4.0;
    public static final double PYLON_ROPE = 0.95;
    /** Abstand Seil - Kabinenboden. Kabinenboden an der Station = Oberkante des Stationsblocks. */
    public static final double HANG = 3.0;
    public static final int CAPACITY = 20_000;

    public static final int STATUS_NO_ROUTE = 0;
    public static final int STATUS_OFF = 1;
    public static final int STATUS_RUNNING = 2;
    public static final int STATUS_NO_POWER = 3;
    public static final int STATUS_BROKEN = 4;
    public static final int STATUS_PASSIVE = 5;
    public static final int STATUS_REDSTONE = 6;

    public static final int CARGO_NONE = 0;
    public static final int CARGO_LOAD = 1;
    public static final int CARGO_UNLOAD = 2;
    public static final int CARGO_BOTH = 3;

    public static final int PROPERTY_COUNT = 19;

    private final List<BlockPos> route = new ArrayList<>();
    private final List<Boolean> stationFlags = new ArrayList<>();
    private BlockPos drive = null;
    private int kind = CabinKind.GONDOLA_8.ordinal();
    private int cabins = 8;
    private int speed = 4;
    private int dwellSeconds = 6;
    private int color = 0;
    private int ropes = 1;
    private int cargoMode = CARGO_NONE;
    private boolean running = false;
    private boolean ticket = false;
    private long clock = 0;
    private int status = STATUS_NO_ROUTE;
    private boolean forced = false;

    private final EnergyBuffer energy = new EnergyBuffer(CAPACITY);
    private final EnergyMeter usedMeter = new EnergyMeter();
    private UUID[] ids = new UUID[MAX_CABINS];
    private final int[] lastStop = new int[MAX_CABINS];
    private final List<NonNullList<ItemStack>> cargo = new ArrayList<>();
    private RopewayRoute geometry;

    private final ContainerData properties = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> status;
                case 1 -> kind;
                case 2 -> activeCabins();
                case 3 -> cabins;
                case 4 -> speed;
                case 5 -> dwellSeconds;
                case 6 -> color;
                case 7 -> ropes;
                case 8 -> cargoMode;
                case 9 -> energy.getAmount();
                case 10 -> energy.getCapacity();
                case 11 -> geometry() == null ? 0 : (int) Math.round(geometry().length());
                case 12 -> route.size();
                case 13 -> (int) stationFlags.stream().filter(b -> b).count();
                case 14 -> geometry() == null ? 0 : (int) Math.round(geometry().period() / 20.0);
                case 15 -> isDrive() ? 1 : 0;
                case 16 -> heightDifference();
                case 17 -> passengers();
                case 18 -> ticket ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return PROPERTY_COUNT;
        }
    };

    public RopewayStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModRopeways.STATION_ENTITY, pos, state, 18, "block.techcore.ropeway_station");
        for (int i = 0; i < MAX_CABINS; i++) {
            cargo.add(NonNullList.withSize(CARGO_SLOTS, ItemStack.EMPTY));
            lastStop[i] = -1;
        }
    }

    // ------------------------------------------------------------------ Strecke

    public boolean isDrive() {
        return route.size() >= 2;
    }

    public List<BlockPos> route() {
        return Collections.unmodifiableList(route);
    }

    public boolean isStationPoint(int index) {
        return index >= 0 && index < stationFlags.size() && stationFlags.get(index);
    }

    public BlockPos drivePos() {
        return isDrive() ? worldPosition : drive;
    }

    public CabinKind kind() {
        return CabinKind.byIndex(kind);
    }

    public int ropes() {
        return ropes;
    }

    /** Braucht man zum Einsteigen eine Liftkarte? */
    public boolean needsTicket() {
        return ticket;
    }

    public int speedLevel() {
        return speed;
    }

    public boolean isRunning() {
        return running && status == STATUS_RUNNING;
    }

    /** Seilpunkt eines Streckenpunkts (Station oder Stütze). */
    public static Vec3 ropePoint(BlockPos pos, boolean isStation) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + (isStation ? STATION_ROPE : PYLON_ROPE), pos.getZ() + 0.5);
    }

    /** Die Streckenrechnung (wird bei Änderungen neu gemacht). */
    public RopewayRoute geometry() {
        if (geometry == null && isDrive()) {
            List<Vec3> pts = new ArrayList<>();
            boolean[] flags = new boolean[route.size()];
            for (int i = 0; i < route.size(); i++) {
                flags[i] = isStationPoint(i);
                pts.add(ropePoint(route.get(i), flags[i]));
            }
            geometry = new RopewayRoute(pts, flags, 0.05 * speed, dwellSeconds * 20);
        }
        return geometry;
    }

    /** Neue Strecke (vom Bauwerkzeug). Die erste Station wird Antriebsstation. */
    public void setRoute(List<BlockPos> points, List<Boolean> stations) {
        dumpAllCargo();
        route.clear();
        stationFlags.clear();
        for (int i = 0; i < points.size(); i++) {
            route.add(points.get(i).immutable());
            stationFlags.add(stations.get(i));
        }
        drive = null;
        running = false;
        changedLayout();
    }

    /** Nur Mittel- und Endstationen: zu welcher Antriebsstation sie gehören. */
    public void setDrive(BlockPos drivePos) {
        if (!isDrive()) {
            this.drive = drivePos == null ? null : drivePos.immutable();
            sync();
        }
    }

    public void clearRoute() {
        dumpAllCargo();
        route.clear();
        stationFlags.clear();
        running = false;
        changedLayout();
    }

    private int heightDifference() {
        if (route.size() < 2) {
            return 0;
        }
        return route.get(route.size() - 1).getY() - route.get(0).getY();
    }

    private int passengers() {
        if (!(level instanceof ServerLevel server)) {
            return 0;
        }
        int total = 0;
        for (int i = 0; i < activeCabins(); i++) {
            if (ids[i] != null && server.getEntity(ids[i]) instanceof Entity e) {
                total += e.getPassengers().size();
            }
        }
        return total;
    }

    /** Wie viele Kabinen wirklich fahren (sie brauchen genug Abstand für die Haltezeit). */
    public int activeCabins() {
        RopewayRoute g = geometry();
        if (g == null) {
            return 0;
        }
        int max = (int) Math.max(1, Math.floor(g.period() / (g.dwell() + 30.0)));
        return Math.max(1, Math.min(Math.min(cabins, max), MAX_CABINS));
    }

    // ------------------------------------------------------------------ Kabinen

    private RopewayRoute.Pose pose(int slot) {
        RopewayRoute g = geometry();
        int n = activeCabins();
        return g.at(clock + slot * g.period() / n);
    }

    private Vec3 floorPos(RopewayRoute.Pose p) {
        Vec3 rope = p.rope();
        double y = rope.y - HANG;
        if (kind().ground && level != null) {
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (int) Math.floor(rope.x), (int) Math.floor(rope.z));
            y = Math.max(rope.y - 8.0, Math.min(rope.y - 1.2, ground));
        }
        return new Vec3(rope.x, y, rope.z);
    }

    private static float doorOpen(RopewayRoute.Pose p, int dwellTicks) {
        if (!p.dwelling()) {
            return 0f;
        }
        double t = p.dwellFraction() * dwellTicks;
        double open = Math.min(1.0, Math.min(t, dwellTicks - t) / 10.0);
        return (float) Math.max(0, open);
    }

    /** Wird jeden Tick von jeder Kabine aufgerufen. false = Kabine gehört nicht (mehr) hierher. */
    public boolean updateCabin(RopewayCabinEntity cabin) {
        int slot = cabin.slot();
        if (!isDrive() || slot < 0 || slot >= activeCabins() || !cabin.getUUID().equals(ids[slot])
                || cabin.kind() != kind()) {
            return false;
        }
        RopewayRoute.Pose p = pose(slot);
        Vec3 target = floorPos(p);
        if (cabin.getPassengers().isEmpty() && level instanceof ServerLevel server
                && !server.isPositionEntityTicking(BlockPos.containing(target))) {
            return false; // fährt in eine nicht geladene Gegend: die Station setzt sie dort später neu ein
        }
        cabin.setPos(target.x, target.y, target.z);
        cabin.setYRot(p.yaw());
        cabin.setDoor(doorOpen(p, geometry().dwell()));
        cabin.setHang((float) (p.rope().y - target.y));
        if (kind().cargo) {
            boolean any = false;
            for (ItemStack s : cargo.get(slot)) {
                any |= !s.isEmpty();
            }
            cabin.setLoaded(any);
        }
        return true;
    }

    public int cargoCount(int slot) {
        if (slot < 0 || slot >= MAX_CABINS) {
            return 0;
        }
        int count = 0;
        for (ItemStack s : cargo.get(slot)) {
            count += s.getCount();
        }
        return count;
    }

    // ------------------------------------------------------------------ Takt

    public static void tick(Level world, BlockPos pos, BlockState state, RopewayStationBlockEntity be) {
        if (!(world instanceof ServerLevel server)) {
            return;
        }
        if (!be.isDrive()) {
            be.status = be.drive != null ? STATUS_PASSIVE : STATUS_NO_ROUTE;
            be.setForced(server, false);
            return;
        }
        if ((world.getGameTime() + pos.asLong()) % 40 == 0) {
            be.checkRoute(server);
        }
        boolean redstone = world.hasNeighborSignal(pos);
        int before = be.status;
        int used = 0;
        if (be.status == STATUS_BROKEN) {
            be.setForced(server, false);
        } else if (!be.running) {
            be.status = STATUS_OFF;
            be.setForced(server, false);
        } else if (redstone) {
            be.status = STATUS_REDSTONE; // Redstone-Signal = Not-Halt
            be.setForced(server, true);
        } else {
            be.setForced(server, true);
            int cost = 1 + be.activeCabins() / 6 + be.speed / 3;
            if (be.energy.getAmount() >= cost) {
                be.energy.extract(cost);
                used = cost;
                be.clock++;
                be.status = STATUS_RUNNING;
            } else {
                be.status = STATUS_NO_POWER;
            }
        }
        be.usedMeter.record(used);
        if (before != be.status) {
            be.sync(); // die Clients brauchen den Zustand für die laufenden Seile
        }
        if (be.status == STATUS_RUNNING) {
            be.arrivals(server);
        }
        if ((world.getGameTime() + pos.asLong()) % 10 == 0) {
            be.spawnMissing(server);
        }
        if (world.getGameTime() % 100 == 0) {
            be.setChanged();
        }
    }

    private void checkRoute(ServerLevel server) {
        for (int i = 0; i < route.size(); i++) {
            BlockPos p = route.get(i);
            if (!server.isLoaded(p)) {
                continue;
            }
            Block b = server.getBlockState(p).getBlock();
            boolean ok = isStationPoint(i) ? b instanceof RopewayStationBlock : b instanceof RopewayPylonBlock;
            if (!ok) {
                if (status != STATUS_BROKEN) {
                    status = STATUS_BROKEN;
                    sync();
                }
                return;
            }
        }
        if (status == STATUS_BROKEN) {
            status = STATUS_OFF;
            sync();
        }
    }

    private void setForced(ServerLevel server, boolean on) {
        if (forced != on) {
            server.setChunkForced(worldPosition.getX() >> 4, worldPosition.getZ() >> 4, on);
            forced = on;
        }
    }

    /** Erkennt, wann eine Kabine an einem Halt ankommt: Fracht umladen, Sessel leeren. */
    private void arrivals(ServerLevel server) {
        int n = activeCabins();
        CabinKind k = kind();
        for (int slot = 0; slot < n; slot++) {
            RopewayRoute.Pose p = pose(slot);
            int stop = p.dwelling() ? p.stopPoint() : -1;
            if (stop >= 0 && lastStop[slot] != stop) {
                sound(server, p, k.doors ? net.minecraft.sounds.SoundEvents.IRON_DOOR_OPEN
                        : net.minecraft.sounds.SoundEvents.CHAIN_HIT);
                if (k.cargo) {
                    transferCargo(server, slot, route.get(stop));
                }
                if (k.chair && p.terminal() && ids[slot] != null
                        && server.getEntity(ids[slot]) instanceof RopewayCabinEntity cabin) {
                    cabin.ejectPassengers(); // an den Endstationen aus dem Sessel aussteigen
                }
            }
            if (stop < 0 && lastStop[slot] >= 0) {
                sound(server, p, k.doors ? net.minecraft.sounds.SoundEvents.IRON_DOOR_CLOSE
                        : net.minecraft.sounds.SoundEvents.CHAIN_PLACE);
            }
            lastStop[slot] = stop;
        }
    }

    /** Geräusch an der Kabine (Türen, Klemme am Seil). */
    private void sound(ServerLevel server, RopewayRoute.Pose p, net.minecraft.sounds.SoundEvent event) {
        Vec3 at = floorPos(p);
        server.playSound(null, at.x, at.y + 1, at.z, event, net.minecraft.sounds.SoundSource.BLOCKS, 0.6f, 1.1f);
    }

    private void transferCargo(ServerLevel server, int slot, BlockPos at) {
        if (!server.isLoaded(at) || !(server.getBlockEntity(at) instanceof RopewayStationBlockEntity st)) {
            return;
        }
        NonNullList<ItemStack> load = cargo.get(slot);
        if (st.cargoMode == CARGO_UNLOAD || st.cargoMode == CARGO_BOTH) {
            for (int i = 0; i < load.size(); i++) {
                load.set(i, insertInto(st.items, load.get(i)));
            }
            st.setChanged();
        }
        if (st.cargoMode == CARGO_LOAD || st.cargoMode == CARGO_BOTH) {
            for (int i = 0; i < st.items.size(); i++) {
                st.items.set(i, insertInto(load, st.items.get(i)));
            }
            st.setChanged();
        }
        setChanged();
    }

    /** Legt einen Stapel in eine Liste; gibt den Rest zurück. */
    private static ItemStack insertInto(NonNullList<ItemStack> target, ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack rest = stack.copy();
        for (int i = 0; i < target.size() && !rest.isEmpty(); i++) {
            ItemStack t = target.get(i);
            if (!t.isEmpty() && ItemStack.isSameItemSameComponents(t, rest)) {
                int move = Math.min(rest.getCount(), t.getMaxStackSize() - t.getCount());
                if (move > 0) {
                    t.grow(move);
                    rest.shrink(move);
                }
            }
        }
        for (int i = 0; i < target.size() && !rest.isEmpty(); i++) {
            if (target.get(i).isEmpty()) {
                target.set(i, rest);
                rest = ItemStack.EMPTY;
            }
        }
        return rest;
    }

    /** Setzt fehlende Kabinen dort ein, wo die Gegend geladen ist. */
    private void spawnMissing(ServerLevel server) {
        int n = activeCabins();
        CabinKind k = kind();
        for (int slot = 0; slot < n; slot++) {
            Entity existing = ids[slot] == null ? null : server.getEntity(ids[slot]);
            if (existing != null && !existing.isRemoved()) {
                if (existing.getPassengers().isEmpty()
                        && !server.isPositionEntityTicking(existing.blockPosition())) {
                    existing.discard(); // steht eingefroren in einer ruhenden Gegend
                } else {
                    continue;
                }
            }
            RopewayRoute.Pose p = pose(slot);
            Vec3 target = floorPos(p);
            if (!server.isPositionEntityTicking(BlockPos.containing(target))) {
                ids[slot] = null;
                continue;
            }
            RopewayCabinEntity cabin = ModRopeways.CABIN_TYPE.create(server, EntitySpawnReason.TRIGGERED);
            if (cabin == null) {
                return;
            }
            cabin.setup(worldPosition, slot, k, color);
            cabin.snapTo(target.x, target.y, target.z, p.yaw(), 0f);
            cabin.setHang((float) (p.rope().y - target.y));
            if (server.addFreshEntity(cabin)) {
                ids[slot] = cabin.getUUID();
            }
        }
    }

    /** Alle Kabinen neu einsetzen (nach Änderungen an Art, Anzahl oder Strecke). */
    private void resetCabins() {
        if (level instanceof ServerLevel server) {
            for (UUID id : ids) {
                if (id != null && server.getEntity(id) instanceof RopewayCabinEntity cabin) {
                    cabin.ejectPassengers();
                    cabin.discard();
                }
            }
        }
        ids = new UUID[MAX_CABINS];
        for (int i = 0; i < MAX_CABINS; i++) {
            lastStop[i] = -1;
        }
    }

    /** Fracht aus allen Körben ins Stationslager (was nicht passt, fällt heraus). */
    private void dumpAllCargo() {
        dumpCargo(0);
    }

    private void dumpCargo(int fromSlot) {
        for (int s = fromSlot; s < MAX_CABINS; s++) {
            NonNullList<ItemStack> list = cargo.get(s);
            for (int i = 0; i < list.size(); i++) {
                ItemStack rest = insertInto(items, list.get(i));
                list.set(i, ItemStack.EMPTY);
                if (!rest.isEmpty() && level != null && !level.isClientSide()) {
                    Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.2,
                            worldPosition.getZ() + 0.5, rest);
                }
            }
        }
        setChanged();
    }

    private void changedLayout() {
        geometry = null;
        resetCabins();
        sync();
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    // ------------------------------------------------------------------ Tasten

    public static final int BUTTON_START = 0;
    public static final int BUTTON_KIND = 1;
    public static final int BUTTON_CABINS_DOWN = 2;
    public static final int BUTTON_CABINS_UP = 3;
    public static final int BUTTON_SPEED_DOWN = 4;
    public static final int BUTTON_SPEED_UP = 5;
    public static final int BUTTON_DWELL_DOWN = 6;
    public static final int BUTTON_DWELL_UP = 7;
    public static final int BUTTON_COLOR = 8;
    public static final int BUTTON_ROPES = 9;
    public static final int BUTTON_CARGO = 10;
    public static final int BUTTON_TICKET = 11;

    public void handleButton(Player player, int id) {
        if (id == BUTTON_CARGO) {
            cargoMode = (cargoMode + 1) % 4;
            sync();
            return;
        }
        if (!isDrive()) {
            player.sendOverlayMessage(Component.translatable("message.techcore.ropeway.only_drive")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        int oldActive = activeCabins();
        switch (id) {
            case BUTTON_START -> running = !running;
            case BUTTON_KIND -> {
                int before = kind;
                kind = (kind + 1) % CabinKind.values().length;
                if (CabinKind.byIndex(before).cargo) {
                    dumpAllCargo();
                }
                changedLayout();
                return;
            }
            case BUTTON_CABINS_DOWN -> cabins = Math.max(1, cabins - 1);
            case BUTTON_CABINS_UP -> cabins = Math.min(MAX_CABINS, cabins + 1);
            case BUTTON_SPEED_DOWN -> speed = Math.max(1, speed - 1);
            case BUTTON_SPEED_UP -> speed = Math.min(10, speed + 1);
            case BUTTON_DWELL_DOWN -> dwellSeconds = Math.max(1, dwellSeconds - 1);
            case BUTTON_DWELL_UP -> dwellSeconds = Math.min(30, dwellSeconds + 1);
            case BUTTON_COLOR -> {
                color = (color + 1) % 8;
                resetCabins();
            }
            case BUTTON_ROPES -> ropes = ropes % 3 + 1;
            case BUTTON_TICKET -> ticket = !ticket;
            default -> {
                return;
            }
        }
        if (id == BUTTON_SPEED_DOWN || id == BUTTON_SPEED_UP || id == BUTTON_DWELL_DOWN || id == BUTTON_DWELL_UP) {
            geometry = null;
        }
        int newActive = activeCabins();
        if (newActive != oldActive || id == BUTTON_CABINS_DOWN || id == BUTTON_CABINS_UP) {
            if (newActive < oldActive) {
                dumpCargo(newActive);
            }
            resetCabins();
        }
        sync();
    }

    /** Text für Bauwerkzeug und Scanner. */
    public Component describe() {
        if (!isDrive()) {
            return drive == null ? Component.translatable("message.techcore.ropeway.no_route")
                    : Component.translatable("message.techcore.ropeway.member", drive.getX(), drive.getY(),
                    drive.getZ());
        }
        RopewayRoute g = geometry();
        return Component.translatable("message.techcore.ropeway.info", route.size(),
                (int) Math.round(g.length()), heightDifference(), activeCabins(),
                Component.translatable("gui.techcore.ropeway.kind." + kind().id),
                (int) Math.round(g.period() / 20.0));
    }

    // ------------------------------------------------------------------ Energie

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
        return status == STATUS_NO_POWER;
    }

    // ------------------------------------------------------------------ Speichern

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Punkte", route.size());
        for (int i = 0; i < route.size(); i++) {
            view.putLong("P" + i, route.get(i).asLong());
            view.putInt("S" + i, stationFlags.get(i) ? 1 : 0);
        }
        view.putLong("Antrieb", drive == null ? Long.MIN_VALUE : drive.asLong());
        view.putInt("Art", kind);
        view.putInt("Kabinen", cabins);
        view.putInt("Tempo", speed);
        view.putInt("Halt", dwellSeconds);
        view.putInt("Farbe", color);
        view.putInt("Seile", ropes);
        view.putInt("Fracht", cargoMode);
        view.putInt("Laeuft", running ? 1 : 0);
        view.putInt("Karte", ticket ? 1 : 0);
        view.putLong("Uhr", clock);
        view.putInt("Zustand", status);
        view.putInt("Energie", energy.getAmount());
        for (int s = 0; s < MAX_CABINS; s++) {
            NonNullList<ItemStack> list = cargo.get(s);
            boolean any = false;
            for (ItemStack st : list) {
                any |= !st.isEmpty();
            }
            if (any) {
                net.minecraft.world.ContainerHelper.saveAllItems(view.child("Korb" + s), list);
            }
        }
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        route.clear();
        stationFlags.clear();
        int n = Math.max(0, Math.min(MAX_POINTS, view.getIntOr("Punkte", 0)));
        for (int i = 0; i < n; i++) {
            route.add(BlockPos.of(view.getLongOr("P" + i, 0L)));
            stationFlags.add(view.getIntOr("S" + i, 0) == 1);
        }
        long d = view.getLongOr("Antrieb", Long.MIN_VALUE);
        drive = d == Long.MIN_VALUE ? null : BlockPos.of(d);
        kind = Math.floorMod(view.getIntOr("Art", kind), CabinKind.values().length);
        cabins = Math.max(1, Math.min(MAX_CABINS, view.getIntOr("Kabinen", cabins)));
        speed = Math.max(1, Math.min(10, view.getIntOr("Tempo", speed)));
        dwellSeconds = Math.max(1, Math.min(30, view.getIntOr("Halt", dwellSeconds)));
        color = Math.floorMod(view.getIntOr("Farbe", 0), 8);
        ropes = Math.max(1, Math.min(3, view.getIntOr("Seile", 1)));
        cargoMode = Math.floorMod(view.getIntOr("Fracht", 0), 4);
        running = view.getIntOr("Laeuft", 0) == 1;
        ticket = view.getIntOr("Karte", 0) == 1;
        clock = view.getLongOr("Uhr", 0L);
        status = view.getIntOr("Zustand", STATUS_NO_ROUTE);
        energy.setAmount(view.getIntOr("Energie", 0));
        for (int s = 0; s < MAX_CABINS; s++) {
            NonNullList<ItemStack> list = cargo.get(s);
            for (int i = 0; i < list.size(); i++) {
                list.set(i, ItemStack.EMPTY);
            }
            view.child("Korb" + s).ifPresent(c -> net.minecraft.world.ContainerHelper.loadAllItems(c, list));
        }
        geometry = null;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        if (level instanceof ServerLevel server) {
            dumpAllCargo();
            resetCabins();
            setForced(server, false);
        }
        super.preRemoveSideEffects(pos, oldState);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public void setLevel(Level world) {
        super.setLevel(world);
        if (world.isClientSide()) {
            CLIENT_LOADED.add(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        CLIENT_LOADED.remove(this);
    }

    // ------------------------------------------------------------------ Oberfläche

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new RopewayMenu(syncId, playerInventory, this, properties,
                ContainerLevelAccess.create(level, worldPosition), this);
    }
}
