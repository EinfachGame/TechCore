package de.einfachgame.kiezstory;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.List;
import java.util.Random;

/**
 * Erzeugt die flache Kiez-Welt: Grundgestein, Stein mit Erzen, Erde, Gras.
 * An den Grundstücksgrenzen liegen graue Straßen.
 */
public class KiezGenerator extends ChunkGenerator {

    @Override
    public void generateNoise(WorldInfo info, Random random, int chunkX, int chunkZ, ChunkData data) {
        int min = data.getMinHeight();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = chunkX * 16 + lx;
                int z = chunkZ * 16 + lz;
                data.setBlock(lx, min, lz, Material.BEDROCK);
                data.setRegion(lx, min + 1, lz, lx + 1, 55, lz + 1, Material.STONE);
                data.setRegion(lx, 55, lz, lx + 1, Plots.GROUND, lz + 1, Material.DIRT);
                data.setBlock(lx, Plots.GROUND, lz,
                        Plots.isRoad(x, z) ? Material.GRAY_CONCRETE : Material.GRASS_BLOCK);
            }
        }
        // Erze im Stein verteilen (für Kapitel 2: abbauen, zerkleinern, schmelzen)
        ore(data, random, Material.COAL_ORE, 22, 0, 54, 5);
        ore(data, random, Material.IRON_ORE, 14, -30, 50, 4);
        ore(data, random, Material.COPPER_ORE, 12, 0, 54, 5);
        ore(data, random, Material.GOLD_ORE, 3, -50, 20, 3);
        ore(data, random, Material.REDSTONE_ORE, 4, -60, 0, 4);
    }

    private static void ore(ChunkData data, Random random, Material ore, int veins, int minY, int maxY, int size) {
        for (int i = 0; i < veins; i++) {
            int x = random.nextInt(16);
            int y = minY + random.nextInt(maxY - minY);
            int z = random.nextInt(16);
            int n = 1 + random.nextInt(size);
            for (int j = 0; j < n; j++) {
                if (data.getType(x, y, z) == Material.STONE) {
                    data.setBlock(x, y, z, ore);
                }
                x = Math.max(0, Math.min(15, x + random.nextInt(3) - 1));
                y = Math.max(minY, Math.min(maxY, y + random.nextInt(3) - 1));
                z = Math.max(0, Math.min(15, z + random.nextInt(3) - 1));
            }
        }
    }

    @Override
    public Location getFixedSpawnLocation(World world, Random random) {
        return new Location(world, 5.5, Plots.GROUND + 1, 5.5);
    }

    @Override
    public BiomeProvider getDefaultBiomeProvider(WorldInfo worldInfo) {
        return new BiomeProvider() {
            @Override
            public Biome getBiome(WorldInfo info, int x, int y, int z) {
                return Biome.PLAINS;
            }

            @Override
            public List<Biome> getBiomes(WorldInfo info) {
                return List.of(Biome.PLAINS);
            }
        };
    }
}
