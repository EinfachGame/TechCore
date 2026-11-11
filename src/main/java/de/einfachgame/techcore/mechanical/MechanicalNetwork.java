package de.einfachgame.techcore.mechanical;

import de.einfachgame.techcore.TechCoreConfig;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Das mechanische Antriebsnetz. Es wird nicht gespeichert, sondern bei Bedarf durch eine Suche über alle
 * verbundenen Teile berechnet. Jedes Teil bekommt einen Faktor (Übersetzung) und eine Drehrichtung relativ
 * zum Startpunkt. Widersprüche (Schleifen mit falscher Übersetzung, Gegenlauf) ergeben den Zustand "blockiert".
 * Elektrische Energie kommt hier nicht vor: Nur der Elektromotor wandelt sie definiert in Leistung um.
 */
public final class MechanicalNetwork {

    private MechanicalNetwork() {
    }

    /** Übersetzung und Drehrichtung eines Teils relativ zum Startpunkt der Suche. */
    public record Node(double factor, int sign) {
    }

    /** Ergebnis einer Berechnung. */
    public static final class Result {
        public final Map<BlockPos, Node> nodes = new LinkedHashMap<>();
        public final List<MechanicalSource> sources = new ArrayList<>();
        public final List<MechanicalConsumer> consumers = new ArrayList<>();
        /** Widerspruch im System: Antriebe gegeneinander, falsche Schleife oder zu viele Teile. */
        public boolean jammed;
        /** Die Last ist größer als die Leistung der aktiven Antriebe. */
        public boolean overloaded;
        /** Drehzahl bei Faktor 1 und Richtung (0 = steht). */
        public double baseSpeed;
        public int baseSign = 1;
        /** Leistung der aktiven Antriebe, aller Antriebe (auch ohne Strom) und Bedarf aller Verbraucher. */
        public int capacity;
        public int potential;
        public int load;

        public boolean running() {
            return !jammed && !overloaded && capacity > 0 && baseSpeed > 0;
        }

        public double speedAt(BlockPos pos) {
            Node node = nodes.get(pos);
            return node == null || !running() ? 0.0 : baseSpeed * node.factor();
        }

        public int directionAt(BlockPos pos) {
            Node node = nodes.get(pos);
            return node == null ? 1 : baseSign * node.sign();
        }
    }

    /** Berechnet das Netz, zu dem der Block an "origin" gehört. */
    public static Result solve(Level world, BlockPos origin) {
        Result result = new Result();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        BlockPos start = origin.immutable();
        result.nodes.put(start, new Node(1.0, 1));
        queue.add(start);
        collect(world, start, result);

        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            Node node = result.nodes.get(pos);
            BlockState state = world.getBlockState(pos);
            if (!(state.getBlock() instanceof MechanicalPart part)) {
                continue;
            }
            // Antriebe und Verbraucher leiten nicht weiter (außer an gleiche Nachbarn ihrer Gruppe)
            boolean leafOnly = part.isLeaf() && !pos.equals(start);
            for (Direction dir : Direction.values()) {
                BlockPos next = pos.relative(dir);
                if (!world.getChunkSource().hasChunk(next.getX() >> 4, next.getZ() >> 4)) {
                    continue;
                }
                BlockState nextState = world.getBlockState(next);
                if (!(nextState.getBlock() instanceof MechanicalPart other)) {
                    continue;
                }
                if (leafOnly && !part.groupsWith(state, nextState)) {
                    continue;
                }

                double ratio;
                int flip;
                Direction.Axis axisA = part.gearAxis(state);
                Direction.Axis axisB = other.gearAxis(nextState);
                if (axisA != null && axisA == axisB && dir.getAxis() != axisA) {
                    // Zwei Zahnräder greifen seitlich ineinander: Gegenlauf, Übersetzung nach Zähnen.
                    ratio = (double) part.teeth() / other.teeth();
                    flip = -1;
                } else if (part.connects(world, pos, state, dir) && other.connects(world, next, nextState, dir.getOpposite())) {
                    ratio = 1.0;
                    flip = part.edgeSign(state, dir) * other.edgeSign(nextState, dir.getOpposite());
                } else {
                    continue;
                }

                Node proposed = new Node(node.factor() * ratio, node.sign() * flip);
                Node known = result.nodes.get(next);
                if (known == null) {
                    if (result.nodes.size() >= TechCoreConfig.MECH_MAX_NODES) {
                        result.jammed = true; // zu viele Teile: sicherheitshalber anhalten
                        continue;
                    }
                    result.nodes.put(next.immutable(), proposed);
                    queue.add(next.immutable());
                    collect(world, next, result);
                } else if (Math.abs(known.factor() - proposed.factor()) > 1e-6 || known.sign() != proposed.sign()) {
                    result.jammed = true;
                }
            }
        }

        // Gemeinsame Drehzahl der aktiven Antriebe bestimmen. Alle müssen übereinstimmen.
        boolean first = true;
        for (MechanicalSource source : result.sources) {
            result.potential += source.getCapacity();
            if (!source.isActive()) {
                continue;
            }
            result.capacity += source.getCapacity();
            Node node = result.nodes.get(source.sourcePos());
            double speed = source.getSpeed() / node.factor();
            int sign = source.getDirection() * node.sign();
            if (first) {
                result.baseSpeed = speed;
                result.baseSign = sign;
                first = false;
            } else if (Math.abs(result.baseSpeed - speed) > 1e-6 || result.baseSign != sign) {
                result.jammed = true;
            }
        }
        for (MechanicalConsumer consumer : result.consumers) {
            result.load += consumer.getDemand();
        }
        result.overloaded = result.capacity > 0 && result.load > result.capacity;
        return result;
    }

    private static void collect(Level world, BlockPos pos, Result result) {
        BlockEntity entity = world.getBlockEntity(pos);
        if (entity instanceof MechanicalSource source) {
            result.sources.add(source);
        }
        if (entity instanceof MechanicalConsumer consumer) {
            result.consumers.add(consumer);
        }
    }

    /** Der Anteil der Last, den ein Antrieb übernimmt (verteilt nach Leistung). */
    public static int loadShare(MechanicalSource source, Result result) {
        if (result.potential <= 0) {
            return 0;
        }
        double usable = Math.min(result.load, result.potential);
        return (int) Math.ceil(usable * source.getCapacity() / result.potential);
    }

    /**
     * Meldet das Ergebnis an alle Verbraucher und setzt bei allen Teilen die Dreh-Animation.
     * "previous" sind die Teile der letzten Berechnung dieses Antriebs. Teile, die nicht mehr
     * verbunden sind, hören auf zu drehen.
     */
    public static void publish(Level world, Result result, Set<BlockPos> previous) {
        boolean spin = result.running();
        for (BlockPos pos : result.nodes.keySet()) {
            setSpinning(world, pos, spin);
            setReversed(world, pos, result.directionAt(pos) < 0);
        }
        for (BlockPos pos : previous) {
            if (!result.nodes.containsKey(pos)) {
                setSpinning(world, pos, false);
            }
        }
        previous.clear();
        previous.addAll(result.nodes.keySet());

        for (MechanicalConsumer consumer : result.consumers) {
            consumer.onNetworkUpdate(world.getGameTime(), result.speedAt(consumer.consumerPos()),
                    result.directionAt(consumer.consumerPos()), result.jammed, result.overloaded);
        }
    }

    /** Hält alle Teile an (zum Beispiel, wenn ein Antrieb abgebaut wird). */
    public static void stop(Level world, Set<BlockPos> positions) {
        for (BlockPos pos : positions) {
            setSpinning(world, pos, false);
        }
        positions.clear();
    }

    /** Nur Zahnräder: Drehrichtung merken (für Modell und Zahn-Versatz). */
    private static void setReversed(Level world, BlockPos pos, boolean reversed) {
        if (!world.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
            return;
        }
        BlockState state = world.getBlockState(pos);
        if (state.hasProperty(MechanicalProperties.REVERSED) && state.getValue(MechanicalProperties.REVERSED) != reversed) {
            world.setBlock(pos, state.setValue(MechanicalProperties.REVERSED, reversed), Block.UPDATE_CLIENTS);
        }
    }

    private static void setSpinning(Level world, BlockPos pos, boolean spinning) {
        if (!world.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
            return; // nicht geladene Bereiche nie anfassen
        }
        BlockState state = world.getBlockState(pos);
        if (state.hasProperty(MechanicalProperties.SPINNING) && state.getValue(MechanicalProperties.SPINNING) != spinning) {
            world.setBlock(pos, state.setValue(MechanicalProperties.SPINNING, spinning), Block.UPDATE_CLIENTS);
        }
    }

    /** Text für den Drehzahlmesser: der Zustand des Netzes in Worten. */
    public static Component describe(Level world, BlockPos pos) {
        Result r = solve(world, pos);
        if (r.jammed) {
            return Component.translatable("message.techcore.mech.jammed");
        }
        if (r.capacity <= 0) {
            return Component.translatable("message.techcore.mech.no_drive");
        }
        if (r.overloaded) {
            return Component.translatable("message.techcore.mech.overloaded", r.load, r.capacity);
        }
        int rpm = (int) Math.round(r.speedAt(pos));
        Component direction = Component.translatable(r.directionAt(pos) >= 0 ? "message.techcore.mech.dir.a" : "message.techcore.mech.dir.b");
        return Component.translatable("message.techcore.mech.running", rpm, direction, r.load, r.capacity);
    }
}
