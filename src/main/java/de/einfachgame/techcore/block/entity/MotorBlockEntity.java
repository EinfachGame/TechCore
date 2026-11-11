package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.mover.MovableData;
import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.mechanical.MechanicalNetwork;
import de.einfachgame.techcore.mechanical.MechanicalSource;
import de.einfachgame.techcore.registry.ModMechanics;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Der Elektromotor ist die Brücke zwischen den beiden Systemen: Elektrisch ist er ein Verbraucher
 * mit eigenem Speicher, mechanisch ein Antrieb. Umwandlung: 1 Energie pro Tick für jede Leistungseinheit,
 * die das Netz wirklich abnimmt. Ohne Last verbraucht er nichts, ohne Energie im Speicher steht er.
 */
public class MotorBlockEntity extends BlockEntity implements MechanicalSource, EnergyConsumer, MovableData {

    private final EnergyBuffer energy = new EnergyBuffer(TechCoreConfig.MOTOR_CAPACITY);
    private final EnergyMeter usedMeter = new EnergyMeter();
    private final Set<BlockPos> lastNodes = new HashSet<>();
    private boolean enabled = true;
    private boolean active = false;
    private int share = 0;
    private int cooldown = 0;

    public MotorBlockEntity(BlockPos pos, BlockState state) {
        super(ModMechanics.MOTOR_ENTITY, pos, state);
    }

    /** Wird jeden Tick auf dem Server aufgerufen. */
    public static void tick(Level world, BlockPos pos, BlockState state, MotorBlockEntity be) {
        be.enabled = !world.hasNeighborSignal(pos);
        int need = be.enabled ? be.share * TechCoreConfig.MOTOR_ENERGY_PER_POWER : 0;
        int used = 0;
        if (be.enabled && be.energy.getAmount() >= Math.max(need, 1)) {
            used = be.energy.extract(need);
            be.active = true;
        } else {
            be.active = false;
        }
        be.usedMeter.record(used);
        if (used > 0) {
            be.setChanged();
        }

        be.cooldown--;
        if (be.cooldown <= 0) {
            be.cooldown = TechCoreConfig.MECH_UPDATE_INTERVAL_TICKS;
            MechanicalNetwork.Result result = MechanicalNetwork.solve(world, pos);
            be.share = MechanicalNetwork.loadShare(be, result);
            MechanicalNetwork.publish(world, result, be.lastNodes);
        }
    }

    // ---------- mechanische Seite ----------

    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public int getCapacity() {
        return TechCoreConfig.MOTOR_POWER;
    }

    @Override
    public double getSpeed() {
        return TechCoreConfig.MOTOR_SPEED;
    }

    @Override
    public int getDirection() {
        return 1;
    }

    // ---------- elektrische Seite ----------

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
        return enabled && share > 0 && !active;
    }

    /** Beim Abbauen hören alle angeschlossenen Teile auf zu drehen. */
    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide()) {
            MechanicalNetwork.stop(level, lastNodes);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Energie", energy.getAmount());
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        energy.setAmount(view.getIntOr("Energie", 0));
    }

    /** Fährt mit (Bohrvortrieb): Energie und Einstellung wandern mit, die Energie wird nicht verdoppelt. */
    @Override
    public void takeOver(MovableData from) {
        if (from instanceof MotorBlockEntity other) {
            this.energy.setAmount(other.energy.getAmount());
            other.energy.setAmount(0);
            this.enabled = other.enabled;
            setChanged();
        }
    }
}
