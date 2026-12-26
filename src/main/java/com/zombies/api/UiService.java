package com.zombies.api;

import com.zombies.model.Difficulty;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Scoreboards, holograms, Wither Bossbar, titles, actionbars, sounds, particles, chat, and Practice Dummy service.
 */
public interface UiService extends ZombiesModule {

    void initArenaUi();

    void resetArenaUi();

    void tickUi();

    void onPlayerJoinLobby(Player player);

    void onPlayerLeave(Player player);

    void onGameStart();

    void updateScoreboard(Player player);

    void updateAllScoreboards();

    void sendTablist(Player player);

    void sendTitle(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut);

    void broadcastTitle(String title, String subtitle, int fadeIn, int stay, int fadeOut);

    void sendActionBar(Player player, String text);

    void broadcastChat(String rawMessage);

    void sendChat(Player player, String rawMessage);

    void playSound(Location location, String soundName, float volume, float pitch);

    void playSoundForPlayer(Player player, String soundName, float volume, float pitch);

    void spawnParticle(Location location, String particleName, float offsetX, float offsetY, float offsetZ, float speed, int count);

    void spawnParticleForPlayer(Player player, Location location, String particleName, float offsetX, float offsetY, float offsetZ, float speed, int count);

    void createHologram(String id, Location topPos, List<String> lines);

    void updateHologram(String id, List<String> lines);

    void removeHologram(String id);

    void clearAllHolograms();

    void spawnPracticeDummy();

    void removePracticeDummy();

    boolean isPracticeDummy(Entity entity);

    void sendGameStartBanner(Difficulty difficulty);

    void sendGameOverSummary(boolean victory);
}
