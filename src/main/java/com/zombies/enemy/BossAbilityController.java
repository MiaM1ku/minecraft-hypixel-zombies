package com.zombies.enemy;

import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.UiService;
import com.zombies.model.EnemyType;
import com.zombies.model.PlayerLifeState;
import com.zombies.model.PlayerSession;
import com.zombies.nms.NmsBridge;
import com.zombies.wave.DifficultyScaler;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.SmallFireball;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

/**
 * Implements all Dead End special mob and boss abilities:
 * - Lil Bombie: death explosion (radius 3.0, player damage, no terrain damage).
 * - Magma Zombie: 3x MAGMA_CUBE_SPLIT on death ONLY when past window.
 * - Skelefish: 1x SILVERFISH_SPLIT when arrow hits a player.
 * - Guardian Zombie & GUARDIAN_SPLIT: periodic Guardian laser beam attack.
 * - Ender Zombie: enrage (Speed II +40%) on first hit; 1x ENDERMITE_SPLIT on death that teleports to distant players.
 * - Bombie (R10): explodes every 2.5s (50 ticks) + summons Lil Bombie every 5.0s (100 ticks).
 * - Inferno (R20): melee ignite, periodic fireballs (60 ticks), temporary fire damage/particle trails.
 * - Broodmother (R30): simultaneous Guardian laser beams at all nearby ALIVE players.
 */
public class BossAbilityController {

    public static final double LIL_BOMBIE_EXPLOSION_RADIUS = 3.0;
    public static final double LIL_BOMBIE_EXPLOSION_BASE_DAMAGE = 6.0;

    public static final int MAGMA_SPLIT_COUNT = 3;

    public static final int BOMBIE_EXPLOSION_INTERVAL_TICKS = 50; // 2.5s
    public static final int BOMBIE_SUMMON_INTERVAL_TICKS = 100;   // 5.0s
    public static final double BOMBIE_EXPLOSION_RADIUS = 4.5;
    public static final double BOMBIE_EXPLOSION_BASE_DAMAGE = 6.0;

    public static final int INFERNO_FIREBALL_INTERVAL_TICKS = 60;   // 3.0s
    public static final int INFERNO_TRAIL_SPAWN_INTERVAL_TICKS = 10; // 0.5s
    public static final int INFERNO_TRAIL_LIFETIME_TICKS = 60;       // 3.0s
    public static final double INFERNO_TRAIL_RADIUS = 1.5;
    public static final double INFERNO_FIREBALL_RANGE = 24.0;

    public static final int GUARDIAN_ZOMBIE_LASER_INTERVAL_TICKS = 80; // 4.0s
    public static final int GUARDIAN_SPLIT_LASER_INTERVAL_TICKS = 60;  // 3.0s
    public static final double GUARDIAN_LASER_RANGE = 14.0;
    public static final double GUARDIAN_LASER_BASE_DAMAGE = 4.0;

    public static final int BROODMOTHER_LASER_INTERVAL_TICKS = 60; // 3.0s
    public static final double BROODMOTHER_LASER_RANGE = 18.0;
    public static final double BROODMOTHER_LASER_BASE_DAMAGE = 5.0;

    public static final int ENDERMITE_TELEPORT_INTERVAL_TICKS = 60; // 3.0s
    public static final double ENDERMITE_TELEPORT_MIN_DIST = 6.0;

    public static final class FireTrailZone {
        private final Location location;
        private final LivingEntity source;
        private final double damagePerPulse;
        private int remainingTicks;
        private int ticksElapsed;

        public FireTrailZone(Location location, LivingEntity source, double damagePerPulse, int lifetimeTicks) {
            this.location = location.clone();
            this.source = source;
            this.damagePerPulse = damagePerPulse;
            this.remainingTicks = lifetimeTicks;
        }

        public Location getLocation() {
            return location;
        }

        public int getRemainingTicks() {
            return remainingTicks;
        }
    }

    private final GameContext context;
    private final EnemyServiceImpl enemyService;
    private final List<FireTrailZone> activeFireZones = new ArrayList<FireTrailZone>();

    public BossAbilityController(GameContext context, EnemyServiceImpl enemyService) {
        this.context = Objects.requireNonNull(context, "context");
        this.enemyService = Objects.requireNonNull(enemyService, "enemyService");
    }

    public void tickEnemy(TrackedEnemy enemy) {
        if (enemy == null || enemy.isDeathHandled()) {
            return;
        }
        LivingEntity entity = enemy.getEntity();
        if (entity == null || entity.isDead()) {
            return;
        }

        enemy.incrementAbilityTicks();
        int ticks = enemy.getAbilityTicks();

        switch (enemy.getType()) {
            case BOMBIE_BOSS:
                tickBombieBoss(enemy, ticks);
                break;
            case INFERNO_BOSS:
                tickInfernoBoss(enemy, ticks);
                break;
            case BROODMOTHER_BOSS:
                tickBroodmotherBoss(enemy, ticks);
                break;
            case GUARDIAN_ZOMBIE:
                if (ticks % GUARDIAN_ZOMBIE_LASER_INTERVAL_TICKS == 0) {
                    fireSingleGuardianLaser(enemy, GUARDIAN_LASER_RANGE, GUARDIAN_LASER_BASE_DAMAGE);
                }
                break;
            case GUARDIAN_SPLIT:
                if (ticks % GUARDIAN_SPLIT_LASER_INTERVAL_TICKS == 0) {
                    fireSingleGuardianLaser(enemy, GUARDIAN_LASER_RANGE, GUARDIAN_LASER_BASE_DAMAGE);
                }
                break;
            case ENDERMITE_SPLIT:
                if (ticks % ENDERMITE_TELEPORT_INTERVAL_TICKS == 0) {
                    tryTeleportEndermite(enemy);
                }
                break;
            default:
                break;
        }
    }

    public void tickHazards() {
        if (activeFireZones.isEmpty()) {
            return;
        }
        UiService ui = context.getUi();
        List<Player> alivePlayers = getAlivePlayersSafe();
        double radiusSq = INFERNO_TRAIL_RADIUS * INFERNO_TRAIL_RADIUS;

        List<FireTrailZone> snapshot = new ArrayList<FireTrailZone>(activeFireZones);
        List<FireTrailZone> expired = new ArrayList<FireTrailZone>();
        for (FireTrailZone zone : snapshot) {
            if (!activeFireZones.contains(zone)) {
                continue;
            }
            zone.remainingTicks--;
            zone.ticksElapsed++;
            if (zone.remainingTicks <= 0) {
                expired.add(zone);
                continue;
            }
            if (ui != null && zone.ticksElapsed % 5 == 0) {
                ui.spawnParticle(zone.location, "DRIP_LAVA", 0.4f, 0.1f, 0.4f, 0.02f, 4);
            }
            if (zone.ticksElapsed % 20 == 1) {
                for (Player player : alivePlayers) {
                    if (activeFireZones.isEmpty()) {
                        return;
                    }
                    Location pLoc = player.getLocation();
                    if (isSameWorldAndWithinSq(zone.location, pLoc, radiusSq)) {
                        player.setFireTicks(Math.max(player.getFireTicks(), 40));
                        damagePlayerSafely(player, zone.damagePerPulse, zone.source);
                    }
                }
            }
        }
        if (!expired.isEmpty()) {
            activeFireZones.removeAll(expired);
        }
    }

    public void onEnemyFirstHit(TrackedEnemy enemy) {
        if (enemy == null || enemy.getType() != EnemyType.ENDER_ZOMBIE || enemy.isEnraged()) {
            return;
        }
        enemy.setEnraged(true);
        LivingEntity entity = enemy.getEntity();
        double enragedSpeed = enemy.getBaseSpeed() * EnemyRegistry.ENDER_ENRAGE_SPEED_MULTIPLIER;

        NmsBridge nms = context.getNms();
        if (nms != null) {
            nms.setMobAttributes(entity, EnemyRegistry.FOLLOW_RANGE, enragedSpeed, 1.0);
        }
        entity.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 60, 1, false, false), true);

        UiService ui = context.getUi();
        Location loc = entity.getLocation();
        if (ui != null && loc != null) {
            ui.playSound(loc, "mob.endermen.scream", 1.0f, 1.0f);
            ui.spawnParticle(loc.clone().add(0.0, 1.5, 0.0), "VILLAGER_ANGRY", 0.4f, 0.4f, 0.4f, 0.05f, 6);
        }
    }

    public void onEnemyDeath(TrackedEnemy enemy, Player killer) {
        if (enemy == null) {
            return;
        }
        Location deathLoc = enemy.getEntity().getLocation();
        switch (enemy.getType()) {
            case LIL_BOMBIE:
                triggerExplosion(enemy, LIL_BOMBIE_EXPLOSION_RADIUS, LIL_BOMBIE_EXPLOSION_BASE_DAMAGE, "EXPLOSION_LARGE");
                break;

            case MAGMA_ZOMBIE:
                // Only splits into 3x Magma Cube (size=2, 5 HP, 0 Gold) if inside/past window
                if (enemy.isPastWindow() && deathLoc != null) {
                    for (int i = 0; i < MAGMA_SPLIT_COUNT; i++) {
                        Location offset = deathLoc.clone().add((i - 1) * 0.4, 0.0, (i % 2 == 0 ? 0.3 : -0.3));
                        enemyService.spawnEnemy(
                                EnemyType.MAGMA_CUBE_SPLIT, offset, enemy.getRound(), enemy.getDifficulty(), null);
                    }
                }
                break;

            case ENDER_ZOMBIE:
                if (deathLoc != null) {
                    enemyService.spawnEnemy(
                            EnemyType.ENDERMITE_SPLIT, deathLoc.clone(), enemy.getRound(), enemy.getDifficulty(), null);
                }
                break;

            case BOMBIE_BOSS:
            case INFERNO_BOSS:
            case BROODMOTHER_BOSS:
                announceBossKilled(enemy.getType(), killer);
                break;

            default:
                break;
        }
    }

    public void onSkelefishArrowHit(TrackedEnemy skelefish, Player victim) {
        if (victim == null) {
            return;
        }
        Location hitLoc = victim.getLocation();
        if (hitLoc == null) {
            return;
        }
        int round = skelefish != null ? skelefish.getRound() : getCurrentRoundSafe();
        com.zombies.model.Difficulty diff = skelefish != null ? skelefish.getDifficulty() : getCurrentDifficultySafe();
        enemyService.spawnEnemy(EnemyType.SILVERFISH_SPLIT, hitLoc.clone(), round, diff, null);
    }

    public void onMeleeHitPlayer(TrackedEnemy attacker, Player victim) {
        if (attacker == null || victim == null) {
            return;
        }
        if (attacker.getType() == EnemyType.FIRE_ZOMBIE || attacker.getType() == EnemyType.INFERNO_BOSS) {
            victim.setFireTicks(Math.max(victim.getFireTicks(), 80));
        }
    }

    public List<FireTrailZone> getActiveFireZones() {
        return Collections.unmodifiableList(activeFireZones);
    }

    public void clearHazards() {
        activeFireZones.clear();
    }

    private void tickBombieBoss(TrackedEnemy enemy, int ticks) {
        if (ticks % BOMBIE_EXPLOSION_INTERVAL_TICKS == 0) {
            triggerExplosion(enemy, BOMBIE_EXPLOSION_RADIUS, BOMBIE_EXPLOSION_BASE_DAMAGE, "EXPLOSION_HUGE");
        }
        if (ticks % BOMBIE_SUMMON_INTERVAL_TICKS == 0) {
            Location loc = enemy.getEntity().getLocation();
            if (loc != null) {
                enemyService.spawnEnemy(
                        EnemyType.LIL_BOMBIE, loc.clone(), enemy.getRound(), enemy.getDifficulty(), null);
            }
        }
    }

    private void tickInfernoBoss(TrackedEnemy enemy, int ticks) {
        Location loc = enemy.getEntity().getLocation();
        if (loc == null) {
            return;
        }
        if (ticks % INFERNO_TRAIL_SPAWN_INTERVAL_TICKS == 0) {
            double trailDmg = 2.0 * DifficultyScaler.getDamageMultiplier(enemy.getDifficulty());
            activeFireZones.add(new FireTrailZone(loc, enemy.getEntity(), trailDmg, INFERNO_TRAIL_LIFETIME_TICKS));
        }
        if (ticks % INFERNO_FIREBALL_INTERVAL_TICKS == 0) {
            fireInfernoFireball(enemy);
        }
    }

    private void fireInfernoFireball(TrackedEnemy enemy) {
        LivingEntity entity = enemy.getEntity();
        Location origin = entity.getLocation();
        if (origin == null) {
            return;
        }
        Player target = findNearestAlivePlayer(origin, INFERNO_FIREBALL_RANGE);
        if (target == null || target.getLocation() == null) {
            return;
        }

        Vector direction = target.getLocation().toVector().subtract(origin.toVector());
        if (direction.lengthSquared() < 1e-4) {
            direction = new Vector(1, 0, 0);
        } else {
            direction.normalize().multiply(0.8);
        }

        try {
            SmallFireball fireball = entity.launchProjectile(SmallFireball.class, direction);
            if (fireball != null) {
                fireball.setIsIncendiary(false);
                fireball.setYield(0.0f);
            }
        } catch (Throwable ignored) {
            // Safe degradation for headless test doubles
        }

        UiService ui = context.getUi();
        if (ui != null) {
            ui.playSound(origin, "mob.blaze.shoot", 1.0f, 1.0f);
            ui.spawnParticle(origin.clone().add(0.0, 1.5, 0.0), "DRIP_LAVA", 0.3f, 0.3f, 0.3f, 0.05f, 6);
        }
    }

    private void tickBroodmotherBoss(TrackedEnemy enemy, int ticks) {
        if (ticks % BROODMOTHER_LASER_INTERVAL_TICKS != 0) {
            return;
        }
        Location origin = enemy.getEntity().getLocation();
        if (origin == null) {
            return;
        }
        double rangeSq = BROODMOTHER_LASER_RANGE * BROODMOTHER_LASER_RANGE;
        double damage = BROODMOTHER_LASER_BASE_DAMAGE * DifficultyScaler.getDamageMultiplier(enemy.getDifficulty());
        List<Player> targets = new ArrayList<Player>();
        for (Player player : getAlivePlayersSafe()) {
            if (isSameWorldAndWithinSq(origin, player.getLocation(), rangeSq)) {
                targets.add(player);
            }
        }
        if (targets.isEmpty()) {
            return;
        }
        UiService ui = context.getUi();
        if (ui != null) {
            ui.playSound(origin, "mob.guardian.attack", 1.5f, 0.8f);
        }
        for (Player target : targets) {
            renderLaserBeam(origin, target.getLocation());
            damagePlayerSafely(target, damage, enemy.getEntity());
        }
    }

    private void fireSingleGuardianLaser(TrackedEnemy enemy, double range, double baseDamage) {
        Location origin = enemy.getEntity().getLocation();
        if (origin == null) {
            return;
        }
        Player target = findNearestAlivePlayer(origin, range);
        if (target == null || target.getLocation() == null) {
            return;
        }
        double damage = baseDamage * DifficultyScaler.getDamageMultiplier(enemy.getDifficulty());
        UiService ui = context.getUi();
        if (ui != null) {
            ui.playSound(origin, "mob.guardian.attack", 1.0f, 1.2f);
        }
        renderLaserBeam(origin, target.getLocation());
        damagePlayerSafely(target, damage, enemy.getEntity());
    }

    private void renderLaserBeam(Location from, Location to) {
        UiService ui = context.getUi();
        if (ui == null || from == null || to == null) {
            return;
        }
        Location start = from.clone().add(0.0, 1.4, 0.0);
        Location end = to.clone().add(0.0, 1.0, 0.0);
        Vector delta = end.toVector().subtract(start.toVector());
        double length = delta.length();
        if (length < 0.1) {
            return;
        }
        int steps = Math.min(20, Math.max(3, (int) Math.ceil(length * 2.0)));
        Vector step = delta.multiply(1.0 / steps);
        Location cursor = start.clone();
        for (int i = 0; i <= steps; i++) {
            ui.spawnParticle(cursor, "CRIT_MAGIC", 0.05f, 0.05f, 0.05f, 0.0f, 1);
            cursor.add(step);
        }
    }

    private void tryTeleportEndermite(TrackedEnemy enemy) {
        LivingEntity entity = enemy.getEntity();
        Location origin = entity.getLocation();
        if (origin == null) {
            return;
        }
        Player target = findNearestAlivePlayer(origin, Double.MAX_VALUE);
        if (target == null || target.getLocation() == null) {
            return;
        }
        double distSq = origin.distanceSquared(target.getLocation());
        if (distSq <= ENDERMITE_TELEPORT_MIN_DIST * ENDERMITE_TELEPORT_MIN_DIST) {
            return;
        }

        Location dest = target.getLocation().clone().add(1.0, 0.0, 1.0);
        entity.teleport(dest);

        UiService ui = context.getUi();
        if (ui != null) {
            ui.playSound(dest, "mob.endermen.portal", 1.0f, 1.2f);
            ui.spawnParticle(dest, "PORTAL", 0.3f, 0.3f, 0.3f, 0.1f, 8);
        }
    }

    private void triggerExplosion(TrackedEnemy source, double radius, double baseDamage, String particleName) {
        Location center = source.getEntity().getLocation();
        if (center == null) {
            return;
        }
        double radiusSq = radius * radius;
        double damage = baseDamage * DifficultyScaler.getDamageMultiplier(source.getDifficulty());

        UiService ui = context.getUi();
        if (ui != null) {
            ui.playSound(center, "random.explode", 1.2f, 1.0f);
            ui.spawnParticle(center.clone().add(0.0, 0.5, 0.0), particleName, 0.5f, 0.5f, 0.5f, 0.1f, 6);
        }

        // Player-only AoE damage (strictly zero terrain/block destruction)
        for (Player player : getAlivePlayersSafe()) {
            if (isSameWorldAndWithinSq(center, player.getLocation(), radiusSq)) {
                damagePlayerSafely(player, damage, source.getEntity());
            }
        }
    }

    private void announceBossKilled(EnemyType bossType, Player killer) {
        UiService ui = context.getUi();
        if (ui == null || killer == null) {
            return;
        }
        ui.broadcastChat("\u00a77" + killer.getName() + " \u00a77killed " + bossType.getColoredName() + "\u00a77!");
    }

    private List<Player> getAlivePlayersSafe() {
        GameSession session = context.getSession();
        if (session == null) {
            return Collections.emptyList();
        }
        List<Player> players = session.getAlivePlayers();
        if (players == null || players.isEmpty()) {
            return Collections.emptyList();
        }
        List<Player> result = new ArrayList<Player>(players.size());
        for (Player player : players) {
            if (player == null || player.isDead()) {
                continue;
            }
            PlayerSession ps = session.getPlayerSession(player.getUniqueId());
            if (ps != null && ps.getLifeState() != PlayerLifeState.ALIVE) {
                continue;
            }
            result.add(player);
        }
        return result;
    }

    private Player findNearestAlivePlayer(Location origin, double maxRange) {
        double bestDistSq = maxRange == Double.MAX_VALUE ? Double.MAX_VALUE : maxRange * maxRange;
        Player nearest = null;
        for (Player player : getAlivePlayersSafe()) {
            Location pLoc = player.getLocation();
            if (pLoc == null) {
                continue;
            }
            if (origin.getWorld() != null && pLoc.getWorld() != null && !origin.getWorld().equals(pLoc.getWorld())) {
                continue;
            }
            double distSq = origin.distanceSquared(pLoc);
            if (distSq <= bestDistSq) {
                bestDistSq = distSq;
                nearest = player;
            }
        }
        return nearest;
    }

    private static boolean isSameWorldAndWithinSq(Location a, Location b, double maxDistSq) {
        if (a == null || b == null) {
            return false;
        }
        if (a.getWorld() != null && b.getWorld() != null && !a.getWorld().equals(b.getWorld())) {
            return false;
        }
        return a.distanceSquared(b) <= maxDistSq;
    }

    private static void damagePlayerSafely(Player player, double amount, LivingEntity source) {
        if (player == null || amount <= 0.0) {
            return;
        }
        player.damage(amount, source);
    }

    private int getCurrentRoundSafe() {
        GameSession session = context.getSession();
        return session != null ? session.getCurrentRound() : 1;
    }

    private com.zombies.model.Difficulty getCurrentDifficultySafe() {
        GameSession session = context.getSession();
        return session != null && session.getDifficulty() != null
                ? session.getDifficulty()
                : com.zombies.model.Difficulty.NORMAL;
    }
}
