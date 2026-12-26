package com.zombies.wave;

import com.zombies.api.EnemyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.MechanicsService;
import com.zombies.model.AreaId;
import com.zombies.model.BlockPos;
import com.zombies.model.BlockStateData;
import com.zombies.model.Difficulty;
import com.zombies.model.EnemyType;
import com.zombies.model.SpawnPoint;
import com.zombies.model.Vec3;
import com.zombies.model.map.ArmorShopDef;
import com.zombies.model.map.BlockEntityDef;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.DoorDef;
import com.zombies.model.map.LuckyChestConfig;
import com.zombies.model.map.LuckyChestSiteDef;
import com.zombies.model.map.PaintingDef;
import com.zombies.model.map.PerkMachineDef;
import com.zombies.model.map.PowerSwitchDef;
import com.zombies.model.map.SignDef;
import com.zombies.model.map.TeamMachineDef;
import com.zombies.model.map.TeamMachineItemDef;
import com.zombies.model.map.UltimateMachineDef;
import com.zombies.model.map.WallBuyDef;
import com.zombies.model.map.WindowDef;
import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RoundTableAndWaveTest {

    private RoundTableRegistry registry;
    private DifficultyScaler scaler;

    @BeforeEach
    void setUp() {
        registry = new RoundTableRegistry();
        scaler = new DifficultyScaler();
    }

    @Test
    void exactWaveSpawnTimersForAll30Rounds() {
        int[][] expectedTimes = new int[][]{
                {10, 20},         // R01
                {10, 20},         // R02
                {10, 20, 35},     // R03
                {10, 20, 35},     // R04
                {10, 22, 37},     // R05
                {10, 22, 44},     // R06
                {10, 25, 47},     // R07
                {10, 25, 50},     // R08
                {10, 22, 38},     // R09
                {10, 24, 45},     // R10
                {10, 25, 48},     // R11
                {10, 25, 50},     // R12
                {10, 25, 50},     // R13
                {10, 25, 45},     // R14
                {10, 25, 46},     // R15
                {10, 24, 47},     // R16
                {10, 24, 47},     // R17
                {10, 24, 47},     // R18
                {10, 24, 47},     // R19
                {10, 24, 49},     // R20
                {10, 23, 44},     // R21
                {10, 23, 45},     // R22
                {10, 23, 42},     // R23
                {10, 23, 43},     // R24
                {10, 23, 43},     // R25
                {10, 23, 36},     // R26
                {10, 24, 44},     // R27
                {10, 24, 42},     // R28
                {10, 24, 42},     // R29
                {10, 24, 45}      // R30
        };

        assertEquals(30, registry.getAllNormalRounds().size());
        for (int round = 1; round <= 30; round++) {
            RoundDefinition def = registry.getNormalRound(round);
            assertNotNull(def, "Round " + round + " missing");
            assertEquals(round, def.getRoundNumber());
            assertArrayEquals(expectedTimes[round - 1], def.getWaveTimesSeconds(), "Wave times mismatch on R" + round);
            assertEquals(expectedTimes[round - 1].length, def.getWaves().size());

            // Verify wave sub-counts sum exactly to total round count
            int waveSum = 0;
            for (int w = 0; w < def.getWaves().size(); w++) {
                WaveDefinition wave = def.getWaves().get(w);
                assertEquals(expectedTimes[round - 1][w], wave.getSpawnTimeSeconds());
                assertEquals(expectedTimes[round - 1][w] * 20, wave.getSpawnTimeTicks());
                waveSum += wave.getTotalCount();
            }
            assertEquals(def.getTotalCount(), waveSum, "Wave counts must sum to total on R" + round);
        }
    }

    @Test
    void exactNormalCountsForRounds1To30FromReplayAndSpec() {
        int[] expectedTotals = new int[]{
                8, 10, 12, 14, 18, 18, 16, 20, 26, 28,
                26, 30, 32, 35, 38, 37, 41, 37, 42, 50,
                61, 65, 55, 68, 69, 78, 76, 86, 94, 101
        };

        for (int round = 1; round <= 30; round++) {
            RoundDefinition def = registry.getNormalRound(round);
            assertEquals(expectedTotals[round - 1], def.getTotalCount(), "Normal total mismatch on R" + round);
        }

        // Spot-check exact compositions on key rounds
        RoundDefinition r10 = registry.getNormalRound(10);
        assertEquals(15, r10.getCountFor(EnemyType.NORMAL_ZOMBIE));
        assertEquals(5, r10.getCountFor(EnemyType.LIL_BOMBIE));
        assertEquals(4, r10.getCountFor(EnemyType.ZOMBIE_WOLF));
        assertEquals(3, r10.getCountFor(EnemyType.PIG_ZOMBIE));
        assertEquals(1, r10.getCountFor(EnemyType.BOMBIE_BOSS));

        RoundDefinition r15 = registry.getNormalRound(15);
        assertEquals(4, r15.getCountFor(EnemyType.BLAZE));

        RoundDefinition r20 = registry.getNormalRound(20);
        assertEquals(33, r20.getCountFor(EnemyType.FIRE_ZOMBIE));
        assertEquals(16, r20.getCountFor(EnemyType.MAGMA_ZOMBIE));
        assertEquals(1, r20.getCountFor(EnemyType.INFERNO_BOSS));

        RoundDefinition r22 = registry.getNormalRound(22);
        assertEquals(65, r22.getCountFor(EnemyType.GUARDIAN_ZOMBIE));

        RoundDefinition r26 = registry.getNormalRound(26);
        assertEquals(78, r26.getCountFor(EnemyType.ZOMBIE_WOLF));
        assertEquals(1, r26.getTotalSpawns().size());

        RoundDefinition r30 = registry.getNormalRound(30);
        assertEquals(70, r30.getCountFor(EnemyType.NORMAL_ZOMBIE));
        assertEquals(15, r30.getCountFor(EnemyType.GUARDIAN_ZOMBIE));
        assertEquals(15, r30.getCountFor(EnemyType.ENDER_ZOMBIE));
        assertEquals(1, r30.getCountFor(EnemyType.BROODMOTHER_BOSS));
    }

    @Test
    void hardDifficultyExactMatch2R1To14AndScaling() {
        int[] expectedHardR1To14 = new int[]{
                9, 13, 16, 16, 24, 26, 21, 22, 32, 33, 36, 34, 42, 46
        };

        for (int round = 1; round <= 14; round++) {
            RoundDefinition hard = scaler.scaleRound(registry.getNormalRound(round), Difficulty.HARD);
            assertEquals(expectedHardR1To14[round - 1], hard.getTotalCount(), "Hard R" + round + " count mismatch");
        }

        // Verify R1 Hard adds +1 Pig Zombie
        RoundDefinition hardR1 = scaler.scaleRound(registry.getNormalRound(1), Difficulty.HARD);
        assertEquals(8, hardR1.getCountFor(EnemyType.NORMAL_ZOMBIE));
        assertEquals(1, hardR1.getCountFor(EnemyType.PIG_ZOMBIE));

        // Verify Hard boss rounds [10, 15, 20, 25, 30] and 2x Broodmother R30
        for (int round = 1; round <= 30; round++) {
            RoundDefinition hard = scaler.scaleRound(registry.getNormalRound(round), Difficulty.HARD);
            assertEquals(Difficulty.HARD.isBossRound(round), hard.hasBoss(), "Hard boss flag mismatch on R" + round);
        }
        RoundDefinition hardR15 = scaler.scaleRound(registry.getNormalRound(15), Difficulty.HARD);
        assertEquals(1, hardR15.getCountFor(EnemyType.BOMBIE_BOSS));
        RoundDefinition hardR25 = scaler.scaleRound(registry.getNormalRound(25), Difficulty.HARD);
        assertEquals(1, hardR25.getCountFor(EnemyType.INFERNO_BOSS));
        RoundDefinition hardR30 = scaler.scaleRound(registry.getNormalRound(30), Difficulty.HARD);
        assertEquals(2, hardR30.getCountFor(EnemyType.BROODMOTHER_BOSS));
        assertEquals(Math.round(70 * 1.30), hardR30.getCountFor(EnemyType.NORMAL_ZOMBIE));

        // Verify Hard HP multiplier (+25%) and Diamond Sword R13+ flag
        assertEquals(1.25, DifficultyScaler.getHealthMultiplier(Difficulty.HARD), 1e-6);
        assertFalse(DifficultyScaler.usesDiamondSwordUpgrade(Difficulty.HARD, 12));
        assertTrue(DifficultyScaler.usesDiamondSwordUpgrade(Difficulty.HARD, 13));
        assertFalse(DifficultyScaler.usesDiamondSwordUpgrade(Difficulty.NORMAL, 15));
    }

    @Test
    void ripDifficultyBossScheduleAndScaling() {
        for (int round = 1; round <= 30; round++) {
            RoundDefinition rip = scaler.scaleRound(registry.getNormalRound(round), Difficulty.RIP);
            assertEquals(Difficulty.RIP.isBossRound(round), rip.hasBoss(), "RIP boss flag mismatch on R" + round);
        }

        RoundDefinition ripR5 = scaler.scaleRound(registry.getNormalRound(5), Difficulty.RIP);
        assertEquals(1, ripR5.getCountFor(EnemyType.BOMBIE_BOSS));

        RoundDefinition ripR30 = scaler.scaleRound(registry.getNormalRound(30), Difficulty.RIP);
        assertEquals(3, ripR30.getCountFor(EnemyType.BROODMOTHER_BOSS));
        assertEquals(Math.round(70 * 1.50), ripR30.getCountFor(EnemyType.NORMAL_ZOMBIE));
        assertEquals(1.50, DifficultyScaler.getHealthMultiplier(Difficulty.RIP), 1e-6);
    }

    @Test
    void waveSpawnerTimedExecutionAndActiveWindowRestriction() {
        GameContext ctx = mock(GameContext.class);
        MechanicsService mechanics = mock(MechanicsService.class);
        EnemyService enemies = mock(EnemyService.class);
        GameSession session = mock(GameSession.class);
        World world = mock(World.class);

        WindowDef alleyW15 = createWindow("W15", AreaId.ALLEY, new Vec3(12.5, 68.0, 28.5), new Vec3(8.0, 69.0, 27.0));
        WindowDef alleyW16 = createWindow("W16", AreaId.ALLEY, new Vec3(12.5, 68.0, 40.5), new Vec3(8.0, 69.0, 39.0));
        List<WindowDef> unlockedAlleyWindows = Arrays.asList(alleyW15, alleyW16);

        when(ctx.getMechanics()).thenReturn(mechanics);
        when(ctx.getEnemies()).thenReturn(enemies);
        when(ctx.getSession()).thenReturn(session);
        when(ctx.getArenaWorld()).thenReturn(world);
        when(mechanics.getActiveWindows()).thenReturn(unlockedAlleyWindows);
        when(enemies.getAliveEnemyCount()).thenReturn(4);

        WaveServiceImpl waveService = new WaveServiceImpl(ctx);
        waveService.startRound(1, Difficulty.NORMAL);

        assertEquals(8, waveService.getTotalPlannedForRound());
        assertEquals(8, waveService.getRemainingToSpawn());
        assertFalse(waveService.isRoundSpawningComplete());

        // Tick 199 times (9.95s): zero spawns before +10.0s
        for (int i = 0; i < 199; i++) {
            waveService.tickWaves();
        }
        verify(enemies, never()).spawnEnemy(any(), any(), anyInt(), any(), any());

        // Tick 200 (10.0s): Wave 1 spawns 4 zombies
        waveService.tickWaves();
        assertEquals(4, waveService.getRemainingToSpawn());
        assertFalse(waveService.isRoundSpawningComplete());

        // Tick 201..399: no additional spawns before +20.0s
        for (int i = 0; i < 199; i++) {
            waveService.tickWaves();
        }
        assertEquals(4, waveService.getRemainingToSpawn());

        // Tick 400 (20.0s): Wave 2 spawns remaining 4 zombies and completes round spawning
        waveService.tickWaves();
        assertEquals(0, waveService.getRemainingToSpawn());
        assertTrue(waveService.isRoundSpawningComplete());

        ArgumentCaptor<WindowDef> windowCaptor = ArgumentCaptor.forClass(WindowDef.class);
        verify(enemies, times(8)).spawnEnemy(
                eq(EnemyType.NORMAL_ZOMBIE), any(Location.class), eq(1), eq(Difficulty.NORMAL), windowCaptor.capture());

        // Every spawn must be strictly inside unlocked Alley windows
        for (WindowDef usedWindow : windowCaptor.getAllValues()) {
            assertNotNull(usedWindow);
            assertEquals(AreaId.ALLEY, usedWindow.getArea());
        }

        // Reset clears active wave state
        waveService.reset();
        assertEquals(0, waveService.getTotalPlannedForRound());
        assertEquals(0, waveService.getRemainingToSpawn());
        assertFalse(waveService.isRoundSpawningComplete());
    }

    @Test
    void powerStationBlazesSpawnInsidePowerStationWhenUnlockedElseActiveWindows() {
        GameContext ctx = mock(GameContext.class);
        MechanicsService mechanics = mock(MechanicsService.class);
        EnemyService enemies = mock(EnemyService.class);
        GameSession session = mock(GameSession.class);
        World world = mock(World.class);

        WindowDef alleyW15 = createWindow("W15", AreaId.ALLEY, new Vec3(12.5, 68.0, 28.5), new Vec3(8.0, 69.0, 27.0));
        WindowDef psW06 = createWindow("W06", AreaId.POWER_STATION, new Vec3(-10.0, 82.0, 57.5), new Vec3(-10.0, 83.0, 61.0));
        DeadEndMapData mapData = createMinimalMapData(Arrays.asList(alleyW15, psW06));

        when(ctx.getMechanics()).thenReturn(mechanics);
        when(ctx.getEnemies()).thenReturn(enemies);
        when(ctx.getSession()).thenReturn(session);
        when(ctx.getMapData()).thenReturn(mapData);
        when(ctx.getArenaWorld()).thenReturn(world);
        when(enemies.getAliveEnemyCount()).thenReturn(10);

        // Case 1: Power Station unlocked -> Blazes spawn inside Power Station with assignedWindow == null
        when(mechanics.isAreaUnlocked(AreaId.POWER_STATION)).thenReturn(true);
        when(mechanics.getActiveWindows()).thenReturn(Arrays.asList(alleyW15, psW06));

        WaveServiceImpl waveService = new WaveServiceImpl(ctx);
        waveService.startRound(15, Difficulty.NORMAL);
        for (int t = 0; t < 46 * 20; t++) {
            waveService.tickWaves();
        }
        assertTrue(waveService.isRoundSpawningComplete());

        ArgumentCaptor<Location> blazeLocCaptor = ArgumentCaptor.forClass(Location.class);
        verify(enemies, times(4)).spawnEnemy(
                eq(EnemyType.BLAZE), blazeLocCaptor.capture(), eq(15), eq(Difficulty.NORMAL), isNull());
        for (Location loc : blazeLocCaptor.getAllValues()) {
            assertEquals(-10.0, loc.getX(), 1e-6);
            assertEquals(82.0, loc.getY(), 1e-6);
            assertEquals(57.5, loc.getZ(), 1e-6);
        }

        // Case 2: Power Station locked -> Blazes fall back to active Alley window
        reset(enemies);
        when(enemies.getAliveEnemyCount()).thenReturn(10);
        when(mechanics.isAreaUnlocked(AreaId.POWER_STATION)).thenReturn(false);
        when(session.isAreaUnlocked(AreaId.POWER_STATION)).thenReturn(false);
        when(mechanics.getActiveWindows()).thenReturn(Collections.singletonList(alleyW15));

        waveService.startRound(15, Difficulty.NORMAL);
        for (int t = 0; t < 46 * 20; t++) {
            waveService.tickWaves();
        }
        verify(enemies, times(4)).spawnEnemy(
                eq(EnemyType.BLAZE), any(Location.class), eq(15), eq(Difficulty.NORMAL), eq(alleyW15));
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

    private static DeadEndMapData createMinimalMapData(List<WindowDef> windows) {
        return new DeadEndMapData(
                "Dead End",
                "ZOMBIES_DEAD_END",
                new SpawnPoint(13.5, 68.0, 19.5, -45.0f, 0.0f, AreaId.ALLEY),
                new Vec3(20.5, 68.0, 26.5),
                Collections.<String>emptyList(),
                new BlockPos(-50, 60, -40),
                new BlockPos(60, 130, 80),
                Collections.<DoorDef>emptyList(),
                windows,
                Collections.<WallBuyDef>emptyList(),
                Collections.<ArmorShopDef>emptyList(),
                Collections.<PerkMachineDef>emptyList(),
                new PowerSwitchDef("Power Switch", AreaId.POWER_STATION, 1000,
                        new Vec3(6.5, 82.75, 43.5), new BlockPos(6, 83, 43),
                        69, (byte) 2, 69, (byte) 10, Collections.<String>emptyList(), "ACTIVE"),
                new UltimateMachineDef("Ultimate Machine", AreaId.GARDEN, 1500, true,
                        new Vec3(17.5, 68.25, -31.5), Collections.<String>emptyList()),
                new TeamMachineDef("Team Machine", AreaId.ROOF_TOP, true,
                        new Vec3(-39.5, 82.75, 51.5), new BlockPos(-40, 83, 51),
                        Collections.<String>emptyList(), "Team Machine", 27, Collections.<TeamMachineItemDef>emptyList()),
                new LuckyChestConfig(1000, 10, 5, Collections.<String>emptyList(),
                        "rolling", "claim", Collections.<LuckyChestSiteDef>emptyList()),
                Collections.<SignDef>emptyList(),
                Collections.<BlockEntityDef>emptyList(),
                Collections.<PaintingDef>emptyList()
        );
    }
}
