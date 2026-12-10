package de.einfachgame.techcore.client.sound;

import de.einfachgame.techcore.entity.SportsCarEntity;
import de.einfachgame.techcore.registry.ModOil;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/**
 * Motorgeräusch des Sportwagens als Dauerton: fährt mit dem Auto mit, wird mit dem Tempo höher und lauter und
 * verstummt ohne Fahrer oder ohne Benzin. (Vorher spielte der Server alle 0,4 s einen kurzen Ton an der
 * alten Stelle ab – das klang abgehackt und blieb hinter dem Auto zurück.)
 */
public class CarEngineSound extends AbstractTickableSoundInstance {

    private static final Map<SportsCarEntity, CarEngineSound> PLAYING = new WeakHashMap<>();

    private final SportsCarEntity car;
    private double lastX;
    private double lastZ;
    private double speed;

    public CarEngineSound(SportsCarEntity car) {
        super(ModOil.ENGINE_SOUND, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.car = car;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.0f;
        this.pitch = 0.6f;
        this.x = car.getX();
        this.y = car.getY();
        this.z = car.getZ();
        this.lastX = car.getX();
        this.lastZ = car.getZ();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public boolean canPlaySound() {
        return !this.car.isSilent();
    }

    @Override
    public void tick() {
        if (this.car.isRemoved()) {
            PLAYING.remove(this.car);
            this.stop();
            return;
        }
        this.x = this.car.getX();
        this.y = this.car.getY();
        this.z = this.car.getZ();
        double dx = this.car.getX() - this.lastX;
        double dz = this.car.getZ() - this.lastZ;
        this.lastX = this.car.getX();
        this.lastZ = this.car.getZ();
        double v = Math.min(3.0, Math.sqrt(dx * dx + dz * dz)); // Blöcke je Tick, gedeckelt gegen Teleport-Sprünge
        this.speed += (v - this.speed) * 0.25;                   // weich nachführen, kein Springen der Tonhöhe
        double top = Math.max(0.1, this.car.maxSpeedForSound());
        double rel = Math.min(1.0, this.speed / top);
        boolean running = this.car.isVehicle() && this.car.getEnergy() > 0;
        float targetVolume = running ? (float) (0.35 + 0.45 * rel) : 0.0f;
        this.volume += (targetVolume - this.volume) * 0.2f;
        this.pitch = (float) (0.6 + 1.1 * rel);
    }

    /** Einmal je Sekunde: für neu sichtbare Sportwagen den Dauerton starten. */
    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(CarEngineSound::scan);
    }

    private static void scan(Minecraft client) {
        if (client.level == null) {
            PLAYING.clear();
            return;
        }
        if (client.level.getGameTime() % 20 != 0) {
            return;
        }
        for (Entity e : client.level.entitiesForRendering()) {
            if (e instanceof SportsCarEntity car && !car.isRemoved()) {
                CarEngineSound old = PLAYING.get(car);
                if (old == null || !client.getSoundManager().isActive(old)) { // neu oder vom Spiel beendet
                    CarEngineSound sound = new CarEngineSound(car);
                    PLAYING.put(car, sound);
                    client.getSoundManager().play(sound);
                }
            }
        }
    }
}
