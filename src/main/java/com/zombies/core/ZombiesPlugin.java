package com.zombies.core;

import com.zombies.api.EnemyService;
import com.zombies.api.MechanicsService;
import com.zombies.api.ShopService;
import com.zombies.api.UiService;
import com.zombies.api.WaveService;
import com.zombies.api.WeaponService;
import com.zombies.api.ZombiesModule;
import com.zombies.command.ZombiesCommand;
import com.zombies.enemy.EnemyServiceImpl;
import com.zombies.mechanics.MechanicsServiceImpl;
import com.zombies.model.Difficulty;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.nms.NmsBridge;
import com.zombies.nms.NoOpNmsBridge;
import com.zombies.nms.ReflectionNmsBridge;
import com.zombies.shop.ShopServiceImpl;
import com.zombies.ui.UiServiceImpl;
import com.zombies.wave.WaveServiceImpl;
import com.zombies.weapon.WeaponServiceImpl;
import com.zombies.world.ArenaResetter;
import com.zombies.world.ArenaWorldManager;
import com.zombies.world.MapDataLoader;
import com.zombies.world.ZmapData;
import com.zombies.world.ZmapLoader;
import org.bukkit.World;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.ItemDespawnEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

/**
 * Main Spigot 1.8.8 plugin bootstrap for Hypixel Zombies (Dead End).
 */
public class ZombiesPlugin extends JavaPlugin implements Listener {

    private ZmapData zmapData;
    private DeadEndMapData mapData;
    private NmsBridge nmsBridge;
    private ArenaWorldManager worldManager;
    private ArenaResetter arenaResetter;
    private AreaTracker areaTracker;
    private GameContextImpl gameContext;
    private EconomyServiceImpl economyService;
    private GameSessionImpl gameSession;

    private final List<ZombiesModule> registeredModules = new ArrayList<ZombiesModule>();
    private BukkitTask gameLoopTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        try {
            this.zmapData = ZmapLoader.loadFromResource();
            this.mapData = MapDataLoader.loadFromResource();
        } catch (IOException e) {
            getLogger().log(Level.SEVERE, "Failed to load bundled Dead End map assets; disabling plugin.", e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        ReflectionNmsBridge reflectionBridge = new ReflectionNmsBridge(getLogger());
        this.nmsBridge = reflectionBridge.isAvailable() ? reflectionBridge : new NoOpNmsBridge();

        String worldName = getConfig().getString("world-name", "zombies_dead_end");
        boolean autoCreate = getConfig().getBoolean("auto-create-world", true);
        int minPlayers = getConfig().getInt("min-players-to-start", 4);
        int maxPlayers = getConfig().getInt("max-players", 4);
        int countdownSeconds = getConfig().getInt("countdown-seconds", 20);
        Difficulty defaultDifficulty = Difficulty.fromString(getConfig().getString("default-difficulty", "NORMAL"));
        if (defaultDifficulty == null) {
            defaultDifficulty = Difficulty.NORMAL;
        }

        this.worldManager = new ArenaWorldManager(worldName, zmapData, mapData, nmsBridge, getLogger());
        this.worldManager.loadOrCreateWorld(autoCreate);

        this.arenaResetter = new ArenaResetter();
        this.areaTracker = new AreaTracker(mapData);

        this.gameContext = new GameContextImpl(this, nmsBridge, mapData, worldManager);
        this.gameContext.setServerDomain(getConfig().getString("server-domain", "play.zombies.local"));
        this.gameContext.setShopDomain(getConfig().getString("shop-domain", "store.zombies.local"));

        this.economyService = new EconomyServiceImpl(gameContext);
        this.gameSession = new GameSessionImpl(
                gameContext,
                areaTracker,
                arenaResetter,
                worldManager,
                minPlayers,
                maxPlayers,
                countdownSeconds,
                defaultDifficulty);
        this.gameSession.setBaseGunSlots(getConfig().getInt("base-gun-slots", com.zombies.model.PlayerSession.BASE_GUN_SLOTS));

        this.gameContext.setEconomy(economyService);
        this.gameContext.setSession(gameSession);

        getServer().getPluginManager().registerEvents(this, this);

        // Hook for Phase 3 concrete module wiring
        wireDefaultModules();

        // Prepare initial arena state
        gameSession.resetArena();

        // Start 20 TPS match loop
        this.gameLoopTask = new BukkitRunnable() {
            @Override
            public void run() {
                gameSession.tick();
            }
        }.runTaskTimer(this, 1L, 1L);

        getLogger().info("HypixelZombies (Dead End) enabled successfully.");
    }

    @Override
    public void onDisable() {
        if (gameLoopTask != null) {
            gameLoopTask.cancel();
            gameLoopTask = null;
        }
        if (gameSession != null) {
            try {
                gameSession.stopMatch();
            } catch (Throwable ignored) {
            }
        }
        for (ZombiesModule module : registeredModules) {
            try {
                module.onDisable();
            } catch (Throwable t) {
                getLogger().log(Level.WARNING, "Error disabling module " + module.getClass().getSimpleName(), t);
            }
        }
        registeredModules.clear();
    }

    /**
     * Connects all subsystem services and command executor to the plugin lifecycle.
     * Invoked during Phase 3 integration (or programmatically in integration tests).
     */
    public void wireModules(
            WeaponService weapons,
            ShopService shops,
            EnemyService enemies,
            WaveService waves,
            MechanicsService mechanics,
            UiService ui,
            CommandExecutor commandExecutor) {
        gameContext.setWeapons(weapons);
        gameContext.setShops(shops);
        gameContext.setEnemies(enemies);
        gameContext.setWaves(waves);
        gameContext.setMechanics(mechanics);
        gameContext.setUi(ui);

        registerModule(weapons);
        registerModule(shops);
        registerModule(enemies);
        registerModule(waves);
        registerModule(mechanics);
        registerModule(ui);

        PluginCommand cmd = getCommand("zombies");
        if (cmd != null && commandExecutor != null) {
            cmd.setExecutor(commandExecutor);
            if (commandExecutor instanceof TabCompleter) {
                cmd.setTabCompleter((TabCompleter) commandExecutor);
            }
        }
    }

    /**
     * Instantiates and wires all concrete Dead End subsystem modules and /zombies command.
     */
    protected void wireDefaultModules() {
        WeaponServiceImpl weapons = new WeaponServiceImpl(gameContext);
        ShopServiceImpl shops = new ShopServiceImpl(gameContext);
        EnemyServiceImpl enemies = new EnemyServiceImpl(gameContext);
        WaveServiceImpl waves = new WaveServiceImpl(gameContext);
        MechanicsServiceImpl mechanics = new MechanicsServiceImpl(gameContext);
        UiServiceImpl ui = new UiServiceImpl(gameContext);
        ZombiesCommand command = new ZombiesCommand(gameContext);

        wireModules(weapons, shops, enemies, waves, mechanics, ui, command);
    }

    private void registerModule(ZombiesModule module) {
        if (module == null) {
            return;
        }
        registeredModules.add(module);
        module.onEnable(this);
        module.registerListeners(this);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        if (gameSession != null && gameSession.isInMatch(event.getPlayer().getUniqueId())) {
            gameSession.leavePlayer(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (isProtectedArenaAction(player, event.getBlock() != null ? event.getBlock().getWorld() : null)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (isProtectedArenaAction(player, event.getBlock() != null ? event.getBlock().getWorld() : null)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player) {
            Player player = (Player) event.getEntity();
            if (gameSession != null && gameSession.isInMatch(player.getUniqueId())) {
                event.setCancelled(true);
                player.setFoodLevel(20);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHangingBreak(HangingBreakByEntityEvent event) {
        World arenaWorld = gameContext != null ? gameContext.getArenaWorld() : null;
        if (arenaWorld != null && event.getEntity() != null && arenaWorld.equals(event.getEntity().getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onArenaArmorStandManipulate(PlayerArmorStandManipulateEvent event) {
        World arenaWorld = gameContext != null ? gameContext.getArenaWorld() : null;
        if (arenaWorld != null && event.getRightClicked() != null && arenaWorld.equals(event.getRightClicked().getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onArenaArmorStandDamage(EntityDamageEvent event) {
        World arenaWorld = gameContext != null ? gameContext.getArenaWorld() : null;
        if (arenaWorld != null
                && event.getEntity() instanceof org.bukkit.entity.ArmorStand
                && arenaWorld.equals(event.getEntity().getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onArenaItemDespawn(ItemDespawnEvent event) {
        World arenaWorld = gameContext != null ? gameContext.getArenaWorld() : null;
        if (arenaWorld != null && event.getEntity() != null && arenaWorld.equals(event.getEntity().getWorld())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onArenaItemPickup(PlayerPickupItemEvent event) {
        World arenaWorld = gameContext != null ? gameContext.getArenaWorld() : null;
        if (arenaWorld != null && event.getItem() != null && arenaWorld.equals(event.getItem().getWorld())) {
            event.setCancelled(true);
        }
    }

    private boolean isProtectedArenaAction(Player player, World world) {
        if (gameSession != null && player != null && gameSession.isInMatch(player.getUniqueId())) {
            return true;
        }
        World arenaWorld = gameContext != null ? gameContext.getArenaWorld() : null;
        return arenaWorld != null && arenaWorld.equals(world);
    }

    public GameContextImpl getGameContext() {
        return gameContext;
    }

    public GameSessionImpl getGameSession() {
        return gameSession;
    }

    public AreaTracker getAreaTracker() {
        return areaTracker;
    }
}
