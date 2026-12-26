package com.zombies.enemy;

import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.model.EnemyType;
import com.zombies.model.PlayerLifeState;
import com.zombies.model.PlayerSession;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityCombustByBlockEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.SlimeSplitEvent;
import org.bukkit.projectiles.ProjectileSource;

import java.util.Objects;

/**
 * Bukkit listener enforcing Dead End enemy rules:
 * - Cancels vanilla mob drops and XP.
 * - Cancels daylight burning and combustion of fire-immune mobs.
 * - Cancels friendly fire (enemy-vs-enemy and player-vs-player).
 * - Prevents targeting or damaging DOWNED/DEAD players.
 * - Cancels vanilla MagmaCube split on death (SlimeSplitEvent).
 * - Prevents terrain damage from enemy projectiles/explosions.
 * - Scales enemy attack damage, applies fire melee ignition, and triggers Skelefish Silverfish spawn.
 */
public class EnemyEventListener implements Listener {

    private final GameContext context;
    private final EnemyServiceImpl enemyService;

    public EnemyEventListener(GameContext context, EnemyServiceImpl enemyService) {
        this.context = Objects.requireNonNull(context, "context");
        this.enemyService = Objects.requireNonNull(enemyService, "enemyService");
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity == null) {
            return;
        }
        if (enemyService.isGameEnemy(entity) || enemyService.consumeRecentlyHandledDeath(entity.getUniqueId())) {
            event.getDrops().clear();
            event.setDroppedExp(0);
            if (enemyService.isGameEnemy(entity)) {
                enemyService.handleVanillaDeath(entity, entity.getKiller());
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityCombust(EntityCombustEvent event) {
        Entity entity = event.getEntity();
        if (!enemyService.isGameEnemy(entity)) {
            return;
        }
        EnemyType type = enemyService.getEnemyType(entity.getUniqueId());
        if (enemyService.getRegistry().isFireImmune(type)) {
            event.setCancelled(true);
            return;
        }
        // Cancel daylight combustion (non-entity, non-block combustion)
        if (!(event instanceof EntityCombustByEntityEvent) && !(event instanceof EntityCombustByBlockEvent)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        Entity victim = event.getEntity();
        Entity rawDamager = event.getDamager();
        Entity attacker = resolveAttacker(rawDamager);

        // Cancel player-vs-player friendly fire
        if (victim instanceof Player && attacker instanceof Player && !victim.equals(attacker)) {
            event.setCancelled(true);
            return;
        }

        // Cancel enemy-vs-enemy friendly fire
        if (enemyService.isGameEnemy(victim) && enemyService.isGameEnemy(attacker)) {
            event.setCancelled(true);
            return;
        }

        // Game enemy damaging a player
        if (victim instanceof Player && enemyService.isGameEnemy(attacker)) {
            Player targetPlayer = (Player) victim;
            if (!isPlayerAlive(targetPlayer)) {
                event.setCancelled(true);
                return;
            }
            TrackedEnemy tracked = enemyService.getTrackedEnemy(attacker.getUniqueId());
            if (tracked != null) {
                double scaledDamage = enemyService.getRegistry().resolveAttackDamage(
                        tracked.getType(), tracked.getRound(), tracked.getDifficulty());
                event.setDamage(scaledDamage);

                if (rawDamager instanceof Arrow && tracked.getType() == EnemyType.SKELEFISH) {
                    enemyService.getBossAbilityController().onSkelefishArrowHit(tracked, targetPlayer);
                } else if (!(rawDamager instanceof Projectile)) {
                    enemyService.getBossAbilityController().onMeleeHitPlayer(tracked, targetPlayer);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityTarget(EntityTargetLivingEntityEvent event) {
        if (!enemyService.isGameEnemy(event.getEntity())) {
            return;
        }
        LivingEntity target = event.getTarget();
        if (target == null) {
            return;
        }
        if (enemyService.isGameEnemy(target)) {
            event.setCancelled(true);
            return;
        }
        if (target instanceof Player && !isPlayerAlive((Player) target)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSlimeSplit(SlimeSplitEvent event) {
        if (enemyService.isGameEnemy(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        Entity entity = event.getEntity();
        Entity source = resolveAttacker(entity);
        if (enemyService.isGameEnemy(entity) || enemyService.isGameEnemy(source)) {
            event.blockList().clear();
        }
    }

    private static Entity resolveAttacker(Entity damager) {
        if (damager instanceof Projectile) {
            ProjectileSource shooter = ((Projectile) damager).getShooter();
            if (shooter instanceof Entity) {
                return (Entity) shooter;
            }
        }
        return damager;
    }

    private boolean isPlayerAlive(Player player) {
        GameSession session = context.getSession();
        if (session == null) {
            return true;
        }
        PlayerSession ps = session.getPlayerSession(player.getUniqueId());
        return ps == null || ps.getLifeState() == PlayerLifeState.ALIVE;
    }
}
