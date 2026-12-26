package com.zombies.model;

/**
 * All 13 Dead End weapons (melee, starter/wall-buy guns, and Lucky Chest weapons).
 */
public enum WeaponId {
    KNIFE("Knife", true, false, 1),
    THE_PUNCHER("The Puncher", true, true, 1),
    PISTOL("Pistol", false, false, 1),
    SHOTGUN("Shotgun", false, false, 1),
    RIFLE("Rifle", false, false, 1),
    SNIPER("Sniper", false, false, 1),
    ROCKET_LAUNCHER("Rocket Launcher", false, false, 1),
    ZOMBIE_ZAPPER("Zombie Zapper", false, true, 1),
    ELDER_GUN("Elder Gun", false, true, 1),
    FLAMETHROWER("Flamethrower", false, true, 1),
    ZOMBIE_SOAKER("Zombie Soaker", false, true, 1),
    BLOW_DART("Blow Dart", false, true, 1),
    GOLD_DIGGER("Gold Digger", false, true, 5);

    private final String displayName;
    private final boolean melee;
    private final boolean luckyChestOnly;
    private final int maxUpgradeTier;

    WeaponId(String displayName, boolean melee, boolean luckyChestOnly, int maxUpgradeTier) {
        this.displayName = displayName;
        this.melee = melee;
        this.luckyChestOnly = luckyChestOnly;
        this.maxUpgradeTier = maxUpgradeTier;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isMelee() {
        return melee;
    }

    public boolean isLuckyChestOnly() {
        return luckyChestOnly;
    }

    public int getMaxUpgradeTier() {
        return maxUpgradeTier;
    }

    public static WeaponId fromName(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        for (WeaponId id : values()) {
            if (id.displayName.equalsIgnoreCase(trimmed)
                    || id.name().equalsIgnoreCase(trimmed.replace(' ', '_'))) {
                return id;
            }
        }
        return null;
    }
}
