package com.zombies.world;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.generator.ChunkGenerator;

import java.util.Objects;
import java.util.Random;

/**
 * Pure Spigot 1.8.8 ChunkGenerator that populates the 52 Dead End chunks from ZmapData
 * and leaves all surrounding chunks as empty void.
 */
public class DeadEndChunkGenerator extends ChunkGenerator {

    private final ZmapData zmapData;

    public DeadEndChunkGenerator(ZmapData zmapData) {
        this.zmapData = Objects.requireNonNull(zmapData, "zmapData");
    }

    @Override
    @SuppressWarnings("deprecation")
    public ChunkData generateChunkData(World world, Random random, int chunkX, int chunkZ, BiomeGrid biomeGrid) {
        ChunkData chunkData = createChunkData(world);
        ChunkSnapshot snapshot = zmapData.getChunk(chunkX, chunkZ);

        if (snapshot == null) {
            if (biomeGrid != null) {
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        biomeGrid.setBiome(x, z, Biome.PLAINS);
                    }
                }
            }
            return chunkData;
        }

        if (biomeGrid != null) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    biomeGrid.setBiome(x, z, biomeFromId(snapshot.getBiomeId(x, z)));
                }
            }
        }

        for (int s = 0; s < ChunkSnapshot.SECTION_COUNT; s++) {
            if (!snapshot.hasSection(s)) {
                continue;
            }
            int baseY = s << 4;
            for (int ly = 0; ly < 16; ly++) {
                int y = baseY | ly;
                for (int lz = 0; lz < 16; lz++) {
                    for (int lx = 0; lx < 16; lx++) {
                        int state = snapshot.getBlockState(lx, y, lz);
                        if (state != 0) {
                            chunkData.setBlock(lx, y, lz, state >>> 4, (byte) (state & 0xF));
                        }
                    }
                }
            }
        }

        return chunkData;
    }

    @Override
    public boolean canSpawn(World world, int x, int z) {
        return true;
    }

    @Override
    public Location getFixedSpawnLocation(World world, Random random) {
        return new Location(world, 13.5, 68.0, 19.5, -45.0f, 0.0f);
    }

    static Biome biomeFromId(int biomeId) {
        switch (biomeId) {
            case 0:
                return Biome.OCEAN;
            case 1:
                return Biome.PLAINS;
            case 2:
                return Biome.DESERT;
            case 3:
                return Biome.EXTREME_HILLS;
            case 4:
                return Biome.FOREST;
            case 5:
                return Biome.TAIGA;
            case 6:
                return Biome.SWAMPLAND;
            case 7:
                return Biome.RIVER;
            case 8:
                return Biome.HELL;
            case 9:
                return Biome.SKY;
            case 12:
                return Biome.ICE_PLAINS;
            case 21:
                return Biome.JUNGLE;
            case 27:
                return Biome.BIRCH_FOREST;
            case 29:
                return Biome.ROOFED_FOREST;
            case 35:
                return Biome.SAVANNA;
            case 37:
                return Biome.MESA;
            default:
                return Biome.PLAINS;
        }
    }
}
