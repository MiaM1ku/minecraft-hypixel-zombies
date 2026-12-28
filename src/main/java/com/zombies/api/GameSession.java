package com.zombies.api;

import com.zombies.model.AreaId;
import com.zombies.model.Difficulty;
import com.zombies.model.GameState;
import com.zombies.model.PlayerSession;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Authoritative match lifecycle and player-session service owned by com.zombies.core.
 */
public interface GameSession {

    GameState getState();

    Difficulty getDifficulty();

    void setDifficulty(Difficulty difficulty);

    int getCurrentRound();

    int getElapsedSeconds();

    int getCountdownSecondsRemaining();

    int getMinPlayersToStart();

    int getMaxPlayers();

    int getBaseGunSlots();

    void setBaseGunSlots(int baseGunSlots);

    boolean isPowerActive();

    void setPowerActive(boolean active);

    Set<AreaId> getUnlockedAreas();

    void unlockArea(AreaId area);

    boolean isAreaUnlocked(AreaId area);

    Collection<PlayerSession> getPlayers();

    PlayerSession getPlayerSession(UUID playerId);

    List<Player> getOnlinePlayers();

    List<Player> getAlivePlayers();

    boolean isInMatch(UUID playerId);

    boolean joinPlayer(Player player);

    boolean leavePlayer(Player player);

    boolean forceStart(Difficulty difficulty);

    void stopMatch();

    void jumpToRound(int round);

    void onAllEnemiesCleared();

    void checkGameOver();

    void resetArena();

    void regenerateArenaWorld();
}
