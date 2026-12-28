package com.zombies.weapon;

import com.zombies.api.EnemyService;
import com.zombies.api.GameContext;
import com.zombies.api.UiService;
import com.zombies.model.EnemyType;
import com.zombies.model.PerkId;
import com.zombies.model.PlayerSession;
import com.zombies.model.Vec3;
import com.zombies.model.map.DeadEndMapData;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.Zombie;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * 0.25-block step hitscan raycaster with window slab pass-through, AABB headshot detection,
 * Shotgun spread, Sniper/Elder pierce, Rocket Launcher AoE, Zombie Zapper chain lightning,
 * perk bullet effects, and Lobby Practice Dummy hit feedback.
 */
public class HitscanRaycaster {

    public static final double STEP_SIZE = 0.25;
    public static final int PARTICLE_STEP_INTERVAL = 4; // 4 * 0.25 = 1.0 block
    public static final double HITBOX_HALF_WIDTH = 0.42;
    public static final double ADULT_HEIGHT = 1.95;
    public static final double BABY_HEIGHT = 1.0;
    public static final double WOLF_HEIGHT = 0.85;
    public static final double ADULT_HEADSHOT_OFFSET = 1.35;
    public static final double BABY_HEADSHOT_OFFSET = 0.60;
    public static final double WOLF_HEADSHOT_OFFSET = 0.55;

    private final GameContext context;
    private final Random random;

    public HitscanRaycaster(GameContext context) {
        this(context, new Random());
    }

    public HitscanRaycaster(GameContext context, Random random) {
        this.context = context;
        this.random = random != null ? random : new Random();
    }

    /**
     * Fires all burst rounds / pellets for one trigger pull and resolves hits, particles, and effects.
     *
     * @return total number of enemy/dummy hits landed across this shot
     */
    public int fireWeapon(
            Player shooter,
            PlayerSession session,
            WeaponStats stats,
            int shotsInBurst,
            boolean practiceMode) {
        Location eye = shooter.getEyeLocation();
        if (eye == null || eye.getDirection() == null) {
            return 0;
        }
        Vector baseDir = eye.getDirection().clone();
        if (baseDir.lengthSquared() < 1e-9) {
            baseDir = new Vector(0, 0, 1);
        } else {
            baseDir.normalize();
        }

        boolean hasFlameBullets = session != null && session.hasPerk(PerkId.FLAME_BULLETS);
        boolean hasFrozenBullets = session != null && session.hasPerk(PerkId.FROZEN_BULLETS);

        int totalHits = 0;
        int pellets = Math.max(1, stats.getPelletsPerShot());
        int bursts = Math.max(1, shotsInBurst);

        for (int b = 0; b < bursts; b++) {
            for (int p = 0; p < pellets; p++) {
                Vector rayDir = pellets > 1
                        ? computeSpreadDirection(baseDir, stats.getSpreadAngle(), p, pellets)
                        : baseDir;

                RaycastResult result = traceRay(eye, rayDir, stats, practiceMode);
                totalHits += resolveRaycastResult(
                        shooter,
                        session,
                        stats,
                        result,
                        hasFlameBullets,
                        hasFrozenBullets,
                        practiceMode);
            }
        }
        return totalHits;
    }

    /**
     * Marches a single ray in 0.25-block steps from eye location, stopping on solid opaque blocks.
     */
    public RaycastResult traceRay(Location eye, Vector direction, WeaponStats stats, boolean practiceMode) {
        World world = eye.getWorld();
        UiService ui = context.getUi();
        EnemyService enemies = context.getEnemies();
        Collection<LivingEntity> aliveEnemies = (!practiceMode && enemies != null)
                ? enemies.getAliveEnemies()
                : null;

        List<HitRecord> hits = new ArrayList<HitRecord>();
        Set<UUID> hitIds = new HashSet<UUID>();
        boolean hitPracticeDummy = false;
        boolean practiceDummyHeadshot = false;
        Location impactLocation = eye.clone();

        int maxSteps = (int) Math.floor(stats.getRange() / STEP_SIZE);
        int pierceLimit = stats.getSplashRadius() > 0.0 ? 1 : Math.max(1, stats.getPierceCount());

        double ox = eye.getX();
        double oy = eye.getY();
        double oz = eye.getZ();
        double dx = direction.getX();
        double dy = direction.getY();
        double dz = direction.getZ();

        // Hypixel Zombies vanilla wallbang mechanic:
        // If the FIRST non-air/non-barrier block along the ray is an incomplete (non-full-cube) block
        // (slab, stair, fence, bars, pane, sign, button, carpet, chest, etc.), the ray penetrates
        // completely through all subsequent blocks along the entire path.
        boolean firstNonAirBlockSeen = false;
        boolean fullWallbangPenetration = false;

        for (int step = 1; step <= maxSteps; step++) {
            double dist = step * STEP_SIZE;
            double px = ox + dx * dist;
            double py = oy + dy * dist;
            double pz = oz + dz * dist;
            Location point = new Location(world, px, py, pz);
            impactLocation = point;

            if (ui != null && stats.getTrailParticle() != null && step >= 2 && (step % PARTICLE_STEP_INTERVAL == 0)) {
                ui.spawnParticle(point, stats.getTrailParticle(), 0.0F, 0.0F, 0.0F, 0.0F, 1);
            }

            if (world != null && !fullWallbangPenetration) {
                Block block = world.getBlockAt((int) Math.floor(px), (int) Math.floor(py), (int) Math.floor(pz));
                if (block != null) {
                    Material type = block.getType();
                    if (type != null && type != Material.AIR && type != Material.BARRIER) {
                        if (!firstNonAirBlockSeen) {
                            firstNonAirBlockSeen = true;
                            if (isIncompleteBlock(block)) {
                                fullWallbangPenetration = true;
                            } else {
                                break;
                            }
                        } else {
                            break;
                        }
                    }
                }
            }

            if (practiceMode) {
                PracticeHit practiceHit = checkPracticeDummyHit(world, px, py, pz);
                if (practiceHit != null) {
                    hitPracticeDummy = true;
                    practiceDummyHeadshot = practiceHit.headshot;
                    break;
                }
                continue;
            }

            if (aliveEnemies != null && !aliveEnemies.isEmpty()) {
                for (LivingEntity enemy : aliveEnemies) {
                    if (enemy == null || enemy.isDead() || hitIds.contains(enemy.getUniqueId())) {
                        continue;
                    }
                    Location eLoc = enemy.getLocation();
                    if (eLoc == null) {
                        continue;
                    }
                    double height = getEntityHitboxHeight(enemy);
                    if (isPointInHitbox(px, py, pz, eLoc.getX(), eLoc.getY(), eLoc.getZ(), HITBOX_HALF_WIDTH, height)) {
                        boolean headshot = isHeadshot(py, eLoc.getY(), isBabyEntity(enemy), enemy instanceof Wolf);
                        hitIds.add(enemy.getUniqueId());
                        hits.add(new HitRecord(enemy, point, headshot, dist));
                        if (hits.size() >= pierceLimit) {
                            return new RaycastResult(hits, impactLocation, false, false);
                        }
                    }
                }
            }
        }

        return new RaycastResult(hits, impactLocation, hitPracticeDummy, practiceDummyHeadshot);
    }

    private int resolveRaycastResult(
            Player shooter,
            PlayerSession session,
            WeaponStats stats,
            RaycastResult result,
            boolean hasFlameBullets,
            boolean hasFrozenBullets,
            boolean practiceMode) {
        UiService ui = context.getUi();
        EnemyService enemies = context.getEnemies();

        if (practiceMode) {
            if (result.isHitPracticeDummy()) {
                if (ui != null) {
                    float pitch = result.isPracticeDummyHeadshot() ? 2.0F : 1.492F;
                    ui.playSoundForPlayer(shooter, "random.successful_hit", 1.0F, pitch);
                    ui.playSound(result.getImpactLocation(), "mob.zombie.hurt", 1.0F, 1.0F);
                    ui.spawnParticle(result.getImpactLocation(), "CRIT", 0.2F, 0.2F, 0.2F, 0.1F, 8);
                    ui.sendActionBar(shooter, result.isPracticeDummyHeadshot()
                            ? "\u00a7cPractice Dummy \u00a77- \u00a7e\u00a7lHEADSHOT!"
                            : "\u00a7cPractice Dummy \u00a77- \u00a7aHit!");
                }
                return 1;
            }
            return 0;
        }

        if (enemies == null) {
            return 0;
        }

        // Rocket Launcher explosive AoE splash at impact location
        if (stats.getSplashRadius() > 0.0) {
            return resolveSplashDamage(shooter, session, stats, result, hasFlameBullets, hasFrozenBullets);
        }

        if (result.getHits().isEmpty()) {
            return 0;
        }

        int landedHits = 0;
        boolean anyHeadshot = false;

        for (HitRecord hit : result.getHits()) {
            LivingEntity entity = hit.getEntity();
            UUID entityId = entity.getUniqueId();
            EnemyType type = enemies.getEnemyType(entityId);
            double effectiveDamage = WeaponRegistry.computeEffectiveDamage(stats, type);
            boolean fireBonus = hasFlameBullets || stats.isIgnitesTarget();

            boolean processed = enemies.damageEnemy(
                    entityId,
                    shooter,
                    effectiveDamage,
                    hit.isHeadshot(),
                    stats.getWeaponId(),
                    fireBonus);

            if (processed) {
                landedHits++;
                if (hit.isHeadshot()) {
                    anyHeadshot = true;
                }
                if (session != null) {
                    session.incrementShotsHit();
                    if (hit.isHeadshot()) {
                        session.incrementHeadshots();
                    }
                }
                applyOnHitEffects(entityId, type, hit.getHitPoint(), stats, hasFlameBullets, hasFrozenBullets);

                // Zombie Zapper chain lightning from primary hit
                if (stats.getChainTargets() > 1) {
                    landedHits += resolveChainLightning(
                            shooter,
                            session,
                            entity,
                            stats,
                            hasFlameBullets,
                            hasFrozenBullets);
                }
            }
        }

        if (landedHits > 0 && ui != null) {
            float pitch = anyHeadshot ? 2.0F : 1.492F;
            ui.playSoundForPlayer(shooter, "random.successful_hit", 1.0F, pitch);
        }
        return landedHits;
    }

    private int resolveSplashDamage(
            Player shooter,
            PlayerSession session,
            WeaponStats stats,
            RaycastResult result,
            boolean hasFlameBullets,
            boolean hasFrozenBullets) {
        Location center = result.getImpactLocation();
        EnemyService enemies = context.getEnemies();
        UiService ui = context.getUi();

        if (ui != null && center != null) {
            ui.spawnParticle(center, "EXPLOSION_LARGE", 0.3F, 0.3F, 0.3F, 0.0F, 3);
            ui.playSound(center, "random.explode", 1.0F, 1.0F);
        }

        if (center == null || enemies == null) {
            return 0;
        }

        double radiusSq = stats.getSplashRadius() * stats.getSplashRadius();
        int hits = 0;
        Collection<LivingEntity> alive = new ArrayList<LivingEntity>(enemies.getAliveEnemies());
        for (LivingEntity enemy : alive) {
            if (enemy == null || enemy.isDead() || enemy.getLocation() == null) {
                continue;
            }
            if (enemy.getLocation().distanceSquared(center) <= radiusSq) {
                UUID entityId = enemy.getUniqueId();
                EnemyType type = enemies.getEnemyType(entityId);
                double dmg = WeaponRegistry.computeEffectiveDamage(stats, type);
                boolean fireBonus = hasFlameBullets || stats.isIgnitesTarget();
                if (enemies.damageEnemy(entityId, shooter, dmg, false, stats.getWeaponId(), fireBonus)) {
                    hits++;
                    if (session != null) {
                        session.incrementShotsHit();
                    }
                    applyOnHitEffects(entityId, type, enemy.getLocation(), stats, hasFlameBullets, hasFrozenBullets);
                }
            }
        }
        if (hits > 0 && ui != null) {
            ui.playSoundForPlayer(shooter, "random.successful_hit", 1.0F, 1.492F);
        }
        return hits;
    }

    private int resolveChainLightning(
            Player shooter,
            PlayerSession session,
            LivingEntity primaryTarget,
            WeaponStats stats,
            boolean hasFlameBullets,
            boolean hasFrozenBullets) {
        EnemyService enemies = context.getEnemies();
        UiService ui = context.getUi();
        if (enemies == null || primaryTarget.getLocation() == null) {
            return 0;
        }

        int maxAdditional = stats.getChainTargets() - 1;
        if (maxAdditional <= 0) {
            return 0;
        }

        final Location origin = primaryTarget.getLocation();
        double chainRadiusSq = stats.getChainRadius() * stats.getChainRadius();
        List<LivingEntity> candidates = new ArrayList<LivingEntity>();
        for (LivingEntity candidate : enemies.getAliveEnemies()) {
            if (candidate == null || candidate.isDead()
                    || candidate.getUniqueId().equals(primaryTarget.getUniqueId())
                    || candidate.getLocation() == null) {
                continue;
            }
            if (candidate.getLocation().distanceSquared(origin) <= chainRadiusSq) {
                candidates.add(candidate);
            }
        }

        candidates.sort(new Comparator<LivingEntity>() {
            @Override
            public int compare(LivingEntity a, LivingEntity b) {
                return Double.compare(
                        a.getLocation().distanceSquared(origin),
                        b.getLocation().distanceSquared(origin));
            }
        });

        int chained = 0;
        Location prevLoc = origin.clone().add(0, 1.0, 0);
        for (LivingEntity target : candidates) {
            if (chained >= maxAdditional) {
                break;
            }
            UUID targetId = target.getUniqueId();
            EnemyType type = enemies.getEnemyType(targetId);
            double dmg = WeaponRegistry.computeEffectiveDamage(stats, type);
            boolean fireBonus = hasFlameBullets || stats.isIgnitesTarget();
            if (enemies.damageEnemy(targetId, shooter, dmg, false, stats.getWeaponId(), fireBonus)) {
                chained++;
                if (session != null) {
                    session.incrementShotsHit();
                }
                Location targetLoc = target.getLocation().clone().add(0, 1.0, 0);
                spawnArcParticles(prevLoc, targetLoc, "CRIT_MAGIC");
                applyOnHitEffects(targetId, type, targetLoc, stats, hasFlameBullets, hasFrozenBullets);
                prevLoc = targetLoc;
            }
        }

        if (chained > 0 && ui != null) {
            ui.playSound(origin, "mob.zombie.metal", 1.0F, 2.0F);
        }
        return chained;
    }

    private void applyOnHitEffects(
            UUID entityId,
            EnemyType type,
            Location hitLoc,
            WeaponStats stats,
            boolean hasFlameBullets,
            boolean hasFrozenBullets) {
        EnemyService enemies = context.getEnemies();
        UiService ui = context.getUi();
        if (enemies == null) {
            return;
        }

        // Flame Bullets perk or Flamethrower ignition
        if ((hasFlameBullets || stats.isIgnitesTarget()) && !WeaponRegistry.isFireResistantForIgnition(type)) {
            enemies.igniteEnemy(entityId, 80);
            if (ui != null && hitLoc != null) {
                ui.spawnParticle(hitLoc, "DRIP_LAVA", 0.2F, 0.2F, 0.2F, 0.0F, 3);
            }
        }

        // Frozen Bullets perk: Slowness II (-25% speed) for 24 ticks (1.2s)
        if (hasFrozenBullets) {
            enemies.applySlowEffect(entityId, 24, 1);
        }

        // Elder Gun: Slowness IV (amplifier 3) for 1.5s (30 ticks), except Ender Zombie
        if (stats.isStunsTarget() && type != EnemyType.ENDER_ZOMBIE) {
            enemies.applySlowEffect(entityId, 30, 3);
        }

        // Blow Dart: Poison II (amplifier 1) + Slowness II (amplifier 1)
        if (stats.isPoisonsTarget()) {
            enemies.applyPoisonEffect(entityId, 60, 1);
            enemies.applySlowEffect(entityId, 40, 1);
        }
    }

    private void spawnArcParticles(Location from, Location to, String particle) {
        UiService ui = context.getUi();
        if (ui == null || from == null || to == null) {
            return;
        }
        double dist = from.distance(to);
        int steps = Math.max(2, (int) Math.ceil(dist * 2.0));
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            double x = from.getX() + (to.getX() - from.getX()) * t;
            double y = from.getY() + (to.getY() - from.getY()) * t;
            double z = from.getZ() + (to.getZ() - from.getZ()) * t;
            ui.spawnParticle(new Location(from.getWorld(), x, y, z), particle, 0.0F, 0.0F, 0.0F, 0.0F, 1);
        }
    }

    private PracticeHit checkPracticeDummyHit(World world, double px, double py, double pz) {
        double dummyHalfWidth = 0.55;
        UiService ui = context.getUi();
        if (world != null && ui != null) {
            Collection<Entity> entities = world.getEntities();
            if (entities != null) {
                for (Entity entity : entities) {
                    if (entity != null && ui.isPracticeDummy(entity) && entity.getLocation() != null) {
                        Location loc = entity.getLocation();
                        if (isPointInHitbox(px, py, pz, loc.getX(), loc.getY(), loc.getZ(),
                                dummyHalfWidth, ADULT_HEIGHT)) {
                            boolean headshot = isHeadshot(py, loc.getY(), false, false);
                            return new PracticeHit(headshot);
                        }
                    }
                }
            }
        }
        DeadEndMapData mapData = context.getMapData();
        if (mapData != null && mapData.getPracticeDummyPos() != null) {
            Vec3 pos = mapData.getPracticeDummyPos();
            if (isPointInHitbox(px, py, pz, pos.getX(), pos.getY(), pos.getZ(),
                    dummyHalfWidth, ADULT_HEIGHT)) {
                boolean headshot = isHeadshot(py, pos.getY(), false, false);
                return new PracticeHit(headshot);
            }
        }
        return null;
    }

    /**
     * Returns true if the block is an incomplete (non-full-cube) 1.8 block.
     * In Hypixel Zombies, hitting any incomplete block as the first non-air block on the ray
     * enables full penetration through all subsequent blocks along the entire ray.
     */
    public static boolean isIncompleteBlock(Block block) {
        if (block == null) {
            return false;
        }
        Material type = block.getType();
        if (type == null || type == Material.AIR || type == Material.BARRIER) {
            return false;
        }
        if (!type.isSolid()) {
            return true;
        }
        // Full 1x1x1 transparent/non-occluding cubes are still complete blocks
        switch (type) {
            case GLASS:
            case STAINED_GLASS:
            case ICE:
            case PACKED_ICE:
            case LEAVES:
            case LEAVES_2:
            case GLOWSTONE:
            case SEA_LANTERN:
            case TNT:
            case SLIME_BLOCK:
            case BEACON:
            case MOB_SPAWNER:
            case PISTON_BASE:
            case PISTON_STICKY_BASE:
            case REDSTONE_BLOCK:
            case REDSTONE_LAMP_OFF:
            case REDSTONE_LAMP_ON:
            case DOUBLE_STEP:
            case WOOD_DOUBLE_STEP:
            case DOUBLE_STONE_SLAB2:
                return false;
            case SOUL_SAND:
            case SOIL:
                return true;
            default:
                break;
        }
        // Any remaining non-occluding solid block in MC 1.8 is an incomplete block
        // (slabs, stairs, fences, gates, cobble walls, iron bars, glass panes, chests, anvils,
        // hoppers, enchanting tables, skulls, doors, trapdoors, signs, carpets, beds, daylight sensors, etc.)
        return !type.isOccluding();
    }

    /**
     * Determines whether a single block would block a ray when it is the first non-air block encountered.
     */
    public static boolean isBlockBlocking(Block block, double rayY) {
        if (block == null) {
            return false;
        }
        Material type = block.getType();
        if (type == null || type == Material.AIR || type == Material.BARRIER) {
            return false;
        }
        return !isIncompleteBlock(block);
    }

    public static boolean isPointInHitbox(
            double px, double py, double pz,
            double ex, double ey, double ez,
            double halfWidth, double height) {
        return Math.abs(px - ex) <= halfWidth
                && Math.abs(pz - ez) <= halfWidth
                && py >= ey
                && py <= ey + height;
    }

    public static boolean isHeadshot(double hitY, double entityY, boolean baby, boolean wolf) {
        if (wolf) {
            return hitY >= entityY + WOLF_HEADSHOT_OFFSET;
        }
        if (baby) {
            return hitY >= entityY + BABY_HEADSHOT_OFFSET;
        }
        return hitY >= entityY + ADULT_HEADSHOT_OFFSET;
    }

    public static double getEntityHitboxHeight(LivingEntity entity) {
        if (entity instanceof Wolf) {
            return WOLF_HEIGHT;
        }
        if (isBabyEntity(entity)) {
            return BABY_HEIGHT;
        }
        return ADULT_HEIGHT;
    }

    public static boolean isBabyEntity(LivingEntity entity) {
        if (entity instanceof Zombie) {
            return ((Zombie) entity).isBaby();
        }
        if (entity instanceof Ageable) {
            return !((Ageable) entity).isAdult();
        }
        return false;
    }

    /**
     * Computes a spread-perturbed unit vector within the weapon's cone around baseDir.
     */
    public Vector computeSpreadDirection(Vector baseDir, double spreadAngle, int pelletIndex, int totalPellets) {
        if (spreadAngle <= 0.0) {
            return baseDir.clone();
        }
        Vector upRef = Math.abs(baseDir.getY()) > 0.95 ? new Vector(1, 0, 0) : new Vector(0, 1, 0);
        Vector right = baseDir.clone().crossProduct(upRef).normalize();
        Vector up = right.clone().crossProduct(baseDir).normalize();

        // Keep center pellet straight on pellet 0, spread others in rings with jitter
        if (pelletIndex == 0) {
            return baseDir.clone().normalize();
        }
        double angle = ((2.0 * Math.PI * (pelletIndex - 1)) / Math.max(1, totalPellets - 1))
                + (random.nextDouble() - 0.5) * 0.25;
        double radius = spreadAngle * (0.35 + 0.65 * random.nextDouble());
        double offsetRight = Math.cos(angle) * radius;
        double offsetUp = Math.sin(angle) * radius;

        Vector result = baseDir.clone()
                .add(right.multiply(offsetRight))
                .add(up.multiply(offsetUp));
        return result.normalize();
    }

    private static final class PracticeHit {
        private final boolean headshot;

        private PracticeHit(boolean headshot) {
            this.headshot = headshot;
        }
    }

    public static final class HitRecord {
        private final LivingEntity entity;
        private final Location hitPoint;
        private final boolean headshot;
        private final double distance;

        public HitRecord(LivingEntity entity, Location hitPoint, boolean headshot, double distance) {
            this.entity = entity;
            this.hitPoint = hitPoint;
            this.headshot = headshot;
            this.distance = distance;
        }

        public LivingEntity getEntity() {
            return entity;
        }

        public Location getHitPoint() {
            return hitPoint;
        }

        public boolean isHeadshot() {
            return headshot;
        }

        public double getDistance() {
            return distance;
        }
    }

    public static final class RaycastResult {
        private final List<HitRecord> hits;
        private final Location impactLocation;
        private final boolean hitPracticeDummy;
        private final boolean practiceDummyHeadshot;

        public RaycastResult(
                List<HitRecord> hits,
                Location impactLocation,
                boolean hitPracticeDummy,
                boolean practiceDummyHeadshot) {
            this.hits = hits;
            this.impactLocation = impactLocation;
            this.hitPracticeDummy = hitPracticeDummy;
            this.practiceDummyHeadshot = practiceDummyHeadshot;
        }

        public List<HitRecord> getHits() {
            return hits;
        }

        public Location getImpactLocation() {
            return impactLocation;
        }

        public boolean isHitPracticeDummy() {
            return hitPracticeDummy;
        }

        public boolean isPracticeDummyHeadshot() {
            return practiceDummyHeadshot;
        }
    }
}
