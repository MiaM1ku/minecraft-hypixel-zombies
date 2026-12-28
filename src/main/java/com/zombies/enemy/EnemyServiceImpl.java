package com.zombies.enemy;

import com.zombies.api.EconomyService;
import com.zombies.api.EnemyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.MechanicsService;
import com.zombies.api.UiService;
import com.zombies.api.WaveService;
import com.zombies.model.Difficulty;
import com.zombies.model.EnemyType;
import com.zombies.model.GoldReason;
import com.zombies.model.PlayerSession;
import com.zombies.model.WeaponId;
import com.zombies.model.map.WindowDef;
import com.zombies.nms.NmsBridge;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.MagmaCube;
import org.bukkit.entity.PigZombie;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.Zombie;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Entry-point implementation of EnemyService for Dead End.
 * Manages all 18 enemy archetypes, equipment, NMS attributes, damage/Insta-Kill/gold resolution,
 * window-breach AI, special/boss abilities, and round-completion signaling.
 */
public class EnemyServiceImpl implements EnemyService {

    private final GameContext context;
    private final EnemyRegistry registry;
    private final EnemyAiController aiController;
    private final BossAbilityController bossAbilityController;
    private final EnemyEventListener eventListener;

    private final Map<UUID, TrackedEnemy> activeEnemies = new LinkedHashMap<UUID, TrackedEnemy>();
    private final Set<UUID> recentlyHandledDeaths = new HashSet<UUID>();

    public EnemyServiceImpl(GameContext context) {
        this.context = Objects.requireNonNull(context, "context");
        this.registry = new EnemyRegistry();
        this.aiController = new EnemyAiController(context);
        this.bossAbilityController = new BossAbilityController(context, this);
        this.eventListener = new EnemyEventListener(context, this);
    }

    @Override
    public void onEnable(JavaPlugin plugin) {
        // Tick loop is driven synchronously by core GameSession.
    }

    @Override
    public void registerListeners(JavaPlugin plugin) {
        if (plugin != null && plugin.getServer() != null && plugin.getServer().getPluginManager() != null) {
            plugin.getServer().getPluginManager().registerEvents(eventListener, plugin);
        }
    }

    @Override
    public void onDisable() {
        clearAllEnemies();
    }

    @Override
    public LivingEntity spawnEnemy(
            EnemyType type, Location location, int round, Difficulty difficulty, WindowDef assignedWindow) {
        if (type == null || location == null) {
            return null;
        }
        World world = location.getWorld() != null ? location.getWorld() : context.getArenaWorld();
        if (world == null) {
            return null;
        }

        Difficulty effectiveDifficulty = difficulty != null ? difficulty : Difficulty.NORMAL;
        EnemyStats stats = registry.getStats(type);

        Entity spawned = world.spawnEntity(location, stats.getEntityType());
        if (!(spawned instanceof LivingEntity)) {
            return null;
        }
        LivingEntity living = (LivingEntity) spawned;

        configureSpawnedEntity(living, type, stats);

        double maxHp = registry.resolveMaxHealth(type, round, effectiveDifficulty);
        double speed = registry.resolveMovementSpeed(type, effectiveDifficulty);
        double kbRes = registry.resolveKnockbackResistance(type, effectiveDifficulty);

        try {
            living.setMaxHealth(maxHp);
            living.setHealth(maxHp);
        } catch (Throwable ignored) {
            // Safe guard if custom server clamps max health
        }

        NmsBridge nms = context.getNms();
        EnemyEquipmentBuilder.applyEquipment(living, type, round, effectiveDifficulty, nms);
        if (nms != null) {
            nms.setMobAttributes(living, EnemyRegistry.FOLLOW_RANGE, speed, kbRes);
        }

        TrackedEnemy tracked = new TrackedEnemy(living, type, round, effectiveDifficulty, assignedWindow, maxHp, speed);
        activeEnemies.put(tracked.getEntityId(), tracked);

        if (type.isBoss()) {
            UiService ui = context.getUi();
            if (ui != null) {
                ui.broadcastChat(type.getColoredName() + " \u00a77has spawned!");
                ui.playSound(location, "ambient.weather.thunder", 2.0f, 2.0f);
            }
        }

        UiService ui = context.getUi();
        if (ui != null) {
            ui.updateAllScoreboards();
        }

        return living;
    }

    private void configureSpawnedEntity(LivingEntity living, EnemyType type, EnemyStats stats) {
        living.setRemoveWhenFarAway(false);
        living.setCanPickupItems(false);
        living.setCustomNameVisible(false);

        if (living instanceof PigZombie) {
            PigZombie pig = (PigZombie) living;
            pig.setBaby(false);
            pig.setAngry(true);
            pig.setAnger(Integer.MAX_VALUE);
        } else if (living instanceof Zombie) {
            Zombie zombie = (Zombie) living;
            zombie.setBaby(stats.isBaby());
            zombie.setVillager(false);
        } else if (living instanceof Wolf) {
            Wolf wolf = (Wolf) living;
            wolf.setBaby();
            wolf.setAgeLock(true);
            wolf.setAngry(true);
        } else if (living instanceof MagmaCube && stats.getSlimeSize() > 0) {
            ((MagmaCube) living).setSize(stats.getSlimeSize());
        }
    }

    @Override
    public boolean damageEnemy(
            UUID entityId, Player attacker, double damage, boolean headshot, WeaponId weapon, boolean fireBonus) {
        if (entityId == null) {
            return false;
        }
        TrackedEnemy enemy = activeEnemies.get(entityId);
        if (enemy == null || enemy.isDeathHandled()) {
            return false;
        }

        EnemyStats stats = registry.getStats(enemy.getType());
        MechanicsService mechanics = context.getMechanics();
        boolean instaKill = mechanics != null && mechanics.isInstaKillActive() && !stats.isInstaKillImmune();

        double effectiveDamage = instaKill ? (enemy.getCurrentHealth() + 100.0) : Math.max(0.0, damage);

        // Bypass vanilla 10-tick invulnerability frame for multi-pellet Shotgun / rapid-fire weapons
        LivingEntity entity = enemy.getEntity();
        entity.setNoDamageTicks(0);

        double remainingHp = Math.max(0.0, enemy.getCurrentHealth() - effectiveDamage);
        enemy.setCurrentHealth(remainingHp);
        boolean killed = remainingHp <= 0.0;

        // Award hit / crit / melee / Insta-Kill gold (skipped for 0-gold splits like Magma Cubes)
        if (attacker != null && stats.isAwardsGold()) {
            awardCombatGold(attacker, weapon, headshot, instaKill && killed);
        }

        // Apply optional fire ignition for non-Soaker fire bonus hits against non-fire-immune targets
        if (!killed && fireBonus && weapon != WeaponId.ZOMBIE_SOAKER && !stats.isFireImmune()) {
            igniteEnemy(entityId, 60);
        }

        if (killed) {
            handleEnemyDeath(enemy, attacker);
        } else {
            // Sync Bukkit entity health safely
            double entityMax = entity.getMaxHealth();
            if (entityMax > 0.0) {
                double synced = Math.max(0.1, Math.min(entityMax, remainingHp));
                try {
                    entity.setHealth(synced);
                } catch (Throwable ignored) {
                }
            }
            entity.setNoDamageTicks(0);
            bossAbilityController.onEnemyFirstHit(enemy);
        }

        return true;
    }

    private void awardCombatGold(Player attacker, WeaponId weapon, boolean headshot, boolean instaKill) {
        EconomyService economy = context.getEconomy();
        if (economy == null) {
            return;
        }
        if (instaKill) {
            economy.addGold(attacker.getUniqueId(), EnemyRegistry.INSTA_KILL_GOLD, GoldReason.INSTA_KILL, true);
            return;
        }
        if (weapon != null && weapon.isMelee()) {
            economy.addGold(attacker.getUniqueId(), EnemyRegistry.getHitGold(weapon, false), GoldReason.MELEE_HIT, true);
            return;
        }
        int baseGold = EnemyRegistry.getHitGold(weapon, headshot);
        GoldReason reason = headshot ? GoldReason.CRITICAL_HIT : GoldReason.BODY_HIT;
        economy.addGold(attacker.getUniqueId(), baseGold, reason, true);
    }

    @Override
    public boolean applySlowEffect(UUID entityId, int durationTicks, int amplifier) {
        if (entityId == null || durationTicks <= 0) {
            return false;
        }
        TrackedEnemy enemy = activeEnemies.get(entityId);
        if (enemy == null || enemy.isDeathHandled()) {
            return false;
        }
        EnemyStats stats = registry.getStats(enemy.getType());
        // Ender Zombie and Bosses are immune to Elder Gun stun (Slowness III/IV, amplifier >= 2)
        if (stats.isStunImmune() && amplifier >= 2) {
            return false;
        }
        enemy.getEntity().addPotionEffect(
                new PotionEffect(PotionEffectType.SLOW, durationTicks, Math.max(0, amplifier), false, false), true);
        return true;
    }

    @Override
    public boolean applyPoisonEffect(UUID entityId, int durationTicks, int amplifier) {
        if (entityId == null || durationTicks <= 0) {
            return false;
        }
        TrackedEnemy enemy = activeEnemies.get(entityId);
        if (enemy == null || enemy.isDeathHandled()) {
            return false;
        }
        enemy.getEntity().addPotionEffect(
                new PotionEffect(PotionEffectType.POISON, durationTicks, Math.max(0, amplifier), false, false), true);
        return true;
    }

    @Override
    public void igniteEnemy(UUID entityId, int fireTicks) {
        if (entityId == null || fireTicks <= 0) {
            return;
        }
        TrackedEnemy enemy = activeEnemies.get(entityId);
        if (enemy == null || enemy.isDeathHandled()) {
            return;
        }
        if (registry.isFireImmune(enemy.getType())) {
            return;
        }
        LivingEntity entity = enemy.getEntity();
        entity.setFireTicks(Math.max(entity.getFireTicks(), fireTicks));
    }

    @Override
    public void knockbackEnemiesInRadius(
            Location center, double radius, Vector velocity, Player attacker, double damage, int maxTargets) {
        if (center == null || radius <= 0.0) {
            return;
        }
        double radiusSq = radius * radius;
        List<TrackedEnemy> candidates = new ArrayList<TrackedEnemy>();
        for (TrackedEnemy enemy : activeEnemies.values()) {
            if (enemy.isDeathHandled()) {
                continue;
            }
            Location loc = enemy.getEntity().getLocation();
            if (loc == null) {
                continue;
            }
            if (center.getWorld() != null && loc.getWorld() != null && !center.getWorld().equals(loc.getWorld())) {
                continue;
            }
            if (center.distanceSquared(loc) <= radiusSq) {
                candidates.add(enemy);
            }
        }

        Collections.sort(candidates, new Comparator<TrackedEnemy>() {
            @Override
            public int compare(TrackedEnemy a, TrackedEnemy b) {
                double da = center.distanceSquared(a.getEntity().getLocation());
                double db = center.distanceSquared(b.getEntity().getLocation());
                return Double.compare(da, db);
            }
        });

        int limit = maxTargets > 0 ? Math.min(maxTargets, candidates.size()) : candidates.size();
        for (int i = 0; i < limit; i++) {
            TrackedEnemy target = candidates.get(i);
            if (damage > 0.0) {
                damageEnemy(target.getEntityId(), attacker, damage, false, WeaponId.THE_PUNCHER, false);
            }
            if (!target.isDeathHandled() && velocity != null) {
                EnemyStats stats = registry.getStats(target.getType());
                // Ender Zombie & Bosses have knockback resistance 1.0 (immune to knockback)
                if (stats.getKnockbackResistance() < 1.0) {
                    target.getEntity().setVelocity(velocity.clone());
                }
            }
        }
    }

    @Override
    public int killAllEnemiesInRadius(Location center, double radius, Player credit) {
        if (center == null || radius <= 0.0) {
            return 0;
        }
        double radiusSq = radius * radius;
        List<TrackedEnemy> toKill = new ArrayList<TrackedEnemy>();
        for (TrackedEnemy enemy : activeEnemies.values()) {
            if (enemy.isDeathHandled()) {
                continue;
            }
            Location loc = enemy.getEntity().getLocation();
            if (loc == null) {
                continue;
            }
            if (center.getWorld() != null && loc.getWorld() != null && !center.getWorld().equals(loc.getWorld())) {
                continue;
            }
            if (center.distanceSquared(loc) <= radiusSq) {
                toKill.add(enemy);
            }
        }

        int killedCount = 0;
        for (TrackedEnemy enemy : toKill) {
            if (!enemy.isDeathHandled()) {
                handleEnemyDeath(enemy, credit);
                killedCount++;
            }
        }
        return killedCount;
    }

    @Override
    public int getAliveEnemyCount() {
        return activeEnemies.size();
    }

    @Override
    public Collection<LivingEntity> getAliveEnemies() {
        List<LivingEntity> result = new ArrayList<LivingEntity>(activeEnemies.size());
        for (TrackedEnemy enemy : activeEnemies.values()) {
            result.add(enemy.getEntity());
        }
        return Collections.unmodifiableList(result);
    }

    @Override
    public EnemyType getEnemyType(UUID entityId) {
        TrackedEnemy enemy = entityId != null ? activeEnemies.get(entityId) : null;
        return enemy != null ? enemy.getType() : null;
    }

    @Override
    public boolean isGameEnemy(Entity entity) {
        return entity != null && activeEnemies.containsKey(entity.getUniqueId());
    }

    @Override
    public boolean hasEnemyNear(Location loc, double radius) {
        if (loc == null || radius < 0.0) {
            return false;
        }
        double radiusSq = radius * radius;
        for (TrackedEnemy enemy : activeEnemies.values()) {
            Location eLoc = enemy.getEntity().getLocation();
            if (eLoc == null) {
                continue;
            }
            if (loc.getWorld() != null && eLoc.getWorld() != null && !loc.getWorld().equals(eLoc.getWorld())) {
                continue;
            }
            if (loc.distanceSquared(eLoc) <= radiusSq) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void tickEnemies() {
        if (!activeEnemies.isEmpty()) {
            List<TrackedEnemy> snapshot = new ArrayList<TrackedEnemy>(activeEnemies.values());
            for (TrackedEnemy enemy : snapshot) {
                if (enemy.isDeathHandled() || !activeEnemies.containsKey(enemy.getEntityId())) {
                    continue;
                }
                LivingEntity entity = enemy.getEntity();
                if (entity == null || entity.isDead()) {
                    handleEnemyDeath(enemy, null);
                    continue;
                }
                if (enemy.getMaxLifetimeTicks() > 0 && enemy.getTicksAlive() >= enemy.getMaxLifetimeTicks()) {
                    despawnEnemySilently(enemy);
                    continue;
                }
                aiController.tick(enemy);
                bossAbilityController.tickEnemy(enemy);
            }
        }
        bossAbilityController.tickHazards();
    }

    @Override
    public void clearAllEnemies() {
        List<TrackedEnemy> snapshot = new ArrayList<TrackedEnemy>(activeEnemies.values());
        activeEnemies.clear();
        recentlyHandledDeaths.clear();
        bossAbilityController.clearHazards();

        for (TrackedEnemy enemy : snapshot) {
            enemy.markDeathHandled();
            try {
                enemy.getEntity().remove();
            } catch (Throwable ignored) {
            }
        }
    }

    void handleVanillaDeath(LivingEntity entity, Player killer) {
        if (entity == null) {
            return;
        }
        TrackedEnemy enemy = activeEnemies.get(entity.getUniqueId());
        if (enemy != null && !enemy.isDeathHandled()) {
            handleEnemyDeath(enemy, killer);
        }
    }

    boolean consumeRecentlyHandledDeath(UUID entityId) {
        return entityId != null && recentlyHandledDeaths.remove(entityId);
    }

    private void handleEnemyDeath(TrackedEnemy enemy, Player killer) {
        if (enemy.isDeathHandled()) {
            return;
        }
        enemy.markDeathHandled();
        activeEnemies.remove(enemy.getEntityId());
        recentlyHandledDeaths.add(enemy.getEntityId());

        LivingEntity entity = enemy.getEntity();
        Location deathLoc = entity.getLocation();

        // Trigger death abilities (Lil Bombie explosion, Magma Cube / Endermite splits) BEFORE checking round clear!
        bossAbilityController.onEnemyDeath(enemy, killer);

        // Remove/kill underlying Bukkit entity cleanly
        try {
            if (!entity.isDead()) {
                entity.setHealth(0.0);
            }
        } catch (Throwable ignored) {
            try {
                entity.remove();
            } catch (Throwable ignored2) {
            }
        }

        // Update killer stats
        if (killer != null && context.getSession() != null) {
            PlayerSession ps = context.getSession().getPlayerSession(killer.getUniqueId());
            if (ps != null) {
                ps.incrementKills();
            }
        }

        // Notify mechanics (power-up drops)
        MechanicsService mechanics = context.getMechanics();
        if (mechanics != null) {
            mechanics.onEnemyKilled(enemy.getType(), deathLoc, killer);
        }

        // Death smoke burst & scoreboard refresh
        UiService ui = context.getUi();
        if (ui != null) {
            if (deathLoc != null) {
                ui.spawnParticle(deathLoc.clone().add(0.0, 0.8, 0.0), "EXPLOSION_NORMAL", 0.3f, 0.3f, 0.3f, 0.05f, 5);
            }
            ui.updateAllScoreboards();
        }

        checkRoundCleared();
    }

    private void despawnEnemySilently(TrackedEnemy enemy) {
        enemy.markDeathHandled();
        activeEnemies.remove(enemy.getEntityId());
        try {
            enemy.getEntity().remove();
        } catch (Throwable ignored) {
        }
        UiService ui = context.getUi();
        if (ui != null) {
            ui.updateAllScoreboards();
        }
        checkRoundCleared();
    }

    private void checkRoundCleared() {
        if (!activeEnemies.isEmpty()) {
            return;
        }
        WaveService waves = context.getWaves();
        GameSession session = context.getSession();
        if (waves != null && session != null && waves.isRoundSpawningComplete()) {
            session.onAllEnemiesCleared();
        }
    }

    public TrackedEnemy getTrackedEnemy(UUID entityId) {
        return entityId != null ? activeEnemies.get(entityId) : null;
    }

    public EnemyRegistry getRegistry() {
        return registry;
    }

    public EnemyAiController getAiController() {
        return aiController;
    }

    public BossAbilityController getBossAbilityController() {
        return bossAbilityController;
    }

    public EnemyEventListener getEventListener() {
        return eventListener;
    }
}
