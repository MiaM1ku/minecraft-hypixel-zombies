package com.zombies.core;

import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.model.AreaId;
import com.zombies.model.Difficulty;
import com.zombies.model.GameState;
import com.zombies.model.PlayerLifeState;
import com.zombies.model.PlayerSession;
import com.zombies.world.ArenaResetter;
import com.zombies.world.ArenaWorldManager;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Core Dead End match state machine:
 * LOBBY -> COUNTDOWN -> IN_GAME -> VICTORY / GAME_OVER -> RESETTING -> LOBBY.
 */
public class GameSessionImpl implements GameSession {

    public static final int MAX_ROUNDS = 30;
    public static final int TICKS_PER_SECOND = 20;
    public static final int INTERMISSION_TICKS = 5 * TICKS_PER_SECOND;
    public static final int POST_GAME_TICKS = 15 * TICKS_PER_SECOND;
    public static final int POTION_REFRESH_INTERVAL_TICKS = 30 * TICKS_PER_SECOND;
    public static final int AREA_TRACK_INTERVAL_TICKS = 5;

    private final GameContext context;
    private final AreaTracker areaTracker;
    private final ArenaResetter arenaResetter;
    private final ArenaWorldManager worldManager;

    private final int minPlayersToStart;
    private final int maxPlayers;
    private final int countdownSeconds;

    private final Map<UUID, PlayerSession> playerSessions = new LinkedHashMap<UUID, PlayerSession>();
    private final Map<UUID, Player> trackedPlayers = new LinkedHashMap<UUID, Player>();
    private final Set<AreaId> unlockedAreas = EnumSet.of(AreaId.ALLEY);

    private GameState state = GameState.LOBBY;
    private Difficulty difficulty = Difficulty.NORMAL;
    private int currentRound;
    private int elapsedTicks;
    private int countdownTicksRemaining;
    private int intermissionTicksRemaining;
    private int postGameTicksRemaining;
    private boolean inIntermission;
    private boolean powerActive;
    private int baseGunSlots = PlayerSession.BASE_GUN_SLOTS;

    public GameSessionImpl(
            GameContext context,
            AreaTracker areaTracker,
            ArenaResetter arenaResetter,
            ArenaWorldManager worldManager,
            int minPlayersToStart,
            int maxPlayers,
            int countdownSeconds,
            Difficulty defaultDifficulty) {
        this.context = Objects.requireNonNull(context, "context");
        this.areaTracker = Objects.requireNonNull(areaTracker, "areaTracker");
        this.arenaResetter = arenaResetter != null ? arenaResetter : new ArenaResetter();
        this.worldManager = worldManager;
        this.minPlayersToStart = Math.max(1, minPlayersToStart);
        this.maxPlayers = Math.max(this.minPlayersToStart, maxPlayers);
        this.countdownSeconds = Math.max(1, countdownSeconds);
        this.difficulty = defaultDifficulty != null ? defaultDifficulty : Difficulty.NORMAL;
    }

    @Override
    public GameState getState() {
        return state;
    }

    @Override
    public Difficulty getDifficulty() {
        return difficulty;
    }

    @Override
    public void setDifficulty(Difficulty difficulty) {
        if (difficulty != null) {
            this.difficulty = difficulty;
        }
    }

    @Override
    public int getCurrentRound() {
        return currentRound;
    }

    @Override
    public int getElapsedSeconds() {
        return elapsedTicks / TICKS_PER_SECOND;
    }

    @Override
    public int getCountdownSecondsRemaining() {
        if (state != GameState.COUNTDOWN) {
            return countdownSeconds;
        }
        return (int) Math.ceil(countdownTicksRemaining / (double) TICKS_PER_SECOND);
    }

    @Override
    public int getMinPlayersToStart() {
        return minPlayersToStart;
    }

    @Override
    public int getMaxPlayers() {
        return maxPlayers;
    }

    @Override
    public int getBaseGunSlots() {
        return baseGunSlots;
    }

    @Override
    public void setBaseGunSlots(int count) {
        this.baseGunSlots = Math.max(1, Math.min(PlayerSession.MAX_GUN_SLOTS, count));
        for (PlayerSession ps : playerSessions.values()) {
            ps.setBaseGunSlots(this.baseGunSlots);
        }
        if (state == GameState.IN_GAME && context.getWeapons() != null) {
            for (Player player : getOnlinePlayers()) {
                if (player != null) {
                    context.getWeapons().applyPerkLoadoutChange(player);
                }
            }
        }
    }

    @Override
    public boolean isPowerActive() {
        return powerActive;
    }

    @Override
    public void setPowerActive(boolean active) {
        this.powerActive = active;
    }

    @Override
    public Set<AreaId> getUnlockedAreas() {
        return Collections.unmodifiableSet(unlockedAreas);
    }

    @Override
    public void unlockArea(AreaId area) {
        if (area != null) {
            unlockedAreas.add(area);
        }
    }

    @Override
    public boolean isAreaUnlocked(AreaId area) {
        return area != null && unlockedAreas.contains(area);
    }

    @Override
    public Collection<PlayerSession> getPlayers() {
        return Collections.unmodifiableCollection(playerSessions.values());
    }

    @Override
    public PlayerSession getPlayerSession(UUID playerId) {
        return playerId != null ? playerSessions.get(playerId) : null;
    }

    @Override
    public List<Player> getOnlinePlayers() {
        List<Player> result = new ArrayList<Player>(trackedPlayers.size());
        for (Player player : trackedPlayers.values()) {
            if (player != null && player.isOnline()) {
                result.add(player);
            }
        }
        return result;
    }

    @Override
    public List<Player> getAlivePlayers() {
        List<Player> result = new ArrayList<Player>();
        for (Map.Entry<UUID, PlayerSession> entry : playerSessions.entrySet()) {
            if (entry.getValue().getLifeState() == PlayerLifeState.ALIVE) {
                Player player = trackedPlayers.get(entry.getKey());
                if (player != null && player.isOnline()) {
                    result.add(player);
                }
            }
        }
        return result;
    }

    @Override
    public boolean isInMatch(UUID playerId) {
        return playerId != null && playerSessions.containsKey(playerId);
    }

    @Override
    public boolean joinPlayer(Player player) {
        if (player == null) {
            return false;
        }
        if (state != GameState.LOBBY && state != GameState.COUNTDOWN) {
            return false;
        }
        if (playerSessions.containsKey(player.getUniqueId()) || playerSessions.size() >= maxPlayers) {
            return false;
        }

        PlayerSession ps = new PlayerSession(player.getUniqueId(), player.getName());
        ps.setBaseGunSlots(baseGunSlots);
        playerSessions.put(player.getUniqueId(), ps);
        trackedPlayers.put(player.getUniqueId(), player);

        preparePlayerForLobby(player);

        if (context.getWeapons() != null) {
            context.getWeapons().givePracticeLoadout(player);
        }
        if (context.getUi() != null) {
            context.getUi().onPlayerJoinLobby(player);
            context.getUi().broadcastChat(
                    "\u00a77" + player.getName() + "\u00a7e has joined (\u00a7b"
                            + playerSessions.size() + "\u00a7e/\u00a7b" + maxPlayers + "\u00a7e)!\u00a7e");
            context.getUi().updateAllScoreboards();
        }

        if (state == GameState.LOBBY && playerSessions.size() >= minPlayersToStart) {
            beginCountdown();
        }
        return true;
    }

    @Override
    public boolean leavePlayer(Player player) {
        if (player == null || !playerSessions.containsKey(player.getUniqueId())) {
            return false;
        }
        playerSessions.remove(player.getUniqueId());
        trackedPlayers.remove(player.getUniqueId());

        resetPlayerVitalsAndInventory(player);
        if (context.getUi() != null) {
            context.getUi().onPlayerLeave(player);
            context.getUi().updateAllScoreboards();
        }

        World fallback = findFallbackWorld();
        if (fallback != null && player.isOnline()) {
            player.teleport(fallback.getSpawnLocation());
        }

        if (state == GameState.COUNTDOWN && playerSessions.size() < minPlayersToStart) {
            state = GameState.LOBBY;
            countdownTicksRemaining = 0;
            if (context.getUi() != null) {
                context.getUi().broadcastChat("\u00a7cCountdown cancelled! Waiting for more players...");
                context.getUi().updateAllScoreboards();
            }
        } else if (state == GameState.IN_GAME) {
            if (playerSessions.isEmpty()) {
                resetArena();
            } else {
                checkGameOver();
            }
        }
        return true;
    }

    @Override
    public boolean forceStart(Difficulty targetDifficulty) {
        if (state != GameState.LOBBY && state != GameState.COUNTDOWN) {
            return false;
        }
        if (playerSessions.isEmpty()) {
            return false;
        }
        if (targetDifficulty != null) {
            this.difficulty = targetDifficulty;
        }
        startMatch();
        return true;
    }

    @Override
    public void stopMatch() {
        resetArena();
    }

    @Override
    public void jumpToRound(int round) {
        if (state != GameState.IN_GAME) {
            return;
        }
        int clamped = Math.max(1, Math.min(MAX_ROUNDS, round));
        if (context.getEnemies() != null) {
            context.getEnemies().clearAllEnemies();
        }
        if (context.getWaves() != null) {
            context.getWaves().reset();
        }
        beginRound(clamped);
    }

    @Override
    public void onAllEnemiesCleared() {
        if (state != GameState.IN_GAME || inIntermission) {
            return;
        }
        if (context.getWaves() != null && !context.getWaves().isRoundSpawningComplete()) {
            return;
        }
        if (context.getEnemies() != null && context.getEnemies().getAliveEnemyCount() > 0) {
            return;
        }

        if (currentRound >= MAX_ROUNDS) {
            endMatch(true);
            return;
        }

        if (currentRound == 10 || currentRound == 20) {
            if (context.getUi() != null) {
                context.getUi().broadcastChat(
                        "\u00a7f                     \u00a7eYou completed \u00a7cRound " + currentRound
                                + " \u00a7ein \u00a7a" + formatElapsedTime(getElapsedSeconds()) + "\u00a7e!");
            }
        }

        inIntermission = true;
        intermissionTicksRemaining = INTERMISSION_TICKS;
    }

    @Override
    public void checkGameOver() {
        if (state != GameState.IN_GAME) {
            return;
        }
        if (playerSessions.isEmpty()) {
            endMatch(false);
            return;
        }
        for (PlayerSession ps : playerSessions.values()) {
            if (ps.getLifeState() == PlayerLifeState.ALIVE) {
                return;
            }
        }
        endMatch(false);
    }

    @Override
    public void resetArena() {
        state = GameState.RESETTING;
        currentRound = 0;
        elapsedTicks = 0;
        countdownTicksRemaining = 0;
        intermissionTicksRemaining = 0;
        postGameTicksRemaining = 0;
        inIntermission = false;
        powerActive = false;

        unlockedAreas.clear();
        unlockedAreas.add(AreaId.ALLEY);

        if (context.getWaves() != null) {
            context.getWaves().reset();
        }
        if (context.getEnemies() != null) {
            context.getEnemies().clearAllEnemies();
        }
        if (context.getWeapons() != null) {
            context.getWeapons().resetWeapons();
        }
        if (context.getMechanics() != null) {
            context.getMechanics().resetArenaMechanics();
        }
        if (context.getShops() != null) {
            context.getShops().resetArenaShops();
        }
        if (context.getUi() != null) {
            context.getUi().resetArenaUi();
        }

        World arenaWorld = context.getArenaWorld();
        if (arenaWorld != null) {
            arenaResetter.clearTransientEntities(arenaWorld);
            arenaResetter.resetArenaTerrain(arenaWorld, context.getMapData());
        }

        state = GameState.LOBBY;

        // Re-initialize lobby entities & return remaining players to lobby state
        if (context.getUi() != null) {
            context.getUi().initArenaUi();
        }
        if (context.getMechanics() != null) {
            context.getMechanics().initArenaMechanics();
        }

        for (Map.Entry<UUID, PlayerSession> entry : playerSessions.entrySet()) {
            entry.getValue().resetForNewMatch();
            Player player = trackedPlayers.get(entry.getKey());
            if (player != null && player.isOnline()) {
                preparePlayerForLobby(player);
                if (context.getWeapons() != null) {
                    context.getWeapons().givePracticeLoadout(player);
                }
                if (context.getUi() != null) {
                    context.getUi().onPlayerJoinLobby(player);
                }
            }
        }

        if (context.getUi() != null) {
            context.getUi().updateAllScoreboards();
        }
    }

    @Override
    public void regenerateArenaWorld() {
        if (worldManager == null) {
            return;
        }
        stopMatch();
        worldManager.regenerateWorld();
        resetArena();
    }

    /**
     * Advances the match by 1 server tick (50ms). Public for deterministic unit testing.
     */
    public void tick() {
        switch (state) {
            case LOBBY:
                tickLobby();
                break;
            case COUNTDOWN:
                tickCountdown();
                break;
            case IN_GAME:
                tickInGame();
                break;
            case VICTORY:
            case GAME_OVER:
                tickPostGame();
                break;
            case RESETTING:
            default:
                break;
        }
    }

    private void beginCountdown() {
        state = GameState.COUNTDOWN;
        countdownTicksRemaining = countdownSeconds * TICKS_PER_SECOND;
        announceCountdownSecond(countdownSeconds);
    }

    private void tickLobby() {
        if (context.getWeapons() != null) {
            context.getWeapons().tickWeapons();
        }
        if (context.getUi() != null) {
            context.getUi().tickUi();
        }
    }

    private void tickCountdown() {
        if (context.getWeapons() != null) {
            context.getWeapons().tickWeapons();
        }
        if (context.getUi() != null) {
            context.getUi().tickUi();
        }

        countdownTicksRemaining--;
        if (countdownTicksRemaining <= 0) {
            startMatch();
            return;
        }

        if (countdownTicksRemaining % TICKS_PER_SECOND == 0) {
            int secondsLeft = countdownTicksRemaining / TICKS_PER_SECOND;
            announceCountdownSecond(secondsLeft);
            if (context.getUi() != null) {
                context.getUi().updateAllScoreboards();
            }
        }
    }

    private void announceCountdownSecond(int seconds) {
        if (context.getUi() == null) {
            return;
        }
        if (seconds == 20) {
            context.getUi().broadcastChat("\u00a7e\u00a7eThe game starts in \u00a7a\u00a7e20\u00a7e seconds!\u00a7e");
        } else if (seconds == 10) {
            context.getUi().broadcastChat("\u00a7e\u00a7eThe game starts in \u00a7610\u00a7e seconds!\u00a7e");
            context.getUi().broadcastTitle("\u00a7a10", "", 0, 20, 20);
            playCountdownSound();
        } else if (seconds >= 1 && seconds <= 5) {
            String unit = seconds == 1 ? " second!" : " seconds!";
            String titleColor = seconds >= 4 ? "\u00a7e" : "\u00a7c";
            context.getUi().broadcastChat("\u00a7e\u00a7eThe game starts in \u00a7c" + seconds + "\u00a7e" + unit + "\u00a7e");
            context.getUi().broadcastTitle(titleColor + seconds, "", 0, 20, 20);
            playCountdownSound();
        }
    }

    private void playCountdownSound() {
        if (context.getUi() == null) {
            return;
        }
        for (Player player : getOnlinePlayers()) {
            context.getUi().playSoundForPlayer(player, "note.hat", 20.0f, 1.0f);
        }
    }

    private void startMatch() {
        state = GameState.IN_GAME;
        currentRound = 0;
        elapsedTicks = 0;
        inIntermission = false;
        intermissionTicksRemaining = 0;
        powerActive = false;
        unlockedAreas.clear();
        unlockedAreas.add(AreaId.ALLEY);

        if (context.getUi() != null) {
            context.getUi().removePracticeDummy();
        }

        Location spawnLoc = getAlleySpawnLocation();
        for (Map.Entry<UUID, PlayerSession> entry : playerSessions.entrySet()) {
            entry.getValue().resetForNewMatch();
            Player player = trackedPlayers.get(entry.getKey());
            if (player != null && player.isOnline()) {
                if (spawnLoc != null) {
                    player.teleport(spawnLoc);
                }
                player.setGameMode(GameMode.SURVIVAL);
                player.setWalkSpeed(0.2f);
                player.setFireTicks(0);
                player.setMaxHealth(20.0);
                player.setHealth(20.0);
                player.setFoodLevel(20);
                player.setSaturation(20.0f);
                removeHiddenMatchPotions(player);
                clearPlayerArmor(player);
                applyHiddenMatchPotions(player);
                if (context.getWeapons() != null) {
                    context.getWeapons().giveStarterLoadout(player);
                }
            }
        }

        if (context.getShops() != null) {
            context.getShops().initArenaShops();
        }
        if (context.getMechanics() != null) {
            context.getMechanics().onGameStart();
        }
        if (context.getUi() != null) {
            context.getUi().onGameStart();
            context.getUi().sendGameStartBanner(difficulty);
        }

        beginRound(1);
    }

    private void beginRound(int round) {
        currentRound = round;
        inIntermission = false;
        intermissionTicksRemaining = 0;

        if (context.getMechanics() != null) {
            context.getMechanics().onRoundStart(round, difficulty);
        }
        if (context.getWaves() != null) {
            context.getWaves().startRound(round, difficulty);
        }
        if (context.getUi() != null) {
            context.getUi().broadcastTitle("\u00a7cRound " + round, "", 20, 100, 20);
            for (Player player : getOnlinePlayers()) {
                context.getUi().playSoundForPlayer(player, "mob.wither.spawn", 1.0f, 0.492f);
            }
            context.getUi().updateAllScoreboards();
        }
    }

    private void tickInGame() {
        elapsedTicks++;

        if (elapsedTicks % AREA_TRACK_INTERVAL_TICKS == 0) {
            updatePlayerAreas();
        }
        if (elapsedTicks % POTION_REFRESH_INTERVAL_TICKS == 0) {
            for (Player player : getAlivePlayers()) {
                applyHiddenMatchPotions(player);
            }
        }

        if (context.getWeapons() != null) {
            context.getWeapons().tickWeapons();
        }
        if (context.getShops() != null) {
            context.getShops().tickShops();
        }
        if (context.getEnemies() != null) {
            context.getEnemies().tickEnemies();
        }
        if (context.getWaves() != null) {
            context.getWaves().tickWaves();
        }
        if (context.getMechanics() != null) {
            context.getMechanics().tickMechanics();
        }
        if (context.getUi() != null) {
            context.getUi().tickUi();
        }

        if (state != GameState.IN_GAME) {
            return;
        }

        if (inIntermission) {
            intermissionTicksRemaining--;
            if (intermissionTicksRemaining <= 0) {
                if (context.getMechanics() != null) {
                    context.getMechanics().respawnDeadPlayersForNextRound();
                }
                for (Player player : getAlivePlayers()) {
                    applyHiddenMatchPotions(player);
                }
                beginRound(currentRound + 1);
            }
        } else if (context.getWaves() != null
                && context.getEnemies() != null
                && context.getWaves().isRoundSpawningComplete()
                && context.getEnemies().getAliveEnemyCount() == 0) {
            onAllEnemiesCleared();
        }
    }

    private void tickPostGame() {
        if (context.getUi() != null) {
            context.getUi().tickUi();
        }
        postGameTicksRemaining--;
        if (postGameTicksRemaining <= 0) {
            resetArena();
        }
    }

    private void endMatch(boolean victory) {
        if (state == GameState.VICTORY || state == GameState.GAME_OVER || state == GameState.RESETTING) {
            return;
        }
        state = victory ? GameState.VICTORY : GameState.GAME_OVER;
        inIntermission = false;
        postGameTicksRemaining = POST_GAME_TICKS;

        if (context.getWaves() != null) {
            context.getWaves().reset();
        }
        if (context.getEnemies() != null) {
            context.getEnemies().clearAllEnemies();
        }
        if (context.getUi() != null) {
            context.getUi().sendGameOverSummary(victory);
            context.getUi().updateAllScoreboards();
        }
    }

    private void updatePlayerAreas() {
        for (Map.Entry<UUID, PlayerSession> entry : playerSessions.entrySet()) {
            Player player = trackedPlayers.get(entry.getKey());
            if (player == null || !player.isOnline()) {
                continue;
            }
            AreaId resolved = areaTracker.resolveArea(player.getLocation(), unlockedAreas);
            PlayerSession ps = entry.getValue();
            if (resolved != null && resolved != ps.getCurrentArea()) {
                ps.setCurrentArea(resolved);
                if (context.getUi() != null) {
                    context.getUi().updateScoreboard(player);
                }
            }
        }
    }

    private void preparePlayerForLobby(Player player) {
        Location spawn = getAlleySpawnLocation();
        if (spawn != null) {
            player.teleport(spawn);
        }
        resetPlayerVitalsAndInventory(player);
    }

    private void resetPlayerVitalsAndInventory(Player player) {
        player.setGameMode(GameMode.SURVIVAL);
        player.setWalkSpeed(0.2f);
        player.setFireTicks(0);
        player.setLevel(0);
        player.setExp(0.0f);
        player.setMaxHealth(20.0);
        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.setSaturation(20.0f);
        removeHiddenMatchPotions(player);
        clearPlayerArmor(player);
    }

    private void clearPlayerArmor(Player player) {
        if (player != null && player.getInventory() != null) {
            player.getInventory().setArmorContents(new org.bukkit.inventory.ItemStack[4]);
        }
    }

    private void applyHiddenMatchPotions(Player player) {
        try {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_DIGGING, 32767, 4, true, false), true);
            player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 32767, 2, true, false), true);
        } catch (Throwable ignored) {
            // Safe in headless Mockito tests where PotionEffectType static registry may be uninitialized
        }
    }

    private void removeHiddenMatchPotions(Player player) {
        try {
            player.removePotionEffect(PotionEffectType.SLOW_DIGGING);
            player.removePotionEffect(PotionEffectType.REGENERATION);
            player.removePotionEffect(PotionEffectType.SPEED);
            player.removePotionEffect(PotionEffectType.INVISIBILITY);
            player.removePotionEffect(PotionEffectType.SLOW);
            player.removePotionEffect(PotionEffectType.ABSORPTION);
        } catch (Throwable ignored) {
        }
    }

    private Location getAlleySpawnLocation() {
        World world = context.getArenaWorld();
        if (world == null || context.getMapData() == null || context.getMapData().getPlayerSpawn() == null) {
            return null;
        }
        return context.getMapData().getPlayerSpawn().toLocation(world);
    }

    private World findFallbackWorld() {
        if (Bukkit.getServer() == null) {
            return null;
        }
        World arena = context.getArenaWorld();
        for (World w : Bukkit.getWorlds()) {
            if (!w.equals(arena)) {
                return w;
            }
        }
        return null;
    }

    public static String formatElapsedTime(int totalSeconds) {
        int clamped = Math.max(0, totalSeconds);
        int mins = clamped / 60;
        int secs = clamped % 60;
        return mins + ":" + (secs < 10 ? "0" : "") + secs;
    }
}
