package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.industry.UpgradeType;
import de.einfachgame.techcore.industry.Upgrades;
import de.einfachgame.techcore.mechanical.MechanicalConsumer;
import de.einfachgame.techcore.registry.ModMachines;
import de.einfachgame.techcore.transport.TransportUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Der Mechanische Arm. Ohne Einstellungen nimmt er aus dem Behälter hinter sich (blaue Seite) und legt in den
 * Behälter vor sich (gelbe Seite). Mit dem Verbindungswerkzeug lassen sich bis zu 8 Quellen und 8 Ziele in
 * Reichweite verknüpfen (Kisten, Öfen, Maschinen, Ablagen ...). Verteilung: reihum (Round-Robin) oder nach
 * Priorität (erstes Ziel zuerst). Ein Filter (bis 9 Gegenstände) legt fest, was er bewegt. Mit Redstone-Signal hält
 * er an. Upgrades: Tempo = schneller, Kapazität = mehr Gegenstände je Schwung, Reichweite = weiter verknüpfen.
 * Er braucht Drehung, und nur, solange es etwas zu tun gibt. Es geht nie etwas verloren.
 */
public class MechanicalArmBlockEntity extends BlockEntity implements MechanicalConsumer {

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_DRIVE = 2;
    public static final int STATUS_TOO_SLOW = 3;
    public static final int STATUS_OVERLOADED = 4;
    public static final int STATUS_JAMMED = 5;
    public static final int STATUS_NO_SOURCE = 6;
    public static final int STATUS_NO_TARGET = 7;
    public static final int STATUS_TARGET_FULL = 8;
    public static final int STATUS_REDSTONE = 9;

    public static final int MODE_ROUND_ROBIN = 0;
    public static final int MODE_PRIORITY = 1;
    public static final int MAX_LINKS = 8;
    public static final int MAX_FILTER = 9;
    public static final int BASE_RANGE = 5;

    /** Namen der Zustände für die Sprachdatei (gui.techcore.arm.status.<name>). */
    private static final String[] STATUS_KEYS = {
            "idle", "running", "no_drive", "too_slow", "overloaded", "jammed", "no_source", "no_target", "target_full",
            "redstone"
    };

    /** Namen der Richtungen in der Reihenfolge von Direction: unten, oben, Norden, Süden, Westen, Osten. */
    private static final String[] DIRECTION_KEYS = {"down", "up", "north", "south", "west", "east"};

    private static final int LOOK_READY = -1;

    private int status = STATUS_IDLE;
    private int look = STATUS_IDLE;
    private int progress = 0;
    private int demand = 0;
    private double speed = 0.0;
    private boolean jammed = false;
    private boolean overloaded = false;
    private long lastUpdate = Long.MIN_VALUE / 2;
    private long nextCheck = 0;

    private final List<BlockPos> sources = new ArrayList<>();
    private final List<BlockPos> targets = new ArrayList<>();
    private final List<Item> filter = new ArrayList<>();
    private int mode = MODE_ROUND_ROBIN;
    private int nextTarget = 0;
    private final Upgrades upgrades = new Upgrades();

    public MechanicalArmBlockEntity(BlockPos pos, BlockState state) {
        super(ModMachines.ARM_ENTITY, pos, state);
    }

    // ---------- Einstellungen ----------

    public int range() {
        return upgrades.range(BASE_RANGE);
    }

    public Upgrades upgrades() {
        return upgrades;
    }

    public boolean addUpgrade(UpgradeType type) {
        if (type != UpgradeType.SPEED && type != UpgradeType.CAPACITY && type != UpgradeType.RANGE) {
            return false; // Der Arm braucht keinen Strom; andere Upgrades wirken bei ihm nicht
        }
        boolean ok = upgrades.add(type);
        if (ok) {
            setChanged();
        }
        return ok;
    }

    public void dropUpgrades() {
        if (level != null) {
            upgrades.drop(level, worldPosition);
        }
    }

    /**
     * Inventar verknüpfen oder lösen. asSource = als Quelle, sonst als Ziel. Gibt einen Sprachschlüssel für die
     * Meldung zurück.
     */
    public String toggleLink(BlockPos pos, boolean asSource) {
        if (pos.equals(worldPosition)) {
            return "message.techcore.arm.link.self";
        }
        if (Math.sqrt(pos.distSqr(worldPosition)) > range() + 0.5) {
            return "message.techcore.arm.link.too_far";
        }
        List<BlockPos> list = asSource ? sources : targets;
        List<BlockPos> other = asSource ? targets : sources;
        if (list.remove(pos)) {
            setChanged();
            return asSource ? "message.techcore.arm.link.source_removed" : "message.techcore.arm.link.target_removed";
        }
        if (list.size() >= MAX_LINKS) {
            return "message.techcore.arm.link.full";
        }
        other.remove(pos);
        list.add(pos.immutable());
        setChanged();
        nextCheck = 0;
        return asSource ? "message.techcore.arm.link.source_added" : "message.techcore.arm.link.target_added";
    }

    /** Klick mit dem Werkzeug: frei -> Ziel -> Quelle -> frei. Gibt den Sprachschlüssel der Meldung zurück. */
    public String cycleLink(BlockPos pos) {
        if (targets.contains(pos)) {
            targets.remove(pos);
            return toggleLink(pos, true);
        }
        if (sources.contains(pos)) {
            return toggleLink(pos, true);
        }
        return toggleLink(pos, false);
    }

    public int cycleMode() {
        mode = (mode + 1) % 2;
        setChanged();
        return mode;
    }

    public int mode() {
        return mode;
    }

    /** Gegenstand in den Filter aufnehmen oder wieder entfernen. 1 = aufgenommen, 0 = entfernt, -1 = Filter voll. */
    public int toggleFilter(Item item) {
        if (filter.remove(item)) {
            setChanged();
            return 0;
        }
        if (filter.size() >= MAX_FILTER) {
            return -1;
        }
        filter.add(item);
        setChanged();
        nextCheck = 0;
        return 1;
    }

    public void clearLinks() {
        sources.clear();
        targets.clear();
        filter.clear();
        setChanged();
    }

    public List<BlockPos> sources() {
        return sources;
    }

    public List<BlockPos> targets() {
        return targets;
    }

    private Predicate<ItemStack> filterTest() {
        if (filter.isEmpty()) {
            return stack -> true;
        }
        return stack -> filter.contains(stack.getItem());
    }

    /** Quellen (mit Seite) als Liste; ohne Verknüpfung der Block hinter dem Arm. */
    private List<BlockPos> sourceList(Direction back) {
        return sources.isEmpty() ? List.of(worldPosition.relative(back)) : sources;
    }

    private List<BlockPos> targetList(Direction front) {
        return targets.isEmpty() ? List.of(worldPosition.relative(front)) : targets;
    }

    // ---------- Meldung des Antriebsnetzes ----------

    @Override
    public int getDemand() {
        return demand;
    }

    @Override
    public void onNetworkUpdate(long time, double newSpeed, int direction, boolean isJammed, boolean isOverloaded) {
        this.speed = newSpeed;
        this.jammed = isJammed;
        this.overloaded = isOverloaded;
        this.lastUpdate = time;
    }

    // ---------- Arbeit ----------

    /** Wird jeden Tick auf dem Server aufgerufen. */
    public static void tick(Level world, BlockPos pos, BlockState state, MechanicalArmBlockEntity be) {
        be.work(world, pos, state);
    }

    private void work(Level world, BlockPos pos, BlockState state) {
        Direction front = state.getValue(BlockStateProperties.FACING);
        Direction back = front.getOpposite();

        if (world.hasNeighborSignal(pos)) {
            demand = 0;
            progress = 0;
            status = STATUS_REDSTONE;
            return;
        }
        if (world.getGameTime() >= nextCheck) {
            nextCheck = world.getGameTime() + TechCoreConfig.ARM_CHECK_INTERVAL_TICKS;
            look = look(world, front, back);
        }
        if (look != LOOK_READY) {
            demand = 0;
            progress = 0;
            status = look;
            return;
        }

        demand = TechCoreConfig.ARM_DEMAND;
        boolean alive = world.getGameTime() - lastUpdate <= 3L * TechCoreConfig.MECH_UPDATE_INTERVAL_TICKS;
        if (!alive) {
            status = STATUS_NO_DRIVE;
        } else if (jammed) {
            status = STATUS_JAMMED;
        } else if (overloaded) {
            status = STATUS_OVERLOADED;
        } else if (speed <= 0.01) {
            status = STATUS_NO_DRIVE;
        } else if (speed < TechCoreConfig.ARM_MIN_SPEED) {
            status = STATUS_TOO_SLOW;
        } else {
            status = STATUS_RUNNING;
            progress += (int) (speed * 10 / TechCoreConfig.MACHINE_REF_SPEED) * (1 + upgrades.get(UpgradeType.SPEED));
            if (progress >= TechCoreConfig.ARM_WORK) {
                progress = 0;
                swing(world, front, back);
                nextCheck = 0;
            }
        }
    }

    /** Gibt es irgendein Paar aus Quelle und Ziel, zwischen dem etwas übertragen werden kann? */
    private int look(Level world, Direction front, Direction back) {
        boolean anySource = false;
        boolean anyTarget = false;
        boolean anything = false;
        Predicate<ItemStack> f = filterTest();
        for (BlockPos t : targetList(front)) {
            Container target = TransportUtil.findInventory(world, t);
            if (target == null) {
                continue;
            }
            anyTarget = true;
            for (BlockPos s : sourceList(back)) {
                Container source = TransportUtil.findInventory(world, s);
                if (source == null || source == target) {
                    continue;
                }
                anySource = true;
                TransportUtil.Probe p = TransportUtil.probe(source, sideOf(s), target, sideOf(t), f);
                if (p == TransportUtil.Probe.READY) {
                    return LOOK_READY;
                }
                if (p == TransportUtil.Probe.TARGET_REFUSES) {
                    anything = true;
                }
            }
        }
        if (!anyTarget) {
            return STATUS_NO_TARGET;
        }
        if (!anySource) {
            return STATUS_NO_SOURCE;
        }
        return anything ? STATUS_TARGET_FULL : STATUS_IDLE;
    }

    /** Seite des Behälters, die zum Arm zeigt. */
    private Direction sideOf(BlockPos container) {
        return TransportUtil.faceToward(container, worldPosition);
    }

    /** Ein Schwung: bis zu 4 (mit Kapazitäts-Upgrades mehr) Gegenstände zu einem Ziel. */
    private void swing(Level world, Direction front, Direction back) {
        List<BlockPos> tl = targetList(front);
        if (tl.isEmpty()) {
            return;
        }
        Predicate<ItemStack> f = filterTest();
        int count = tl.size();
        for (int k = 0; k < count; k++) {
            int idx = mode == MODE_PRIORITY ? k : (nextTarget + k) % count;
            BlockPos tp = tl.get(idx);
            Container target = TransportUtil.findInventory(world, tp);
            if (target == null) {
                continue;
            }
            Direction tSide = sideOf(tp);
            for (BlockPos sp : sourceList(back)) {
                Container source = TransportUtil.findInventory(world, sp);
                if (source == null || source == target) {
                    continue;
                }
                Direction sSide = sideOf(sp);
                if (TransportUtil.probe(source, sSide, target, tSide, f) != TransportUtil.Probe.READY) {
                    continue;
                }
                int moved = move(world, source, sSide, target, tSide, f);
                if (moved > 0) {
                    if (mode == MODE_ROUND_ROBIN) {
                        nextTarget = (idx + 1) % count;
                    }
                    return;
                }
            }
        }
    }

    private int move(Level world, Container source, Direction sSide, Container target, Direction tSide,
                     Predicate<ItemStack> f) {
        int max = TechCoreConfig.ARM_ITEMS_PER_SWING * (1 + upgrades.get(UpgradeType.CAPACITY));
        int moved = 0;
        for (int i = 0; i < max; i++) {
            ItemStack taken = TransportUtil.extractOne(source, sSide,
                    stack -> f.test(stack) && TransportUtil.canInsertOne(target, stack, tSide));
            if (taken.isEmpty()) {
                break;
            }
            ItemStack rest = TransportUtil.insert(target, taken, tSide);
            if (!rest.isEmpty()) {
                // Sollte nicht vorkommen, weil vorher geprüft wurde. Zurücklegen, sonst fallen lassen:
                // Der Arm vernichtet nie einen Gegenstand.
                ItemStack leftover = TransportUtil.insert(source, rest, sSide);
                if (!leftover.isEmpty()) {
                    Containers.dropItemStack(world, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0,
                            worldPosition.getZ() + 0.5, leftover);
                }
                break;
            }
            moved++;
        }
        return moved;
    }

    /** Beim Abbauen fallen die Upgrades heraus. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        if (level != null && !level.isClientSide()) {
            dropUpgrades();
        }
    }

    // ---------- Speichern ----------

    private static String posList(List<BlockPos> list) {
        StringBuilder b = new StringBuilder();
        for (BlockPos p : list) {
            if (b.length() > 0) {
                b.append(';');
            }
            b.append(p.getX()).append(',').append(p.getY()).append(',').append(p.getZ());
        }
        return b.toString();
    }

    private static void readPosList(String s, List<BlockPos> out) {
        out.clear();
        if (s.isEmpty()) {
            return;
        }
        for (String part : s.split(";")) {
            String[] c = part.split(",");
            if (c.length == 3 && out.size() < MAX_LINKS) {
                try {
                    out.add(new BlockPos(Integer.parseInt(c[0]), Integer.parseInt(c[1]), Integer.parseInt(c[2])));
                } catch (NumberFormatException e) {
                    // kaputter Eintrag: überspringen
                }
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putString("Quellen", posList(sources));
        view.putString("Ziele", posList(targets));
        StringBuilder f = new StringBuilder();
        for (Item i : filter) {
            if (f.length() > 0) {
                f.append(';');
            }
            f.append(BuiltInRegistries.ITEM.getKey(i));
        }
        view.putString("Filter", f.toString());
        view.putInt("Modus", mode);
        view.putInt("Naechstes", nextTarget);
        upgrades.write(view);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        readPosList(view.getStringOr("Quellen", ""), sources);
        readPosList(view.getStringOr("Ziele", ""), targets);
        filter.clear();
        String f = view.getStringOr("Filter", "");
        if (!f.isEmpty()) {
            for (String id : f.split(";")) {
                Identifier key = Identifier.tryParse(id);
                Item item = key == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(key);
                if (item != Items.AIR && filter.size() < MAX_FILTER) {
                    filter.add(item);
                }
            }
        }
        mode = view.getIntOr("Modus", MODE_ROUND_ROBIN) == MODE_PRIORITY ? MODE_PRIORITY : MODE_ROUND_ROBIN;
        nextTarget = Math.max(0, view.getIntOr("Naechstes", 0));
        upgrades.read(view);
    }

    // ---------- Anzeige ----------

    /** Text für die Meldung über der Schnellleiste (Rechtsklick). */
    public Component describe(BlockState state) {
        Direction front = state.getValue(BlockStateProperties.FACING);
        if (!sources.isEmpty() || !targets.isEmpty() || !filter.isEmpty()) {
            return Component.translatable("message.techcore.arm.info_linked",
                    Component.translatable("gui.techcore.arm.status." + STATUS_KEYS[Math.max(0, Math.min(status,
                            STATUS_KEYS.length - 1))]),
                    sources.isEmpty() ? 1 : sources.size(), targets.isEmpty() ? 1 : targets.size(),
                    Component.translatable(mode == MODE_PRIORITY ? "gui.techcore.arm.mode.priority"
                            : "gui.techcore.arm.mode.round_robin"),
                    filter.isEmpty() ? Component.translatable("gui.techcore.arm.filter.all")
                            : Component.literal(filter.size() + "x"),
                    (int) Math.round(speed), range());
        }
        return Component.translatable("message.techcore.arm.info",
                Component.translatable("gui.techcore.arm.status." + STATUS_KEYS[Math.max(0, Math.min(status,
                        STATUS_KEYS.length - 1))]),
                directionName(front.getOpposite()), directionName(front),
                (int) Math.round(speed), TechCoreConfig.ARM_MIN_SPEED);
    }

    private static Component directionName(Direction direction) {
        return Component.translatable("gui.techcore.mover.dir." + DIRECTION_KEYS[direction.ordinal()]);
    }
}
