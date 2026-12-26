package com.zombies.world;

import com.zombies.model.AreaId;
import com.zombies.model.ArmorSlotGroup;
import com.zombies.model.ArmorTier;
import com.zombies.model.BlockPos;
import com.zombies.model.WeaponId;
import com.zombies.model.map.ArmorShopDef;
import com.zombies.model.map.BlockEntityDef;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.DoorDef;
import com.zombies.model.map.WallBuyDef;
import com.zombies.model.map.WindowDef;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapDataLoaderTest {

    private static DeadEndMapData mapData;

    @BeforeAll
    static void loadMapData() throws IOException {
        mapData = MapDataLoader.loadFromResource();
    }

    @Test
    void verifiesRootMetadataAndSpawn() {
        assertEquals("Dead End", mapData.getMapName());
        assertEquals("ZOMBIES_DEAD_END", mapData.getMode());
        assertEquals(13.5, mapData.getPlayerSpawn().getX(), 1e-6);
        assertEquals(68.0, mapData.getPlayerSpawn().getY(), 1e-6);
        assertEquals(19.5, mapData.getPlayerSpawn().getZ(), 1e-6);
        assertEquals(-45.0f, mapData.getPlayerSpawn().getYaw(), 1e-6);
        assertEquals(AreaId.ALLEY, mapData.getPlayerSpawn().getArea());
        assertEquals(new BlockPos(-54, 63, -37), mapData.getBoundsMin());
        assertEquals(new BlockPos(92, 121, 79), mapData.getBoundsMax());
        assertEquals(2, mapData.getPracticeDummyLines().size());
    }

    @Test
    void verifiesDoorsAndWindowsCounts() {
        assertEquals(8, mapData.getDoors().size());
        int totalDoorHolograms = 0;
        int totalDoorBlocks = 0;
        for (DoorDef door : mapData.getDoors()) {
            totalDoorHolograms += door.getHolograms().size();
            totalDoorBlocks += door.getBlocks().size();
        }
        assertEquals(10, totalDoorHolograms);
        assertEquals(99, totalDoorBlocks);
        assertTrue(mapData.getDoorById("door_gallery_power").isBidirectional());

        assertEquals(30, mapData.getWindows().size());
        Map<AreaId, Integer> windowsByArea = new EnumMap<AreaId, Integer>(AreaId.class);
        int totalSlabs = 0;
        for (WindowDef window : mapData.getWindows()) {
            Integer cur = windowsByArea.get(window.getArea());
            windowsByArea.put(window.getArea(), cur == null ? 1 : cur + 1);
            totalSlabs += window.getBlocks().size();
            assertEquals(window.getPlankCount(), window.getBlocks().size());
        }
        assertEquals(174, totalSlabs);
        assertEquals(4, windowsByArea.get(AreaId.ALLEY).intValue());
        assertEquals(3, windowsByArea.get(AreaId.OFFICE).intValue());
        assertEquals(6, windowsByArea.get(AreaId.HOTEL).intValue());
        assertEquals(3, windowsByArea.get(AreaId.GALLERY).intValue());
        assertEquals(4, windowsByArea.get(AreaId.APARTMENTS).intValue());
        assertEquals(3, windowsByArea.get(AreaId.POWER_STATION).intValue());
        assertEquals(3, windowsByArea.get(AreaId.GARDEN).intValue());
        assertEquals(4, windowsByArea.get(AreaId.ROOF_TOP).intValue());
    }

    @Test
    void verifiesShopsPerksMachinesLuckyChestsAndDecorations() {
        assertEquals(4, mapData.getWallBuys().size());
        WallBuyDef sniper = mapData.getWallBuyById("wall_sniper");
        assertNotNull(sniper);
        assertEquals(WeaponId.SNIPER, sniper.getWeapon());
        assertEquals(700, sniper.getCost());
        assertEquals(400, sniper.getAmmoRefillCost());

        WallBuyDef rocket = mapData.getWallBuyById("wall_rocket_launcher");
        assertNotNull(rocket);
        assertEquals(AreaId.POWER_STATION, rocket.getArea());
        assertEquals(900, rocket.getCost());

        assertEquals(5, mapData.getArmorShops().size());
        ArmorShopDef leatherLower = mapData.getArmorShopById("armor_leather_lower");
        assertNotNull(leatherLower);
        assertEquals(ArmorTier.LEATHER, leatherLower.getTier());
        assertEquals(ArmorSlotGroup.LOWER, leatherLower.getSlotGroup());
        assertEquals(75, leatherLower.getCost());

        ArmorShopDef ironUpper = mapData.getArmorShopById("armor_iron_upper");
        assertNotNull(ironUpper);
        assertEquals(ArmorTier.IRON, ironUpper.getTier());
        assertEquals(ArmorSlotGroup.UPPER, ironUpper.getSlotGroup());
        assertEquals(800, ironUpper.getCost());

        assertEquals(7, mapData.getPerkMachines().size());
        assertEquals(1000, mapData.getPowerSwitch().getCost());
        assertEquals(69, mapData.getPowerSwitch().getLeverOffBlockId());
        assertEquals((byte) 2, mapData.getPowerSwitch().getLeverOffData());
        assertEquals((byte) 10, mapData.getPowerSwitch().getLeverOnData());

        assertEquals(1500, mapData.getUltimateMachine().getCost());
        assertEquals("Team Machine", mapData.getTeamMachine().getGuiTitle());
        assertEquals(27, mapData.getTeamMachine().getGuiSlots());
        assertEquals(4, mapData.getTeamMachine().getItems().size());

        assertEquals(1000, mapData.getLuckyChestConfig().getCost());
        assertEquals(10, mapData.getLuckyChestConfig().getClaimTimeoutSeconds());
        assertEquals(5, mapData.getLuckyChestConfig().getUsesBeforeRelocate());
        assertEquals(6, mapData.getLuckyChestConfig().getLocations().size());

        assertEquals(30, mapData.getSigns().size());
        assertEquals(25, mapData.getBlockEntities().size());
        assertEquals(1, mapData.getPaintings().size());

        int skulls = 0;
        int banners = 0;
        int beacons = 0;
        for (BlockEntityDef be : mapData.getBlockEntities()) {
            if ("Skull".equalsIgnoreCase(be.getEntityType())) skulls++;
            else if ("Banner".equalsIgnoreCase(be.getEntityType())) banners++;
            else if ("Beacon".equalsIgnoreCase(be.getEntityType())) beacons++;
        }
        assertEquals(21, skulls);
        assertEquals(2, banners);
        assertEquals(2, beacons);
    }
}
