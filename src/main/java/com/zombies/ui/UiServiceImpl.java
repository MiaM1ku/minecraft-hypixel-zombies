package com.zombies.ui;

import com.zombies.api.GameContext;
import com.zombies.api.UiService;
import com.zombies.model.Difficulty;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Objects;

/**
 * Primary UI/FX subsystem entry point implementing UiService, ZombiesModule, and Bukkit Listener.
 */
public class UiServiceImpl implements UiService, Listener {

    private final GameContext context;
    private final ScoreboardManager scoreboardManager;
    private final HologramManager hologramManager;
    private final BossBarManager bossBarManager;
    private final FxManager fxManager;
    private final PracticeDummyManager practiceDummyManager;

    private long tickCounter;

    public UiServiceImpl(GameContext context) {
        this.context = Objects.requireNonNull(context, "context");
        this.scoreboardManager = new ScoreboardManager(context);
        this.hologramManager = new HologramManager();
        this.bossBarManager = new BossBarManager(context);
        this.fxManager = new FxManager(context);
        this.practiceDummyManager = new PracticeDummyManager(context, hologramManager);
    }

    @Override
    public void registerListeners(JavaPlugin plugin) {
        if (plugin != null && Bukkit.getServer() != null && Bukkit.getPluginManager() != null) {
            Bukkit.getPluginManager().registerEvents(this, plugin);
        }
    }

    @Override
    public void onDisable() {
        resetArenaUi();
    }

    @Override
    public void initArenaUi() {
        tickCounter = 0;
        spawnPracticeDummy();
        updateAllScoreboards();
    }

    @Override
    public void resetArenaUi() {
        tickCounter = 0;
        bossBarManager.removeAll();
        removePracticeDummy();
        clearAllHolograms();
        scoreboardManager.clearAll();
    }

    @Override
    public void tickUi() {
        tickCounter++;
        // Update Wither Bossbar every 2 ticks (0.1s)
        if (tickCounter % 2 == 0) {
            bossBarManager.tickBossBars();
        }
        // Refresh sidebar scoreboard + flash objective title every 20 ticks (1.0s)
        if (tickCounter % 20 == 0) {
            scoreboardManager.toggleTitleFlash();
            scoreboardManager.updateAll();
        }
    }

    @Override
    public void onPlayerJoinLobby(Player player) {
        if (player == null) {
            return;
        }
        sendTablist(player);
        sendTitle(player, UiMessages.TITLE_LOBBY_JOIN, UiMessages.SUBTITLE_LOBBY_JOIN, 20, 100, 20);
        updateScoreboard(player);
    }

    @Override
    public void onPlayerLeave(Player player) {
        if (player == null) {
            return;
        }
        bossBarManager.removeForPlayer(player);
        scoreboardManager.removePlayer(player);
    }

    @Override
    public void onGameStart() {
        removePracticeDummy();
        updateAllScoreboards();
        bossBarManager.tickBossBars();
    }

    @Override
    public void updateScoreboard(Player player) {
        scoreboardManager.updatePlayer(player);
    }

    @Override
    public void updateAllScoreboards() {
        scoreboardManager.updateAll();
    }

    @Override
    public void sendTablist(Player player) {
        fxManager.sendTablist(player);
    }

    @Override
    public void sendTitle(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        fxManager.sendTitle(player, title, subtitle, fadeIn, stay, fadeOut);
    }

    @Override
    public void broadcastTitle(String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        fxManager.broadcastTitle(title, subtitle, fadeIn, stay, fadeOut);
    }

    @Override
    public void sendActionBar(Player player, String text) {
        fxManager.sendActionBar(player, text);
    }

    @Override
    public void broadcastChat(String rawMessage) {
        fxManager.broadcastChat(rawMessage);
    }

    @Override
    public void sendChat(Player player, String rawMessage) {
        fxManager.sendChat(player, rawMessage);
    }

    @Override
    public void playSound(Location location, String soundName, float volume, float pitch) {
        fxManager.playSound(location, soundName, volume, pitch);
    }

    @Override
    public void playSoundForPlayer(Player player, String soundName, float volume, float pitch) {
        fxManager.playSoundForPlayer(player, soundName, volume, pitch);
    }

    @Override
    public void spawnParticle(Location location, String particleName, float offsetX, float offsetY, float offsetZ, float speed, int count) {
        fxManager.spawnParticle(location, particleName, offsetX, offsetY, offsetZ, speed, count);
    }

    @Override
    public void spawnParticleForPlayer(Player player, Location location, String particleName, float offsetX, float offsetY, float offsetZ, float speed, int count) {
        fxManager.spawnParticleForPlayer(player, location, particleName, offsetX, offsetY, offsetZ, speed, count);
    }

    @Override
    public void createHologram(String id, Location topPos, List<String> lines) {
        hologramManager.createHologram(id, topPos, lines);
    }

    @Override
    public void updateHologram(String id, List<String> lines) {
        hologramManager.updateHologram(id, lines);
    }

    @Override
    public void removeHologram(String id) {
        hologramManager.removeHologram(id);
    }

    @Override
    public void clearAllHolograms() {
        hologramManager.clearAllHolograms();
    }

    @Override
    public void spawnPracticeDummy() {
        practiceDummyManager.spawnPracticeDummy();
    }

    @Override
    public void removePracticeDummy() {
        practiceDummyManager.removePracticeDummy();
    }

    @Override
    public boolean isPracticeDummy(Entity entity) {
        return practiceDummyManager.isPracticeDummy(entity);
    }

    @Override
    public void sendGameStartBanner(Difficulty difficulty) {
        fxManager.sendGameStartBanner(difficulty);
    }

    @Override
    public void sendGameOverSummary(boolean victory) {
        fxManager.sendGameOverSummary(victory);
    }

    // Internal accessors for testing & composition
    public ScoreboardManager getScoreboardManager() {
        return scoreboardManager;
    }

    public HologramManager getHologramManager() {
        return hologramManager;
    }

    public BossBarManager getBossBarManager() {
        return bossBarManager;
    }

    public FxManager getFxManager() {
        return fxManager;
    }

    public PracticeDummyManager getPracticeDummyManager() {
        return practiceDummyManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityDamage(EntityDamageEvent event) {
        Entity entity = event.getEntity();
        if (practiceDummyManager.isPracticeDummy(entity) || hologramManager.isHologramEntity(entity)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onArmorStandManipulate(PlayerArmorStandManipulateEvent event) {
        Entity stand = event.getRightClicked();
        if (practiceDummyManager.isPracticeDummy(stand) || hologramManager.isHologramEntity(stand)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        onPlayerLeave(event.getPlayer());
    }
}
