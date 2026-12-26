package com.zombies.enemy;

import com.zombies.model.Difficulty;
import com.zombies.model.EnemyType;
import com.zombies.model.WeaponId;
import com.zombies.wave.DifficultyScaler;
import org.bukkit.entity.EntityType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Complete catalog of all 18 Dead End enemy archetypes (11 regular/special + 4 splits + 3 bosses),
 * Normal Zombie T1-T9 tier resolution, stat scaling, and per-weapon hit/crit gold values.
 */
public final class EnemyRegistry {

    public static final double FOLLOW_RANGE = 96.0;
    public static final double ENDER_ENRAGE_SPEED_MULTIPLIER = 1.40;
    public static final int INSTA_KILL_GOLD = 50;

    private final Map<EnemyType, EnemyStats> statsByType;

    public EnemyRegistry() {
        Map<EnemyType, EnemyStats> map = new EnumMap<EnemyType, EnemyStats>(EnemyType.class);

        // 11 Regular / Special Archetypes
        put(map, new EnemyStats(
                EnemyType.NORMAL_ZOMBIE, EntityType.ZOMBIE, false, 0,
                20.0, 4.0, 0.23, 0.0, false, false, false, true));

        put(map, new EnemyStats(
                EnemyType.PIG_ZOMBIE, EntityType.PIG_ZOMBIE, false, 0,
                28.0, 6.0, 0.26, 0.0, false, false, true, true));

        put(map, new EnemyStats(
                EnemyType.ZOMBIE_WOLF, EntityType.WOLF, true, 0,
                16.0, 3.5, 0.33, 0.0, false, false, false, true));

        put(map, new EnemyStats(
                EnemyType.LIL_BOMBIE, EntityType.ZOMBIE, true, 0,
                12.0, 4.0, 0.31, 0.0, false, false, false, true));

        put(map, new EnemyStats(
                EnemyType.EMPOWERED_ZOMBIE, EntityType.ZOMBIE, false, 0,
                36.0, 8.0, 0.27, 0.0, false, false, false, true));

        put(map, new EnemyStats(
                EnemyType.FIRE_ZOMBIE, EntityType.ZOMBIE, false, 0,
                32.0, 6.5, 0.24, 0.0, false, false, true, true));

        put(map, new EnemyStats(
                EnemyType.MAGMA_ZOMBIE, EntityType.ZOMBIE, false, 0,
                34.0, 7.0, 0.24, 0.0, false, false, true, true));

        put(map, new EnemyStats(
                EnemyType.BLAZE, EntityType.BLAZE, false, 0,
                40.0, 6.0, 0.23, 0.0, false, false, true, true));

        put(map, new EnemyStats(
                EnemyType.SKELEFISH, EntityType.SKELETON, false, 0,
                28.0, 5.0, 0.25, 0.0, false, false, false, true));

        put(map, new EnemyStats(
                EnemyType.GUARDIAN_ZOMBIE, EntityType.ZOMBIE, false, 0,
                48.0, 8.0, 0.25, 0.0, false, false, false, true));

        put(map, new EnemyStats(
                EnemyType.ENDER_ZOMBIE, EntityType.ZOMBIE, false, 0,
                52.0, 9.0, 0.26, 1.0, false, true, false, true));

        // 4 Split-Spawn Archetypes
        put(map, new EnemyStats(
                EnemyType.MAGMA_CUBE_SPLIT, EntityType.MAGMA_CUBE, false, 2,
                5.0, 3.0, 0.25, 0.0, false, false, true, false));

        put(map, new EnemyStats(
                EnemyType.SILVERFISH_SPLIT, EntityType.SILVERFISH, false, 0,
                8.0, 3.0, 0.28, 0.0, false, false, false, false));

        put(map, new EnemyStats(
                EnemyType.GUARDIAN_SPLIT, EntityType.GUARDIAN, false, 0,
                16.0, 6.0, 0.25, 0.0, false, false, false, false));

        put(map, new EnemyStats(
                EnemyType.ENDERMITE_SPLIT, EntityType.ENDERMITE, false, 0,
                10.0, 4.0, 0.28, 0.0, false, false, false, false));

        // 3 Boss Archetypes (Knockback & Insta-Kill immune)
        put(map, new EnemyStats(
                EnemyType.BOMBIE_BOSS, EntityType.ZOMBIE, false, 0,
                240.0, 10.0, 0.25, 1.0, true, true, false, true));

        put(map, new EnemyStats(
                EnemyType.INFERNO_BOSS, EntityType.ZOMBIE, false, 0,
                330.0, 11.0, 0.26, 1.0, true, true, true, true));

        put(map, new EnemyStats(
                EnemyType.BROODMOTHER_BOSS, EntityType.ZOMBIE, false, 0,
                550.0, 12.0, 0.26, 1.0, true, true, false, true));

        this.statsByType = Collections.unmodifiableMap(map);
    }

    private static void put(Map<EnemyType, EnemyStats> map, EnemyStats stats) {
        map.put(stats.getType(), stats);
    }

    public EnemyStats getStats(EnemyType type) {
        EnemyStats stats = statsByType.get(type);
        if (stats == null) {
            throw new IllegalArgumentException("Unregistered EnemyType: " + type);
        }
        return stats;
    }

    public Map<EnemyType, EnemyStats> getAllStats() {
        return statsByType;
    }

    /**
     * Exact replay Normal Zombie armor/weapon tier (T1-T9) by round from docs/replay/gameplay_log.md.
     */
    public static int getNormalZombieTier(int round) {
        if (round <= 1) return 1;
        if (round <= 3) return 2;
        if (round <= 5) return 3;
        if (round <= 7) return 4;
        if (round == 8) return 5;
        if (round <= 10) return 6;
        if (round <= 12) return 7;
        if (round <= 15) return 8;
        return 9;
    }

    public double resolveMaxHealth(EnemyType type, int round, Difficulty difficulty) {
        EnemyStats stats = getStats(type);
        if (type.isBoss()) {
            return DifficultyScaler.getBossHealth(type, difficulty);
        }
        if (type == EnemyType.MAGMA_CUBE_SPLIT) {
            // Magma Cube splits are always 5 HP (< 6 HP per wiki/spec)
            return stats.getBaseHealth();
        }
        double base = stats.getBaseHealth();
        if (type == EnemyType.NORMAL_ZOMBIE) {
            int tier = getNormalZombieTier(round);
            // Smooth HP progression across T1..T9: 20 -> 36
            base = 20.0 + (tier - 1) * 2.0;
        }
        return Math.round(base * DifficultyScaler.getHealthMultiplier(difficulty) * 10.0) / 10.0;
    }

    public double resolveAttackDamage(EnemyType type, int round, Difficulty difficulty) {
        EnemyStats stats = getStats(type);
        double base = stats.getBaseDamage();
        if (type == EnemyType.NORMAL_ZOMBIE) {
            int tier = getNormalZombieTier(round);
            base = 4.0 + (tier - 1) * 0.4;
        }
        return base * DifficultyScaler.getDamageMultiplier(difficulty);
    }

    public double resolveMovementSpeed(EnemyType type, Difficulty difficulty) {
        EnemyStats stats = getStats(type);
        return stats.getBaseSpeed() * DifficultyScaler.getSpeedMultiplier(difficulty);
    }

    public double resolveKnockbackResistance(EnemyType type, Difficulty difficulty) {
        EnemyStats stats = getStats(type);
        if (stats.getKnockbackResistance() >= 1.0) {
            return 1.0;
        }
        if (difficulty == Difficulty.RIP) {
            return 0.35;
        }
        return stats.getKnockbackResistance();
    }

    public boolean isFireImmune(EnemyType type) {
        return type != null && getStats(type).isFireImmune();
    }

    /**
     * Exact weapon hit / critical-hit base gold table from docs/wiki/weapons-and-perks.md.
     */
    public static int getHitGold(WeaponId weapon, boolean headshot) {
        if (weapon == null) {
            return headshot ? 15 : 10;
        }
        switch (weapon) {
            case KNIFE:
            case THE_PUNCHER:
                return 10;
            case PISTOL:
            case GOLD_DIGGER:
                return headshot ? 15 : 10;
            case SHOTGUN:
                return headshot ? 12 : 8;
            case RIFLE:
                return headshot ? 10 : 7;
            case SNIPER:
                return headshot ? 45 : 30;
            case ROCKET_LAUNCHER:
            case ELDER_GUN:
            case BLOW_DART:
                return headshot ? 30 : 20;
            case ZOMBIE_ZAPPER:
                return headshot ? 20 : 15;
            case FLAMETHROWER:
                return headshot ? 6 : 4;
            case ZOMBIE_SOAKER:
                return headshot ? 10 : 5;
            default:
                return headshot ? 15 : 10;
        }
    }
}
