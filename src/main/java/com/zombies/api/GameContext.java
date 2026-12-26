package com.zombies.api;

import com.zombies.model.map.DeadEndMapData;
import com.zombies.nms.NmsBridge;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Central service lookup container passed into every subsystem constructor.
 */
public interface GameContext {

    JavaPlugin getPlugin();

    NmsBridge getNms();

    DeadEndMapData getMapData();

    World getArenaWorld();

    GameSession getSession();

    EconomyService getEconomy();

    WeaponService getWeapons();

    ShopService getShops();

    EnemyService getEnemies();

    WaveService getWaves();

    MechanicsService getMechanics();

    UiService getUi();

    String getServerDomain();

    String getShopDomain();
}
