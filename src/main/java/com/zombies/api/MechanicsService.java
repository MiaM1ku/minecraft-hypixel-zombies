package com.zombies.api;

import com.zombies.model.AreaId;
import com.zombies.model.Difficulty;
import com.zombies.model.EnemyType;
import com.zombies.model.PowerUpType;
import com.zombies.model.map.WindowDef;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Doors, windows/barricades, Power Switch, Power-Ups, Downed/Revive, and Easter Egg service.
 */
public interface MechanicsService extends ZombiesModule {

    void initArenaMechanics();

    void resetArenaMechanics();

    void onGameStart();

    void onRoundStart(int round, Difficulty difficulty);

    void tickMechanics();

    boolean isAreaUnlocked(AreaId area);

    boolean isDoorOpen(String doorId);

    List<WindowDef> getActiveWindows();

    boolean damageWindowSlab(String windowId);

    boolean isWindowPassable(String windowId, boolean isWolf);

    int getIntactSlabCount(String windowId);

    boolean handleInteract(Player player, Block clickedBlock, Location clickLoc);

    void onEnemyKilled(EnemyType type, Location location, Player killer);

    void onPlayerFatalDamage(Player player, String killerColoredName);

    int fullReviveAll(Player activator);

    void respawnDeadPlayersForNextRound();

    boolean isInstaKillActive();

    boolean isDoubleGoldActive();

    double getInstaKillRemaining();

    double getDoubleGoldRemaining();

    void triggerPowerUp(PowerUpType type, Player activator);
}
