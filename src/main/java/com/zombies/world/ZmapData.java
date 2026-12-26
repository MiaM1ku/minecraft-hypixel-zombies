package com.zombies.world;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * In-memory representation of a decoded .zmap.gz terrain archive.
 */
public final class ZmapData {
    private final String magic;
    private final int version;
    private final Map<Long, ChunkSnapshot> chunks;

    public ZmapData(String magic, int version, Map<Long, ChunkSnapshot> chunks) {
        this.magic = magic;
        this.version = version;
        this.chunks = Collections.unmodifiableMap(new LinkedHashMap<Long, ChunkSnapshot>(chunks));
    }

    public String getMagic() {
        return magic;
    }

    public int getVersion() {
        return version;
    }

    public int getChunkCount() {
        return chunks.size();
    }

    public Map<Long, ChunkSnapshot> getChunkMap() {
        return chunks;
    }

    public Collection<ChunkSnapshot> getChunks() {
        return chunks.values();
    }

    public ChunkSnapshot getChunk(int chunkX, int chunkZ) {
        return chunks.get(ChunkSnapshot.chunkKey(chunkX, chunkZ));
    }

    public int getBlockStateAt(int worldX, int worldY, int worldZ) {
        ChunkSnapshot chunk = getChunk(worldX >> 4, worldZ >> 4);
        if (chunk == null) {
            return 0;
        }
        return chunk.getBlockState(worldX & 15, worldY, worldZ & 15);
    }

    public int getBlockIdAt(int worldX, int worldY, int worldZ) {
        return getBlockStateAt(worldX, worldY, worldZ) >>> 4;
    }

    public byte getBlockDataAt(int worldX, int worldY, int worldZ) {
        return (byte) (getBlockStateAt(worldX, worldY, worldZ) & 0xF);
    }

    public int getTotalNonAirBlocks() {
        int total = 0;
        for (ChunkSnapshot chunk : chunks.values()) {
            total += chunk.countNonAirBlocks();
        }
        return total;
    }
}
