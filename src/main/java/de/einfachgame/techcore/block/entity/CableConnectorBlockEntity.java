package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.mover.MovableData;
import de.einfachgame.techcore.registry.ModBlocks;
import de.einfachgame.techcore.registry.ModCables;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Speichert die hängenden Kabel eines Kabelanschlusses: zu welchen anderen Anschlüssen eine Verbindung besteht.
 * Jede Verbindung steht bei beiden Enden. Der Client bekommt die Liste, damit er die Kabel zeichnen kann.
 *
 * <p>Kabel sind elastisch: Fahren die Anschlüsse auseinander (Bohrvortrieb, Bauwerksanker), dehnt sich das Kabel.
 * Wird es länger als {@link TechCoreConfig#CABLE_MAX_STRETCH}, reißt es. Beim Reißen oder Abbauen fällt ein Teil
 * des Kabels als normales TechCore-Kabel heraus (ein Kabel je 4 Blöcke Länge, wie beim Herstellen der Trommel).
 */
public class CableConnectorBlockEntity extends BlockEntity implements MovableData {

    /** Nur auf dem Client: alle geladenen Anschlüsse (zum Zeichnen der Kabel). */
    public static final Set<CableConnectorBlockEntity> CLIENT_LOADED = ConcurrentHashMap.newKeySet();

    private final List<BlockPos> links = new ArrayList<>();

    public CableConnectorBlockEntity(BlockPos pos, BlockState state) {
        super(ModCables.CONNECTOR_ENTITY, pos, state);
    }

    public List<BlockPos> getLinks() {
        return Collections.unmodifiableList(links);
    }

    public boolean isFull() {
        return links.size() >= TechCoreConfig.CABLE_MAX_LINKS;
    }

    public boolean isLinkedTo(BlockPos other) {
        return links.contains(other);
    }

    public void addLink(BlockPos other) {
        if (!links.contains(other) && !isFull()) {
            links.add(other.immutable());
            de.einfachgame.techcore.energy.EnergyNetwork.invalidate();
            changed();
        }
    }

    public void removeLink(BlockPos other) {
        if (links.remove(other)) {
            de.einfachgame.techcore.energy.EnergyNetwork.invalidate();
            changed();
        }
    }

    /** Länge eines Kabels zwischen zwei Anschlüssen in ganzen Blöcken (aufgerundet). */
    public static int length(BlockPos a, BlockPos b) {
        return (int) Math.ceil(Math.sqrt(a.distSqr(b)));
    }

    /** Wird jeden Tick auf dem Server aufgerufen. Prüft alle 2 Sekunden, ob die Kabel noch hängen. */
    public static void tick(Level world, BlockPos pos, BlockState state, CableConnectorBlockEntity be) {
        if ((world.getGameTime() + pos.asLong()) % 40 != 0 || be.links.isEmpty()) {
            return;
        }
        for (BlockPos other : new ArrayList<>(be.links)) {
            if (!world.getChunkSource().hasChunk(other.getX() >> 4, other.getZ() >> 4)) {
                continue; // anderes Ende nicht geladen: nichts anfassen
            }
            boolean partnerOk = world.getBlockEntity(other) instanceof CableConnectorBlockEntity partner
                    && partner.isLinkedTo(pos);
            boolean tooLong = length(pos, other) > TechCoreConfig.CABLE_MAX_STRETCH;
            if (!partnerOk || tooLong) {
                if (world.getBlockEntity(other) instanceof CableConnectorBlockEntity partner) {
                    partner.removeLink(pos);
                }
                be.removeLink(other);
                dropCable(world, pos, length(pos, other));
            }
        }
    }

    /** Ein Kabel je 4 Blöcke Länge fällt heraus (nie mehr, als beim Herstellen hineingesteckt wurde). */
    public static void dropCable(Level world, BlockPos pos, int length) {
        int count = length / TechCoreConfig.CABLE_DRUM_LENGTH_PER_CABLE;
        if (count > 0) {
            Containers.dropItemStack(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    new ItemStack(ModBlocks.CABLE, count));
        }
    }

    /** Beim Abbauen: alle Kabel lösen, beim anderen Ende austragen, Kabel fallen lassen. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        if (level != null && !level.isClientSide()) {
            int total = 0;
            for (BlockPos other : links) {
                if (level.getBlockEntity(other) instanceof CableConnectorBlockEntity partner) {
                    partner.removeLink(pos);
                }
                total += length(pos, other);
            }
            links.clear();
            dropCable(level, pos, total);
        }
    }

    /** Fährt mit (Bohrvortrieb, Anker): Die Kabel fahren mit, das andere Ende kennt die neue Stelle. */
    @Override
    public void takeOver(MovableData from) {
        if (from instanceof CableConnectorBlockEntity other && level != null) {
            for (BlockPos link : other.links) {
                this.links.add(link);
                if (level.getBlockEntity(link) instanceof CableConnectorBlockEntity partner) {
                    partner.removeLink(other.worldPosition);
                    partner.addLink(this.worldPosition);
                }
            }
            other.links.clear(); // das alte Ende ist leer: beim Entfernen fällt nichts heraus
            changed();
        }
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    // ---------- Speichern, Laden und an den Client schicken ----------

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Kabel", links.size());
        for (int i = 0; i < links.size(); i++) {
            view.putLong("K" + i, links.get(i).asLong());
        }
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        links.clear();
        int count = Math.max(0, Math.min(TechCoreConfig.CABLE_MAX_LINKS, view.getIntOr("Kabel", 0)));
        for (int i = 0; i < count; i++) {
            links.add(BlockPos.of(view.getLongOr("K" + i, 0L)));
        }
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
}
