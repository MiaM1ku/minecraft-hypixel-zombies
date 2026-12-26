package com.zombies.world;

import com.zombies.model.BlockPos;
import com.zombies.model.BlockStateData;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.DoorDef;
import com.zombies.model.map.LuckyChestSiteDef;
import com.zombies.model.map.PowerSwitchDef;
import com.zombies.model.map.WindowDef;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ZmapLoaderTest {

    private static ZmapData zmap;
    private static DeadEndMapData mapData;

    @BeforeAll
    static void loadAssets() throws IOException {
        zmap = ZmapLoader.loadFromResource();
        mapData = MapDataLoader.loadFromResource();
    }

    @Test
    void verifiesHeaderChunkCountAndNonAirBlocks() {
        assertEquals("ZMAP", zmap.getMagic());
        assertEquals(1, zmap.getVersion());
        assertEquals(52, zmap.getChunkCount());
        assertEquals(165743, zmap.getTotalNonAirBlocks());
    }

    @Test
    void verifiesAll99DoorBlocksAreClosedInInitialSnapshot() {
        int totalDoorBlocks = 0;
        for (DoorDef door : mapData.getDoors()) {
            for (BlockStateData expected : door.getBlocks()) {
                totalDoorBlocks++;
                BlockPos pos = expected.getPos();
                assertEquals(expected.getBlockId(), zmap.getBlockIdAt(pos.getX(), pos.getY(), pos.getZ()),
                        "Door block ID mismatch at " + pos + " for " + door.getId());
                assertEquals(expected.getData(), zmap.getBlockDataAt(pos.getX(), pos.getY(), pos.getZ()),
                        "Door block data mismatch at " + pos + " for " + door.getId());
            }
        }
        assertEquals(99, totalDoorBlocks);
    }

    @Test
    void verifiesAll174WindowSlabsAreIntactOakSlabs() {
        int totalWindowSlabs = 0;
        for (WindowDef window : mapData.getWindows()) {
            for (BlockStateData expected : window.getBlocks()) {
                totalWindowSlabs++;
                BlockPos pos = expected.getPos();
                assertEquals(126, zmap.getBlockIdAt(pos.getX(), pos.getY(), pos.getZ()),
                        "Expected oak slab (126) at " + pos + " for window " + window.getId());
                assertEquals((byte) 0, zmap.getBlockDataAt(pos.getX(), pos.getY(), pos.getZ()),
                        "Expected slab data 0 at " + pos + " for window " + window.getId());
            }
        }
        assertEquals(174, totalWindowSlabs);
    }

    @Test
    void verifiesPowerSwitchLeverIsOffAndLuckyChestFootprintsAreAir() {
        PowerSwitchDef power = mapData.getPowerSwitch();
        assertNotNull(power);
        BlockPos lever = power.getLeverPos();
        assertEquals(new BlockPos(6, 83, 43), lever);
        assertEquals(69, zmap.getBlockIdAt(lever.getX(), lever.getY(), lever.getZ()));
        assertEquals((byte) 2, zmap.getBlockDataAt(lever.getX(), lever.getY(), lever.getZ()));

        for (LuckyChestSiteDef site : mapData.getLuckyChestConfig().getLocations()) {
            for (BlockPos chestPos : site.getChestBlocks()) {
                assertEquals(0, zmap.getBlockIdAt(chestPos.getX(), chestPos.getY(), chestPos.getZ()),
                        "Expected clean air at lucky chest site " + site.getId() + " pos " + chestPos);
            }
        }
    }
}
