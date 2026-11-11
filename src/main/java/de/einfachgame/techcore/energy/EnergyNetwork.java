package de.einfachgame.techcore.energy;

import de.einfachgame.techcore.block.entity.CableConnectorBlockEntity;
import de.einfachgame.techcore.TechCoreConfig;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Das Energienetz. Es gibt keine Einstellungen: Alles, was über Kabel
 * (oder direkt nebeneinander) verbunden ist, gehört zu einem Netz.
 * Alles passiert auf dem Server.
 */
public final class EnergyNetwork {

    private EnergyNetwork() {
    }

    /**
     * Ergebnis einer Suche: alle Erzeuger und Verbraucher, die erreichbar sind,
     * und der Durchsatz des schwächsten Kabels im Netz.
     */
    public record Scan(List<EnergyProducer> producers, List<EnergyConsumer> consumers, int cableLimit) {
    }

    /**
     * Sucht ab "origin" alle verbundenen Maschinen. Maschinen, die direkt an "origin"
     * oder an einem Kabel des Netzes liegen, gehören dazu. Maschinen leiten selbst
     * keine Energie weiter.
     */
    public static Scan scan(Level world, BlockPos origin) {
        // Leistung: Das Netz wird nicht jeden Tick neu abgesucht, sondern höchstens einmal pro Sekunde je Startpunkt
        // (und sofort neu, wenn irgendwo ein Kabel gesetzt oder abgebaut wurde).
        java.util.Map<Long, Cached> perLevel = CACHE.computeIfAbsent(world, w -> new java.util.HashMap<>());
        long now = world.getGameTime();
        Cached cached = perLevel.get(origin.asLong());
        if (cached != null && cached.version == version && now < cached.until && now >= cached.until - TTL) {
            return cached.scan;
        }
        Scan fresh = scanNow(world, origin);
        if (perLevel.size() > 4096) {
            perLevel.clear();
        }
        perLevel.put(origin.asLong(), new Cached(fresh, version, now + TTL + (origin.hashCode() & 7)));
        return fresh;
    }

    private record Cached(Scan scan, int version, long until) {
    }

    private static final int TTL = 20;
    private static final java.util.Map<Level, java.util.Map<Long, Cached>> CACHE = new java.util.WeakHashMap<>();
    private static volatile int version;

    /** Ein Kabel wurde gesetzt oder entfernt: alle gemerkten Netze neu absuchen. */
    public static void invalidate() {
        version++;
    }

    private static Scan scanNow(Level world, BlockPos origin) {
        List<EnergyProducer> producers = new ArrayList<>();
        List<EnergyConsumer> consumers = new ArrayList<>();
        Set<BlockPos> visitedCables = new HashSet<>();
        Set<BlockPos> visitedMachines = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        int cableLimit = Integer.MAX_VALUE;

        BlockPos start = origin.immutable();
        queue.add(start);

        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            for (Direction direction : Direction.values()) {
                BlockPos neighbor = current.relative(direction);
                if (neighbor.equals(start)) {
                    continue;
                }
                // Nicht geladene Bereiche werden nicht angefasst (kein erzwungenes Laden).
                if (!world.getChunkSource().hasChunk(neighbor.getX() >> 4, neighbor.getZ() >> 4)) {
                    continue;
                }

                BlockState state = world.getBlockState(neighbor);
                if (state.getBlock() instanceof EnergyConductor conductor) {
                    if (visitedCables.size() < TechCoreConfig.MAX_NETWORK_CABLES && visitedCables.add(neighbor)) {
                        queue.add(neighbor);
                        cableLimit = Math.min(cableLimit, conductor.getTransferPerTick());
                        // Kabelanschluss: Das hängende Kabel verbindet mit den anderen Anschlüssen.
                        if (world.getBlockEntity(neighbor) instanceof CableConnectorBlockEntity connector) {
                            for (BlockPos link : connector.getLinks()) {
                                if (world.getChunkSource().hasChunk(link.getX() >> 4, link.getZ() >> 4)
                                        && world.getBlockState(link).getBlock() instanceof EnergyConductor
                                        && visitedCables.size() < TechCoreConfig.MAX_NETWORK_CABLES
                                        && visitedCables.add(link)) {
                                    queue.add(link);
                                }
                            }
                        }
                    }
                } else if (state.getBlock() instanceof EnergyConnectable && visitedMachines.add(neighbor)) {
                    BlockEntity blockEntity = world.getBlockEntity(neighbor);
                    if (blockEntity instanceof EnergyProducer producer) {
                        producers.add(producer);
                    }
                    if (blockEntity instanceof EnergyConsumer consumer) {
                        consumers.add(consumer);
                    }
                }
            }
        }
        return new Scan(producers, consumers, cableLimit);
    }

    /** Schiebt Energie aus "source" in alle verbundenen Maschinen und Akkus. */
    public static void pushFrom(Level world, BlockPos origin, EnergyBuffer source, int maxTransfer) {
        pushFrom(world, origin, source, maxTransfer, true);
    }

    /**
     * Schiebt Energie aus "source" in alle verbundenen Maschinen, die noch Platz haben.
     * Mit chargeStorages = false werden Akkus übersprungen (so gibt ein Akku nie Energie
     * an einen anderen Akku weiter). Es wird immer genau so viel aus der Quelle entnommen,
     * wie wirklich aufgenommen wurde. So geht keine Energie verloren und es entsteht keine neue.
     */
    public static void pushFrom(Level world, BlockPos origin, EnergyBuffer source, int maxTransfer,
                                boolean chargeStorages) {
        if (source.getAmount() <= 0) {
            return;
        }
        Scan scan = scan(world, origin);
        int budget = Math.min(Math.min(maxTransfer, scan.cableLimit()), source.getAmount());
        if (budget <= 0) {
            return;
        }

        List<EnergyBuffer> targets = new ArrayList<>();
        for (EnergyConsumer consumer : scan.consumers()) {
            if (consumer instanceof BlockEntity be && be.isRemoved()) {
                continue; // Maschine wurde inzwischen abgebaut
            }
            if (!chargeStorages && consumer instanceof EnergyStorageDevice) {
                continue;
            }
            if (consumer.getEnergyBuffer().getFreeSpace() > 0) {
                targets.add(consumer.getEnergyBuffer());
            }
        }

        // Zwei Runden: erst gleichmäßig verteilen, dann den Rest nachfüllen.
        for (int round = 0; round < 2 && budget > 0 && !targets.isEmpty(); round++) {
            int share = Math.max(1, budget / targets.size());
            for (EnergyBuffer target : targets) {
                if (budget <= 0) {
                    break;
                }
                int accepted = target.insert(Math.min(share, budget));
                source.extract(accepted);
                budget -= accepted;
            }
        }
    }
}
