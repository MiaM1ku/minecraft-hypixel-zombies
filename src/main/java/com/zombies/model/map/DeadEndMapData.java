package com.zombies.model.map;

import com.zombies.model.AreaId;
import com.zombies.model.BlockPos;
import com.zombies.model.SpawnPoint;
import com.zombies.model.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Root immutable configuration loaded from maps/dead_end_interactables.json.
 */
public final class DeadEndMapData {
    private final String mapName;
    private final String mode;
    private final SpawnPoint playerSpawn;
    private final Vec3 practiceDummyPos;
    private final List<String> practiceDummyLines;
    private final BlockPos boundsMin;
    private final BlockPos boundsMax;
    private final List<DoorDef> doors;
    private final List<WindowDef> windows;
    private final List<WallBuyDef> wallBuys;
    private final List<ArmorShopDef> armorShops;
    private final List<PerkMachineDef> perkMachines;
    private final PowerSwitchDef powerSwitch;
    private final UltimateMachineDef ultimateMachine;
    private final TeamMachineDef teamMachine;
    private final LuckyChestConfig luckyChestConfig;
    private final List<SignDef> signs;
    private final List<BlockEntityDef> blockEntities;
    private final List<PaintingDef> paintings;

    public DeadEndMapData(
            String mapName,
            String mode,
            SpawnPoint playerSpawn,
            Vec3 practiceDummyPos,
            List<String> practiceDummyLines,
            BlockPos boundsMin,
            BlockPos boundsMax,
            List<DoorDef> doors,
            List<WindowDef> windows,
            List<WallBuyDef> wallBuys,
            List<ArmorShopDef> armorShops,
            List<PerkMachineDef> perkMachines,
            PowerSwitchDef powerSwitch,
            UltimateMachineDef ultimateMachine,
            TeamMachineDef teamMachine,
            LuckyChestConfig luckyChestConfig,
            List<SignDef> signs,
            List<BlockEntityDef> blockEntities,
            List<PaintingDef> paintings) {
        this.mapName = Objects.requireNonNull(mapName, "mapName");
        this.mode = Objects.requireNonNull(mode, "mode");
        this.playerSpawn = Objects.requireNonNull(playerSpawn, "playerSpawn");
        this.practiceDummyPos = Objects.requireNonNull(practiceDummyPos, "practiceDummyPos");
        this.practiceDummyLines = Collections.unmodifiableList(new ArrayList<String>(practiceDummyLines));
        this.boundsMin = Objects.requireNonNull(boundsMin, "boundsMin");
        this.boundsMax = Objects.requireNonNull(boundsMax, "boundsMax");
        this.doors = Collections.unmodifiableList(new ArrayList<DoorDef>(doors));
        this.windows = Collections.unmodifiableList(new ArrayList<WindowDef>(windows));
        this.wallBuys = Collections.unmodifiableList(new ArrayList<WallBuyDef>(wallBuys));
        this.armorShops = Collections.unmodifiableList(new ArrayList<ArmorShopDef>(armorShops));
        this.perkMachines = Collections.unmodifiableList(new ArrayList<PerkMachineDef>(perkMachines));
        this.powerSwitch = Objects.requireNonNull(powerSwitch, "powerSwitch");
        this.ultimateMachine = Objects.requireNonNull(ultimateMachine, "ultimateMachine");
        this.teamMachine = Objects.requireNonNull(teamMachine, "teamMachine");
        this.luckyChestConfig = Objects.requireNonNull(luckyChestConfig, "luckyChestConfig");
        this.signs = Collections.unmodifiableList(new ArrayList<SignDef>(signs));
        this.blockEntities = Collections.unmodifiableList(new ArrayList<BlockEntityDef>(blockEntities));
        this.paintings = Collections.unmodifiableList(new ArrayList<PaintingDef>(paintings));
    }

    public String getMapName() {
        return mapName;
    }

    public String getMode() {
        return mode;
    }

    public SpawnPoint getPlayerSpawn() {
        return playerSpawn;
    }

    public Vec3 getPracticeDummyPos() {
        return practiceDummyPos;
    }

    public List<String> getPracticeDummyLines() {
        return practiceDummyLines;
    }

    public BlockPos getBoundsMin() {
        return boundsMin;
    }

    public BlockPos getBoundsMax() {
        return boundsMax;
    }

    public List<DoorDef> getDoors() {
        return doors;
    }

    public List<WindowDef> getWindows() {
        return windows;
    }

    public List<WallBuyDef> getWallBuys() {
        return wallBuys;
    }

    public List<ArmorShopDef> getArmorShops() {
        return armorShops;
    }

    public List<PerkMachineDef> getPerkMachines() {
        return perkMachines;
    }

    public PowerSwitchDef getPowerSwitch() {
        return powerSwitch;
    }

    public UltimateMachineDef getUltimateMachine() {
        return ultimateMachine;
    }

    public TeamMachineDef getTeamMachine() {
        return teamMachine;
    }

    public LuckyChestConfig getLuckyChestConfig() {
        return luckyChestConfig;
    }

    public List<SignDef> getSigns() {
        return signs;
    }

    public List<BlockEntityDef> getBlockEntities() {
        return blockEntities;
    }

    public List<PaintingDef> getPaintings() {
        return paintings;
    }

    public DoorDef getDoorById(String id) {
        if (id == null) return null;
        for (DoorDef door : doors) {
            if (door.getId().equals(id)) {
                return door;
            }
        }
        return null;
    }

    public WindowDef getWindowById(String id) {
        if (id == null) return null;
        for (WindowDef window : windows) {
            if (window.getId().equals(id)) {
                return window;
            }
        }
        return null;
    }

    public List<WindowDef> getWindowsInArea(AreaId area) {
        List<WindowDef> result = new ArrayList<WindowDef>();
        if (area == null) {
            return result;
        }
        for (WindowDef window : windows) {
            if (window.getArea() == area) {
                result.add(window);
            }
        }
        return result;
    }

    public WallBuyDef getWallBuyById(String id) {
        if (id == null) return null;
        for (WallBuyDef def : wallBuys) {
            if (def.getId().equals(id)) {
                return def;
            }
        }
        return null;
    }

    public ArmorShopDef getArmorShopById(String id) {
        if (id == null) return null;
        for (ArmorShopDef def : armorShops) {
            if (def.getId().equals(id)) {
                return def;
            }
        }
        return null;
    }

    public PerkMachineDef getPerkMachineById(String id) {
        if (id == null) return null;
        for (PerkMachineDef def : perkMachines) {
            if (def.getId().equals(id)) {
                return def;
            }
        }
        return null;
    }
}
