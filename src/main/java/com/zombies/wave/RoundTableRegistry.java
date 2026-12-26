package com.zombies.wave;

import com.zombies.model.EnemyType;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Authoritative Normal-difficulty Dead End Round 1-30 table.
 *
 * Wave spawn times match docs/wiki/rounds-and-mobs.md (NoMoreZombies wave_times.json).
 * Round 1-29 parent mob counts match Replay Match 1 in docs/replay/gameplay_log.md.
 * Round 30 matches docs/architecture.md (70 Normal T9 + 15 Guardian + 15 Ender + 1 Broodmother).
 */
public final class RoundTableRegistry {

    public static final int MIN_ROUND = 1;
    public static final int MAX_ROUND = 30;

    private final Map<Integer, RoundDefinition> normalRounds;

    public RoundTableRegistry() {
        Map<Integer, RoundDefinition> map = new LinkedHashMap<Integer, RoundDefinition>();

        register(map, 1, new int[]{10, 20}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 8));

        register(map, 2, new int[]{10, 20}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 9)
                .add(EnemyType.PIG_ZOMBIE, 1));

        register(map, 3, new int[]{10, 20, 35}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 9)
                .add(EnemyType.PIG_ZOMBIE, 3));

        register(map, 4, new int[]{10, 20, 35}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 10)
                .add(EnemyType.ZOMBIE_WOLF, 4));

        register(map, 5, new int[]{10, 22, 37}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 9)
                .add(EnemyType.LIL_BOMBIE, 7)
                .add(EnemyType.ZOMBIE_WOLF, 2));

        register(map, 6, new int[]{10, 22, 44}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 9)
                .add(EnemyType.ZOMBIE_WOLF, 5)
                .add(EnemyType.PIG_ZOMBIE, 4));

        register(map, 7, new int[]{10, 25, 47}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 7)
                .add(EnemyType.EMPOWERED_ZOMBIE, 6)
                .add(EnemyType.PIG_ZOMBIE, 3));

        register(map, 8, new int[]{10, 25, 50}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 9)
                .add(EnemyType.ZOMBIE_WOLF, 6)
                .add(EnemyType.EMPOWERED_ZOMBIE, 5));

        register(map, 9, new int[]{10, 22, 38}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 8)
                .add(EnemyType.ZOMBIE_WOLF, 18));

        register(map, 10, new int[]{10, 24, 45}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 15)
                .add(EnemyType.LIL_BOMBIE, 5)
                .add(EnemyType.ZOMBIE_WOLF, 4)
                .add(EnemyType.PIG_ZOMBIE, 3)
                .add(EnemyType.BOMBIE_BOSS, 1));

        register(map, 11, new int[]{10, 25, 48}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 13)
                .add(EnemyType.FIRE_ZOMBIE, 8)
                .add(EnemyType.EMPOWERED_ZOMBIE, 5));

        register(map, 12, new int[]{10, 25, 50}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 12)
                .add(EnemyType.MAGMA_ZOMBIE, 11)
                .add(EnemyType.EMPOWERED_ZOMBIE, 7));

        register(map, 13, new int[]{10, 25, 50}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 14)
                .add(EnemyType.PIG_ZOMBIE, 10)
                .add(EnemyType.EMPOWERED_ZOMBIE, 8));

        register(map, 14, new int[]{10, 25, 45}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 14)
                .add(EnemyType.MAGMA_ZOMBIE, 11)
                .add(EnemyType.FIRE_ZOMBIE, 10));

        register(map, 15, new int[]{10, 25, 46}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 12)
                .add(EnemyType.FIRE_ZOMBIE, 12)
                .add(EnemyType.LIL_BOMBIE, 10)
                .add(EnemyType.BLAZE, 4));

        register(map, 16, new int[]{10, 24, 47}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 13)
                .add(EnemyType.PIG_ZOMBIE, 8)
                .add(EnemyType.MAGMA_ZOMBIE, 8)
                .add(EnemyType.FIRE_ZOMBIE, 4)
                .add(EnemyType.EMPOWERED_ZOMBIE, 4));

        register(map, 17, new int[]{10, 24, 47}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 13)
                .add(EnemyType.FIRE_ZOMBIE, 12)
                .add(EnemyType.EMPOWERED_ZOMBIE, 9)
                .add(EnemyType.ZOMBIE_WOLF, 7));

        register(map, 18, new int[]{10, 24, 47}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 9)
                .add(EnemyType.MAGMA_ZOMBIE, 24)
                .add(EnemyType.BLAZE, 4));

        register(map, 19, new int[]{10, 24, 47}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 15)
                .add(EnemyType.PIG_ZOMBIE, 9)
                .add(EnemyType.FIRE_ZOMBIE, 9)
                .add(EnemyType.MAGMA_ZOMBIE, 9));

        register(map, 20, new int[]{10, 24, 49}, spawns()
                .add(EnemyType.FIRE_ZOMBIE, 33)
                .add(EnemyType.MAGMA_ZOMBIE, 16)
                .add(EnemyType.INFERNO_BOSS, 1));

        register(map, 21, new int[]{10, 23, 44}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 16)
                .add(EnemyType.SKELEFISH, 23)
                .add(EnemyType.ZOMBIE_WOLF, 22));

        register(map, 22, new int[]{10, 23, 45}, spawns()
                .add(EnemyType.GUARDIAN_ZOMBIE, 65));

        register(map, 23, new int[]{10, 23, 42}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 21)
                .add(EnemyType.ENDER_ZOMBIE, 34));

        register(map, 24, new int[]{10, 23, 43}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 21)
                .add(EnemyType.ENDER_ZOMBIE, 26)
                .add(EnemyType.SKELEFISH, 21));

        register(map, 25, new int[]{10, 23, 43}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 21)
                .add(EnemyType.GUARDIAN_ZOMBIE, 33)
                .add(EnemyType.LIL_BOMBIE, 15));

        register(map, 26, new int[]{10, 23, 36}, spawns()
                .add(EnemyType.ZOMBIE_WOLF, 78));

        register(map, 27, new int[]{10, 24, 44}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 21)
                .add(EnemyType.ENDER_ZOMBIE, 28)
                .add(EnemyType.GUARDIAN_ZOMBIE, 27));

        register(map, 28, new int[]{10, 24, 42}, spawns()
                .add(EnemyType.ENDER_ZOMBIE, 34)
                .add(EnemyType.GUARDIAN_ZOMBIE, 27)
                .add(EnemyType.SKELEFISH, 25));

        register(map, 29, new int[]{10, 24, 42}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 24)
                .add(EnemyType.GUARDIAN_ZOMBIE, 33)
                .add(EnemyType.ZOMBIE_WOLF, 37));

        register(map, 30, new int[]{10, 24, 45}, spawns()
                .add(EnemyType.NORMAL_ZOMBIE, 70)
                .add(EnemyType.GUARDIAN_ZOMBIE, 15)
                .add(EnemyType.ENDER_ZOMBIE, 15)
                .add(EnemyType.BROODMOTHER_BOSS, 1));

        this.normalRounds = Collections.unmodifiableMap(map);
    }

    public RoundDefinition getNormalRound(int round) {
        int clamped = Math.max(MIN_ROUND, Math.min(MAX_ROUND, round));
        return normalRounds.get(clamped);
    }

    public Map<Integer, RoundDefinition> getAllNormalRounds() {
        return normalRounds;
    }

    private static void register(
            Map<Integer, RoundDefinition> map, int round, int[] waveTimes, SpawnBuilder builder) {
        map.put(round, new RoundDefinition(round, waveTimes, builder.build()));
    }

    private static SpawnBuilder spawns() {
        return new SpawnBuilder();
    }

    private static final class SpawnBuilder {
        private final Map<EnemyType, Integer> map = new LinkedHashMap<EnemyType, Integer>();

        SpawnBuilder add(EnemyType type, int count) {
            map.put(type, count);
            return this;
        }

        Map<EnemyType, Integer> build() {
            return map;
        }
    }
}
