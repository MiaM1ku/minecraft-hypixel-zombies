package com.zombies.api;

import com.zombies.model.Difficulty;
import com.zombies.model.EnemyType;
import com.zombies.model.WeaponId;
import com.zombies.model.map.WindowDef;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.Collection;
import java.util.UUID;

/**
 * Enemy spawning, equipment, damage resolution, window-breach AI, and boss ability service.
 */
public interface EnemyService extends ZombiesModule {

    LivingEntity spawnEnemy(EnemyType type, Location location, int round, Difficulty difficulty, WindowDef assignedWindow);

    /**
     * Applies weapon damage to a tracked game enemy.
     *
     * @return true if the entity was a tracked game enemy and damage was processed
     */
    boolean damageEnemy(UUID entityId, Player attacker, double damage, boolean headshot, WeaponId weapon, boolean fireBonus);

    boolean applySlowEffect(UUID entityId, int durationTicks, int amplifier);

    boolean applyPoisonEffect(UUID entityId, int durationTicks, int amplifier);

    void igniteEnemy(UUID entityId, int fireTicks);

    void knockbackEnemiesInRadius(Location center, double radius, Vector velocity, Player attacker, double damage, int maxTargets);

    int killAllEnemiesInRadius(Location center, double radius, Player credit);

    int getAliveEnemyCount();

    Collection<LivingEntity> getAliveEnemies();

    EnemyType getEnemyType(UUID entityId);

    boolean isGameEnemy(Entity entity);

    boolean hasEnemyNear(Location loc, double radius);

    void tickEnemies();

    void clearAllEnemies();
}
