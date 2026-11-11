package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.TechCore;
import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.block.DrillAdvancerBlock;
import de.einfachgame.techcore.block.MechanicalDrillBlock;
import de.einfachgame.techcore.mover.MovableData;
import de.einfachgame.techcore.mover.StructureMover;
import de.einfachgame.techcore.mover.StructurePlan;
import de.einfachgame.techcore.registry.ModMachines;
import de.einfachgame.techcore.transport.BeltSegment;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Der Bohrvortrieb rechnet hier. Jede Sekunde:
 * 1. Alle TechCore-Blöcke sammeln, die mit ihm verbunden sind (Bohrmaschinen, Motor, Generator, Akkus, Wellen,
 *    Kabel, Rahmen ...). Blöcke mit Inhalt, die nicht mitfahren können (zum Beispiel Kisten), gehören nicht dazu.
 * 2. Mindestens eine Bohrmaschine muss in Fahrtrichtung bohren.
 * 3. Ist vor dem ganzen Gerät alles frei (Luft, Wasser, Gras ...), fährt es einen Block weiter.
 * Ist der Weg noch nicht frei, wartet er einfach: Die Bohrmaschine bohrt ja weiter. Nichts wird abgebaut,
 * nichts geht verloren. Er braucht keinen eigenen Strom.
 */
public class DrillAdvancerBlockEntity extends BlockEntity implements MovableData {

    public static final int STATUS_READY = 0;
    public static final int STATUS_MOVED = 1;
    public static final int STATUS_WAITING = 2;
    public static final int STATUS_NO_DRILL = 3;
    public static final int STATUS_TOO_BIG = 4;
    public static final int STATUS_CONFLICT = 5;
    public static final int STATUS_UNLOADED = 6;
    public static final int STATUS_STOPPED = 7;

    private static final String[] STATUS_KEYS = {"ready", "moved", "waiting", "no_drill", "too_big", "conflict",
            "unloaded", "stopped"};

    private int cooldown = 0;
    private int status = STATUS_READY;
    private int blocks = 0;
    private int travelled = 0;

    public DrillAdvancerBlockEntity(BlockPos pos, BlockState state) {
        super(ModMachines.ADVANCER_ENTITY, pos, state);
    }

    /** Wird jeden Tick auf dem Server aufgerufen. */
    public static void tick(Level world, BlockPos pos, BlockState state, DrillAdvancerBlockEntity be) {
        if (be.cooldown > 0) {
            be.cooldown--;
            return;
        }
        be.cooldown = TechCoreConfig.ADVANCER_STEP_TICKS;
        be.step(world, pos, state);
    }

    private void step(Level world, BlockPos pos, BlockState state) {
        if (world.hasNeighborSignal(pos)) {
            status = STATUS_STOPPED;
            return;
        }
        Direction dir = state.getValue(BlockStateProperties.FACING);
        StructurePlan.Plan plan = StructurePlan.plan(pos, dir, TechCoreConfig.MOVER_MAX_BLOCKS,
                p -> isPart(world, p),
                p -> isFree(world, p),
                p -> world.getChunkSource().hasChunk(p.getX() >> 4, p.getZ() >> 4),
                p -> world.getBlockState(p).getBlock() instanceof DrillAdvancerBlock);
        blocks = plan.positions().size();

        boolean drill = false;
        for (BlockPos p : plan.positions()) {
            BlockState s = world.getBlockState(p);
            if (s.getBlock() instanceof MechanicalDrillBlock && s.getValue(BlockStateProperties.FACING) == dir) {
                drill = true;
                break;
            }
        }

        switch (plan.status()) {
            case TOO_BIG -> status = STATUS_TOO_BIG;
            case CONFLICT -> status = STATUS_CONFLICT;
            case UNLOADED -> status = STATUS_UNLOADED;
            case BLOCKED -> status = drill ? STATUS_WAITING : STATUS_NO_DRILL;
            case OK -> status = drill ? STATUS_READY : STATUS_NO_DRILL;
        }
        if (plan.status() != StructurePlan.Status.OK || !drill) {
            return;
        }

        List<Entity> riders = StructureMover.collectRiders(world, plan.order());
        if (StructureMover.blockedByLiving(world, plan, dir, riders)
                || !StructureMover.apply(world, plan.order(), dir, riders)) {
            status = STATUS_WAITING;
            return;
        }
        if (world.getBlockEntity(pos.relative(dir)) instanceof DrillAdvancerBlockEntity moved) {
            moved.status = STATUS_MOVED;
            moved.blocks = blocks;
            moved.travelled = travelled + 1;
            moved.cooldown = TechCoreConfig.ADVANCER_STEP_TICKS;
            moved.setChanged();
        }
    }

    /** Fährt dieser Block mit? Nur TechCore-Blöcke, keine Schienen und Förderbänder, nur ohne fremden Inhalt. */
    private static boolean isPart(Level world, BlockPos p) {
        BlockState s = world.getBlockState(p);
        if (s.isAir() || s.getBlock() instanceof BaseRailBlock || s.getBlock() instanceof BeltSegment) {
            return false;
        }
        if (!TechCore.MOD_ID.equals(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace())) {
            return false;
        }
        BlockEntity entity = world.getBlockEntity(p);
        return entity == null || entity instanceof MovableData;
    }

    /** Darf hier ein Teil hinfahren? Luft, Wasser, Gras und Ähnliches werden einfach überfahren. */
    private static boolean isFree(Level world, BlockPos p) {
        return world.getBlockState(p).canBeReplaced() && !world.isOutsideBuildHeight(p)
                && world.getWorldBorder().isWithinBounds(p);
    }

    /** Rechtsklick: Zustand als Meldung über der Schnellleiste. */
    public void report(Player player, Direction dir) {
        player.sendOverlayMessage(Component.translatable("message.techcore.advancer.info",
                Component.translatable("message.techcore.advancer." + STATUS_KEYS[Math.max(0, Math.min(7, status))]),
                Component.translatable("gui.techcore.mover.dir." + dir.getSerializedName()),
                blocks, travelled));
    }

    /** Der neue Vortrieb übernimmt Zähler und Zustand des alten. */
    @Override
    public void takeOver(MovableData from) {
        if (from instanceof DrillAdvancerBlockEntity other) {
            this.status = other.status;
            this.blocks = other.blocks;
            this.travelled = other.travelled;
            setChanged();
        }
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Gefahren", travelled);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        travelled = Math.max(0, view.getIntOr("Gefahren", 0));
    }
}
