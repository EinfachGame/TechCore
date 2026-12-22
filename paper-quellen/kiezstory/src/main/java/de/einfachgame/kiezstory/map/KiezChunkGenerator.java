package de.einfachgame.kiezstory.map;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.List;
import java.util.Random;

/**
 * Erzeugt die Welt "kiez": flaches, karges Ödland ohne Höhlen, Dörfer oder Bäume.
 * Die Stadt selbst wird danach vom Bauauftrag darauf gesetzt.
 */
public final class KiezChunkGenerator extends ChunkGenerator {

    private static final int TOP = CityLayout.GROUND - 1;

    @Override
    public void generateNoise(WorldInfo info, Random random, int chunkX, int chunkZ, ChunkData data) {
        int min = info.getMinHeight();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                data.setBlock(x, min, z, Material.BEDROCK);
                data.setRegion(x, min + 1, z, x + 1, 0, z + 1, Material.DEEPSLATE);
                data.setRegion(x, 0, z, x + 1, TOP - 3, z + 1, Material.STONE);
                data.setRegion(x, TOP - 3, z, x + 1, TOP, z + 1, Material.DIRT);
                long h = hash(chunkX * 16 + x, chunkZ * 16 + z);
                int r = (int) (h & 1023);
                Material top = r < 420 ? Material.COARSE_DIRT : r < 640 ? Material.GRAVEL
                        : r < 800 ? Material.DIRT : r < 900 ? Material.ROOTED_DIRT : Material.ANDESITE;
                data.setBlock(x, TOP, z, top);
                if (r > 1015) data.setBlock(x, TOP + 1, z, Material.DEAD_BUSH);
            }
        }
        // KiezStory: Erze wie in der alten Kiez-Welt (für Aufträge wie "64 zerkleinertes Eisen").
        // Nur unterhalb der Versorgungsgänge (die liegen bei y 56 bis 60).
        ore(data, random, Material.COAL_ORE, 22, 0, 50, 5);
        ore(data, random, Material.IRON_ORE, 14, 0, 48, 4);
        ore(data, random, Material.COPPER_ORE, 12, 0, 50, 5);
        ore(data, random, Material.GOLD_ORE, 3, 0, 20, 3);
        ore(data, random, Material.REDSTONE_ORE, 4, 0, 12, 4);
        ore(data, random, Material.DEEPSLATE_IRON_ORE, 8, -50, -2, 4);
        ore(data, random, Material.DEEPSLATE_DIAMOND_ORE, 2, -58, -40, 3);
    }

    private static void ore(ChunkData data, Random random, Material ore, int veins, int minY, int maxY, int size) {
        for (int i = 0; i < veins; i++) {
            int x = random.nextInt(16);
            int y = minY + random.nextInt(Math.max(1, maxY - minY));
            int z = random.nextInt(16);
            int n = 1 + random.nextInt(size);
            for (int j = 0; j < n; j++) {
                Material here = data.getType(x, y, z);
                if (here == Material.STONE || here == Material.DEEPSLATE) data.setBlock(x, y, z, ore);
                x = Math.max(0, Math.min(15, x + random.nextInt(3) - 1));
                y = Math.max(minY, Math.min(maxY, y + random.nextInt(3) - 1));
                z = Math.max(0, Math.min(15, z + random.nextInt(3) - 1));
            }
        }
    }

    private static long hash(int x, int z) {
        long v = x * 341873128712L + z * 132897987541L;
        v = (v ^ (v >>> 31)) * 0x9E3779B97F4A7C15L;
        return v ^ (v >>> 29);
    }

    @Override public boolean shouldGenerateNoise() { return false; }
    @Override public boolean shouldGenerateSurface() { return false; }
    @Override public boolean shouldGenerateCaves() { return false; }
    @Override public boolean shouldGenerateDecorations() { return false; }
    @Override public boolean shouldGenerateMobs() { return false; }
    @Override public boolean shouldGenerateStructures() { return false; }

    @Override
    public BiomeProvider getDefaultBiomeProvider(WorldInfo worldInfo) {
        return new BiomeProvider() {
            @Override
            public Biome getBiome(WorldInfo info, int x, int y, int z) {
                return Biome.PLAINS; // Plains: hier kann es regnen
            }

            @Override
            public List<Biome> getBiomes(WorldInfo info) {
                return List.of(Biome.PLAINS);
            }
        };
    }

    @Override
    public org.bukkit.Location getFixedSpawnLocation(World world, Random random) {
        return new org.bukkit.Location(world, 0.5, CityLayout.GROUND, 0.5);
    }
}
