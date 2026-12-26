package com.zombies.wave;

import com.zombies.api.EnemyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.MechanicsService;
import com.zombies.model.AreaId;
import com.zombies.model.Difficulty;
import com.zombies.model.EnemyType;
import com.zombies.model.Vec3;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.WindowDef;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Timed wave spawner that dispatches mobs across unlocked areas' active windows
 * and spawns Round 15-18 Blazes inside Power Station when unlocked.
 */
public class WaveSpawner {

    private static final List<Vec3> POWER_STATION_BLAZE_FALLBACKS = Collections.unmodifiableList(Arrays.asList(
            new Vec3(-10.0, 82.0, 57.5),
            new Vec3(-1.5, 82.0, 58.5),
            new Vec3(2.5, 82.0, 38.5),
            new Vec3(-4.5, 82.0, 48.5)
    ));

    private final GameContext context;

    private RoundDefinition activeRound;
    private Difficulty activeDifficulty = Difficulty.NORMAL;
    private int roundTick;
    private int nextWaveIndex;
    private int totalPlanned;
    private int remainingToSpawn;
    private int windowCursor;
    private int blazeCursor;
    private boolean spawningComplete;

    public WaveSpawner(GameContext context) {
        this.context = context;
    }

    public void startRound(RoundDefinition roundDef, Difficulty difficulty) {
        this.activeRound = roundDef;
        this.activeDifficulty = difficulty != null ? difficulty : Difficulty.NORMAL;
        this.roundTick = 0;
        this.nextWaveIndex = 0;
        this.totalPlanned = roundDef != null ? roundDef.getTotalCount() : 0;
        this.remainingToSpawn = this.totalPlanned;
        this.windowCursor = 0;
        this.blazeCursor = 0;
        this.spawningComplete = (roundDef == null || roundDef.getWaves().isEmpty());
    }

    public void tick() {
        if (activeRound == null || spawningComplete) {
            return;
        }
        roundTick++;

        List<WaveDefinition> waves = activeRound.getWaves();
        boolean spawnedAnyWave = false;
        while (nextWaveIndex < waves.size()) {
            WaveDefinition wave = waves.get(nextWaveIndex);
            if (roundTick >= wave.getSpawnTimeTicks()) {
                spawnWave(wave);
                nextWaveIndex++;
                spawnedAnyWave = true;
            } else {
                break;
            }
        }

        if (nextWaveIndex >= waves.size()) {
            spawningComplete = true;
            remainingToSpawn = 0;
            // Edge-case guard: if the final wave completed and zero enemies are alive, signal clear once.
            if (spawnedAnyWave && context != null) {
                EnemyService enemies = context.getEnemies();
                GameSession session = context.getSession();
                if (enemies != null && session != null && enemies.getAliveEnemyCount() == 0) {
                    session.onAllEnemiesCleared();
                }
            }
        }
    }

    private void spawnWave(WaveDefinition wave) {
        if (context == null) {
            remainingToSpawn = Math.max(0, remainingToSpawn - wave.getTotalCount());
            return;
        }
        EnemyService enemyService = context.getEnemies();
        if (enemyService == null) {
            remainingToSpawn = Math.max(0, remainingToSpawn - wave.getTotalCount());
            return;
        }

        List<WindowDef> activeWindows = resolveActiveWindows();
        World world = context.getArenaWorld();
        int roundNumber = activeRound.getRoundNumber();

        for (Map.Entry<EnemyType, Integer> entry : wave.getSpawns().entrySet()) {
            EnemyType type = entry.getKey();
            int count = entry.getValue();
            for (int i = 0; i < count; i++) {
                if (type == EnemyType.BLAZE && isPowerStationUnlocked()) {
                    Location blazeLoc = nextPowerStationBlazeLocation(world);
                    enemyService.spawnEnemy(type, blazeLoc, roundNumber, activeDifficulty, null);
                } else {
                    WindowDef window = nextWindow(activeWindows);
                    Location spawnLoc = resolveWindowSpawnLocation(window, world);
                    enemyService.spawnEnemy(type, spawnLoc, roundNumber, activeDifficulty, window);
                }
                remainingToSpawn = Math.max(0, remainingToSpawn - 1);
            }
        }
    }

    private List<WindowDef> resolveActiveWindows() {
        MechanicsService mechanics = context.getMechanics();
        if (mechanics != null) {
            List<WindowDef> active = mechanics.getActiveWindows();
            if (active != null && !active.isEmpty()) {
                return active;
            }
        }
        DeadEndMapData mapData = context.getMapData();
        if (mapData != null) {
            List<WindowDef> alley = mapData.getWindowsInArea(AreaId.ALLEY);
            if (alley != null && !alley.isEmpty()) {
                return alley;
            }
            if (!mapData.getWindows().isEmpty()) {
                return mapData.getWindows();
            }
        }
        return Collections.emptyList();
    }

    private boolean isPowerStationUnlocked() {
        MechanicsService mechanics = context.getMechanics();
        if (mechanics != null && mechanics.isAreaUnlocked(AreaId.POWER_STATION)) {
            return true;
        }
        GameSession session = context.getSession();
        return session != null && session.isAreaUnlocked(AreaId.POWER_STATION);
    }

    private Location nextPowerStationBlazeLocation(World world) {
        List<Vec3> candidates = new ArrayList<Vec3>();
        DeadEndMapData mapData = context.getMapData();
        if (mapData != null) {
            List<WindowDef> psWindows = mapData.getWindowsInArea(AreaId.POWER_STATION);
            if (psWindows != null && !psWindows.isEmpty()) {
                for (WindowDef window : psWindows) {
                    candidates.add(window.getInsideTarget());
                }
            }
        }
        if (candidates.isEmpty()) {
            candidates.addAll(POWER_STATION_BLAZE_FALLBACKS);
        }
        Vec3 chosen = candidates.get(blazeCursor % candidates.size());
        blazeCursor++;
        return chosen.toLocation(world);
    }

    private WindowDef nextWindow(List<WindowDef> windows) {
        if (windows.isEmpty()) {
            return null;
        }
        WindowDef chosen = windows.get(windowCursor % windows.size());
        windowCursor++;
        return chosen;
    }

    private Location resolveWindowSpawnLocation(WindowDef window, World world) {
        if (window != null) {
            return window.getOutsideSpawn().toLocation(world);
        }
        DeadEndMapData mapData = context.getMapData();
        if (mapData != null && mapData.getPlayerSpawn() != null) {
            return mapData.getPlayerSpawn().toLocation(world);
        }
        return new Location(world, 13.5, 68.0, 19.5);
    }

    public boolean isSpawningComplete() {
        return spawningComplete;
    }

    public int getTotalPlanned() {
        return totalPlanned;
    }

    public int getRemainingToSpawn() {
        return remainingToSpawn;
    }

    public int getRoundTick() {
        return roundTick;
    }

    public RoundDefinition getActiveRound() {
        return activeRound;
    }

    public void reset() {
        this.activeRound = null;
        this.activeDifficulty = Difficulty.NORMAL;
        this.roundTick = 0;
        this.nextWaveIndex = 0;
        this.totalPlanned = 0;
        this.remainingToSpawn = 0;
        this.windowCursor = 0;
        this.blazeCursor = 0;
        this.spawningComplete = false;
    }
}
