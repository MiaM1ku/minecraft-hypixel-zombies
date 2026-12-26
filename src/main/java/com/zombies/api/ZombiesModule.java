package com.zombies.api;

import org.bukkit.plugin.java.JavaPlugin;

/**
 * Optional lifecycle hook implemented by subsystem services so ZombiesPlugin
 * can cleanly enable, register Bukkit listeners, and disable each module.
 */
public interface ZombiesModule {

    default void onEnable(JavaPlugin plugin) {
    }

    default void registerListeners(JavaPlugin plugin) {
    }

    default void onDisable() {
    }
}
