package de.einfachgame.techcore.block.entity;

import de.einfachgame.techcore.energy.EnergyBuffer;
import de.einfachgame.techcore.energy.EnergyConsumer;
import de.einfachgame.techcore.energy.EnergyMeter;
import de.einfachgame.techcore.entity.CarEntity;
import de.einfachgame.techcore.registry.ModCars;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/** Ladesäule: gibt aus ihrem Speicher bis zu 100 Energie pro Tick an ein Auto in der Nähe weiter. */
public class ChargerBlockEntity extends BlockEntity implements EnergyConsumer {

    private static final int RATE = 100;

    private final EnergyBuffer energy = new EnergyBuffer(2000);
    private final EnergyMeter usedMeter = new EnergyMeter();
    private boolean starved = false;
    private int lastCarPercent = -1;

    public ChargerBlockEntity(BlockPos pos, BlockState state) {
        super(ModCars.CHARGER_ENTITY, pos, state);
    }

    public static void tick(Level world, BlockPos pos, BlockState state, ChargerBlockEntity be) {
        int used = 0;
        // Leistung: nur alle 5 Ticks nach Fahrzeugen suchen (dafür mit fünffacher Menge laden)
        if ((world.getGameTime() + pos.asLong()) % 5 != 0) {
            be.usedMeter.record(0);
            return;
        }
        // Elektroauto und Elektroloks (alles mit Akku) im Umkreis von 3 Blöcken
        List<net.minecraft.world.entity.Entity> cars = world.getEntitiesOfClass(net.minecraft.world.entity.Entity.class,
                new AABB(pos).inflate(3.0), c -> c.isAlive() && c instanceof de.einfachgame.techcore.entity.Chargeable ch
                        && ch.energyCapacity() > 0 && ch.storedEnergy() < ch.energyCapacity());
        if (!cars.isEmpty()) {
            de.einfachgame.techcore.entity.Chargeable car = (de.einfachgame.techcore.entity.Chargeable) cars.get(0);
            int give = Math.min(RATE * 5, be.energy.getAmount());
            int taken = car.charge(give);
            be.energy.extract(taken);
            used = taken;
            be.starved = taken == 0;
            be.lastCarPercent = (int) Math.round(car.storedEnergy() * 100.0 / car.energyCapacity());
            if (taken > 0) {
                be.setChanged();
            }
        } else {
            be.starved = false;
            be.lastCarPercent = -1;
        }
        be.usedMeter.record(used);
    }

    public void report(Player player) {
        if (lastCarPercent >= 0) {
            player.sendOverlayMessage(Component.translatable("message.techcore.charger.charging", lastCarPercent,
                    usedMeter.getPerSecond()));
        } else {
            player.sendOverlayMessage(Component.translatable("message.techcore.charger.idle", energy.getAmount()));
        }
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
        return starved;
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
}
