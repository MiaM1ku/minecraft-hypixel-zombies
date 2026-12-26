package com.zombies.model;

/**
 * All 7 Dead End perks.
 */
public enum PerkId {
    FAST_REVIVE("perk_fast_revive", "Fast Revive", 357),
    EXTRA_WEAPON("perk_extra_weapon", "Extra Weapon", 265),
    SPEED("perk_speed", "Speed", 353),
    QUICK_FIRE("perk_quick_fire", "Quick Fire", 331),
    FLAME_BULLETS("perk_flame_bullets", "Flame Bullets", 377),
    FROZEN_BULLETS("perk_frozen_bullets", "Frozen Bullets", 332),
    EXTRA_HEALTH("perk_extra_health", "Extra Health", 371);

    private final String id;
    private final String displayName;
    private final int itemId;

    PerkId(String id, String displayName, int itemId) {
        this.id = id;
        this.displayName = displayName;
        this.itemId = itemId;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getItemId() {
        return itemId;
    }

    public static PerkId fromIdOrName(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        for (PerkId perk : values()) {
            if (perk.id.equalsIgnoreCase(trimmed)
                    || perk.displayName.equalsIgnoreCase(trimmed)
                    || perk.name().equalsIgnoreCase(trimmed.replace(' ', '_'))) {
                return perk;
            }
        }
        return null;
    }
}
