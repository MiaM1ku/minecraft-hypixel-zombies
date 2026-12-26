package com.zombies.model;

/**
 * All Dead End regular, special, split-spawn, and boss enemy archetypes.
 */
public enum EnemyType {
    NORMAL_ZOMBIE("\u00a72Zombie", false, false, false),
    PIG_ZOMBIE("\u00a7dPig Zombie", false, false, false),
    ZOMBIE_WOLF("\u00a77Wolf", false, false, false),
    LIL_BOMBIE("\u00a7cLil Bombie", false, false, false),
    EMPOWERED_ZOMBIE("\u00a7cEmpowered Zombie", false, false, false),
    FIRE_ZOMBIE("\u00a76Fire Zombie", false, true, false),
    MAGMA_ZOMBIE("\u00a76Magma Zombie", false, true, false),
    MAGMA_CUBE_SPLIT("\u00a76Magma Cube", false, true, true),
    BLAZE("\u00a7eBlaze", false, true, false),
    SKELEFISH("\u00a77Skelefish", false, false, false),
    SILVERFISH_SPLIT("\u00a77Silverfish", false, false, true),
    GUARDIAN_ZOMBIE("\u00a73Guardian Zombie", false, false, false),
    GUARDIAN_SPLIT("\u00a73Guardian", false, false, true),
    ENDER_ZOMBIE("\u00a75Ender Zombie", false, false, false),
    ENDERMITE_SPLIT("\u00a75Endermite", false, false, true),
    BOMBIE_BOSS("\u00a76\u00a7lBombie", true, false, false),
    INFERNO_BOSS("\u00a7c\u00a7lInferno", true, true, false),
    BROODMOTHER_BOSS("\u00a74\u00a7lBroodmother", true, false, false);

    private final String coloredName;
    private final boolean boss;
    private final boolean fireImmune;
    private final boolean splitSpawn;

    EnemyType(String coloredName, boolean boss, boolean fireImmune, boolean splitSpawn) {
        this.coloredName = coloredName;
        this.boss = boss;
        this.fireImmune = fireImmune;
        this.splitSpawn = splitSpawn;
    }

    public String getColoredName() {
        return coloredName;
    }

    public boolean isBoss() {
        return boss;
    }

    public boolean isFireImmune() {
        return fireImmune;
    }

    public boolean isSplitSpawn() {
        return splitSpawn;
    }
}
