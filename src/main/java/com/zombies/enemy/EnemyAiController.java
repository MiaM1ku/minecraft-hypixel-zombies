package com.zombies.enemy;

import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.MechanicsService;
import com.zombies.api.UiService;
import com.zombies.model.EnemyType;
import com.zombies.model.PlayerLifeState;
import com.zombies.model.PlayerSession;
import com.zombies.model.Vec3;
import com.zombies.model.map.WindowDef;
import com.zombies.nms.NmsBridge;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Creature;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.Objects;

/**
 * Custom AI state machine for Dead End enemies:
 * - APPROACHING_WINDOW: navigates from outsideSpawn toward insideTarget, breaks 1 slab every 30 ticks
 *   via MechanicsService.damageWindowSlab until MechanicsService.isWindowPassable(windowId, isWolf) is true.
 * - CHASING_PLAYER: targets nearest ALIVE player (strictly ignoring DOWNED and DEAD players).
 * - Stuck-mob watchdog: 10s (200 ticks) outside nudge toward window; 15s (300 ticks) indoor re-path.
 */
public class EnemyAiController {

    public static final int SLAB_BREAK_INTERVAL_TICKS = 30;
    public static final int OUTSIDE_WATCHDOG_TICKS = 200; // 10 seconds
    public static final int INDOOR_WATCHDOG_TICKS = 300;  // 15 seconds
    public static final double WINDOW_BREAK_RANGE_SQUARED = 16.0; // 4.0 blocks
    public static final double PROGRESS_THRESHOLD_SQUARED = 0.25; // 0.5 blocks

    private final GameContext context;

    public EnemyAiController(GameContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    public void tick(TrackedEnemy enemy) {
        if (enemy == null || enemy.isDeathHandled()) {
            return;
        }
        LivingEntity entity = enemy.getEntity();
        if (entity == null || entity.isDead()) {
            return;
        }

        enemy.incrementTicksAlive();
        updateProgressWatchdog(enemy);
        emitAmbientParticles(enemy);

        if (enemy.getAiState() == AiState.APPROACHING_WINDOW) {
            tickApproachingWindow(enemy);
        } else {
            tickChasingPlayer(enemy);
        }
    }

    private void tickApproachingWindow(TrackedEnemy enemy) {
        WindowDef window = enemy.getAssignedWindow();
        if (window == null) {
            enemy.transitionToChase();
            tickChasingPlayer(enemy);
            return;
        }

        LivingEntity entity = enemy.getEntity();
        Location currentLoc = entity.getLocation();
        World world = currentLoc != null ? currentLoc.getWorld() : context.getArenaWorld();
        Location insideTarget = window.getInsideTarget().toLocation(world);
        boolean isWolf = enemy.getType() == EnemyType.ZOMBIE_WOLF;

        MechanicsService mechanics = context.getMechanics();
        boolean passable = mechanics == null || mechanics.isWindowPassable(window.getId(), isWolf);

        NmsBridge nms = context.getNms();
        if (passable) {
            enemy.transitionToChase();
            if (nms != null) {
                nms.navigateMobTo(entity, insideTarget, 1.0);
            }
            tickChasingPlayer(enemy);
            return;
        }

        // Navigate toward window opening
        if (nms != null && (enemy.getTicksAlive() == 1 || enemy.getTicksAlive() % 10 == 0)) {
            nms.navigateMobTo(entity, insideTarget, 1.0);
        }

        // Break 1 slab every 30 ticks while close to the window
        if (isNearWindow(currentLoc, window)) {
            enemy.incrementWindowBreakTicks();
            if (enemy.getWindowBreakTicks() >= SLAB_BREAK_INTERVAL_TICKS) {
                enemy.setWindowBreakTicks(0);
                mechanics.damageWindowSlab(window.getId());
                if (mechanics.isWindowPassable(window.getId(), isWolf)) {
                    enemy.transitionToChase();
                    if (nms != null) {
                        nms.navigateMobTo(entity, insideTarget, 1.0);
                    }
                    tickChasingPlayer(enemy);
                    return;
                }
            }
        }

        // 10s outside stuck-mob watchdog: nudge toward window opening
        if (enemy.getTicksWithoutProgress() >= OUTSIDE_WATCHDOG_TICKS) {
            enemy.setTicksWithoutProgress(0);
            nudgeToward(entity, insideTarget);
            if (nms != null) {
                nms.navigateMobTo(entity, insideTarget, 1.2);
            }
        }
    }

    private void tickChasingPlayer(TrackedEnemy enemy) {
        LivingEntity entity = enemy.getEntity();
        Player target = findNearestAlivePlayer(entity.getLocation());

        if (target == null) {
            if (entity instanceof Creature) {
                ((Creature) entity).setTarget(null);
            }
            enemy.incrementTicksInChase();
            return;
        }

        if (entity instanceof Creature) {
            ((Creature) entity).setTarget(target);
        }

        NmsBridge nms = context.getNms();
        double navSpeed = enemy.isEnraged() ? EnemyRegistry.ENDER_ENRAGE_SPEED_MULTIPLIER : 1.0;

        // 15s indoor stuck-mob watchdog: force re-path with higher speed multiplier
        if (enemy.getTicksWithoutProgress() >= INDOOR_WATCHDOG_TICKS) {
            enemy.setTicksWithoutProgress(0);
            if (nms != null && target.getLocation() != null) {
                nms.navigateMobTo(entity, target.getLocation(), Math.max(1.2, navSpeed));
            }
        } else if (nms != null && (enemy.getTicksInChase() == 0 || enemy.getTicksInChase() % 5 == 0)) {
            if (target.getLocation() != null) {
                nms.navigateMobTo(entity, target.getLocation(), navSpeed);
            }
        }

        enemy.incrementTicksInChase();
    }

    public Player findNearestAlivePlayer(Location origin) {
        GameSession session = context.getSession();
        if (session == null || origin == null) {
            return null;
        }
        List<Player> candidates = session.getAlivePlayers();
        if (candidates == null || candidates.isEmpty()) {
            return null;
        }

        Player nearest = null;
        double bestDistSq = Double.MAX_VALUE;
        for (Player player : candidates) {
            if (player == null || player.isDead()) {
                continue;
            }
            PlayerSession ps = session.getPlayerSession(player.getUniqueId());
            if (ps != null && ps.getLifeState() != PlayerLifeState.ALIVE) {
                continue;
            }
            Location playerLoc = player.getLocation();
            if (playerLoc == null) {
                continue;
            }
            if (origin.getWorld() != null && playerLoc.getWorld() != null
                    && !origin.getWorld().equals(playerLoc.getWorld())) {
                continue;
            }
            double distSq = origin.distanceSquared(playerLoc);
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                nearest = player;
            }
        }
        return nearest;
    }

    private boolean isNearWindow(Location currentLoc, WindowDef window) {
        if (currentLoc == null || window == null) {
            return false;
        }
        Vec3 center = window.getCenter();
        if (center.distanceSquared(currentLoc) <= WINDOW_BREAK_RANGE_SQUARED) {
            return true;
        }
        return window.getOutsideSpawn().distanceSquared(currentLoc) <= WINDOW_BREAK_RANGE_SQUARED;
    }

    private void updateProgressWatchdog(TrackedEnemy enemy) {
        Location current = enemy.getEntity().getLocation();
        if (current == null) {
            return;
        }
        Location last = enemy.getLastProgressLocation();
        if (last == null
                || (last.getWorld() != null && current.getWorld() != null && !last.getWorld().equals(current.getWorld()))) {
            enemy.setLastProgressLocation(current);
            enemy.setTicksWithoutProgress(0);
            return;
        }
        if (current.distanceSquared(last) >= PROGRESS_THRESHOLD_SQUARED) {
            enemy.setLastProgressLocation(current);
            enemy.setTicksWithoutProgress(0);
        } else {
            enemy.incrementTicksWithoutProgress();
        }
    }

    private void nudgeToward(LivingEntity entity, Location target) {
        Location current = entity.getLocation();
        if (current == null || target == null) {
            return;
        }
        Vector diff = target.toVector().subtract(current.toVector());
        if (diff.lengthSquared() > 1e-4) {
            diff.normalize().multiply(0.35);
            diff.setY(Math.max(0.1, Math.min(0.35, diff.getY())));
            entity.setVelocity(diff);
        }
    }

    private void emitAmbientParticles(TrackedEnemy enemy) {
        if (enemy.getTicksAlive() % 10 != 0) {
            return;
        }
        UiService ui = context.getUi();
        Location loc = enemy.getEntity().getLocation();
        if (ui == null || loc == null) {
            return;
        }
        Location headLoc = loc.clone().add(0.0, 1.6, 0.0);
        switch (enemy.getType()) {
            case EMPOWERED_ZOMBIE:
                ui.spawnParticle(headLoc, "SMOKE_NORMAL", 0.25f, 0.2f, 0.25f, 0.01f, 3);
                break;
            case FIRE_ZOMBIE:
            case MAGMA_ZOMBIE:
            case INFERNO_BOSS:
                ui.spawnParticle(headLoc, "DRIP_LAVA", 0.3f, 0.3f, 0.3f, 0.02f, 3);
                break;
            case BOMBIE_BOSS:
            case LIL_BOMBIE:
                ui.spawnParticle(headLoc, "SMOKE_NORMAL", 0.2f, 0.2f, 0.2f, 0.02f, 2);
                break;
            default:
                break;
        }
    }
}
