package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.mover.MovableData;
import de.einfachgame.techcore.TechCoreConfig;
import de.einfachgame.techcore.mechanical.MechanicalNetwork;
import de.einfachgame.techcore.mechanical.MechanicalSource;
import de.einfachgame.techcore.registry.ModMechanics;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Die Handkurbel dreht nach jedem Rechtsklick 10 Sekunden lang mit kleiner Leistung. */
public class HandCrankBlockEntity extends BlockEntity implements MechanicalSource, MovableData {

    private int ticksLeft = 0;
    private int cooldown = 0;
    private final Set<BlockPos> lastNodes = new HashSet<>();

    public HandCrankBlockEntity(BlockPos pos, BlockState state) {
        super(ModMechanics.HAND_CRANK_ENTITY, pos, state);
    }

    /** Wird beim Rechtsklick aufgerufen. */
    public void crank(Player player) {
        ticksLeft = TechCoreConfig.CRANK_TICKS;
        cooldown = 0; // Netz sofort neu berechnen
        setChanged();
        player.sendOverlayMessage(Component.translatable("message.techcore.mech.crank"));
    }

    /** Wird jeden Tick auf dem Server aufgerufen. */
    public static void tick(Level world, BlockPos pos, BlockState state, HandCrankBlockEntity be) {
        if (be.ticksLeft > 0) {
            be.ticksLeft--;
            if (be.ticksLeft == 0) {
                be.cooldown = 0;
                be.setChanged();
            }
        }
        be.cooldown--;
        if (be.cooldown <= 0) {
            be.cooldown = TechCoreConfig.MECH_UPDATE_INTERVAL_TICKS;
            MechanicalNetwork.Result result = MechanicalNetwork.solve(world, pos);
            MechanicalNetwork.publish(world, result, be.lastNodes);
        }
    }

    @Override
    public boolean isActive() {
        return ticksLeft > 0;
    }

    @Override
    public int getCapacity() {
        return TechCoreConfig.CRANK_POWER;
    }

    @Override
    public double getSpeed() {
        return TechCoreConfig.CRANK_SPEED;
    }

    @Override
    public int getDirection() {
        return 1;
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
        view.putInt("Kurbel", ticksLeft);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        ticksLeft = Math.max(0, view.getIntOr("Kurbel", 0));
    }

    /** Fährt mit (Bohrvortrieb): Die restliche Drehzeit wandert mit. */
    @Override
    public void takeOver(MovableData from) {
        if (from instanceof HandCrankBlockEntity other) {
            this.ticksLeft = other.ticksLeft;
            other.ticksLeft = 0;
            setChanged();
        }
    }
}
