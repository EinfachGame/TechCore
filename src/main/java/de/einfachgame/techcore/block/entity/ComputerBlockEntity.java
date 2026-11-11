package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.registry.ModComputers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Der PC: verbraucht 5 Strom pro Tick (100 pro Sekunde), solange er Strom hat. Speichert die Notiz. */
public class ComputerBlockEntity extends BlockEntity implements EnergyConsumer {

    public static final int USE_PER_TICK = 5;
    /** Höchstens so viele Zeichen Speicher (Dateien, Apps, Einstellungen). */
    public static final int MAX_STORAGE = 30000;

    private final EnergyBuffer energy = new EnergyBuffer(400);
    private final EnergyMeter usedMeter = new EnergyMeter();
    private boolean running = false;
    private String note = "";
    private String storage = "{}";
    private long uptime = 0;

    public ComputerBlockEntity(BlockPos pos, BlockState state) {
        super(ModComputers.COMPUTER_ENTITY, pos, state);
    }

    public static void tick(Level world, BlockPos pos, BlockState state, ComputerBlockEntity be) {
        boolean ok = be.energy.getAmount() >= USE_PER_TICK;
        if (ok) {
            be.energy.extract(USE_PER_TICK);
        }
        be.usedMeter.record(ok ? USE_PER_TICK : 0);
        be.running = ok;
        be.uptime = ok ? be.uptime + 1 : 0;
    }

    /** Wie viele Ticks der PC schon ohne Unterbrechung läuft. */
    public long getUptime() {
        return uptime;
    }

    public String getStorage() {
        return storage;
    }

    public void setStorage(String json) {
        this.storage = json;
        setChanged();
    }

    public boolean isRunning() {
        return running;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
        setChanged();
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
        view.putString("Notiz", note);
        view.putString("Speicher", storage);
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        energy.setAmount(view.getIntOr("Energie", 0));
        note = view.getStringOr("Notiz", "");
        storage = view.getStringOr("Speicher", "{}");
    }
}
