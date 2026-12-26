package com.zombies.world;

import com.zombies.model.BlockPos;
import com.zombies.model.BlockStateData;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.DoorDef;
import com.zombies.model.map.LuckyChestSiteDef;
import com.zombies.model.map.PowerSwitchDef;
import com.zombies.model.map.WindowDef;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Painting;
import org.bukkit.entity.Player;

/**
 * Restores all dynamic Dead End terrain (99 door blocks, 174 window slabs,
 * Power Switch lever, and 6 Lucky Chest sky beacons) in sub-millisecond time
 * with zero world reload.
 */
public class ArenaResetter {

    public static final int OAK_SLAB_BLOCK_ID = 126;
    public static final byte OAK_SLAB_DATA = 0;

    @SuppressWarnings("deprecation")
    public void resetArenaTerrain(World world, DeadEndMapData mapData) {
        if (world == null || mapData == null) {
            return;
        }

        // 1. Restore all 8 doors (99 blocks)
        for (DoorDef door : mapData.getDoors()) {
            for (BlockStateData state : door.getBlocks()) {
                setBlockFast(world, state.getPos(), state.getBlockId(), state.getData());
            }
        }

        // 2. Restore all 30 windows (174 oak wood slabs 126:0)
        for (WindowDef window : mapData.getWindows()) {
            for (BlockStateData state : window.getBlocks()) {
                setBlockFast(world, state.getPos(), OAK_SLAB_BLOCK_ID, OAK_SLAB_DATA);
            }
        }

        // 3. Reset Power Switch lever to OFF (69:2)
        PowerSwitchDef power = mapData.getPowerSwitch();
        if (power != null) {
            setBlockFast(world, power.getLeverPos(), power.getLeverOffBlockId(), power.getLeverOffData());
        }

        // 4. Clear Lucky Chest sky beacons, stained glass, and chest blocks
        if (mapData.getLuckyChestConfig() != null) {
            for (LuckyChestSiteDef site : mapData.getLuckyChestConfig().getLocations()) {
                setBlockFast(world, site.getBeaconPos(), 0, (byte) 0);
                setBlockFast(world, site.getStainedGlassPos(), 0, (byte) 0);
                for (BlockPos chestPos : site.getChestBlocks()) {
                    setBlockFast(world, chestPos, 0, (byte) 0);
                }
            }
        }
    }

    public void clearTransientEntities(World world) {
        if (world == null) {
            return;
        }
        for (Entity entity : world.getEntities()) {
            if (entity instanceof Player || entity instanceof Painting) {
                continue;
            }
            entity.remove();
        }
    }

    @SuppressWarnings("deprecation")
    private static void setBlockFast(World world, BlockPos pos, int blockId, byte data) {
        Block block = world.getBlockAt(pos.getX(), pos.getY(), pos.getZ());
        block.setTypeIdAndData(blockId, data, false);
    }
}
