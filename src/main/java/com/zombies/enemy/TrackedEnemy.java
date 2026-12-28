package com.zombies.enemy;

import com.zombies.model.Difficulty;
import com.zombies.model.EnemyType;
import com.zombies.model.map.WindowDef;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;

import java.util.Objects;
import java.util.UUID;

/**
 * Mutable runtime state for a single tracked Dead End game enemy.
 */
public class TrackedEnemy {
    /** Hypixel Zombies 5-minute (6000 ticks) max lifetime before automatic despawn. */
    public static final int DEFAULT_MAX_LIFETIME_TICKS = 5 * 60 * 20;

    private final UUID entityId;
    private final LivingEntity entity;
    private final EnemyType type;
    private final int round;
    private final Difficulty difficulty;
    private final WindowDef assignedWindow;
    private final double maxHealth;
    private final double baseSpeed;

    private double currentHealth;
    private AiState aiState;
    private boolean pastWindow;
    private boolean enraged;
    private boolean deathHandled;
    private int ticksAlive;
    private int ticksInChase;
    private int windowBreakTicks;
    private int abilityTicks;
    private int maxLifetimeTicks = DEFAULT_MAX_LIFETIME_TICKS;

    private Location lastProgressLocation;
    private int ticksWithoutProgress;

    public TrackedEnemy(
            LivingEntity entity,
            EnemyType type,
            int round,
            Difficulty difficulty,
            WindowDef assignedWindow,
            double maxHealth,
            double baseSpeed) {
        this.entity = Objects.requireNonNull(entity, "entity");
        this.entityId = Objects.requireNonNull(entity.getUniqueId(), "entityId");
        this.type = Objects.requireNonNull(type, "type");
        this.round = round;
        this.difficulty = difficulty != null ? difficulty : Difficulty.NORMAL;
        this.assignedWindow = assignedWindow;
        this.maxHealth = maxHealth;
        this.currentHealth = maxHealth;
        this.baseSpeed = baseSpeed;
        if (assignedWindow != null) {
            this.aiState = AiState.APPROACHING_WINDOW;
            this.pastWindow = false;
        } else {
            this.aiState = AiState.CHASING_PLAYER;
            this.pastWindow = true;
        }
        this.lastProgressLocation = entity.getLocation() != null ? entity.getLocation().clone() : null;
    }

    public UUID getEntityId() {
        return entityId;
    }

    public LivingEntity getEntity() {
        return entity;
    }

    public EnemyType getType() {
        return type;
    }

    public int getRound() {
        return round;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public WindowDef getAssignedWindow() {
        return assignedWindow;
    }

    public double getMaxHealth() {
        return maxHealth;
    }

    public double getCurrentHealth() {
        return currentHealth;
    }

    public void setCurrentHealth(double currentHealth) {
        this.currentHealth = Math.max(0.0, currentHealth);
    }

    public double getBaseSpeed() {
        return baseSpeed;
    }

    public AiState getAiState() {
        return aiState;
    }

    public void transitionToChase() {
        this.aiState = AiState.CHASING_PLAYER;
        this.pastWindow = true;
        this.ticksInChase = 0;
        this.ticksWithoutProgress = 0;
    }

    public boolean isPastWindow() {
        return pastWindow;
    }

    public void setPastWindow(boolean pastWindow) {
        this.pastWindow = pastWindow;
    }

    public boolean isEnraged() {
        return enraged;
    }

    public void setEnraged(boolean enraged) {
        this.enraged = enraged;
    }

    public boolean isDeathHandled() {
        return deathHandled;
    }

    public void markDeathHandled() {
        this.deathHandled = true;
    }

    public int getTicksAlive() {
        return ticksAlive;
    }

    public void incrementTicksAlive() {
        this.ticksAlive++;
    }

    public int getTicksInChase() {
        return ticksInChase;
    }

    public void incrementTicksInChase() {
        this.ticksInChase++;
    }

    public int getWindowBreakTicks() {
        return windowBreakTicks;
    }

    public void setWindowBreakTicks(int windowBreakTicks) {
        this.windowBreakTicks = windowBreakTicks;
    }

    public void incrementWindowBreakTicks() {
        this.windowBreakTicks++;
    }

    public int getAbilityTicks() {
        return abilityTicks;
    }

    public void incrementAbilityTicks() {
        this.abilityTicks++;
    }

    public int getMaxLifetimeTicks() {
        return maxLifetimeTicks;
    }

    public void setMaxLifetimeTicks(int maxLifetimeTicks) {
        this.maxLifetimeTicks = maxLifetimeTicks;
    }

    public Location getLastProgressLocation() {
        return lastProgressLocation;
    }

    public void setLastProgressLocation(Location lastProgressLocation) {
        this.lastProgressLocation = lastProgressLocation != null ? lastProgressLocation.clone() : null;
    }

    public int getTicksWithoutProgress() {
        return ticksWithoutProgress;
    }

    public void setTicksWithoutProgress(int ticksWithoutProgress) {
        this.ticksWithoutProgress = ticksWithoutProgress;
    }

    public void incrementTicksWithoutProgress() {
        this.ticksWithoutProgress++;
    }
}
