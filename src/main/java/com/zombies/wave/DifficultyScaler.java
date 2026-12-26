package com.zombies.wave;

import com.zombies.model.Difficulty;
import com.zombies.model.EnemyType;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Applies Normal, Hard, and RIP difficulty scaling to Dead End rounds and enemy stats.
 *
 * - Normal: exact replay R1-29 + R30, boss rounds [10, 20, 30], 1.0x HP/count.
 * - Hard: exact Match 2 replay R1-14 additions, +30% non-boss counts on R15-30, +25% non-boss HP,
 *         Diamond Sword R13+ for Empowered/Magma, boss rounds [10, 15, 20, 25, 30], 2x Broodmother R30.
 * - RIP:  +50% non-boss counts, +50% non-boss HP, Diamond Sword R13+, boss rounds [5, 10, 15, 20, 25, 30],
 *         3x Broodmother R30.
 */
public final class DifficultyScaler {

    public static final double HARD_COUNT_MULTIPLIER = 1.30;
    public static final double RIP_COUNT_MULTIPLIER = 1.50;

    public static final double HARD_HP_MULTIPLIER = 1.25;
    public static final double RIP_HP_MULTIPLIER = 1.50;

    public static final double HARD_DAMAGE_MULTIPLIER = 1.20;
    public static final double RIP_DAMAGE_MULTIPLIER = 1.40;

    public static final double HARD_SPEED_MULTIPLIER = 1.08;
    public static final double RIP_SPEED_MULTIPLIER = 1.15;

    private final Map<Integer, Map<EnemyType, Integer>> hardReplayAdditions;

    public DifficultyScaler() {
        Map<Integer, Map<EnemyType, Integer>> hard = new LinkedHashMap<Integer, Map<EnemyType, Integer>>();
        // Exact Match 2 Hard additions from docs/replay/gameplay_log.md (Rounds 1-14)
        hard.put(1, mapOf(EnemyType.PIG_ZOMBIE, 1));
        hard.put(2, mapOf(EnemyType.NORMAL_ZOMBIE, 1, EnemyType.PIG_ZOMBIE, 2));
        hard.put(3, mapOf(EnemyType.NORMAL_ZOMBIE, 1, EnemyType.PIG_ZOMBIE, 3));
        hard.put(4, mapOf(EnemyType.ZOMBIE_WOLF, 2));
        hard.put(5, mapOf(EnemyType.LIL_BOMBIE, 3, EnemyType.PIG_ZOMBIE, 3));
        hard.put(6, mapOf(EnemyType.ZOMBIE_WOLF, 5, EnemyType.PIG_ZOMBIE, 3));
        hard.put(7, mapOf(EnemyType.EMPOWERED_ZOMBIE, 2, EnemyType.PIG_ZOMBIE, 3));
        hard.put(8, mapOf(EnemyType.EMPOWERED_ZOMBIE, 2));
        hard.put(9, mapOf(EnemyType.ZOMBIE_WOLF, 6));
        hard.put(10, mapOf(EnemyType.LIL_BOMBIE, 2, EnemyType.PIG_ZOMBIE, 2, EnemyType.ZOMBIE_WOLF, 1));
        hard.put(11, mapOf(EnemyType.NORMAL_ZOMBIE, 3, EnemyType.EMPOWERED_ZOMBIE, 5, EnemyType.FIRE_ZOMBIE, 2));
        hard.put(12, mapOf(EnemyType.NORMAL_ZOMBIE, 1, EnemyType.EMPOWERED_ZOMBIE, 3));
        hard.put(13, mapOf(EnemyType.PIG_ZOMBIE, 5, EnemyType.EMPOWERED_ZOMBIE, 4, EnemyType.NORMAL_ZOMBIE, 1));
        hard.put(14, mapOf(EnemyType.MAGMA_ZOMBIE, 7, EnemyType.FIRE_ZOMBIE, 4));
        this.hardReplayAdditions = Collections.unmodifiableMap(hard);
    }

    public RoundDefinition scaleRound(RoundDefinition normalRound, Difficulty difficulty) {
        if (normalRound == null) {
            throw new IllegalArgumentException("normalRound must not be null");
        }
        Difficulty effective = difficulty != null ? difficulty : Difficulty.NORMAL;
        if (effective == Difficulty.NORMAL) {
            return normalRound;
        }

        int round = normalRound.getRoundNumber();
        Map<EnemyType, Integer> scaled = new LinkedHashMap<EnemyType, Integer>();

        if (effective == Difficulty.HARD) {
            Map<EnemyType, Integer> additions = hardReplayAdditions.get(round);
            if (additions != null) {
                // Exact Match 2 R1-14 replay table
                for (Map.Entry<EnemyType, Integer> entry : normalRound.getTotalSpawns().entrySet()) {
                    scaled.put(entry.getKey(), entry.getValue());
                }
                for (Map.Entry<EnemyType, Integer> add : additions.entrySet()) {
                    addCount(scaled, add.getKey(), add.getValue());
                }
            } else {
                // R15-30 Hard: +30% non-boss counts
                for (Map.Entry<EnemyType, Integer> entry : normalRound.getTotalSpawns().entrySet()) {
                    EnemyType type = entry.getKey();
                    int baseCount = entry.getValue();
                    if (!type.isBoss()) {
                        scaled.put(type, scaleCount(baseCount, HARD_COUNT_MULTIPLIER));
                    }
                }
            }
            applyBossSchedule(scaled, round, Difficulty.HARD);
        } else {
            // RIP: +50% non-boss counts across R1-30
            for (Map.Entry<EnemyType, Integer> entry : normalRound.getTotalSpawns().entrySet()) {
                EnemyType type = entry.getKey();
                int baseCount = entry.getValue();
                if (!type.isBoss()) {
                    scaled.put(type, scaleCount(baseCount, RIP_COUNT_MULTIPLIER));
                }
            }
            applyBossSchedule(scaled, round, Difficulty.RIP);
        }

        return new RoundDefinition(round, normalRound.getWaveTimesSeconds(), scaled);
    }

    private static void applyBossSchedule(Map<EnemyType, Integer> spawns, int round, Difficulty difficulty) {
        if (!difficulty.isBossRound(round)) {
            return;
        }
        // Clear any inherited boss entry before injecting exact difficulty boss count
        spawns.remove(EnemyType.BOMBIE_BOSS);
        spawns.remove(EnemyType.INFERNO_BOSS);
        spawns.remove(EnemyType.BROODMOTHER_BOSS);

        if (round == 5) {
            spawns.put(EnemyType.BOMBIE_BOSS, 1);
        } else if (round == 10 || round == 15) {
            spawns.put(EnemyType.BOMBIE_BOSS, 1);
        } else if (round == 20 || round == 25) {
            spawns.put(EnemyType.INFERNO_BOSS, 1);
        } else if (round == 30) {
            int broodmotherCount = difficulty == Difficulty.RIP ? 3 : (difficulty == Difficulty.HARD ? 2 : 1);
            spawns.put(EnemyType.BROODMOTHER_BOSS, broodmotherCount);
        }
    }

    private static int scaleCount(int baseCount, double multiplier) {
        return Math.max(1, (int) Math.round(baseCount * multiplier));
    }

    public static double getHealthMultiplier(Difficulty difficulty) {
        if (difficulty == Difficulty.HARD) {
            return HARD_HP_MULTIPLIER;
        }
        if (difficulty == Difficulty.RIP) {
            return RIP_HP_MULTIPLIER;
        }
        return 1.0;
    }

    public static double getDamageMultiplier(Difficulty difficulty) {
        if (difficulty == Difficulty.HARD) {
            return HARD_DAMAGE_MULTIPLIER;
        }
        if (difficulty == Difficulty.RIP) {
            return RIP_DAMAGE_MULTIPLIER;
        }
        return 1.0;
    }

    public static double getSpeedMultiplier(Difficulty difficulty) {
        if (difficulty == Difficulty.HARD) {
            return HARD_SPEED_MULTIPLIER;
        }
        if (difficulty == Difficulty.RIP) {
            return RIP_SPEED_MULTIPLIER;
        }
        return 1.0;
    }

    public static double getBossHealth(EnemyType bossType, Difficulty difficulty) {
        Difficulty effective = difficulty != null ? difficulty : Difficulty.NORMAL;
        switch (bossType) {
            case BOMBIE_BOSS:
                if (effective == Difficulty.RIP) return 750.0;
                if (effective == Difficulty.HARD) return 550.0;
                return 240.0;
            case INFERNO_BOSS:
                if (effective == Difficulty.RIP) return 750.0;
                if (effective == Difficulty.HARD) return 550.0;
                return 330.0;
            case BROODMOTHER_BOSS:
                if (effective == Difficulty.RIP) return 750.0;
                return 550.0;
            default:
                return 20.0;
        }
    }

    public static boolean usesDiamondSwordUpgrade(Difficulty difficulty, int round) {
        return difficulty != null && difficulty != Difficulty.NORMAL && round >= 13;
    }

    private static void addCount(Map<EnemyType, Integer> target, EnemyType type, int amount) {
        Integer existing = target.get(type);
        target.put(type, (existing != null ? existing : 0) + amount);
    }

    private static Map<EnemyType, Integer> mapOf(Object... pairs) {
        Map<EnemyType, Integer> map = new LinkedHashMap<EnemyType, Integer>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((EnemyType) pairs[i], (Integer) pairs[i + 1]);
        }
        return Collections.unmodifiableMap(map);
    }
}
