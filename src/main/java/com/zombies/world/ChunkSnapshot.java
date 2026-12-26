package com.zombies.world;

import java.util.Arrays;

/**
 * Immutable 16x256x16 chunk column snapshot loaded from a .zmap.gz archive.
 */
public final class ChunkSnapshot {
    public static final int SECTION_COUNT = 16;
    public static final int BLOCKS_PER_SECTION = 4096;

    private final int chunkX;
    private final int chunkZ;
    private final int sectionMask;
    private final byte[] biomes;
    private final short[][] sections;

    public ChunkSnapshot(int chunkX, int chunkZ, int sectionMask, byte[] biomes, short[][] sections) {
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.sectionMask = sectionMask & 0xFFFF;
        this.biomes = biomes != null ? Arrays.copyOf(biomes, 256) : new byte[256];
        this.sections = new short[SECTION_COUNT][];
        if (sections != null) {
            for (int i = 0; i < Math.min(SECTION_COUNT, sections.length); i++) {
                if (sections[i] != null) {
                    this.sections[i] = Arrays.copyOf(sections[i], BLOCKS_PER_SECTION);
                }
            }
        }
    }

    public int getChunkX() {
        return chunkX;
    }

    public int getChunkZ() {
        return chunkZ;
    }

    public int getSectionMask() {
        return sectionMask;
    }

    public int getBiomeId(int localX, int localZ) {
        int idx = ((localZ & 15) << 4) | (localX & 15);
        return biomes[idx] & 0xFF;
    }

    public boolean hasSection(int sectionY) {
        return sectionY >= 0 && sectionY < SECTION_COUNT && sections[sectionY] != null;
    }

    public int getBlockState(int localX, int worldY, int localZ) {
        if (worldY < 0 || worldY >= 256) {
            return 0;
        }
        int secIdx = worldY >> 4;
        short[] section = sections[secIdx];
        if (section == null) {
            return 0;
        }
        int idx = ((worldY & 15) << 8) | ((localZ & 15) << 4) | (localX & 15);
        return section[idx] & 0xFFFF;
    }

    public int getBlockId(int localX, int worldY, int localZ) {
        return getBlockState(localX, worldY, localZ) >>> 4;
    }

    public byte getBlockData(int localX, int worldY, int localZ) {
        return (byte) (getBlockState(localX, worldY, localZ) & 0xF);
    }

    public int countNonAirBlocks() {
        int count = 0;
        for (int s = 0; s < SECTION_COUNT; s++) {
            short[] section = sections[s];
            if (section == null) {
                continue;
            }
            for (int i = 0; i < BLOCKS_PER_SECTION; i++) {
                if ((section[i] & 0xFFFF) != 0) {
                    count++;
                }
            }
        }
        return count;
    }

    public static long chunkKey(int chunkX, int chunkZ) {
        return (((long) chunkX) << 32) | (chunkZ & 0xFFFFFFFFL);
    }
}
