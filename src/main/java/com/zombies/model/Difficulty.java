package com.zombies.model;

import java.util.Arrays;

/**
 * Match difficulty modes for Dead End.
 */
public enum Difficulty {
    NORMAL("Normal", "\u00a7aNormal", new int[]{10, 20, 30}),
    HARD("Hard", "\u00a7cHard", new int[]{10, 15, 20, 25, 30}),
    RIP("RIP", "\u00a74RIP", new int[]{5, 10, 15, 20, 25, 30});

    private final String displayName;
    private final String coloredName;
    private final int[] bossRounds;

    Difficulty(String displayName, String coloredName, int[] bossRounds) {
        this.displayName = displayName;
        this.coloredName = coloredName;
        this.bossRounds = bossRounds;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getColoredName() {
        return coloredName;
    }

    public int[] getBossRounds() {
        return Arrays.copyOf(bossRounds, bossRounds.length);
    }

    public boolean isBossRound(int round) {
        for (int bossRound : bossRounds) {
            if (bossRound == round) {
                return true;
            }
        }
        return false;
    }

    public static Difficulty fromString(String value) {
        if (value == null) {
            return NORMAL;
        }
        String normalized = value.trim().toUpperCase();
        for (Difficulty difficulty : values()) {
            if (difficulty.name().equals(normalized)
                    || difficulty.displayName.equalsIgnoreCase(normalized)) {
                return difficulty;
            }
        }
        return null;
    }
}
