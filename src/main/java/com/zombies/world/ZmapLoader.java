package com.zombies.world;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Binary reader for the gzipped big-endian Dead End .zmap.gz snapshot format.
 */
public final class ZmapLoader {

    public static final String DEFAULT_RESOURCE = "maps/dead_end_world.zmap.gz";
    public static final String EXPECTED_MAGIC = "ZMAP";
    public static final int SUPPORTED_VERSION = 1;

    private ZmapLoader() {
    }

    public static ZmapData loadFromResource() throws IOException {
        return loadFromResource(DEFAULT_RESOURCE);
    }

    public static ZmapData loadFromResource(String resourcePath) throws IOException {
        InputStream stream = ZmapLoader.class.getClassLoader().getResourceAsStream(resourcePath);
        if (stream == null) {
            throw new IOException("Map resource not found on classpath: " + resourcePath);
        }
        try {
            return load(stream);
        } finally {
            stream.close();
        }
    }

    public static ZmapData load(InputStream gzipStream) throws IOException {
        if (gzipStream == null) {
            throw new IOException("Input stream cannot be null");
        }
        DataInputStream dis = new DataInputStream(new BufferedInputStream(new GZIPInputStream(gzipStream)));
        try {
            byte[] magicBytes = new byte[4];
            dis.readFully(magicBytes);
            String magic = new String(magicBytes, StandardCharsets.US_ASCII);
            if (!EXPECTED_MAGIC.equals(magic)) {
                throw new IOException("Invalid ZMAP magic header: " + magic);
            }

            int version = dis.readUnsignedShort();
            if (version != SUPPORTED_VERSION) {
                throw new IOException("Unsupported ZMAP version: " + version);
            }

            int chunkCount = dis.readInt();
            if (chunkCount < 0 || chunkCount > 10000) {
                throw new IOException("Invalid ZMAP chunk count: " + chunkCount);
            }

            Map<Long, ChunkSnapshot> chunks = new LinkedHashMap<Long, ChunkSnapshot>(chunkCount * 2);
            for (int c = 0; c < chunkCount; c++) {
                int cx = dis.readInt();
                int cz = dis.readInt();
                int sectionMask = dis.readUnsignedShort();

                byte[] biomes = new byte[256];
                dis.readFully(biomes);

                short[][] sections = new short[ChunkSnapshot.SECTION_COUNT][];
                for (int s = 0; s < ChunkSnapshot.SECTION_COUNT; s++) {
                    if (((sectionMask >> s) & 1) != 0) {
                        short[] states = new short[ChunkSnapshot.BLOCKS_PER_SECTION];
                        for (int i = 0; i < ChunkSnapshot.BLOCKS_PER_SECTION; i++) {
                            states[i] = (short) dis.readUnsignedShort();
                        }
                        sections[s] = states;
                    }
                }

                ChunkSnapshot snapshot = new ChunkSnapshot(cx, cz, sectionMask, biomes, sections);
                chunks.put(ChunkSnapshot.chunkKey(cx, cz), snapshot);
            }

            return new ZmapData(magic, version, chunks);
        } finally {
            dis.close();
        }
    }
}
