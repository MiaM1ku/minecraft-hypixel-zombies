package com.zombies.weapon;

import com.zombies.api.EnemyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.UiService;
import com.zombies.model.EnemyType;
import com.zombies.model.GameState;
import com.zombies.model.PerkId;
import com.zombies.model.PlayerSession;
import com.zombies.model.WeaponId;
import com.zombies.model.WeaponSlotState;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class WeaponAndRaycasterTest {

    private GameContext context;
    private GameSession gameSession;
    private EnemyService enemyService;
    private UiService uiService;
    private World world;
    private Player player;
    private PlayerInventory inventory;
    private PlayerSession playerSession;
    private WeaponServiceImpl weaponService;
    private HitscanRaycaster raycaster;

    @BeforeEach
    void setUp() {
        context = mock(GameContext.class);
        gameSession = mock(GameSession.class);
        enemyService = mock(EnemyService.class);
        uiService = mock(UiService.class);
        world = mock(World.class);
        player = mock(Player.class);
        inventory = mock(PlayerInventory.class);

        UUID playerId = UUID.randomUUID();
        playerSession = new PlayerSession(playerId, "Shooter");

        when(player.getUniqueId()).thenReturn(playerId);
        when(player.getName()).thenReturn("Shooter");
        when(player.getInventory()).thenReturn(inventory);
        when(player.getMaxHealth()).thenReturn(20.0);
        when(player.getHealth()).thenReturn(20.0);
        when(player.getLocation()).thenReturn(new Location(world, 0.5, 68.0, 0.5, 0.0F, 0.0F));
        when(player.getEyeLocation()).thenReturn(new Location(world, 0.5, 69.62, 0.5, 0.0F, 0.0F));

        Block airBlock = mock(Block.class);
        when(airBlock.getType()).thenReturn(Material.AIR);
        when(world.getBlockAt(anyInt(), anyInt(), anyInt())).thenReturn(airBlock);

        when(context.getSession()).thenReturn(gameSession);
        when(context.getEnemies()).thenReturn(enemyService);
        when(context.getUi()).thenReturn(uiService);
        when(context.getArenaWorld()).thenReturn(world);

        when(gameSession.getState()).thenReturn(GameState.IN_GAME);
        when(gameSession.getPlayerSession(playerId)).thenReturn(playerSession);
        when(gameSession.getOnlinePlayers()).thenReturn(Collections.singletonList(player));

        raycaster = new HitscanRaycaster(context, new Random(42L));
        weaponService = new WeaponServiceImpl(context, raycaster);
    }

    @Test
    void allThirteenDeadEndWeaponsAndUltimateStatsMatchSpec() {
        assertEquals(13, WeaponId.values().length);
        assertEquals(7, WeaponRegistry.getLuckyChestPool().size());

        // Knife + Ultimate Smite II
        WeaponStats knife = WeaponRegistry.getStats(WeaponId.KNIFE, 0);
        WeaponStats knifeUlt = WeaponRegistry.getStats(WeaponId.KNIFE, 1);
        assertEquals(Material.IRON_SWORD, knife.getMaterial());
        assertEquals(6.0, knife.getDamage());
        assertEquals(5.0, knifeUlt.getUndeadBonusDamage());
        assertEquals(11.0, WeaponRegistry.computeEffectiveDamage(knifeUlt, EnemyType.NORMAL_ZOMBIE));
        assertEquals(6.0, WeaponRegistry.computeEffectiveDamage(knifeUlt, EnemyType.ZOMBIE_WOLF));

        // The Puncher
        WeaponStats puncher = WeaponRegistry.getStats(WeaponId.THE_PUNCHER, 0);
        WeaponStats puncherUlt = WeaponRegistry.getStats(WeaponId.THE_PUNCHER, 1);
        assertEquals(Material.BLAZE_ROD, puncher.getMaterial());
        assertEquals(3, puncher.getMeleeAoeMaxTargets());
        assertEquals(100, puncher.getMeleeSpecialCooldownTicks());
        assertEquals(5, puncherUlt.getMeleeAoeMaxTargets());
        assertEquals(60, puncherUlt.getMeleeSpecialCooldownTicks());

        // Pistol + 2-round burst Ultimate
        WeaponStats pistol = WeaponRegistry.getStats(WeaponId.PISTOL, 0);
        WeaponStats pistolUlt = WeaponRegistry.getStats(WeaponId.PISTOL, 1);
        assertEquals(Material.WOOD_HOE, pistol.getMaterial());
        assertEquals(6.0, pistol.getDamage());
        assertEquals(300, pistol.getMaxAmmo());
        assertEquals(10, pistol.getClipSize());
        assertEquals(10, pistol.getFireCooldownTicks());
        assertEquals(30, pistol.getReloadTicks());
        assertEquals(2, pistolUlt.getBulletsPerBurst());
        assertEquals(450, pistolUlt.getMaxAmmo());
        assertEquals(14, pistolUlt.getClipSize());
        assertEquals(8, pistolUlt.getFireCooldownTicks());
        assertEquals(20, pistolUlt.getReloadTicks());

        // Shotgun
        WeaponStats shotgun = WeaponRegistry.getStats(WeaponId.SHOTGUN, 0);
        WeaponStats shotgunUlt = WeaponRegistry.getStats(WeaponId.SHOTGUN, 1);
        assertEquals(Material.IRON_HOE, shotgun.getMaterial());
        assertEquals(4.5, shotgun.getDamage());
        assertEquals(10, shotgun.getPelletsPerShot());
        assertEquals(65, shotgun.getMaxAmmo());
        assertEquals(5, shotgun.getClipSize());
        assertEquals(28, shotgun.getFireCooldownTicks());
        assertEquals(80, shotgunUlt.getMaxAmmo());
        assertEquals(20, shotgunUlt.getFireCooldownTicks());
        assertEquals(20, shotgunUlt.getReloadTicks());

        // Rifle
        WeaponStats rifle = WeaponRegistry.getStats(WeaponId.RIFLE, 0);
        WeaponStats rifleUlt = WeaponRegistry.getStats(WeaponId.RIFLE, 1);
        assertEquals(Material.STONE_HOE, rifle.getMaterial());
        assertEquals(6.0, rifle.getDamage());
        assertEquals(288, rifle.getMaxAmmo());
        assertEquals(32, rifle.getClipSize());
        assertEquals(4, rifle.getFireCooldownTicks());
        assertEquals(8.0, rifleUlt.getDamage());
        assertEquals(315, rifleUlt.getMaxAmmo());
        assertEquals(35, rifleUlt.getClipSize());
        assertEquals(20, rifleUlt.getReloadTicks());

        // Sniper (replay-verified 30/40 dmg, 1.00s fire rate, 2-enemy pierce)
        WeaponStats sniper = WeaponRegistry.getStats(WeaponId.SNIPER, 0);
        WeaponStats sniperUlt = WeaponRegistry.getStats(WeaponId.SNIPER, 1);
        assertEquals(Material.WOOD_SPADE, sniper.getMaterial());
        assertEquals(30.0, sniper.getDamage());
        assertEquals(40, sniper.getMaxAmmo());
        assertEquals(4, sniper.getClipSize());
        assertEquals(20, sniper.getFireCooldownTicks());
        assertEquals(40, sniper.getReloadTicks());
        assertEquals(2, sniper.getPierceCount());
        assertEquals(40.0, sniperUlt.getDamage());
        assertEquals(60, sniperUlt.getMaxAmmo());
        assertEquals(5, sniperUlt.getClipSize());
        assertEquals(30, sniperUlt.getReloadTicks());
        assertEquals(2, sniperUlt.getPierceCount());

        // Rocket Launcher
        WeaponStats rocket = WeaponRegistry.getStats(WeaponId.ROCKET_LAUNCHER, 0);
        WeaponStats rocketUlt = WeaponRegistry.getStats(WeaponId.ROCKET_LAUNCHER, 1);
        assertEquals(Material.GOLD_SPADE, rocket.getMaterial());
        assertEquals(15.0, rocket.getDamage());
        assertEquals(4.0, rocket.getSplashRadius());
        assertEquals(20, rocket.getMaxAmmo());
        assertEquals(4, rocket.getClipSize());
        assertEquals(20.0, rocketUlt.getDamage());
        assertEquals(32, rocketUlt.getMaxAmmo());

        // Zombie Zapper
        WeaponStats zapper = WeaponRegistry.getStats(WeaponId.ZOMBIE_ZAPPER, 0);
        WeaponStats zapperUlt = WeaponRegistry.getStats(WeaponId.ZOMBIE_ZAPPER, 1);
        assertEquals(Material.DIAMOND_PICKAXE, zapper.getMaterial());
        assertEquals(12.0, zapper.getDamage());
        assertEquals(4, zapper.getChainTargets());
        assertEquals(5.0, zapper.getChainRadius());
        assertEquals(18.0, zapperUlt.getDamage());
        assertEquals(5, zapperUlt.getChainTargets());

        // Elder Gun
        WeaponStats elder = WeaponRegistry.getStats(WeaponId.ELDER_GUN, 0);
        WeaponStats elderUlt = WeaponRegistry.getStats(WeaponId.ELDER_GUN, 1);
        assertEquals(Material.SHEARS, elder.getMaterial());
        assertEquals(15.0, elder.getDamage());
        assertTrue(elder.isStunsTarget());
        assertTrue(elder.getPierceCount() > 1);
        assertEquals(20.0, elderUlt.getDamage());
        assertEquals(100, elderUlt.getMaxAmmo());

        // Flamethrower
        WeaponStats flame = WeaponRegistry.getStats(WeaponId.FLAMETHROWER, 0);
        WeaponStats flameUlt = WeaponRegistry.getStats(WeaponId.FLAMETHROWER, 1);
        assertEquals(Material.GOLD_HOE, flame.getMaterial());
        assertEquals(2.0, flame.getDamage());
        assertEquals(16.0, flame.getRange());
        assertEquals(350, flame.getMaxAmmo());
        assertEquals(50, flame.getClipSize());
        assertTrue(flame.isIgnitesTarget());
        assertEquals(500, flameUlt.getMaxAmmo());
        assertEquals(36, flameUlt.getReloadTicks());

        // Zombie Soaker
        WeaponStats soaker = WeaponRegistry.getStats(WeaponId.ZOMBIE_SOAKER, 0);
        WeaponStats soakerUlt = WeaponRegistry.getStats(WeaponId.ZOMBIE_SOAKER, 1);
        assertEquals(Material.DIAMOND_HOE, soaker.getMaterial());
        assertEquals(5.0, soaker.getDamage());
        assertEquals(3.0, soaker.getFireMobMultiplier());
        assertEquals(8.0, soakerUlt.getDamage());
        assertEquals(4.0, soakerUlt.getFireMobMultiplier());

        // Blow Dart
        WeaponStats dart = WeaponRegistry.getStats(WeaponId.BLOW_DART, 0);
        WeaponStats dartUlt = WeaponRegistry.getStats(WeaponId.BLOW_DART, 1);
        assertEquals(Material.IRON_SPADE, dart.getMaterial());
        assertEquals(10.0, dart.getDamage());
        assertTrue(dart.isPoisonsTarget());
        assertEquals(100, dart.getMaxAmmo());
        assertEquals(150, dartUlt.getMaxAmmo());
        assertEquals(6, dartUlt.getFireCooldownTicks());

        // Gold Digger Base + All 5 Ultimate Tiers (I-V)
        double[] expectedDmg = {6.0, 8.0, 10.0, 12.0, 15.0, 20.0};
        int[] expectedAmmo = {70, 100, 130, 160, 200, 250};
        int[] expectedClip = {7, 10, 13, 16, 20, 25};
        int[] expectedFireTicks = {10, 9, 8, 6, 6, 4};
        int[] expectedReloadTicks = {30, 28, 26, 24, 22, 20};
        for (int tier = 0; tier <= 5; tier++) {
            WeaponStats gd = WeaponRegistry.getStats(WeaponId.GOLD_DIGGER, tier);
            assertEquals(Material.GOLD_PICKAXE, gd.getMaterial());
            assertEquals(expectedDmg[tier], gd.getDamage(), "Gold Digger tier " + tier + " dmg");
            assertEquals(expectedAmmo[tier], gd.getMaxAmmo(), "Gold Digger tier " + tier + " ammo");
            assertEquals(expectedClip[tier], gd.getClipSize(), "Gold Digger tier " + tier + " clip");
            assertEquals(expectedFireTicks[tier], gd.getFireCooldownTicks(), "Gold Digger tier " + tier + " cd");
            assertEquals(expectedReloadTicks[tier], gd.getReloadTicks(), "Gold Digger tier " + tier + " reload");
        }
    }

    @Test
    void sniperDeals30And40DamageAndPiercesExactlyTwoEnemies() {
        Location eye = new Location(world, 0.5, 69.5, 0.5);
        eye.setDirection(new Vector(0, 0, 1));
        when(player.getEyeLocation()).thenReturn(eye);

        Zombie z1 = mockZombie(0.5, 68.0, 5.5, false);
        Zombie z2 = mockZombie(0.5, 68.0, 9.5, false);
        Zombie z3 = mockZombie(0.5, 68.0, 13.5, false);
        when(enemyService.getAliveEnemies()).thenReturn(Arrays.<LivingEntity>asList(z1, z2, z3));
        when(enemyService.getEnemyType(any(UUID.class))).thenReturn(EnemyType.NORMAL_ZOMBIE);
        when(enemyService.damageEnemy(any(UUID.class), eq(player), anyDouble(), anyBoolean(), eq(WeaponId.SNIPER), anyBoolean()))
                .thenReturn(true);

        // Base Sniper: 30.0 damage, hits z1 and z2, stops before z3
        int hitsBase = raycaster.fireWeapon(player, playerSession, WeaponRegistry.getStats(WeaponId.SNIPER, 0), 1, false);
        assertEquals(2, hitsBase);
        verify(enemyService).damageEnemy(eq(z1.getUniqueId()), eq(player), eq(30.0), eq(true), eq(WeaponId.SNIPER), eq(false));
        verify(enemyService).damageEnemy(eq(z2.getUniqueId()), eq(player), eq(30.0), eq(true), eq(WeaponId.SNIPER), eq(false));
        verify(enemyService, never()).damageEnemy(eq(z3.getUniqueId()), any(), anyDouble(), anyBoolean(), any(), anyBoolean());

        // Ultimate Sniper: 40.0 damage, pierces 2
        reset(enemyService);
        when(enemyService.getAliveEnemies()).thenReturn(Arrays.<LivingEntity>asList(z1, z2, z3));
        when(enemyService.getEnemyType(any(UUID.class))).thenReturn(EnemyType.NORMAL_ZOMBIE);
        when(enemyService.damageEnemy(any(UUID.class), eq(player), anyDouble(), anyBoolean(), eq(WeaponId.SNIPER), anyBoolean()))
                .thenReturn(true);

        int hitsUlt = raycaster.fireWeapon(player, playerSession, WeaponRegistry.getStats(WeaponId.SNIPER, 1), 1, false);
        assertEquals(2, hitsUlt);
        verify(enemyService).damageEnemy(eq(z1.getUniqueId()), eq(player), eq(40.0), eq(true), eq(WeaponId.SNIPER), eq(false));
        verify(enemyService).damageEnemy(eq(z2.getUniqueId()), eq(player), eq(40.0), eq(true), eq(WeaponId.SNIPER), eq(false));
    }

    @Test
    void shotgunFiresTenPelletsInSpreadCone() {
        Location eye = new Location(world, 0.5, 69.0, 0.5);
        eye.setDirection(new Vector(0, 0, 1));
        when(player.getEyeLocation()).thenReturn(eye);

        // Close-range target so all 10 spread pellets hit
        Zombie closeZombie = mockZombie(0.5, 68.0, 2.0, false);
        when(enemyService.getAliveEnemies()).thenReturn(Collections.<LivingEntity>singletonList(closeZombie));
        when(enemyService.getEnemyType(closeZombie.getUniqueId())).thenReturn(EnemyType.NORMAL_ZOMBIE);
        when(enemyService.damageEnemy(eq(closeZombie.getUniqueId()), eq(player), eq(4.5), anyBoolean(), eq(WeaponId.SHOTGUN), anyBoolean()))
                .thenReturn(true);

        weaponService.grantWeapon(player, WeaponId.SHOTGUN, 1);
        when(inventory.getHeldItemSlot()).thenReturn(1);

        weaponService.onPlayerShoot(player);

        // Consumed 1 shell (clip 5 -> 4), delivered 10 pellet hits at 4.5 damage each
        assertEquals(4, playerSession.getGunSlot(0).getClipAmmo());
        verify(enemyService, times(10)).damageEnemy(
                eq(closeZombie.getUniqueId()), eq(player), eq(4.5), anyBoolean(), eq(WeaponId.SHOTGUN), eq(false));
    }

    @Test
    void zombieZapperChainsToFourBaseAndFiveUltimateWithinFiveBlocks() {
        Location eye = new Location(world, 0.5, 69.0, 0.5);
        eye.setDirection(new Vector(0, 0, 1));
        when(player.getEyeLocation()).thenReturn(eye);

        Zombie primary = mockZombie(0.5, 68.0, 6.0, false);
        Zombie near1 = mockZombie(2.0, 68.0, 6.0, false);
        Zombie near2 = mockZombie(-1.5, 68.0, 6.0, false);
        Zombie near3 = mockZombie(0.5, 68.0, 8.5, false);
        Zombie near4 = mockZombie(3.0, 68.0, 7.0, false);
        Zombie tooFar = mockZombie(12.0, 68.0, 6.0, false);

        List<LivingEntity> all = Arrays.<LivingEntity>asList(primary, near1, near2, near3, near4, tooFar);
        when(enemyService.getAliveEnemies()).thenReturn(all);
        when(enemyService.getEnemyType(any(UUID.class))).thenReturn(EnemyType.NORMAL_ZOMBIE);
        when(enemyService.damageEnemy(any(UUID.class), eq(player), anyDouble(), anyBoolean(), eq(WeaponId.ZOMBIE_ZAPPER), anyBoolean()))
                .thenReturn(true);

        // Base Zapper: 12 dmg, 4 total targets (primary + 3 nearest)
        int baseHits = raycaster.fireWeapon(player, playerSession, WeaponRegistry.getStats(WeaponId.ZOMBIE_ZAPPER, 0), 1, false);
        assertEquals(4, baseHits);
        verify(enemyService, times(4)).damageEnemy(any(UUID.class), eq(player), eq(12.0), anyBoolean(), eq(WeaponId.ZOMBIE_ZAPPER), eq(false));
        verify(enemyService, never()).damageEnemy(eq(tooFar.getUniqueId()), any(), anyDouble(), anyBoolean(), any(), anyBoolean());

        // Ultimate Zapper: 18 dmg, 5 total targets (primary + 4 nearest)
        reset(enemyService);
        when(enemyService.getAliveEnemies()).thenReturn(all);
        when(enemyService.getEnemyType(any(UUID.class))).thenReturn(EnemyType.NORMAL_ZOMBIE);
        when(enemyService.damageEnemy(any(UUID.class), eq(player), anyDouble(), anyBoolean(), eq(WeaponId.ZOMBIE_ZAPPER), anyBoolean()))
                .thenReturn(true);

        int ultHits = raycaster.fireWeapon(player, playerSession, WeaponRegistry.getStats(WeaponId.ZOMBIE_ZAPPER, 1), 1, false);
        assertEquals(5, ultHits);
        verify(enemyService, times(5)).damageEnemy(any(UUID.class), eq(player), eq(18.0), anyBoolean(), eq(WeaponId.ZOMBIE_ZAPPER), eq(false));
        verify(enemyService, never()).damageEnemy(eq(tooFar.getUniqueId()), any(), anyDouble(), anyBoolean(), any(), anyBoolean());
    }

    @Test
    void zombieSoakerDeals3xAnd4xAgainstFireMobsOnly() {
        WeaponStats base = WeaponRegistry.getStats(WeaponId.ZOMBIE_SOAKER, 0);
        WeaponStats ult = WeaponRegistry.getStats(WeaponId.ZOMBIE_SOAKER, 1);

        assertEquals(5.0, WeaponRegistry.computeEffectiveDamage(base, EnemyType.NORMAL_ZOMBIE));
        assertEquals(15.0, WeaponRegistry.computeEffectiveDamage(base, EnemyType.FIRE_ZOMBIE));
        assertEquals(15.0, WeaponRegistry.computeEffectiveDamage(base, EnemyType.BLAZE));
        assertEquals(15.0, WeaponRegistry.computeEffectiveDamage(base, EnemyType.INFERNO_BOSS));

        assertEquals(8.0, WeaponRegistry.computeEffectiveDamage(ult, EnemyType.NORMAL_ZOMBIE));
        assertEquals(32.0, WeaponRegistry.computeEffectiveDamage(ult, EnemyType.FIRE_ZOMBIE));
        assertEquals(32.0, WeaponRegistry.computeEffectiveDamage(ult, EnemyType.MAGMA_ZOMBIE));
        assertEquals(32.0, WeaponRegistry.computeEffectiveDamage(ult, EnemyType.INFERNO_BOSS));
    }

    @Test
    void elderGunStunsNormalZombiesButNotEnderZombie() {
        Location eye = new Location(world, 0.5, 69.0, 0.5);
        eye.setDirection(new Vector(0, 0, 1));
        when(player.getEyeLocation()).thenReturn(eye);

        Zombie normal = mockZombie(0.5, 68.0, 5.0, false);
        Zombie ender = mockZombie(0.5, 68.0, 8.0, false);
        when(enemyService.getAliveEnemies()).thenReturn(Arrays.<LivingEntity>asList(normal, ender));
        when(enemyService.getEnemyType(normal.getUniqueId())).thenReturn(EnemyType.NORMAL_ZOMBIE);
        when(enemyService.getEnemyType(ender.getUniqueId())).thenReturn(EnemyType.ENDER_ZOMBIE);
        when(enemyService.damageEnemy(any(UUID.class), eq(player), anyDouble(), anyBoolean(), eq(WeaponId.ELDER_GUN), anyBoolean()))
                .thenReturn(true);

        int hits = raycaster.fireWeapon(player, playerSession, WeaponRegistry.getStats(WeaponId.ELDER_GUN, 0), 1, false);
        assertEquals(2, hits);
        verify(enemyService).applySlowEffect(normal.getUniqueId(), 30, 3);
        verify(enemyService, never()).applySlowEffect(eq(ender.getUniqueId()), anyInt(), anyInt());
    }

    @Test
    void flameBulletsFrozenBulletsAndBlowDartEffectsWork() {
        Location eye = new Location(world, 0.5, 69.0, 0.5);
        eye.setDirection(new Vector(0, 0, 1));
        when(player.getEyeLocation()).thenReturn(eye);

        playerSession.addPerk(PerkId.FLAME_BULLETS);
        playerSession.addPerk(PerkId.FROZEN_BULLETS);

        Zombie normal = mockZombie(0.5, 68.0, 5.0, false);
        when(enemyService.getAliveEnemies()).thenReturn(Collections.<LivingEntity>singletonList(normal));
        when(enemyService.getEnemyType(normal.getUniqueId())).thenReturn(EnemyType.NORMAL_ZOMBIE);
        when(enemyService.damageEnemy(any(UUID.class), eq(player), anyDouble(), anyBoolean(), any(), anyBoolean()))
                .thenReturn(true);

        raycaster.fireWeapon(player, playerSession, WeaponRegistry.getStats(WeaponId.BLOW_DART, 0), 1, false);

        verify(enemyService).igniteEnemy(normal.getUniqueId(), 80);
        verify(enemyService).applySlowEffect(normal.getUniqueId(), 24, 1); // Frozen Bullets
        verify(enemyService).applyPoisonEffect(normal.getUniqueId(), 60, 1); // Blow Dart Poison II
        verify(enemyService).applySlowEffect(normal.getUniqueId(), 40, 1); // Blow Dart Slowness II

        // Fire-immune enemy is NOT ignited by Flamethrower
        Zombie fireMob = mockZombie(0.5, 68.0, 5.0, false);
        when(enemyService.getAliveEnemies()).thenReturn(Collections.<LivingEntity>singletonList(fireMob));
        when(enemyService.getEnemyType(fireMob.getUniqueId())).thenReturn(EnemyType.FIRE_ZOMBIE);

        raycaster.fireWeapon(player, playerSession, WeaponRegistry.getStats(WeaponId.FLAMETHROWER, 0), 1, false);
        verify(enemyService, never()).igniteEnemy(eq(fireMob.getUniqueId()), anyInt());
    }

    @Test
    void rocketLauncherSplashDamagesEnemiesWithinFourBlocksOnly() {
        Location eye = new Location(world, 0.5, 69.0, 0.5);
        eye.setDirection(new Vector(0, 0, 1));
        when(player.getEyeLocation()).thenReturn(eye);

        Zombie direct = mockZombie(0.5, 68.0, 6.0, false);
        Zombie splashIn = mockZombie(3.5, 68.0, 6.0, false);
        Zombie splashOut = mockZombie(10.0, 68.0, 6.0, false);

        when(enemyService.getAliveEnemies()).thenReturn(Arrays.<LivingEntity>asList(direct, splashIn, splashOut));
        when(enemyService.getEnemyType(any(UUID.class))).thenReturn(EnemyType.NORMAL_ZOMBIE);
        when(enemyService.damageEnemy(any(UUID.class), eq(player), anyDouble(), anyBoolean(), eq(WeaponId.ROCKET_LAUNCHER), anyBoolean()))
                .thenReturn(true);

        int hits = raycaster.fireWeapon(player, playerSession, WeaponRegistry.getStats(WeaponId.ROCKET_LAUNCHER, 0), 1, false);
        assertEquals(2, hits);
        verify(enemyService).damageEnemy(eq(direct.getUniqueId()), eq(player), eq(15.0), eq(false), eq(WeaponId.ROCKET_LAUNCHER), eq(false));
        verify(enemyService).damageEnemy(eq(splashIn.getUniqueId()), eq(player), eq(15.0), eq(false), eq(WeaponId.ROCKET_LAUNCHER), eq(false));
        verify(enemyService, never()).damageEnemy(eq(splashOut.getUniqueId()), any(), anyDouble(), anyBoolean(), any(), anyBoolean());
    }

    @Test
    @SuppressWarnings("deprecation")
    void raycasterPassesThroughWindowSlabUpperHalfAndBarrierButStopsOnSolidStone() {
        Block stone = mock(Block.class);
        when(stone.getType()).thenReturn(Material.STONE);
        assertTrue(HitscanRaycaster.isBlockBlocking(stone, 68.5));

        Block barrier = mock(Block.class);
        when(barrier.getType()).thenReturn(Material.BARRIER);
        assertFalse(HitscanRaycaster.isBlockBlocking(barrier, 68.5));

        Block bottomSlab = mock(Block.class);
        when(bottomSlab.getType()).thenReturn(Material.WOOD_STEP);
        when(bottomSlab.getData()).thenReturn((byte) 0);
        assertTrue(HitscanRaycaster.isIncompleteBlock(bottomSlab));
        assertFalse(HitscanRaycaster.isBlockBlocking(bottomSlab, 68.25));
        assertFalse(HitscanRaycaster.isBlockBlocking(bottomSlab, 68.75));

        // Headshot thresholds: adult +1.35, baby +0.60, wolf +0.55
        assertTrue(HitscanRaycaster.isHeadshot(69.40, 68.0, false, false));
        assertFalse(HitscanRaycaster.isHeadshot(69.20, 68.0, false, false));
        assertTrue(HitscanRaycaster.isHeadshot(68.65, 68.0, true, false));
        assertFalse(HitscanRaycaster.isHeadshot(68.50, 68.0, true, false));
        assertTrue(HitscanRaycaster.isHeadshot(68.60, 68.0, false, true));
    }

    @Test
    void quickFireReducesCooldownBy25PercentAndIndependentSlotsAllowWeaponSwapping() {
        weaponService.giveStarterLoadout(player);
        weaponService.grantWeapon(player, WeaponId.SNIPER, 2);

        // Quick Fire reduces Sniper cooldown 20 -> 15 ticks and Pistol 10 -> 8 ticks
        playerSession.addPerk(PerkId.QUICK_FIRE);
        assertEquals(15, WeaponRegistry.computeEffectiveCooldownTicks(WeaponRegistry.getBaseStats(WeaponId.SNIPER), true));
        assertEquals(21, WeaponRegistry.computeEffectiveCooldownTicks(WeaponRegistry.getBaseStats(WeaponId.SHOTGUN), true));

        // Shoot Pistol in slot 1
        when(inventory.getHeldItemSlot()).thenReturn(1);
        weaponService.onPlayerShoot(player);
        assertEquals(8, playerSession.getGunSlot(0).getFireCooldownTicks());
        assertEquals(0, playerSession.getGunSlot(1).getFireCooldownTicks());

        // Immediately swap to Sniper in slot 2 and fire without waiting for Pistol cooldown!
        when(inventory.getHeldItemSlot()).thenReturn(2);
        weaponService.onPlayerSlotChange(player, 2);
        weaponService.onPlayerShoot(player);
        assertEquals(15, playerSession.getGunSlot(1).getFireCooldownTicks());
        assertEquals(3, playerSession.getGunSlot(1).getClipAmmo());

        // Tick once -> both slots decrement independently
        weaponService.tickWeapons();
        assertEquals(7, playerSession.getGunSlot(0).getFireCooldownTicks());
        assertEquals(14, playerSession.getGunSlot(1).getFireCooldownTicks());
    }

    @Test
    void reloadCancelsOnSlotSwitchAndCompletesWhenHeld() {
        weaponService.giveStarterLoadout(player);
        WeaponSlotState pistol = playerSession.getGunSlot(0);
        pistol.setClipAmmo(3);
        pistol.setReserveAmmo(290);
        when(inventory.getHeldItemSlot()).thenReturn(1);

        // Start reload (30 ticks for base Pistol)
        weaponService.onPlayerReload(player);
        assertTrue(pistol.isReloading());
        assertEquals(30, pistol.getReloadRemainingTicks());
        verify(uiService, atLeastOnce()).sendActionBar(player, "\u00a7c\u00a7lRELOADING");

        // Switch slot -> reload cancels immediately, ammo unchanged
        weaponService.onPlayerSlotChange(player, 0);
        assertFalse(pistol.isReloading());
        assertEquals(3, pistol.getClipAmmo());
        assertEquals(290, pistol.getReserveAmmo());

        // Switch back and complete full reload
        when(inventory.getHeldItemSlot()).thenReturn(1);
        weaponService.onPlayerReload(player);
        assertTrue(pistol.isReloading());
        for (int i = 0; i < 30; i++) {
            weaponService.tickWeapons();
        }
        assertFalse(pistol.isReloading());
        assertEquals(10, pistol.getClipAmmo());
        assertEquals(283, pistol.getReserveAmmo());
        verify(uiService).playSoundForPlayer(player, "mob.horse.gallop", 1.0F, 0.492F);
    }

    @Test
    void puncherMeleeUsesAoeAndSpecialKnockbackCooldown() {
        weaponService.giveStarterLoadout(player);
        weaponService.grantWeapon(player, WeaponId.THE_PUNCHER, 0);

        Zombie target = mockZombie(1.5, 68.0, 0.5, false);
        weaponService.onPlayerMelee(player, target);

        WeaponSlotState melee = playerSession.getMeleeSlot();
        assertEquals(100, melee.getSpecialCooldownTicks());
        ArgumentCaptor<Vector> kbCaptor = ArgumentCaptor.forClass(Vector.class);
        verify(enemyService).knockbackEnemiesInRadius(any(Location.class), eq(3.5), kbCaptor.capture(), eq(player), eq(6.0), eq(3));
        assertTrue(kbCaptor.getValue().lengthSquared() > 0.1);

        // Upgrade The Puncher -> AoE 5 targets, 3s (60 ticks) cooldown
        when(inventory.getHeldItemSlot()).thenReturn(0);
        assertTrue(weaponService.upgradeHeldWeapon(player));
        melee.setFireCooldownTicks(0);
        melee.setSpecialCooldownTicks(0);

        weaponService.onPlayerMelee(player, target);
        assertEquals(60, melee.getSpecialCooldownTicks());
        verify(enemyService).knockbackEnemiesInRadius(any(Location.class), eq(3.5), any(Vector.class), eq(player), eq(6.0), eq(5));
    }

    @Test
    void practiceDummyHitWorksInLobby() {
        when(gameSession.getState()).thenReturn(GameState.LOBBY);
        Zombie dummy = mockZombie(0.5, 68.0, 5.5, false);
        when(world.getEntities()).thenReturn(Collections.<org.bukkit.entity.Entity>singletonList(dummy));
        when(uiService.isPracticeDummy(dummy)).thenReturn(true);

        Location eye = new Location(world, 0.5, 69.5, 0.5);
        eye.setDirection(new Vector(0, 0, 1));
        when(player.getEyeLocation()).thenReturn(eye);
        when(inventory.getHeldItemSlot()).thenReturn(1);

        weaponService.onPlayerShoot(player);

        verify(uiService).playSoundForPlayer(player, "random.successful_hit", 1.0F, 2.0F);
        verify(uiService).playSound(any(Location.class), eq("mob.zombie.hurt"), eq(1.0F), eq(1.0F));
        verify(uiService).sendActionBar(eq(player), contains("HEADSHOT"));

        // Melee also hits Practice Dummy in lobby
        weaponService.onPlayerMelee(player, dummy);
        verify(uiService).sendActionBar(eq(player), contains("Melee Hit"));
    }

    @Test
    void firstIncompleteBlockEnablesFullWallbangPenetration() {
        Location eye = new Location(world, 0.5, 69.5, 0.5);
        eye.setDirection(new Vector(0, 0, 1));

        Block airBlock = mock(Block.class);
        when(airBlock.getType()).thenReturn(Material.AIR);
        Block slabBlock = mock(Block.class);
        when(slabBlock.getType()).thenReturn(Material.WOOD_STEP);
        Block stoneBlock = mock(Block.class);
        when(stoneBlock.getType()).thenReturn(Material.STONE);

        // Case 1: Slab at z=2 followed by solid Stone walls at z=3,4 -> penetrates entire ray and hits target at z=6
        when(world.getBlockAt(anyInt(), anyInt(), anyInt())).thenAnswer(inv -> {
            int z = inv.getArgument(2);
            if (z == 2) return slabBlock;
            if (z == 3 || z == 4) return stoneBlock;
            return airBlock;
        });

        Zombie target = mockZombie(0.5, 68.0, 6.0, false);
        when(enemyService.getAliveEnemies()).thenReturn(Collections.<LivingEntity>singletonList(target));
        WeaponStats pistol = WeaponRegistry.getBaseStats(WeaponId.PISTOL);

        HitscanRaycaster.RaycastResult wallbangResult = weaponService.getRaycaster().traceRay(eye, new Vector(0, 0, 1), pistol, false);
        assertEquals(1, wallbangResult.getHits().size(), "Slab as first block must penetrate solid stone walls behind it");

        // Case 2: Solid Stone wall at z=2 first -> stops bullet before reaching target at z=6
        when(world.getBlockAt(anyInt(), anyInt(), anyInt())).thenAnswer(inv -> {
            int z = inv.getArgument(2);
            if (z == 2) return stoneBlock;
            if (z == 3) return slabBlock;
            return airBlock;
        });

        HitscanRaycaster.RaycastResult blockedResult = weaponService.getRaycaster().traceRay(eye, new Vector(0, 0, 1), pistol, false);
        assertTrue(blockedResult.getHits().isEmpty(), "Solid full block as first block must stop bullet");
    }

    @Test
    void pistolUltimateFiresTwoRoundBurstAndUpdatesHudAndAutoReloads() {
        Location eye = new Location(world, 0.5, 69.0, 0.5);
        eye.setDirection(new Vector(0, 0, 1));
        when(player.getEyeLocation()).thenReturn(eye);

        Zombie target = mockZombie(0.5, 68.0, 5.0, false);
        when(enemyService.getAliveEnemies()).thenReturn(Collections.<LivingEntity>singletonList(target));
        when(enemyService.getEnemyType(target.getUniqueId())).thenReturn(EnemyType.NORMAL_ZOMBIE);
        when(enemyService.damageEnemy(any(UUID.class), eq(player), anyDouble(), anyBoolean(), eq(WeaponId.PISTOL), anyBoolean()))
                .thenReturn(true);

        weaponService.giveStarterLoadout(player);
        when(inventory.getHeldItemSlot()).thenReturn(1);
        assertTrue(weaponService.upgradeHeldWeapon(player));

        WeaponSlotState pistol = playerSession.getGunSlot(0);
        assertEquals(14, pistol.getClipAmmo());
        assertEquals(450, pistol.getTotalAmmo());

        // Shooting Ultimate Pistol fires 2-round burst (2 damage calls, consumes 2 clip ammo)
        weaponService.onPlayerShoot(player);
        assertEquals(12, pistol.getClipAmmo());
        assertEquals(448, pistol.getTotalAmmo());
        verify(enemyService, times(2)).damageEnemy(
                eq(target.getUniqueId()), eq(player), eq(6.0), eq(false), eq(WeaponId.PISTOL), eq(false));
        verify(player, atLeastOnce()).setLevel(448);
        verify(player, atLeastOnce()).setExp(0.0F);

        // Drain clip to 2 and shoot -> auto-triggers reload with durability > 0
        pistol.setFireCooldownTicks(0);
        pistol.setClipAmmo(2);
        weaponService.onPlayerShoot(player);
        assertEquals(0, pistol.getClipAmmo());
        assertTrue(pistol.isReloading());
        assertTrue(WeaponItemFactory.computeReloadDurability(Material.WOOD_HOE, pistol) > 0);
    }

    private Zombie mockZombie(double x, double y, double z, boolean baby) {
        Zombie zmb = mock(Zombie.class);
        UUID id = UUID.randomUUID();
        when(zmb.getUniqueId()).thenReturn(id);
        when(zmb.isDead()).thenReturn(false);
        when(zmb.isBaby()).thenReturn(baby);
        when(zmb.getLocation()).thenReturn(new Location(world, x, y, z));
        return zmb;
    }
}
