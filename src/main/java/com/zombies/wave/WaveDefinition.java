package com.zombies.wave;

import com.zombies.model.EnemyType;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable definition of a single timed wave inside a round.
 */
public final class WaveDefinition {
    private final int waveIndex;
    private final int spawnTimeSeconds;
    private final Map<EnemyType, Integer> spawns;
    private final int totalCount;

    public WaveDefinition(int waveIndex, int spawnTimeSeconds, Map<EnemyType, Integer> spawns) {
        if (waveIndex < 1) {
            throw new IllegalArgumentException("waveIndex must be >= 1");
        }
        if (spawnTimeSeconds < 0) {
            throw new IllegalArgumentException("spawnTimeSeconds must be >= 0");
        }
        Objects.requireNonNull(spawns, "spawns");
        Map<EnemyType, Integer> copy = new LinkedHashMap<EnemyType, Integer>();
        int sum = 0;
        for (Map.Entry<EnemyType, Integer> entry : spawns.entrySet()) {
            EnemyType type = Objects.requireNonNull(entry.getKey(), "enemyType");
            int count = entry.getValue() != null ? entry.getValue() : 0;
            if (count > 0) {
                copy.put(type, count);
                sum += count;
            }
        }
        this.waveIndex = waveIndex;
        this.spawnTimeSeconds = spawnTimeSeconds;
        this.spawns = Collections.unmodifiableMap(copy);
        this.totalCount = sum;
    }

    public int getWaveIndex() {
        return waveIndex;
    }

    public int getSpawnTimeSeconds() {
        return spawnTimeSeconds;
    }

    public int getSpawnTimeTicks() {
        return spawnTimeSeconds * 20;
    }

    public Map<EnemyType, Integer> getSpawns() {
        return spawns;
    }

    public int getTotalCount() {
        return totalCount;
    }
}
