package com.zombies.enemy;

import com.zombies.api.EconomyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.MechanicsService;
import com.zombies.api.UiService;
import com.zombies.api.WaveService;
import com.zombies.model.AreaId;
import com.zombies.model.BlockPos;
import com.zombies.model.BlockStateData;
import com.zombies.model.Difficulty;
import com.zombies.model.EnemyType;
import com.zombies.model.GoldReason;
import com.zombies.model.PlayerLifeState;
import com.zombies.model.PlayerSession;
import com.zombies.model.Vec3;
import com.zombies.model.WeaponId;
import com.zombies.model.map.WindowDef;
import com.zombies.nms.NmsBridge;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Endermite;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Guardian;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.MagmaCube;
import org.bukkit.entity.Player;
import org.bukkit.entity.Silverfish;
import org.bukkit.entity.Skeleton;
import org.bukkit.entity.SmallFireball;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.SlimeSplitEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class EnemyAiAndBossTest {

    private GameContext context;
    private World world;
    private NmsBridge nms;
    private GameSession session;
    private EconomyService economy;
    private MechanicsService mechanics;
    private WaveService waves;
    private UiService ui;
    private EnemyServiceImpl enemyService;

    @BeforeEach
    void setUp() {
        context = mock(GameContext.class);
        world = mock(World.class);
        nms = mock(NmsBridge.class);
        session = mock(GameSession.class);
        economy = mock(EconomyService.class);
        mechanics = mock(MechanicsService.class);
        waves = mock(WaveService.class);
        ui = mock(UiService.class);

        when(context.getArenaWorld()).thenReturn(world);
        when(context.getNms()).thenReturn(nms);
        when(context.getSession()).thenReturn(session);
        when(context.getEconomy()).thenReturn(economy);
        when(context.getMechanics()).thenReturn(mechanics);
        when(context.getWaves()).thenReturn(waves);
        when(context.getUi()).thenReturn(ui);

        when(nms.applySkullTexture(any(ItemStack.class), anyString(), any(UUID.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        // Dynamic entity mock factory per EntityType
        when(world.spawnEntity(any(Location.class), any(EntityType.class))).thenAnswer(inv -> {
            Location spawnLoc = inv.getArgument(0);
            EntityType entityType = inv.getArgument(1);
            return mockLivingEntity(entityType, spawnLoc);
        });

        enemyService = new EnemyServiceImpl(context);
    }

    @Test
    void registryCoversAll18TypesAndEquipmentMatchesReplayHexAndTiers() {
        EnemyRegistry reg = enemyService.getRegistry();
        assertEquals(EnemyType.values().length, reg.getAllStats().size());
        for (EnemyType type : EnemyType.values()) {
            assertNotNull(reg.getStats(type), "Missing EnemyStats for " + type);
        }

        // Normal Zombie T1-T9 weapon & armor progression
        assertEquals(Material.WOOD_AXE, EnemyEquipmentBuilder.resolveLoadout(EnemyType.NORMAL_ZOMBIE, 1, Difficulty.NORMAL).getWeapon());
        assertEquals(Integer.valueOf(0x000000), EnemyEquipmentBuilder.resolveLoadout(EnemyType.NORMAL_ZOMBIE, 1, Difficulty.NORMAL).getLegsColorRgb());
        assertNull(EnemyEquipmentBuilder.resolveLoadout(EnemyType.NORMAL_ZOMBIE, 1, Difficulty.NORMAL).getChestplate());

        assertEquals(Material.STONE_AXE, EnemyEquipmentBuilder.resolveLoadout(EnemyType.NORMAL_ZOMBIE, 6, Difficulty.NORMAL).getWeapon());
        assertEquals(Material.CHAINMAIL_CHESTPLATE, EnemyEquipmentBuilder.resolveLoadout(EnemyType.NORMAL_ZOMBIE, 8, Difficulty.NORMAL).getChestplate());
        assertEquals(Material.IRON_AXE, EnemyEquipmentBuilder.resolveLoadout(EnemyType.NORMAL_ZOMBIE, 9, Difficulty.NORMAL).getWeapon());
        assertEquals(Material.CHAINMAIL_BOOTS, EnemyEquipmentBuilder.resolveLoadout(EnemyType.NORMAL_ZOMBIE, 11, Difficulty.NORMAL).getBoots());
        assertEquals(Material.IRON_CHESTPLATE, EnemyEquipmentBuilder.resolveLoadout(EnemyType.NORMAL_ZOMBIE, 13, Difficulty.NORMAL).getChestplate());
        assertEquals(Material.IRON_BOOTS, EnemyEquipmentBuilder.resolveLoadout(EnemyType.NORMAL_ZOMBIE, 16, Difficulty.NORMAL).getBoots());

        // Exact replay hex colors & Hard R13+ Diamond Sword upgrade
        EnemyEquipmentBuilder.EquipmentLoadout empNormal =
                EnemyEquipmentBuilder.resolveLoadout(EnemyType.EMPOWERED_ZOMBIE, 13, Difficulty.NORMAL);
        assertEquals(Material.DIAMOND_AXE, empNormal.getWeapon());
        assertEquals(Integer.valueOf(0xFF5555), empNormal.getChestColorRgb());

        EnemyEquipmentBuilder.EquipmentLoadout empHard13 =
                EnemyEquipmentBuilder.resolveLoadout(EnemyType.EMPOWERED_ZOMBIE, 13, Difficulty.HARD);
        assertEquals(Material.DIAMOND_SWORD, empHard13.getWeapon());

        EnemyEquipmentBuilder.EquipmentLoadout magmaHard14 =
                EnemyEquipmentBuilder.resolveLoadout(EnemyType.MAGMA_ZOMBIE, 14, Difficulty.HARD);
        assertEquals(Material.DIAMOND_SWORD, magmaHard14.getWeapon());
        assertEquals(Integer.valueOf(0xFFAA00), magmaHard14.getChestColorRgb());
        assertEquals(Material.SKULL_ITEM, magmaHard14.getHelmet());
        assertNotNull(magmaHard14.getSkullTextureBase64());

        assertEquals(Material.TNT, EnemyEquipmentBuilder.resolveLoadout(EnemyType.LIL_BOMBIE, 5, Difficulty.NORMAL).getHelmet());
        assertEquals(Material.TNT, EnemyEquipmentBuilder.resolveLoadout(EnemyType.BOMBIE_BOSS, 10, Difficulty.NORMAL).getHelmet());
        assertEquals(Integer.valueOf(0xAAAAAA), EnemyEquipmentBuilder.resolveLoadout(EnemyType.SKELEFISH, 21, Difficulty.NORMAL).getChestColorRgb());
        assertEquals(Integer.valueOf(0x01AAAA), EnemyEquipmentBuilder.resolveLoadout(EnemyType.GUARDIAN_ZOMBIE, 22, Difficulty.NORMAL).getChestColorRgb());
        assertEquals(Integer.valueOf(0x382447), EnemyEquipmentBuilder.resolveLoadout(EnemyType.ENDER_ZOMBIE, 23, Difficulty.NORMAL).getChestColorRgb());

        EnemyEquipmentBuilder.EquipmentLoadout inferno =
                EnemyEquipmentBuilder.resolveLoadout(EnemyType.INFERNO_BOSS, 20, Difficulty.NORMAL);
        assertEquals(Integer.valueOf(0xAA0000), inferno.getBootsColorRgb());
        assertEquals(Integer.valueOf(0xFF5555), inferno.getLegsColorRgb());
        assertEquals(Integer.valueOf(0xFFAA00), inferno.getChestColorRgb());
        assertEquals(Material.SKULL_ITEM, inferno.getHelmet());

        // Boss HPs across Normal / Hard / RIP
        assertEquals(240.0, reg.resolveMaxHealth(EnemyType.BOMBIE_BOSS, 10, Difficulty.NORMAL), 1e-6);
        assertEquals(550.0, reg.resolveMaxHealth(EnemyType.BOMBIE_BOSS, 10, Difficulty.HARD), 1e-6);
        assertEquals(750.0, reg.resolveMaxHealth(EnemyType.BOMBIE_BOSS, 10, Difficulty.RIP), 1e-6);
        assertEquals(330.0, reg.resolveMaxHealth(EnemyType.INFERNO_BOSS, 20, Difficulty.NORMAL), 1e-6);
        assertEquals(550.0, reg.resolveMaxHealth(EnemyType.INFERNO_BOSS, 20, Difficulty.HARD), 1e-6);
        assertEquals(750.0, reg.resolveMaxHealth(EnemyType.INFERNO_BOSS, 20, Difficulty.RIP), 1e-6);
        assertEquals(550.0, reg.resolveMaxHealth(EnemyType.BROODMOTHER_BOSS, 30, Difficulty.NORMAL), 1e-6);
        assertEquals(550.0, reg.resolveMaxHealth(EnemyType.BROODMOTHER_BOSS, 30, Difficulty.HARD), 1e-6);
        assertEquals(750.0, reg.resolveMaxHealth(EnemyType.BROODMOTHER_BOSS, 30, Difficulty.RIP), 1e-6);
    }

    @Test
    void windowApproachSlabBreakAndChaseAliveOnlyTransition() {
        WindowDef window = createWindow("W15", AreaId.ALLEY, new Vec3(12.5, 68.0, 28.5), new Vec3(8.0, 69.0, 27.0));
        Location outsideLoc = window.getOutsideSpawn().toLocation(world);

        Player downedCloser = mockPlayer("DownedPlayer", new Location(world, 13.0, 68.0, 28.0), PlayerLifeState.DOWNED);
        Player aliveFarther = mockPlayer("AlivePlayer", new Location(world, 20.0, 68.0, 28.0), PlayerLifeState.ALIVE);
        when(session.getAlivePlayers()).thenReturn(Arrays.asList(downedCloser, aliveFarther));

        when(mechanics.isWindowPassable("W15", false)).thenReturn(false);

        LivingEntity zombie = enemyService.spawnEnemy(EnemyType.NORMAL_ZOMBIE, outsideLoc, 1, Difficulty.NORMAL, window);
        TrackedEnemy tracked = enemyService.getTrackedEnemy(zombie.getUniqueId());
        assertEquals(AiState.APPROACHING_WINDOW, tracked.getAiState());
        assertFalse(tracked.isPastWindow());

        // Verify FOLLOW_RANGE = 96.0 applied on spawn
        verify(nms).setMobAttributes(eq(zombie), eq(96.0), anyDouble(), eq(0.0));

        // Tick 29 times: no slab broken yet
        for (int i = 0; i < 29; i++) {
            enemyService.tickEnemies();
        }
        verify(mechanics, never()).damageWindowSlab("W15");

        // Tick 30: breaks 1 slab
        enemyService.tickEnemies();
        verify(mechanics, times(1)).damageWindowSlab("W15");
        assertEquals(AiState.APPROACHING_WINDOW, tracked.getAiState());

        // Make window passable and tick: transitions to CHASING_PLAYER and targets ONLY alive player (ignores DOWNED)
        when(mechanics.isWindowPassable("W15", false)).thenReturn(true);
        enemyService.tickEnemies();

        assertEquals(AiState.CHASING_PLAYER, tracked.getAiState());
        assertTrue(tracked.isPastWindow());
        verify((Zombie) zombie, atLeastOnce()).setTarget(aliveFarther);
        verify((Zombie) zombie, never()).setTarget(downedCloser);

        // Verify 15s (300 ticks) indoor stuck-mob watchdog re-issues navigation
        Location aliveLoc = aliveFarther.getLocation();
        reset(nms);
        for (int i = 0; i < 300; i++) {
            enemyService.tickEnemies();
        }
        verify(nms, atLeastOnce()).navigateMobTo(eq(zombie), eq(aliveLoc), geq(1.2));

        // Verify Zombie Wolf passes isWolf=true to MechanicsService.isWindowPassable
        when(mechanics.isWindowPassable("W15", true)).thenReturn(true);
        LivingEntity wolf = enemyService.spawnEnemy(EnemyType.ZOMBIE_WOLF, outsideLoc, 4, Difficulty.NORMAL, window);
        enemyService.tickEnemies();
        verify(mechanics, atLeastOnce()).isWindowPassable("W15", true);
        assertEquals(AiState.CHASING_PLAYER, enemyService.getTrackedEnemy(wolf.getUniqueId()).getAiState());
    }

    @Test
    void outsideStuckWatchdogNudgesMobTowardWindowAfter10Seconds() {
        WindowDef window = createWindow("W15", AreaId.ALLEY, new Vec3(12.5, 68.0, 28.5), new Vec3(8.0, 69.0, 27.0));
        when(mechanics.isWindowPassable("W15", false)).thenReturn(false);

        LivingEntity zombie = enemyService.spawnEnemy(
                EnemyType.NORMAL_ZOMBIE, window.getOutsideSpawn().toLocation(world), 1, Difficulty.NORMAL, window);

        for (int i = 0; i < EnemyAiController.OUTSIDE_WATCHDOG_TICKS; i++) {
            enemyService.tickEnemies();
        }

        verify(zombie, atLeastOnce()).setVelocity(any(Vector.class));
        verify(nms, atLeastOnce()).navigateMobTo(eq(zombie), any(Location.class), eq(1.2));
    }

    @Test
    void magmaZombieSplitsInto3MagmaCubesOnlyWhenPastWindowAndAwardsZeroGold() {
        WindowDef window = createWindow("W15", AreaId.ALLEY, new Vec3(12.5, 68.0, 28.5), new Vec3(8.0, 69.0, 27.0));
        Player shooter = mockPlayer("Shooter", new Location(world, 15.0, 68.0, 28.0), PlayerLifeState.ALIVE);
        when(waves.isRoundSpawningComplete()).thenReturn(true);

        // 1) Magma Zombie killed OUTSIDE window (APPROACHING_WINDOW): NO split!
        LivingEntity outsideMagma = enemyService.spawnEnemy(
                EnemyType.MAGMA_ZOMBIE, window.getOutsideSpawn().toLocation(world), 12, Difficulty.NORMAL, window);
        assertFalse(enemyService.getTrackedEnemy(outsideMagma.getUniqueId()).isPastWindow());

        enemyService.damageEnemy(outsideMagma.getUniqueId(), shooter, 100.0, true, WeaponId.SNIPER, false);
        assertEquals(0, enemyService.getAliveEnemyCount(), "Magma Zombie outside window must NOT split");
        verify(session, times(1)).onAllEnemiesCleared();

        // 2) Magma Zombie killed INSIDE/PAST window: spawns 3x MAGMA_CUBE_SPLIT (size=2, 5 HP, 0 Gold)
        reset(session, economy);
        LivingEntity insideMagma = enemyService.spawnEnemy(
                EnemyType.MAGMA_ZOMBIE, new Location(world, 14.0, 68.0, 28.0), 12, Difficulty.NORMAL, null);
        assertTrue(enemyService.getTrackedEnemy(insideMagma.getUniqueId()).isPastWindow());

        enemyService.damageEnemy(insideMagma.getUniqueId(), shooter, 100.0, false, WeaponId.RIFLE, false);

        // Must NOT trigger round clear while the 3 splits are alive!
        assertEquals(3, enemyService.getAliveEnemyCount());
        verify(session, never()).onAllEnemiesCleared();

        // Verify all 3 splits are MAGMA_CUBE_SPLIT with size=2, 5 HP, and award 0 Gold when killed
        reset(economy);
        List<LivingEntity> splits = new ArrayList<LivingEntity>(enemyService.getAliveEnemies());
        assertEquals(3, splits.size());
        for (LivingEntity split : splits) {
            assertEquals(EnemyType.MAGMA_CUBE_SPLIT, enemyService.getEnemyType(split.getUniqueId()));
            assertEquals(5.0, enemyService.getTrackedEnemy(split.getUniqueId()).getMaxHealth(), 1e-6);
            verify((MagmaCube) split).setSize(2);
            enemyService.damageEnemy(split.getUniqueId(), shooter, 10.0, false, WeaponId.PISTOL, false);
        }
        verify(economy, never()).addGold(any(), anyInt(), any(), anyBoolean());
        assertEquals(0, enemyService.getAliveEnemyCount());
        verify(session, times(1)).onAllEnemiesCleared();
    }

    @Test
    void enderZombieKnockbackStunImmunityEnrageAndEndermiteTeleport() {
        Location spawnLoc = new Location(world, 15.0, 68.0, 20.0);
        Player shooter = mockPlayer("Shooter", new Location(world, 30.0, 68.0, 20.0), PlayerLifeState.ALIVE);
        when(session.getAlivePlayers()).thenReturn(Collections.singletonList(shooter));

        LivingEntity ender = enemyService.spawnEnemy(EnemyType.ENDER_ZOMBIE, spawnLoc, 23, Difficulty.NORMAL, null);
        TrackedEnemy tracked = enemyService.getTrackedEnemy(ender.getUniqueId());

        // Knockback resistance 1.0 on spawn + custom skull applied
        verify(nms).setMobAttributes(eq(ender), eq(96.0), anyDouble(), eq(1.0));
        verify(nms).applySkullTexture(any(ItemStack.class), eq(EnemyEquipmentBuilder.SKULL_ENDER), any(UUID.class));

        // Immune to Elder Gun stun (Slowness IV -> amplifier 3)
        assertFalse(enemyService.applySlowEffect(ender.getUniqueId(), 30, 3));
        // Still allows Frozen Bullets light slow (amplifier 1)
        assertTrue(enemyService.applySlowEffect(ender.getUniqueId(), 24, 1));

        // Immune to knockback from The Puncher
        enemyService.knockbackEnemiesInRadius(spawnLoc, 5.0, new Vector(1.0, 0.5, 0.0), shooter, 6.0, 3);
        verify(ender, never()).setVelocity(any(Vector.class));

        // First hit enraged Ender Zombie (+40% speed + Speed II)
        assertTrue(tracked.isEnraged());
        verify(nms).setMobAttributes(eq(ender), eq(96.0), eq(tracked.getBaseSpeed() * 1.40), eq(1.0));
        verify(ender, atLeastOnce()).addPotionEffect(any(PotionEffect.class), eq(true));

        // Killing Ender Zombie spawns 1x ENDERMITE_SPLIT
        enemyService.damageEnemy(ender.getUniqueId(), shooter, 200.0, true, WeaponId.SNIPER, false);
        assertEquals(1, enemyService.getAliveEnemyCount());
        LivingEntity mite = enemyService.getAliveEnemies().iterator().next();
        assertEquals(EnemyType.ENDERMITE_SPLIT, enemyService.getEnemyType(mite.getUniqueId()));

        // After 60 ticks (3.0s), Endermite teleports toward distant player (> 6 blocks away)
        for (int i = 0; i < BossAbilityController.ENDERMITE_TELEPORT_INTERVAL_TICKS; i++) {
            enemyService.tickEnemies();
        }
        verify(mite, atLeastOnce()).teleport(any(Location.class));
    }

    @Test
    void lilBombieExplosionAndSkelefishArrowSilverfishAndGuardianLaser() {
        Location center = new Location(world, 15.0, 68.0, 20.0);
        Player nearPlayer = mockPlayer("Near", new Location(world, 16.5, 68.0, 20.0), PlayerLifeState.ALIVE);
        Player farPlayer = mockPlayer("Far", new Location(world, 25.0, 68.0, 20.0), PlayerLifeState.ALIVE);
        when(session.getAlivePlayers()).thenReturn(Arrays.asList(nearPlayer, farPlayer));

        // Lil Bombie explodes on death (radius 3.0)
        LivingEntity lilBombie = enemyService.spawnEnemy(EnemyType.LIL_BOMBIE, center, 5, Difficulty.NORMAL, null);
        enemyService.damageEnemy(lilBombie.getUniqueId(), nearPlayer, 50.0, false, WeaponId.PISTOL, false);
        verify(nearPlayer, times(1)).damage(eq(6.0), eq(lilBombie));
        verify(farPlayer, never()).damage(anyDouble(), any());
        verify(world, never()).createExplosion(anyDouble(), anyDouble(), anyDouble(), anyFloat());

        // Skelefish arrow hits player -> spawns 1x SILVERFISH_SPLIT
        LivingEntity skelefish = enemyService.spawnEnemy(EnemyType.SKELEFISH, center, 21, Difficulty.NORMAL, null);
        Arrow arrow = mock(Arrow.class);
        when(arrow.getShooter()).thenReturn((Skeleton) skelefish);
        EntityDamageByEntityEvent arrowEvent = new EntityDamageByEntityEvent(
                arrow, nearPlayer, EntityDamageEvent.DamageCause.PROJECTILE, 4.0);
        enemyService.getEventListener().onEntityDamageByEntity(arrowEvent);
        assertEquals(2, enemyService.getAliveEnemyCount());
        boolean foundSilverfish = false;
        for (LivingEntity e : enemyService.getAliveEnemies()) {
            if (enemyService.getEnemyType(e.getUniqueId()) == EnemyType.SILVERFISH_SPLIT) {
                foundSilverfish = true;
            }
        }
        assertTrue(foundSilverfish, "Skelefish arrow hit must spawn SILVERFISH_SPLIT");

        // Guardian Zombie periodic laser beam damages nearby player
        reset(nearPlayer);
        when(nearPlayer.getUniqueId()).thenReturn(UUID.randomUUID());
        when(nearPlayer.getLocation()).thenReturn(new Location(world, 16.5, 68.0, 20.0));
        when(session.getAlivePlayers()).thenReturn(Collections.singletonList(nearPlayer));

        LivingEntity guardianZombie = enemyService.spawnEnemy(EnemyType.GUARDIAN_ZOMBIE, center, 22, Difficulty.NORMAL, null);
        for (int i = 0; i < BossAbilityController.GUARDIAN_ZOMBIE_LASER_INTERVAL_TICKS; i++) {
            enemyService.tickEnemies();
        }
        verify(nearPlayer, atLeastOnce()).damage(eq(4.0), eq(guardianZombie));
        verify(ui, atLeastOnce()).playSound(any(Location.class), eq("mob.guardian.attack"), anyFloat(), anyFloat());
    }

    @Test
    void bombieInfernoBroodmotherAbilitiesAndInstaKillImmunity() {
        Location center = new Location(world, 15.0, 68.0, 20.0);
        Player p1 = mockPlayer("P1", new Location(world, 17.0, 68.0, 20.0), PlayerLifeState.ALIVE);
        Player p2 = mockPlayer("P2", new Location(world, 15.0, 68.0, 23.0), PlayerLifeState.ALIVE);
        when(session.getAlivePlayers()).thenReturn(Arrays.asList(p1, p2));
        when(mechanics.isInstaKillActive()).thenReturn(true);

        // 1) Normal zombie dies in 1 hit during Insta-Kill (+50 Gold INSTA_KILL)
        LivingEntity normal = enemyService.spawnEnemy(EnemyType.NORMAL_ZOMBIE, center, 10, Difficulty.NORMAL, null);
        enemyService.damageEnemy(normal.getUniqueId(), p1, 6.0, false, WeaponId.PISTOL, false);
        assertEquals(0, enemyService.getAliveEnemyCount());
        verify(economy).addGold(p1.getUniqueId(), 50, GoldReason.INSTA_KILL, true);
        verify(normal, atLeastOnce()).setNoDamageTicks(0);

        // 2) Bombie Boss: immune to Insta-Kill, explodes every 50 ticks, summons Lil Bombie every 100 ticks
        LivingEntity bombie = enemyService.spawnEnemy(EnemyType.BOMBIE_BOSS, center, 10, Difficulty.NORMAL, null);
        enemyService.damageEnemy(bombie.getUniqueId(), p1, 10.0, false, WeaponId.PISTOL, false);
        assertEquals(230.0, enemyService.getTrackedEnemy(bombie.getUniqueId()).getCurrentHealth(), 1e-6);

        for (int t = 0; t < 100; t++) {
            enemyService.tickEnemies();
        }
        // 2 explosions (ticks 50 & 100) + 1 summoned Lil Bombie (tick 100)
        verify(p1, times(2)).damage(eq(6.0), eq(bombie));
        verify(p2, times(2)).damage(eq(6.0), eq(bombie));
        assertEquals(2, enemyService.getAliveEnemyCount());

        enemyService.clearAllEnemies();

        // 3) Inferno Boss: immune to Insta-Kill & fire, melee ignites player, launches fireball & spawns fire trails
        LivingEntity inferno = enemyService.spawnEnemy(EnemyType.INFERNO_BOSS, center, 20, Difficulty.NORMAL, null);
        enemyService.damageEnemy(inferno.getUniqueId(), p1, 10.0, false, WeaponId.PISTOL, true);
        assertEquals(320.0, enemyService.getTrackedEnemy(inferno.getUniqueId()).getCurrentHealth(), 1e-6);
        enemyService.igniteEnemy(inferno.getUniqueId(), 100);
        verify(inferno, never()).setFireTicks(anyInt());

        // Melee hit ignites player
        EntityDamageByEntityEvent infernoMelee = new EntityDamageByEntityEvent(
                inferno, p1, EntityDamageEvent.DamageCause.ENTITY_ATTACK, 2.0);
        enemyService.getEventListener().onEntityDamageByEntity(infernoMelee);
        verify(p1, atLeastOnce()).setFireTicks(80);

        // Tick 60 ticks: shoots SmallFireball & spawns fire trail zones
        for (int t = 0; t < 60; t++) {
            enemyService.tickEnemies();
        }
        verify(inferno, atLeastOnce()).launchProjectile(eq(SmallFireball.class), any(Vector.class));
        assertFalse(enemyService.getBossAbilityController().getActiveFireZones().isEmpty());

        enemyService.clearAllEnemies();

        // 4) Broodmother Boss: immune to Insta-Kill, fires simultaneous lasers at BOTH nearby players
        reset(p1, p2);
        when(p1.getUniqueId()).thenReturn(UUID.randomUUID());
        when(p1.getLocation()).thenReturn(new Location(world, 17.0, 68.0, 20.0));
        when(p2.getUniqueId()).thenReturn(UUID.randomUUID());
        when(p2.getLocation()).thenReturn(new Location(world, 15.0, 68.0, 23.0));
        when(session.getAlivePlayers()).thenReturn(Arrays.asList(p1, p2));

        LivingEntity broodmother = enemyService.spawnEnemy(EnemyType.BROODMOTHER_BOSS, center, 30, Difficulty.NORMAL, null);
        enemyService.damageEnemy(broodmother.getUniqueId(), p1, 20.0, true, WeaponId.SNIPER, false);
        assertEquals(530.0, enemyService.getTrackedEnemy(broodmother.getUniqueId()).getCurrentHealth(), 1e-6);

        for (int t = 0; t < 60; t++) {
            enemyService.tickEnemies();
        }
        verify(p1, times(1)).damage(eq(5.0), eq(broodmother));
        verify(p2, times(1)).damage(eq(5.0), eq(broodmother));
    }

    @Test
    void eventListenerCancelsDropsXpDaylightBurnFriendlyFireDownedTargetAndSlimeSplit() {
        Location loc = new Location(world, 15.0, 68.0, 20.0);
        LivingEntity zombieA = enemyService.spawnEnemy(EnemyType.NORMAL_ZOMBIE, loc, 1, Difficulty.NORMAL, null);
        LivingEntity zombieB = enemyService.spawnEnemy(EnemyType.NORMAL_ZOMBIE, loc, 1, Difficulty.NORMAL, null);
        LivingEntity magmaCube = enemyService.spawnEnemy(EnemyType.MAGMA_CUBE_SPLIT, loc, 12, Difficulty.NORMAL, null);

        // Daylight combustion cancelled
        EntityCombustEvent combust = new EntityCombustEvent(zombieA, 8);
        enemyService.getEventListener().onEntityCombust(combust);
        assertTrue(combust.isCancelled());

        // Friendly fire between enemies cancelled
        EntityDamageByEntityEvent ffEnemy = new EntityDamageByEntityEvent(
                zombieA, zombieB, EntityDamageEvent.DamageCause.ENTITY_ATTACK, 5.0);
        enemyService.getEventListener().onEntityDamageByEntity(ffEnemy);
        assertTrue(ffEnemy.isCancelled());

        // Friendly fire between players cancelled
        Player p1 = mockPlayer("P1", loc, PlayerLifeState.ALIVE);
        Player p2 = mockPlayer("P2", loc, PlayerLifeState.DOWNED);
        EntityDamageByEntityEvent ffPlayer = new EntityDamageByEntityEvent(
                p1, p2, EntityDamageEvent.DamageCause.ENTITY_ATTACK, 5.0);
        enemyService.getEventListener().onEntityDamageByEntity(ffPlayer);
        assertTrue(ffPlayer.isCancelled());

        // Targeting a DOWNED player cancelled
        EntityTargetLivingEntityEvent targetDowned = new EntityTargetLivingEntityEvent(
                zombieA, p2, EntityTargetLivingEntityEvent.TargetReason.CLOSEST_PLAYER);
        enemyService.getEventListener().onEntityTarget(targetDowned);
        assertTrue(targetDowned.isCancelled());

        // MagmaCube vanilla split cancelled
        SlimeSplitEvent slimeSplit = new SlimeSplitEvent((MagmaCube) magmaCube, 2);
        enemyService.getEventListener().onSlimeSplit(slimeSplit);
        assertTrue(slimeSplit.isCancelled());

        // Vanilla drops & XP cleared on death
        List<ItemStack> drops = new ArrayList<ItemStack>();
        drops.add(new ItemStack(Material.ROTTEN_FLESH, 2));
        EntityDeathEvent death = new EntityDeathEvent(zombieA, drops, 5);
        enemyService.getEventListener().onEntityDeath(death);
        assertTrue(death.getDrops().isEmpty());
        assertEquals(0, death.getDroppedExp());
    }

    @Test
    void radiusQueriesPoisonAndDragonsWrathKillAllInRadius() {
        Location origin = new Location(world, 15.0, 68.0, 20.0);
        Location near = new Location(world, 20.0, 68.0, 20.0);
        Location far = new Location(world, 45.0, 68.0, 20.0);
        Player credit = mockPlayer("Dragon", origin, PlayerLifeState.ALIVE);

        LivingEntity zNear = enemyService.spawnEnemy(EnemyType.NORMAL_ZOMBIE, near, 1, Difficulty.NORMAL, null);
        LivingEntity zFar = enemyService.spawnEnemy(EnemyType.NORMAL_ZOMBIE, far, 1, Difficulty.NORMAL, null);

        assertTrue(enemyService.hasEnemyNear(origin, 10.0));
        assertFalse(enemyService.hasEnemyNear(new Location(world, -30.0, 68.0, -30.0), 5.0));

        assertTrue(enemyService.applyPoisonEffect(zNear.getUniqueId(), 60, 1));
        verify(zNear, atLeastOnce()).addPotionEffect(any(PotionEffect.class), eq(true));

        int killed = enemyService.killAllEnemiesInRadius(origin, 15.0, credit);
        assertEquals(1, killed);
        assertEquals(1, enemyService.getAliveEnemyCount());
        assertTrue(enemyService.isGameEnemy(zFar));
        assertFalse(enemyService.isGameEnemy(zNear));
        verify(mechanics, times(1)).onEnemyKilled(eq(EnemyType.NORMAL_ZOMBIE), any(Location.class), eq(credit));
    }

    private Player mockPlayer(String name, Location loc, PlayerLifeState state) {
        UUID id = UUID.randomUUID();
        Player p = mock(Player.class);
        when(p.getUniqueId()).thenReturn(id);
        when(p.getName()).thenReturn(name);
        when(p.getLocation()).thenReturn(loc);
        when(p.isDead()).thenReturn(false);

        PlayerSession ps = new PlayerSession(id, name);
        ps.setLifeState(state);
        when(session.getPlayerSession(id)).thenReturn(ps);
        return p;
    }

    private LivingEntity mockLivingEntity(EntityType entityType, Location loc) {
        LivingEntity entity;
        switch (entityType) {
            case WOLF:
                entity = mock(Wolf.class);
                break;
            case MAGMA_CUBE:
                entity = mock(MagmaCube.class);
                break;
            case SKELETON:
                entity = mock(Skeleton.class);
                break;
            case SILVERFISH:
                entity = mock(Silverfish.class);
                break;
            case GUARDIAN:
                entity = mock(Guardian.class);
                break;
            case ENDERMITE:
                entity = mock(Endermite.class);
                break;
            default:
                entity = mock(Zombie.class);
                break;
        }
        UUID id = UUID.randomUUID();
        EntityEquipment equip = mock(EntityEquipment.class);
        when(entity.getUniqueId()).thenReturn(id);
        when(entity.getLocation()).thenReturn(loc != null ? loc.clone() : new Location(world, 0, 68, 0));
        when(entity.getEquipment()).thenReturn(equip);
        when(entity.isDead()).thenReturn(false);
        when(entity.getMaxHealth()).thenReturn(20.0);
        return entity;
    }

    @Test
    void enemiesDespawnAfterFiveMinutesMaxLifetimeAndClearRound() {
        Location spawnLoc = new Location(world, 15.0, 68.0, 20.0);
        when(waves.isRoundSpawningComplete()).thenReturn(true);

        LivingEntity zmb = enemyService.spawnEnemy(EnemyType.NORMAL_ZOMBIE, spawnLoc, 1, Difficulty.NORMAL, null);
        TrackedEnemy tracked = enemyService.getTrackedEnemy(zmb.getUniqueId());
        assertEquals(TrackedEnemy.DEFAULT_MAX_LIFETIME_TICKS, tracked.getMaxLifetimeTicks());
        assertEquals(6000, tracked.getMaxLifetimeTicks());

        // Fast-forward to 5999 ticks alive -> still alive
        for (int i = 0; i < 5999; i++) {
            tracked.incrementTicksAlive();
        }
        enemyService.tickEnemies(); // becomes 6000 after tick
        assertEquals(1, enemyService.getAliveEnemyCount());

        // Next tick sees ticksAlive >= 6000 -> despawns and clears round
        enemyService.tickEnemies();
        assertEquals(0, enemyService.getAliveEnemyCount());
        verify(zmb).remove();
        verify(session).onAllEnemiesCleared();
    }

    private static WindowDef createWindow(String id, AreaId area, Vec3 inside, Vec3 outside) {
        BlockPos p = new BlockPos((int) inside.getX(), (int) inside.getY(), (int) inside.getZ());
        return new WindowDef(
                id,
                area,
                6,
                p,
                p,
                inside,
                outside,
                new int[]{-1, 0, 0},
                Collections.<BlockStateData>emptyList());
    }

    private static double geq(double min) {
        return org.mockito.AdditionalMatchers.geq(min);
    }
}
