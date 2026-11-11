package de.einfachgame.techcore.web;

import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.registry.ModElectronics;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Webserver: braucht 1 Strom pro Tick (20 pro Sekunde) und hält die Webseiten seines Besitzers online. */
public class WebServerBlockEntity extends BlockEntity implements EnergyConsumer {

    public static final int USE_PER_TICK = 1;

    private final EnergyBuffer energy = new EnergyBuffer(200);
    private final EnergyMeter usedMeter = new EnergyMeter();
    private boolean running = false;
    private UUID owner;
    private String ownerName = "";

    public WebServerBlockEntity(BlockPos pos, BlockState state) {
        super(ModElectronics.WEB_SERVER_ENTITY, pos, state);
    }

    public static void tick(Level world, BlockPos pos, BlockState state, WebServerBlockEntity be) {
        boolean ok = be.energy.getAmount() >= USE_PER_TICK;
        if (ok) {
            be.energy.extract(USE_PER_TICK);
        }
        be.usedMeter.record(ok ? USE_PER_TICK : 0);
        be.running = ok;
        if (world.getGameTime() % 20 == 0 && world instanceof ServerLevel sl) {
            WebStore.serverTick(WebStore.key(sl, pos), be.owner, be.ownerName, ok);
        }
    }

    public void setOwner(UUID owner, String name) {
        this.owner = owner;
        this.ownerName = name;
        setChanged();
    }

    public UUID owner() {
        return owner;
    }

    public String ownerName() {
        return ownerName;
    }

    public boolean isRunning() {
        return running;
    }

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
        return !running;
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.putInt("Energie", energy.getAmount());
        if (owner != null) {
            view.putString("Besitzer", owner.toString());
            view.putString("BesitzerName", ownerName);
        }
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        energy.setAmount(view.getIntOr("Energie", 0));
        String o = view.getStringOr("Besitzer", "");
        owner = o.isEmpty() ? null : UUID.fromString(o);
        ownerName = view.getStringOr("BesitzerName", "");
    }
}
