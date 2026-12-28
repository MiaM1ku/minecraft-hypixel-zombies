package com.zombies.world;

import com.zombies.model.map.DeadEndMapData;
import com.zombies.nms.NmsBridge;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * Manages creation, loading, gamerules, chunk preloading, and regeneration
 * of the standalone zombies_dead_end arena world.
 */
public class ArenaWorldManager {

    private final String worldName;
    private final ZmapData zmapData;
    private final DeadEndMapData mapData;
    private final TileEntityPopulator tileEntityPopulator;
    private final Logger logger;
    private World arenaWorld;

    public ArenaWorldManager(
            String worldName,
            ZmapData zmapData,
            DeadEndMapData mapData,
            NmsBridge nms,
            Logger logger) {
        this.worldName = Objects.requireNonNull(worldName, "worldName");
        this.zmapData = Objects.requireNonNull(zmapData, "zmapData");
        this.mapData = Objects.requireNonNull(mapData, "mapData");
        this.logger = logger != null ? logger : Logger.getLogger(ArenaWorldManager.class.getName());
        this.tileEntityPopulator = new TileEntityPopulator(nms, this.logger);
    }

    public String getWorldName() {
        return worldName;
    }

    public World getArenaWorld() {
        return arenaWorld;
    }

    public World loadOrCreateWorld(boolean autoCreate) {
        World existing = Bukkit.getWorld(worldName);
        if (existing != null) {
            configureWorld(existing);
            preloadChunks(existing);
            this.arenaWorld = existing;
            return existing;
        }

        File worldDir = new File(Bukkit.getWorldContainer(), worldName);
        boolean isFreshCreation = !worldDir.exists();
        if (isFreshCreation && !autoCreate) {
            logger.warning("Arena world '" + worldName + "' does not exist and auto-create-world is false.");
            return null;
        }

        WorldCreator creator = new WorldCreator(worldName);
        creator.type(WorldType.FLAT);
        creator.generateStructures(false);
        creator.generator(new DeadEndChunkGenerator(zmapData));

        World created = creator.createWorld();
        if (created == null) {
            logger.severe("Failed to create/load arena world '" + worldName + "'");
            return null;
        }

        configureWorld(created);
        preloadChunks(created);
        // Always populate signs, skulls, banners, paintings, and static decorative props
        // because autoSave=false means persisted chunks may not have tile entity/entity edits saved.
        tileEntityPopulator.populate(created, mapData);
        this.arenaWorld = created;
        logger.info("Loaded Dead End arena world '" + worldName + "' (" + zmapData.getChunkCount() + " chunks).");
        return created;
    }

    public World regenerateWorld() {
        World current = Bukkit.getWorld(worldName);
        if (current != null) {
            World fallback = findFallbackWorld(current);
            for (Player player : current.getPlayers()) {
                if (fallback != null) {
                    player.teleport(fallback.getSpawnLocation());
                } else {
                    player.kickPlayer("\u00a7cArena world is regenerating. Please reconnect.");
                }
            }
            Bukkit.unloadWorld(current, false);
        }

        File worldDir = new File(Bukkit.getWorldContainer(), worldName);
        if (worldDir.exists()) {
            deleteRecursively(worldDir);
        }

        this.arenaWorld = null;
        return loadOrCreateWorld(true);
    }

    private void configureWorld(World world) {
        world.setGameRuleValue("doDaylightCycle", "false");
        world.setGameRuleValue("doMobSpawning", "false");
        world.setGameRuleValue("doFireTick", "false");
        world.setGameRuleValue("keepInventory", "true");
        world.setGameRuleValue("mobGriefing", "false");
        world.setGameRuleValue("doTileDrops", "false");
        world.setGameRuleValue("doMobLoot", "false");
        world.setStorm(false);
        world.setThundering(false);
        world.setWeatherDuration(999999);
        world.setTime(18000L);
        world.setDifficulty(Difficulty.HARD);
        world.setPVP(false);
        world.setAutoSave(false);
    }

    private void preloadChunks(World world) {
        for (ChunkSnapshot chunk : zmapData.getChunks()) {
            world.loadChunk(chunk.getChunkX(), chunk.getChunkZ(), true);
        }
    }

    private World findFallbackWorld(World exclude) {
        for (World w : Bukkit.getWorlds()) {
            if (!w.equals(exclude)) {
                return w;
            }
        }
        return null;
    }

    private static void deleteRecursively(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursively(child);
            }
        }
        file.delete();
    }
}
