package com.zombies.core;

import com.zombies.model.AreaId;
import com.zombies.model.Vec3;
import com.zombies.model.map.ArmorShopDef;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.LuckyChestSiteDef;
import com.zombies.model.map.PerkMachineDef;
import com.zombies.model.map.WallBuyDef;
import com.zombies.model.map.WindowDef;
import org.bukkit.Location;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Deterministic Dead End room resolver using priority-ordered 3D bounding boxes
 * calibrated from interactables.json with nearest-landmark fallback.
 */
public class AreaTracker {

    private static final class RoomBox {
        final AreaId area;
        final double minX, maxX, minY, maxY, minZ, maxZ;

        RoomBox(AreaId area, double minX, double maxX, double minY, double maxY, double minZ, double maxZ) {
            this.area = area;
            this.minX = minX;
            this.maxX = maxX;
            this.minY = minY;
            this.maxY = maxY;
            this.minZ = minZ;
            this.maxZ = maxZ;
        }

        boolean contains(double x, double y, double z) {
            return x >= minX && x <= maxX
                    && y >= minY && y <= maxY
                    && z >= minZ && z <= maxZ;
        }
    }

    private static final class Landmark {
        final AreaId area;
        final Vec3 pos;

        Landmark(AreaId area, Vec3 pos) {
            this.area = area;
            this.pos = pos;
        }
    }

    private static final RoomBox[] PRIORITY_BOXES = new RoomBox[]{
            // Roof Top (elevated western roof)
            new RoomBox(AreaId.ROOF_TOP, -54.0, -14.5, 79.0, 96.0, 24.0, 65.0),
            // Power Station upper floor (lever, rocket launcher, lucky chest, windows)
            new RoomBox(AreaId.POWER_STATION, -14.5, 14.0, 79.0, 92.0, 31.0, 65.0),
            // Power Station lower alcove (Iron Leggings & Boots shop)
            new RoomBox(AreaId.POWER_STATION, -12.0, -1.0, 72.0, 79.0, 52.0, 63.0),
            // Garden (north courtyard & upper balcony)
            new RoomBox(AreaId.GARDEN, 4.0, 35.0, 65.0, 82.0, -37.0, -10.0),
            // Alley (starting yard)
            new RoomBox(AreaId.ALLEY, 10.0, 38.0, 65.0, 73.5, 13.0, 45.0),
            // Gallery main hall (south of Office door z=57)
            new RoomBox(AreaId.GALLERY, 15.0, 43.0, 72.0, 82.0, 58.0, 76.0),
            // Gallery western wing (Speed perk & W24)
            new RoomBox(AreaId.GALLERY, 15.0, 29.0, 72.0, 82.0, 47.0, 58.0),
            // Office
            new RoomBox(AreaId.OFFICE, 29.0, 60.0, 71.0, 82.0, 33.0, 60.0),
            // Apartments (second floor above Hotel)
            new RoomBox(AreaId.APARTMENTS, -14.0, 15.0, 73.0, 79.0, 4.0, 60.0),
            // Hotel (ground floor & northern stairwell)
            new RoomBox(AreaId.HOTEL, -14.0, 26.0, 65.0, 79.0, -16.0, 40.0)
    };

    private final List<Landmark> landmarks = new ArrayList<Landmark>();

    public AreaTracker(DeadEndMapData mapData) {
        if (mapData != null) {
            if (mapData.getPlayerSpawn() != null) {
                landmarks.add(new Landmark(
                        mapData.getPlayerSpawn().getArea(),
                        new Vec3(mapData.getPlayerSpawn().getX(), mapData.getPlayerSpawn().getY(), mapData.getPlayerSpawn().getZ())));
            }
            for (WindowDef w : mapData.getWindows()) {
                landmarks.add(new Landmark(w.getArea(), w.getInsideTarget()));
            }
            for (WallBuyDef wb : mapData.getWallBuys()) {
                landmarks.add(new Landmark(wb.getArea(), wb.getHologramPos()));
            }
            for (ArmorShopDef as : mapData.getArmorShops()) {
                landmarks.add(new Landmark(as.getArea(), as.getHologramPos()));
            }
            for (PerkMachineDef pm : mapData.getPerkMachines()) {
                landmarks.add(new Landmark(pm.getArea(), pm.getHologramPos()));
            }
            if (mapData.getPowerSwitch() != null) {
                landmarks.add(new Landmark(mapData.getPowerSwitch().getArea(), mapData.getPowerSwitch().getHologramPos()));
            }
            if (mapData.getUltimateMachine() != null) {
                landmarks.add(new Landmark(mapData.getUltimateMachine().getArea(), mapData.getUltimateMachine().getHologramPos()));
            }
            if (mapData.getTeamMachine() != null) {
                landmarks.add(new Landmark(mapData.getTeamMachine().getArea(), mapData.getTeamMachine().getHologramPos()));
            }
            if (mapData.getLuckyChestConfig() != null) {
                for (LuckyChestSiteDef site : mapData.getLuckyChestConfig().getLocations()) {
                    landmarks.add(new Landmark(site.getArea(), site.getHologramPos()));
                }
            }
        }
    }

    public AreaId resolveArea(Location location) {
        if (location == null) {
            return AreaId.ALLEY;
        }
        return resolveArea(location.getX(), location.getY(), location.getZ(), null);
    }

    public AreaId resolveArea(Location location, Set<AreaId> unlockedAreas) {
        if (location == null) {
            return AreaId.ALLEY;
        }
        return resolveArea(location.getX(), location.getY(), location.getZ(), unlockedAreas);
    }

    public AreaId resolveArea(double x, double y, double z) {
        return resolveArea(x, y, z, null);
    }

    public AreaId resolveArea(double x, double y, double z, Set<AreaId> unlockedAreas) {
        for (RoomBox box : PRIORITY_BOXES) {
            if (box.contains(x, y, z)) {
                return box.area;
            }
        }

        // Nearest landmark fallback (prefer unlocked rooms when available)
        AreaId bestUnlocked = null;
        double bestUnlockedDist = Double.MAX_VALUE;
        AreaId bestAny = AreaId.ALLEY;
        double bestAnyDist = Double.MAX_VALUE;

        for (Landmark lm : landmarks) {
            double distSq = lm.pos.distanceSquared(x, y, z);
            if (distSq < bestAnyDist) {
                bestAnyDist = distSq;
                bestAny = lm.area;
            }
            if (unlockedAreas != null && unlockedAreas.contains(lm.area) && distSq < bestUnlockedDist) {
                bestUnlockedDist = distSq;
                bestUnlocked = lm.area;
            }
        }

        return bestUnlocked != null ? bestUnlocked : bestAny;
    }
}
