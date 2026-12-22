package de.einfachgame.kiezstory.map;

import org.bukkit.Bukkit;
import org.bukkit.GameRules;
import org.bukkit.World;
import org.bukkit.WorldCreator;

/**
 * Lädt oder erstellt die Welt für den Spielmodus und stellt die Cyberpunk-Stimmung ein:
 * ewige Nacht, auf Wunsch Dauerregen, keine Monster.
 */
public final class KiezWorld {

    private KiezWorld() {}

    public static World loadOrCreate(String name) {
        World w = Bukkit.getWorld(name);
        if (w == null) {
            w = new WorldCreator(name)
                    .generator(new KiezChunkGenerator())
                    .environment(World.Environment.NORMAL)
                    .generateStructures(false)
                    .createWorld();
        }
        return w;
    }

    public static void applyMood(World w, boolean eternalNight, boolean rain) {
        if (w == null) return;
        w.setGameRule(GameRules.SPAWN_MOBS, false);
        w.setGameRule(GameRules.SPAWN_PATROLS, false);
        w.setGameRule(GameRules.SPAWN_WANDERING_TRADERS, false);
        if (eternalNight) {
            w.setGameRule(GameRules.ADVANCE_TIME, false);
            w.setTime(18000L); // Mitternacht
        } else {
            w.setGameRule(GameRules.ADVANCE_TIME, true);
        }
        w.setGameRule(GameRules.ADVANCE_WEATHER, !rain);
        if (rain) {
            w.setStorm(true);
            w.setThundering(false);
            w.setWeatherDuration(20 * 60 * 60 * 24);
        }
    }
}
