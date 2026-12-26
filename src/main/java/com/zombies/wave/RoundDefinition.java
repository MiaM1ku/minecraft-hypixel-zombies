package com.zombies.wave;

import com.zombies.model.EnemyType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable definition of a Dead End round (1..30), including exact wave spawn times
 * and parent mob composition split across waves.
 */
public final class RoundDefinition {
    private final int roundNumber;
    private final int[] waveTimesSeconds;
    private final Map<EnemyType, Integer> totalSpawns;
    private final List<WaveDefinition> waves;
    private final int totalCount;

    public RoundDefinition(int roundNumber, int[] waveTimesSeconds, Map<EnemyType, Integer> totalSpawns) {
        if (roundNumber < 1 || roundNumber > 30) {
            throw new IllegalArgumentException("roundNumber must be in 1..30: " + roundNumber);
        }
        Objects.requireNonNull(waveTimesSeconds, "waveTimesSeconds");
        if (waveTimesSeconds.length == 0) {
            throw new IllegalArgumentException("waveTimesSeconds must not be empty");
        }
        Objects.requireNonNull(totalSpawns, "totalSpawns");

        this.roundNumber = roundNumber;
        this.waveTimesSeconds = Arrays.copyOf(waveTimesSeconds, waveTimesSeconds.length);

        Map<EnemyType, Integer> cleanTotals = new LinkedHashMap<EnemyType, Integer>();
        int sum = 0;
        for (Map.Entry<EnemyType, Integer> entry : totalSpawns.entrySet()) {
            EnemyType type = Objects.requireNonNull(entry.getKey(), "enemyType");
            int count = entry.getValue() != null ? entry.getValue() : 0;
            if (count > 0) {
                cleanTotals.put(type, count);
                sum += count;
            }
        }
        this.totalSpawns = Collections.unmodifiableMap(cleanTotals);
        this.totalCount = sum;
        this.waves = Collections.unmodifiableList(distributeAcrossWaves(this.waveTimesSeconds, cleanTotals));
    }

    private static List<WaveDefinition> distributeAcrossWaves(
            int[] waveTimes, Map<EnemyType, Integer> totals) {
        int waveCount = waveTimes.length;
        List<Map<EnemyType, Integer>> perWave = new ArrayList<Map<EnemyType, Integer>>(waveCount);
        for (int i = 0; i < waveCount; i++) {
            perWave.add(new LinkedHashMap<EnemyType, Integer>());
        }

        for (Map.Entry<EnemyType, Integer> entry : totals.entrySet()) {
            EnemyType type = entry.getKey();
            int count = entry.getValue();
            if (count <= 0) {
                continue;
            }
            if (type.isBoss()) {
                // Bosses spawn in the final wave of the round.
                addCount(perWave.get(waveCount - 1), type, count);
            } else {
                int base = count / waveCount;
                int remainder = count % waveCount;
                for (int w = 0; w < waveCount; w++) {
                    int qty = base + (w < remainder ? 1 : 0);
                    if (qty > 0) {
                        addCount(perWave.get(w), type, qty);
                    }
                }
            }
        }

        List<WaveDefinition> result = new ArrayList<WaveDefinition>(waveCount);
        for (int w = 0; w < waveCount; w++) {
            result.add(new WaveDefinition(w + 1, waveTimes[w], perWave.get(w)));
        }
        return result;
    }

    private static void addCount(Map<EnemyType, Integer> map, EnemyType type, int amount) {
        Integer existing = map.get(type);
        map.put(type, (existing != null ? existing : 0) + amount);
    }

    public int getRoundNumber() {
        return roundNumber;
    }

    public int[] getWaveTimesSeconds() {
        return Arrays.copyOf(waveTimesSeconds, waveTimesSeconds.length);
    }

    public Map<EnemyType, Integer> getTotalSpawns() {
        return totalSpawns;
    }

    public int getCountFor(EnemyType type) {
        Integer value = totalSpawns.get(type);
        return value != null ? value : 0;
    }

    public List<WaveDefinition> getWaves() {
        return waves;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public boolean hasBoss() {
        for (EnemyType type : totalSpawns.keySet()) {
            if (type.isBoss()) {
                return true;
            }
        }
        return false;
    }
}
