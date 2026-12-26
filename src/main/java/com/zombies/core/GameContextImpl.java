package com.zombies.core;

import com.zombies.api.EconomyService;
import com.zombies.api.EnemyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.MechanicsService;
import com.zombies.api.ShopService;
import com.zombies.api.UiService;
import com.zombies.api.WaveService;
import com.zombies.api.WeaponService;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.nms.NmsBridge;
import com.zombies.world.ArenaWorldManager;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Concrete central service registry shared across all Dead End subsystems.
 */
public class GameContextImpl implements GameContext {

    private final JavaPlugin plugin;
    private final NmsBridge nms;
    private final DeadEndMapData mapData;
    private final ArenaWorldManager worldManager;
    private World directWorld;

    private GameSession session;
    private EconomyService economy;
    private WeaponService weapons;
    private ShopService shops;
    private EnemyService enemies;
    private WaveService waves;
    private MechanicsService mechanics;
    private UiService ui;

    private String serverDomain = "play.zombies.local";
    private String shopDomain = "store.zombies.local";

    public GameContextImpl(
            JavaPlugin plugin,
            NmsBridge nms,
            DeadEndMapData mapData,
            ArenaWorldManager worldManager) {
        this.plugin = plugin;
        this.nms = nms;
        this.mapData = mapData;
        this.worldManager = worldManager;
    }

    public GameContextImpl(
            JavaPlugin plugin,
            NmsBridge nms,
            DeadEndMapData mapData,
            World directWorld) {
        this.plugin = plugin;
        this.nms = nms;
        this.mapData = mapData;
        this.worldManager = null;
        this.directWorld = directWorld;
    }

    @Override
    public JavaPlugin getPlugin() {
        return plugin;
    }

    @Override
    public NmsBridge getNms() {
        return nms;
    }

    @Override
    public DeadEndMapData getMapData() {
        return mapData;
    }

    @Override
    public World getArenaWorld() {
        if (worldManager != null) {
            return worldManager.getArenaWorld();
        }
        return directWorld;
    }

    public void setDirectWorld(World directWorld) {
        this.directWorld = directWorld;
    }

    @Override
    public GameSession getSession() {
        return session;
    }

    public void setSession(GameSession session) {
        this.session = session;
    }

    @Override
    public EconomyService getEconomy() {
        return economy;
    }

    public void setEconomy(EconomyService economy) {
        this.economy = economy;
    }

    @Override
    public WeaponService getWeapons() {
        return weapons;
    }

    public void setWeapons(WeaponService weapons) {
        this.weapons = weapons;
    }

    @Override
    public ShopService getShops() {
        return shops;
    }

    public void setShops(ShopService shops) {
        this.shops = shops;
    }

    @Override
    public EnemyService getEnemies() {
        return enemies;
    }

    public void setEnemies(EnemyService enemies) {
        this.enemies = enemies;
    }

    @Override
    public WaveService getWaves() {
        return waves;
    }

    public void setWaves(WaveService waves) {
        this.waves = waves;
    }

    @Override
    public MechanicsService getMechanics() {
        return mechanics;
    }

    public void setMechanics(MechanicsService mechanics) {
        this.mechanics = mechanics;
    }

    @Override
    public UiService getUi() {
        return ui;
    }

    public void setUi(UiService ui) {
        this.ui = ui;
    }

    @Override
    public String getServerDomain() {
        return serverDomain;
    }

    public void setServerDomain(String serverDomain) {
        if (serverDomain != null && !serverDomain.isEmpty()) {
            this.serverDomain = serverDomain;
        }
    }

    @Override
    public String getShopDomain() {
        return shopDomain;
    }

    public void setShopDomain(String shopDomain) {
        if (shopDomain != null && !shopDomain.isEmpty()) {
            this.shopDomain = shopDomain;
        }
    }
}
