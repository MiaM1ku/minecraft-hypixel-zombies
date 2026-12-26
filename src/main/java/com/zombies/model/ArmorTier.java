package com.zombies.model;

/**
 * Armor upgrade tiers in ascending protection order.
 */
public enum ArmorTier {
    NONE(0, "None"),
    LEATHER(1, "Leather"),
    GOLD(2, "Gold"),
    IRON(3, "Iron");

    private final int rank;
    private final String displayName;

    ArmorTier(int rank, String displayName) {
        this.rank = rank;
        this.displayName = displayName;
    }

    public int getRank() {
        return rank;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isBetterThan(ArmorTier other) {
        return other == null || this.rank > other.rank;
    }

    public boolean isAtLeast(ArmorTier other) {
        return other == null || this.rank >= other.rank;
    }
}
