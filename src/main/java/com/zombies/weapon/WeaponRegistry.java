package com.zombies.weapon;

import com.zombies.model.EnemyType;
import com.zombies.model.WeaponId;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Authoritative Dead End stats registry for all 13 weapons and their Ultimate tiers.
 */
public final class WeaponRegistry {

    private static final Map<WeaponId, List<WeaponStats>> STATS_BY_WEAPON =
            new EnumMap<WeaponId, List<WeaponStats>>(WeaponId.class);

    private static final List<WeaponId> LUCKY_CHEST_POOL;

    static {
        // 1. Knife (Base + Ultimate Smite II)
        register(WeaponId.KNIFE,
                WeaponStats.builder(WeaponId.KNIFE, 0, Material.IRON_SWORD, "\u00a7aKnife")
                        .description("Basic melee weapon. It is not recommended to use this regularly.")
                        .damage(6.0)
                        .ammo(0, 0)
                        .timing(0.50, 0.0)
                        .gold(10, 10)
                        .range(4.0)
                        .melee(1, 0, 0.0)
                        .fx("random.bow", 1.0F, 1.0F, null)
                        .build(),
                WeaponStats.builder(WeaponId.KNIFE, 1, Material.IRON_SWORD, "\u00a7a\u00a7lKnife Ultimate")
                        .description("Upgraded melee weapon with Smite II.")
                        .damage(6.0)
                        .ammo(0, 0)
                        .timing(0.50, 0.0)
                        .gold(10, 10)
                        .range(4.0)
                        .melee(1, 0, 5.0)
                        .fx("random.bow", 1.0F, 1.0F, null)
                        .build());

        // 2. The Puncher (Lucky Chest melee: AoE 3/5 mobs, 5s/3s heavy knockback cooldown)
        register(WeaponId.THE_PUNCHER,
                WeaponStats.builder(WeaponId.THE_PUNCHER, 0, Material.BLAZE_ROD, "\u00a76The Puncher")
                        .description("Knocks back nearby zombies in an area of effect.")
                        .damage(6.0)
                        .ammo(0, 0)
                        .timing(0.50, 0.0)
                        .gold(10, 10)
                        .range(4.0)
                        .melee(3, 100, 0.0)
                        .fx("mob.irongolem.throw", 1.0F, 1.0F, "EXPLOSION_NORMAL")
                        .build(),
                WeaponStats.builder(WeaponId.THE_PUNCHER, 1, Material.BLAZE_ROD, "\u00a76\u00a7lThe Puncher Ultimate")
                        .description("Knocks back up to 5 nearby zombies every 3 seconds.")
                        .damage(6.0)
                        .ammo(0, 0)
                        .timing(0.50, 0.0)
                        .gold(10, 10)
                        .range(4.0)
                        .melee(5, 60, 0.0)
                        .fx("mob.irongolem.throw", 1.0F, 1.0F, "EXPLOSION_NORMAL")
                        .build());

        // 3. Pistol (Starter + 2-round burst Ultimate)
        register(WeaponId.PISTOL,
                WeaponStats.builder(WeaponId.PISTOL, 0, Material.WOOD_HOE, "\u00a76Pistol")
                        .description("Standard starter firearm.")
                        .damage(6.0)
                        .bulletsPerBurst(1)
                        .ammo(300, 10)
                        .timing(0.50, 1.5)
                        .gold(10, 15)
                        .fx("mob.irongolem.hit", 1.0F, 2.492F, "CRIT")
                        .build(),
                WeaponStats.builder(WeaponId.PISTOL, 1, Material.WOOD_HOE, "\u00a76\u00a7lPistol Ultimate")
                        .description("Fires a 2-round burst per shot.")
                        .damage(6.0)
                        .bulletsPerBurst(2)
                        .ammo(450, 14)
                        .timing(0.40, 1.0)
                        .gold(10, 15)
                        .fx("mob.irongolem.hit", 1.0F, 2.492F, "CRIT")
                        .build());

        // 4. Shotgun (10-pellet spread)
        register(WeaponId.SHOTGUN,
                WeaponStats.builder(WeaponId.SHOTGUN, 0, Material.IRON_HOE, "\u00a76Shotgun")
                        .description("Fires 10 pellets in a spread cone.")
                        .damage(4.5)
                        .pelletsPerShot(10, 0.14)
                        .ammo(65, 5)
                        .timing(1.40, 1.5)
                        .gold(8, 12)
                        .fx("random.explode", 1.0F, 2.492F, "SMOKE_LARGE")
                        .build(),
                WeaponStats.builder(WeaponId.SHOTGUN, 1, Material.IRON_HOE, "\u00a76\u00a7lShotgun Ultimate")
                        .description("Fires 10 pellets with faster fire rate and reload.")
                        .damage(4.5)
                        .pelletsPerShot(10, 0.14)
                        .ammo(80, 5)
                        .timing(1.00, 1.0)
                        .gold(8, 12)
                        .fx("random.explode", 1.0F, 2.492F, "SMOKE_LARGE")
                        .build());

        // 5. Rifle (Replay-verified 288/315 ammo, 32/35 clip)
        register(WeaponId.RIFLE,
                WeaponStats.builder(WeaponId.RIFLE, 0, Material.STONE_HOE, "\u00a76Rifle")
                        .description("Rapid-fire automatic rifle.")
                        .damage(6.0)
                        .ammo(288, 32)
                        .timing(0.20, 1.5)
                        .gold(7, 10)
                        .fx("fireworks.largeblast", 1.0F, 2.492F, "FIREWORKS_SPARK")
                        .build(),
                WeaponStats.builder(WeaponId.RIFLE, 1, Material.STONE_HOE, "\u00a76\u00a7lRifle Ultimate")
                        .description("Higher damage automatic rifle with faster reload.")
                        .damage(8.0)
                        .ammo(315, 35)
                        .timing(0.20, 1.0)
                        .gold(7, 10)
                        .fx("fireworks.largeblast", 1.0F, 2.492F, "FIREWORKS_SPARK")
                        .build());

        // 6. Sniper (Replay-verified 30/40 dmg, 1.00s fire rate, 2-enemy pierce)
        register(WeaponId.SNIPER,
                WeaponStats.builder(WeaponId.SNIPER, 0, Material.WOOD_SPADE, "\u00a76Sniper")
                        .description("High-damage penetrating sniper rifle.")
                        .damage(30.0)
                        .ammo(40, 4)
                        .timing(1.00, 2.0)
                        .gold(30, 45)
                        .pierceCount(2)
                        .fx("fireworks.blast_far", 1.0F, 0.492F, "FIREWORKS_SPARK")
                        .build(),
                WeaponStats.builder(WeaponId.SNIPER, 1, Material.WOOD_SPADE, "\u00a76\u00a7lSniper Ultimate")
                        .description("Penetrates up to 2 enemies with devastating damage.")
                        .damage(40.0)
                        .ammo(60, 5)
                        .timing(1.00, 1.5)
                        .gold(30, 45)
                        .pierceCount(2)
                        .fx("fireworks.blast_far", 1.0F, 0.492F, "FIREWORKS_SPARK")
                        .build());

        // 7. Rocket Launcher (AoE radius 4.0)
        register(WeaponId.ROCKET_LAUNCHER,
                WeaponStats.builder(WeaponId.ROCKET_LAUNCHER, 0, Material.GOLD_SPADE, "\u00a76Rocket Launcher")
                        .description("Fires explosive rockets dealing AoE damage.")
                        .damage(15.0)
                        .ammo(20, 4)
                        .timing(2.00, 3.0)
                        .gold(20, 30)
                        .splashRadius(4.0)
                        .fx("random.explode", 1.0F, 1.0F, "EXPLOSION_LARGE")
                        .build(),
                WeaponStats.builder(WeaponId.ROCKET_LAUNCHER, 1, Material.GOLD_SPADE, "\u00a76\u00a7lRocket Launcher Ultimate")
                        .description("High-yield explosive rockets with faster reload.")
                        .damage(20.0)
                        .ammo(32, 4)
                        .timing(1.50, 2.0)
                        .gold(20, 30)
                        .splashRadius(4.0)
                        .fx("random.explode", 1.0F, 1.0F, "EXPLOSION_LARGE")
                        .build());

        // 8. Zombie Zapper (4/5 chain within 5 blocks)
        register(WeaponId.ZOMBIE_ZAPPER,
                WeaponStats.builder(WeaponId.ZOMBIE_ZAPPER, 0, Material.DIAMOND_PICKAXE, "\u00a76Zombie Zapper")
                        .description("Electrifies nearby enemies on hit.")
                        .damage(12.0)
                        .ammo(100, 10)
                        .timing(0.50, 2.0)
                        .gold(15, 20)
                        .chain(4, 5.0)
                        .fx("fire.ignite", 1.0F, 0.492F, "CRIT_MAGIC")
                        .build(),
                WeaponStats.builder(WeaponId.ZOMBIE_ZAPPER, 1, Material.DIAMOND_PICKAXE, "\u00a76\u00a7lZombie Zapper Ultimate")
                        .description("Chains lightning across up to 5 enemies.")
                        .damage(18.0)
                        .ammo(120, 10)
                        .timing(0.50, 1.5)
                        .gold(15, 20)
                        .chain(5, 5.0)
                        .fx("fire.ignite", 1.0F, 0.492F, "CRIT_MAGIC")
                        .build());

        // 9. Elder Gun (Pierces + Slowness IV 1.5s stun except Ender Zombie)
        register(WeaponId.ELDER_GUN,
                WeaponStats.builder(WeaponId.ELDER_GUN, 0, Material.SHEARS, "\u00a76Elder Gun")
                        .description("Pierces enemies and stuns them with Slowness IV.")
                        .damage(15.0)
                        .ammo(60, 4)
                        .timing(0.90, 2.0)
                        .gold(20, 30)
                        .pierceCount(5)
                        .stunsTarget(true)
                        .fx("ambient.weather.thunder", 1.0F, 2.0F, "CRIT_MAGIC")
                        .build(),
                WeaponStats.builder(WeaponId.ELDER_GUN, 1, Material.SHEARS, "\u00a76\u00a7lElder Gun Ultimate")
                        .description("High-damage piercing beam that stuns enemies.")
                        .damage(20.0)
                        .ammo(100, 4)
                        .timing(0.80, 1.5)
                        .gold(20, 30)
                        .pierceCount(5)
                        .stunsTarget(true)
                        .fx("ambient.weather.thunder", 1.0F, 2.0F, "CRIT_MAGIC")
                        .build());

        // 10. Flamethrower (Range 16, ignites non-fire-immune mobs)
        register(WeaponId.FLAMETHROWER,
                WeaponStats.builder(WeaponId.FLAMETHROWER, 0, Material.GOLD_HOE, "\u00a76Flamethrower")
                        .description("Streams fire that ignites non-fire-immune enemies.")
                        .damage(2.0)
                        .ammo(350, 50)
                        .timing(0.10, 3.0)
                        .gold(4, 6)
                        .range(16.0)
                        .ignitesTarget(true)
                        .fx("fire.fire", 1.0F, 2.0F, "DRIP_LAVA")
                        .build(),
                WeaponStats.builder(WeaponId.FLAMETHROWER, 1, Material.GOLD_HOE, "\u00a76\u00a7lFlamethrower Ultimate")
                        .description("Expanded fuel tank and rapid reload.")
                        .damage(2.0)
                        .ammo(500, 50)
                        .timing(0.10, 1.8)
                        .gold(4, 6)
                        .range(16.0)
                        .ignitesTarget(true)
                        .fx("fire.fire", 1.0F, 2.0F, "DRIP_LAVA")
                        .build());

        // 11. Zombie Soaker (3x/4x vs fire mobs)
        register(WeaponId.ZOMBIE_SOAKER,
                WeaponStats.builder(WeaponId.ZOMBIE_SOAKER, 0, Material.DIAMOND_HOE, "\u00a76Zombie Soaker")
                        .description("Deals 3x damage to fire-type enemies.")
                        .damage(5.0)
                        .ammo(256, 32)
                        .timing(0.20, 1.5)
                        .gold(5, 10)
                        .fireMobMultiplier(3.0)
                        .fx("mob.slime.attack", 1.0F, 2.0F, "CRIT")
                        .build(),
                WeaponStats.builder(WeaponId.ZOMBIE_SOAKER, 1, Material.DIAMOND_HOE, "\u00a76\u00a7lZombie Soaker Ultimate")
                        .description("Deals 4x damage to fire-type enemies.")
                        .damage(8.0)
                        .ammo(320, 32)
                        .timing(0.20, 1.0)
                        .gold(5, 10)
                        .fireMobMultiplier(4.0)
                        .fx("mob.slime.attack", 1.0F, 2.0F, "CRIT")
                        .build());

        // 12. Blow Dart (Poison II + Slowness II)
        register(WeaponId.BLOW_DART,
                WeaponStats.builder(WeaponId.BLOW_DART, 0, Material.IRON_SPADE, "\u00a76Blow Dart")
                        .description("Poisons and slows hit enemies.")
                        .damage(10.0)
                        .ammo(100, 10)
                        .timing(0.50, 3.0)
                        .gold(20, 30)
                        .poisonsTarget(true)
                        .fx("random.bow", 1.0F, 0.5F, "CRIT")
                        .build(),
                WeaponStats.builder(WeaponId.BLOW_DART, 1, Material.IRON_SPADE, "\u00a76\u00a7lBlow Dart Ultimate")
                        .description("Rapid-firing darts that poison and slow enemies.")
                        .damage(10.0)
                        .ammo(150, 10)
                        .timing(0.30, 1.8)
                        .gold(20, 30)
                        .poisonsTarget(true)
                        .fx("random.bow", 1.0F, 0.5F, "CRIT")
                        .build());

        // 13. Gold Digger (Base + 5 Ultimate tiers I-V)
        register(WeaponId.GOLD_DIGGER,
                WeaponStats.builder(WeaponId.GOLD_DIGGER, 0, Material.GOLD_PICKAXE, "\u00a76Gold Digger")
                        .description("Can be upgraded up to 5 times at the Ultimate Machine.")
                        .damage(6.0)
                        .ammo(70, 7)
                        .timing(0.50, 1.5)
                        .gold(10, 15)
                        .fx("dig.stone", 1.0F, 2.0F, "CRIT")
                        .build(),
                WeaponStats.builder(WeaponId.GOLD_DIGGER, 1, Material.GOLD_PICKAXE, "\u00a76\u00a7lGold Digger Ultimate I")
                        .description("Tier I Ultimate upgrade.")
                        .damage(8.0)
                        .ammo(100, 10)
                        .timing(0.45, 1.4)
                        .gold(10, 15)
                        .fx("dig.stone", 1.0F, 2.0F, "CRIT")
                        .build(),
                WeaponStats.builder(WeaponId.GOLD_DIGGER, 2, Material.GOLD_PICKAXE, "\u00a76\u00a7lGold Digger Ultimate II")
                        .description("Tier II Ultimate upgrade.")
                        .damage(10.0)
                        .ammo(130, 13)
                        .timing(0.40, 1.3)
                        .gold(10, 15)
                        .fx("dig.stone", 1.0F, 2.0F, "CRIT")
                        .build(),
                WeaponStats.builder(WeaponId.GOLD_DIGGER, 3, Material.GOLD_PICKAXE, "\u00a76\u00a7lGold Digger Ultimate III")
                        .description("Tier III Ultimate upgrade.")
                        .damage(12.0)
                        .ammo(160, 16)
                        .timing(0.30, 1.2)
                        .gold(10, 15)
                        .fx("dig.stone", 1.0F, 2.0F, "CRIT")
                        .build(),
                WeaponStats.builder(WeaponId.GOLD_DIGGER, 4, Material.GOLD_PICKAXE, "\u00a76\u00a7lGold Digger Ultimate IV")
                        .description("Tier IV Ultimate upgrade.")
                        .damage(15.0)
                        .ammo(200, 20)
                        .timing(0.30, 1.1)
                        .gold(10, 15)
                        .fx("dig.stone", 1.0F, 2.0F, "CRIT")
                        .build(),
                WeaponStats.builder(WeaponId.GOLD_DIGGER, 5, Material.GOLD_PICKAXE, "\u00a76\u00a7lGold Digger Ultimate V")
                        .description("Max tier Ultimate Gold Digger.")
                        .damage(20.0)
                        .ammo(250, 25)
                        .timing(0.20, 1.0)
                        .gold(10, 15)
                        .fx("dig.stone", 1.0F, 2.0F, "CRIT")
                        .build());

        List<WeaponId> pool = new ArrayList<WeaponId>();
        for (WeaponId id : WeaponId.values()) {
            if (id.isLuckyChestOnly()) {
                pool.add(id);
            }
        }
        LUCKY_CHEST_POOL = Collections.unmodifiableList(pool);
    }

    private WeaponRegistry() {
    }

    private static void register(WeaponId id, WeaponStats... tiers) {
        List<WeaponStats> list = new ArrayList<WeaponStats>(tiers.length);
        Collections.addAll(list, tiers);
        STATS_BY_WEAPON.put(id, Collections.unmodifiableList(list));
    }

    public static WeaponStats getStats(WeaponId weaponId, int upgradeTier) {
        List<WeaponStats> tiers = STATS_BY_WEAPON.get(weaponId);
        if (tiers == null || tiers.isEmpty()) {
            throw new IllegalArgumentException("Unknown weapon: " + weaponId);
        }
        int clamped = Math.max(0, Math.min(tiers.size() - 1, upgradeTier));
        return tiers.get(clamped);
    }

    public static WeaponStats getBaseStats(WeaponId weaponId) {
        return getStats(weaponId, 0);
    }

    public static List<WeaponStats> getAllTiers(WeaponId weaponId) {
        List<WeaponStats> tiers = STATS_BY_WEAPON.get(weaponId);
        return tiers != null ? tiers : Collections.<WeaponStats>emptyList();
    }

    public static List<WeaponId> getLuckyChestPool() {
        return LUCKY_CHEST_POOL;
    }

    public static int computeEffectiveCooldownTicks(WeaponStats stats, boolean hasQuickFire) {
        int base = stats.getFireCooldownTicks();
        if (!hasQuickFire) {
            return base;
        }
        return Math.max(1, (int) Math.round(base * 0.75));
    }

    public static double computeEffectiveDamage(WeaponStats stats, EnemyType targetType) {
        double damage = stats.getDamage();
        if (targetType != null) {
            if (stats.getFireMobMultiplier() > 1.0 && targetType.isFireImmune()) {
                damage *= stats.getFireMobMultiplier();
            }
            if (stats.getUndeadBonusDamage() > 0.0 && isUndead(targetType)) {
                damage += stats.getUndeadBonusDamage();
            }
        }
        return damage;
    }

    public static boolean isFireResistantForIgnition(EnemyType type) {
        return type != null && (type.isFireImmune() || type == EnemyType.PIG_ZOMBIE);
    }

    public static boolean isUndead(EnemyType type) {
        if (type == null) {
            return false;
        }
        switch (type) {
            case NORMAL_ZOMBIE:
            case PIG_ZOMBIE:
            case LIL_BOMBIE:
            case EMPOWERED_ZOMBIE:
            case FIRE_ZOMBIE:
            case MAGMA_ZOMBIE:
            case SKELEFISH:
            case GUARDIAN_ZOMBIE:
            case ENDER_ZOMBIE:
            case BOMBIE_BOSS:
            case INFERNO_BOSS:
                return true;
            default:
                return false;
        }
    }
}
