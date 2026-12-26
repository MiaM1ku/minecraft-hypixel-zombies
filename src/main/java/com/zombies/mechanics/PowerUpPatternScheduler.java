package com.zombies.mechanics;

import com.zombies.model.Difficulty;
import com.zombies.model.PowerUpType;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/**
 * Deterministic Dead End power-up round scheduler (Pattern A vs Pattern B independently selected
 * for Insta-Kill and Max Ammo, plus non-boss random Double Gold drops).
 */
public class PowerUpPatternScheduler {

    public static final Set<Integer> INSTA_KILL_PATTERN_A = Collections.unmodifiableSet(
            new HashSet<Integer>(Arrays.asList(2, 5, 8, 11, 14, 17, 23)));
    public static final Set<Integer> INSTA_KILL_PATTERN_B = Collections.unmodifiableSet(
            new HashSet<Integer>(Arrays.asList(3, 6, 9, 12, 18, 21, 24)));

    public static final Set<Integer> MAX_AMMO_PATTERN_A = Collections.unmodifiableSet(
            new HashSet<Integer>(Arrays.asList(2, 8, 12, 16, 21, 26)));
    public static final Set<Integer> MAX_AMMO_PATTERN_B = Collections.unmodifiableSet(
            new HashSet<Integer>(Arrays.asList(3, 6, 9, 13, 17, 22, 27)));

    private boolean instaKillPatternA;
    private boolean maxAmmoPatternA;

    public PowerUpPatternScheduler() {
        selectPatterns(new Random());
    }

    public PowerUpPatternScheduler(boolean instaKillPatternA, boolean maxAmmoPatternA) {
        this.instaKillPatternA = instaKillPatternA;
        this.maxAmmoPatternA = maxAmmoPatternA;
    }

    public void selectPatterns(Random random) {
        Random rng = random != null ? random : new Random();
        this.instaKillPatternA = rng.nextBoolean();
        this.maxAmmoPatternA = rng.nextBoolean();
    }

    public void setPatterns(boolean instaKillPatternA, boolean maxAmmoPatternA) {
        this.instaKillPatternA = instaKillPatternA;
        this.maxAmmoPatternA = maxAmmoPatternA;
    }

    public boolean isInstaKillPatternA() {
        return instaKillPatternA;
    }

    public boolean isMaxAmmoPatternA() {
        return maxAmmoPatternA;
    }

    public boolean isScheduledOnRound(PowerUpType type, int round, Difficulty difficulty) {
        if (type == null || round <= 0) {
            return false;
        }
        if (difficulty != null && difficulty.isBossRound(round)) {
            return false;
        }
        if (type == PowerUpType.INSTA_KILL) {
            return instaKillPatternA
                    ? INSTA_KILL_PATTERN_A.contains(round)
                    : INSTA_KILL_PATTERN_B.contains(round);
        }
        if (type == PowerUpType.MAX_AMMO) {
            return maxAmmoPatternA
                    ? MAX_AMMO_PATTERN_A.contains(round)
                    : MAX_AMMO_PATTERN_B.contains(round);
        }
        return false;
    }
}
