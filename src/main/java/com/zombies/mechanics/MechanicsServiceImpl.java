package com.zombies.mechanics;

import com.zombies.api.EnemyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.MechanicsService;
import com.zombies.api.UiService;
import com.zombies.model.AreaId;
import com.zombies.model.Difficulty;
import com.zombies.model.EnemyType;
import com.zombies.model.GameState;
import com.zombies.model.PlayerLifeState;
import com.zombies.model.PlayerSession;
import com.zombies.model.PowerUpType;
import com.zombies.model.Vec3;
import com.zombies.model.map.WindowDef;
import com.zombies.ui.UiMessages;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ItemDespawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.projectiles.ProjectileSource;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Primary Map Mechanics subsystem entry point implementing MechanicsService, ZombiesModule, and Bukkit Listener.
 */
public class MechanicsServiceImpl implements MechanicsService, Listener {

    private final GameContext context;
    private final DoorManagerImpl doorManager;
    private final WindowManagerImpl windowManager;
    private final PowerSwitchManagerImpl powerSwitchManager;
    private final PowerUpManagerImpl powerUpManager;
    private final DownedReviveManagerImpl downedReviveManager;
    private final EasterEggManagerImpl easterEggManager;

    private long tickCounter;

    public MechanicsServiceImpl(GameContext context) {
        this.context = Objects.requireNonNull(context, "context");
        this.doorManager = new DoorManagerImpl(context);
        this.windowManager = new WindowManagerImpl(context);
        this.powerSwitchManager = new PowerSwitchManagerImpl(context);
        this.powerUpManager = new PowerUpManagerImpl(context);
        this.downedReviveManager = new DownedReviveManagerImpl(context);
        this.easterEggManager = new EasterEggManagerImpl(context);
    }

    @Override
    public void registerListeners(JavaPlugin plugin) {
        if (plugin != null && Bukkit.getServer() != null && Bukkit.getPluginManager() != null) {
            Bukkit.getPluginManager().registerEvents(this, plugin);
        }
    }

    @Override
    public void onDisable() {
        resetArenaMechanics();
    }

    @Override
    public void initArenaMechanics() {
        tickCounter = 0;
        doorManager.initDoors();
        windowManager.initWindows();
        powerSwitchManager.initPowerSwitch();
        powerUpManager.reset();
        downedReviveManager.reset();
        easterEggManager.reset();
    }

    @Override
    public void resetArenaMechanics() {
        tickCounter = 0;
        doorManager.resetDoors();
        windowManager.resetWindows();
        powerSwitchManager.resetPowerSwitch();
        powerUpManager.reset();
        downedReviveManager.reset();
        easterEggManager.reset();
    }

    @Override
    public void onGameStart() {
        windowManager.spawnWindowAnchors();
        powerUpManager.onGameStart();
        easterEggManager.reset();
    }

    @Override
    public void onRoundStart(int round, Difficulty difficulty) {
        powerUpManager.onRoundStart(round, difficulty);
    }

    @Override
    public void tickMechanics() {
        tickCounter++;
        GameSession session = context.getSession();
        if (session == null || session.getState() != GameState.IN_GAME) {
            return;
        }
        windowManager.tickWindows();
        powerUpManager.tickPowerUps();
        downedReviveManager.tickDownedPlayers();
        easterEggManager.tickEasterEggs();

        // Occasional door proximity actionbar hint when not repairing
        if (tickCounter % 10 == 0) {
            UiService ui = context.getUi();
            if (ui != null) {
                for (Player player : session.getAlivePlayers()) {
                    if (player != null
                            && !windowManager.isPlayerRepairing(player.getUniqueId())
                            && doorManager.isPlayerNearClosedDoor(player)) {
                        ui.sendActionBar(player, UiMessages.ACTIONBAR_OPEN_DOOR);
                    }
                }
            }
        }
    }

    @Override
    public boolean isAreaUnlocked(AreaId area) {
        GameSession session = context.getSession();
        return session != null && session.isAreaUnlocked(area);
    }

    @Override
    public boolean isDoorOpen(String doorId) {
        return doorManager.isDoorOpen(doorId);
    }

    @Override
    public List<WindowDef> getActiveWindows() {
        return windowManager.getActiveWindows();
    }

    @Override
    public boolean damageWindowSlab(String windowId) {
        return windowManager.damageWindowSlab(windowId);
    }

    @Override
    public boolean isWindowPassable(String windowId, boolean isWolf) {
        return windowManager.isWindowPassable(windowId, isWolf);
    }

    @Override
    public int getIntactSlabCount(String windowId) {
        return windowManager.getIntactSlabCount(windowId);
    }

    @Override
    public boolean handleInteract(Player player, Block clickedBlock, Location clickLoc) {
        if (player == null) {
            return false;
        }
        GameSession session = context.getSession();
        if (session != null) {
            PlayerSession ps = session.getPlayerSession(player.getUniqueId());
            if (ps != null && ps.getLifeState() != PlayerLifeState.ALIVE) {
                return false;
            }
        }
        Location effectiveLoc = clickLoc != null
                ? clickLoc
                : (clickedBlock != null ? clickedBlock.getLocation().add(0.5, 0.5, 0.5) : player.getLocation());

        if (powerSwitchManager.handleInteract(player, clickedBlock, effectiveLoc)) {
            return true;
        }
        if (doorManager.handleInteract(player, clickedBlock, effectiveLoc)) {
            return true;
        }
        if (easterEggManager.handleInteract(player, clickedBlock, effectiveLoc)) {
            return true;
        }
        return false;
    }

    @Override
    public void onEnemyKilled(EnemyType type, Location location, Player killer) {
        powerUpManager.onEnemyKilled(type, location, killer);
    }

    @Override
    public void onPlayerFatalDamage(Player player, String killerColoredName) {
        downedReviveManager.onPlayerFatalDamage(player, killerColoredName);
    }

    @Override
    public int fullReviveAll(Player activator) {
        return downedReviveManager.fullReviveAll(activator);
    }

    @Override
    public void respawnDeadPlayersForNextRound() {
        downedReviveManager.respawnDeadPlayersForNextRound();
    }

    @Override
    public boolean isInstaKillActive() {
        return powerUpManager.isInstaKillActive();
    }

    @Override
    public boolean isDoubleGoldActive() {
        return powerUpManager.isDoubleGoldActive();
    }

    @Override
    public double getInstaKillRemaining() {
        return powerUpManager.getInstaKillRemaining();
    }

    @Override
    public double getDoubleGoldRemaining() {
        return powerUpManager.getDoubleGoldRemaining();
    }

    @Override
    public void triggerPowerUp(PowerUpType type, Player activator) {
        powerUpManager.triggerPowerUp(type, activator);
    }

    // Internal accessors for testing & inspection
    public DoorManagerImpl getDoorManager() {
        return doorManager;
    }

    public WindowManagerImpl getWindowManager() {
        return windowManager;
    }

    public PowerSwitchManagerImpl getPowerSwitchManager() {
        return powerSwitchManager;
    }

    public PowerUpManagerImpl getPowerUpManager() {
        return powerUpManager;
    }

    public DownedReviveManagerImpl getDownedReviveManager() {
        return downedReviveManager;
    }

    public EasterEggManagerImpl getEasterEggManager() {
        return easterEggManager;
    }

    // --- Bukkit Listeners ---

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        // Skip if an earlier listener (ShopListener at LOW) already handled and cancelled this click
        if (event.isCancelled() || event.useItemInHand() == Event.Result.DENY) {
            return;
        }
        Player player = event.getPlayer();
        GameSession session = context.getSession();
        if (session == null || session.getState() != GameState.IN_GAME || !session.isInMatch(player.getUniqueId())) {
            return;
        }
        Block block = event.getClickedBlock();
        Location loc = block != null ? block.getLocation().add(0.5, 0.5, 0.5) : player.getEyeLocation();
        if (handleInteract(player, block, loc)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        Entity entity = event.getEntity();
        if (windowManager.isAnchorVillager(entity)) {
            event.setCancelled(true);
            return;
        }
        if (!(entity instanceof Player)) {
            return;
        }
        Player player = (Player) entity;
        GameSession session = context.getSession();
        if (session == null || !session.isInMatch(player.getUniqueId())) {
            return;
        }
        if (session.getState() != GameState.IN_GAME) {
            event.setCancelled(true);
            return;
        }
        PlayerSession ps = session.getPlayerSession(player.getUniqueId());
        if (ps == null) {
            return;
        }
        if (ps.getLifeState() != PlayerLifeState.ALIVE) {
            event.setCancelled(true);
            return;
        }
        if (player.getHealth() - event.getFinalDamage() <= 0.0) {
            event.setCancelled(true);
            String killerName = resolveKillerColoredName(event);
            onPlayerFatalDamage(player, killerName);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        GameSession session = context.getSession();
        if (session == null || session.getState() != GameState.IN_GAME) {
            return;
        }
        PlayerSession ps = session.getPlayerSession(player.getUniqueId());
        if (ps == null || ps.getLifeState() != PlayerLifeState.DOWNED) {
            return;
        }
        Vec3 downedPos = ps.getDownedPosition();
        Location to = event.getTo();
        if (downedPos != null && to != null) {
            double dx = to.getX() - downedPos.getX();
            double dz = to.getZ() - downedPos.getZ();
            if (dx * dx + dz * dz > 0.01) {
                Location pinned = downedPos.toLocation(to.getWorld(), to.getYaw(), to.getPitch());
                event.setTo(pinned);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onItemPickup(PlayerPickupItemEvent event) {
        if (powerUpManager.isPowerUpItem(event.getItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onItemDespawn(ItemDespawnEvent event) {
        if (powerUpManager.isPowerUpItem(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        windowManager.onPlayerQuit(playerId);
        downedReviveManager.onPlayerQuit(playerId);
    }

    private String resolveKillerColoredName(EntityDamageEvent event) {
        if (event instanceof EntityDamageByEntityEvent) {
            Entity damager = ((EntityDamageByEntityEvent) event).getDamager();
            if (damager instanceof Projectile) {
                ProjectileSource shooter = ((Projectile) damager).getShooter();
                if (shooter instanceof Entity) {
                    damager = (Entity) shooter;
                }
            }
            EnemyService enemies = context.getEnemies();
            if (enemies != null && damager != null) {
                EnemyType type = enemies.getEnemyType(damager.getUniqueId());
                if (type != null) {
                    return type.getColoredName();
                }
            }
        }
        return "\u00a72Zombie";
    }
}
