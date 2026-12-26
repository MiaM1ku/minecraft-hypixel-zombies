package com.zombies.enemy;

import com.zombies.model.EnemyType;
import org.bukkit.entity.EntityType;

import java.util.Objects;

/**
 * Immutable base stat profile for a Dead End enemy archetype.
 */
public final class EnemyStats {
    private final EnemyType type;
    private final EntityType entityType;
    private final boolean baby;
    private final int slimeSize;
    private final double baseHealth;
    private final double baseDamage;
    private final double baseSpeed;
    private final double knockbackResistance;
    private final boolean instaKillImmune;
    private final boolean stunImmune;
    private final boolean fireImmune;
    private final boolean awardsGold;

    public EnemyStats(
            EnemyType type,
            EntityType entityType,
            boolean baby,
            int slimeSize,
            double baseHealth,
            double baseDamage,
            double baseSpeed,
            double knockbackResistance,
            boolean instaKillImmune,
            boolean stunImmune,
            boolean fireImmune,
            boolean awardsGold) {
        this.type = Objects.requireNonNull(type, "type");
        this.entityType = Objects.requireNonNull(entityType, "entityType");
        this.baby = baby;
        this.slimeSize = slimeSize;
        this.baseHealth = baseHealth;
        this.baseDamage = baseDamage;
        this.baseSpeed = baseSpeed;
        this.knockbackResistance = knockbackResistance;
        this.instaKillImmune = instaKillImmune;
        this.stunImmune = stunImmune;
        this.fireImmune = fireImmune;
        this.awardsGold = awardsGold;
    }

    public EnemyType getType() {
        return type;
    }

    public EntityType getEntityType() {
        return entityType;
    }

    public boolean isBaby() {
        return baby;
    }

    public int getSlimeSize() {
        return slimeSize;
    }

    public double getBaseHealth() {
        return baseHealth;
    }

    public double getBaseDamage() {
        return baseDamage;
    }

    public double getBaseSpeed() {
        return baseSpeed;
    }

    public double getKnockbackResistance() {
        return knockbackResistance;
    }

    public boolean isInstaKillImmune() {
        return instaKillImmune;
    }

    public boolean isStunImmune() {
        return stunImmune;
    }

    public boolean isFireImmune() {
        return fireImmune;
    }

    public boolean isAwardsGold() {
        return awardsGold;
    }
}
