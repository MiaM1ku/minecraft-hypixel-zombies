package com.zombies.model.map;

import com.zombies.model.AreaId;
import com.zombies.model.BlockPos;
import com.zombies.model.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Single preset Lucky Chest site on Dead End (double chest + overhead sky beacon).
 */
public final class LuckyChestSiteDef {
    private final String id;
    private final AreaId area;
    private final List<BlockPos> chestBlocks;
    private final byte chestData;
    private final Vec3 hologramPos;
    private final BlockPos beaconPos;
    private final BlockPos stainedGlassPos;
    private final byte stainedGlassData;

    public LuckyChestSiteDef(
            String id,
            AreaId area,
            List<BlockPos> chestBlocks,
            byte chestData,
            Vec3 hologramPos,
            BlockPos beaconPos,
            BlockPos stainedGlassPos,
            byte stainedGlassData) {
        this.id = Objects.requireNonNull(id, "id");
        this.area = Objects.requireNonNull(area, "area");
        this.chestBlocks = Collections.unmodifiableList(new ArrayList<BlockPos>(chestBlocks));
        this.chestData = chestData;
        this.hologramPos = Objects.requireNonNull(hologramPos, "hologramPos");
        this.beaconPos = Objects.requireNonNull(beaconPos, "beaconPos");
        this.stainedGlassPos = Objects.requireNonNull(stainedGlassPos, "stainedGlassPos");
        this.stainedGlassData = stainedGlassData;
    }

    public String getId() {
        return id;
    }

    public AreaId getArea() {
        return area;
    }

    public List<BlockPos> getChestBlocks() {
        return chestBlocks;
    }

    public byte getChestData() {
        return chestData;
    }

    public Vec3 getHologramPos() {
        return hologramPos;
    }

    public BlockPos getBeaconPos() {
        return beaconPos;
    }

    public BlockPos getStainedGlassPos() {
        return stainedGlassPos;
    }

    public byte getStainedGlassData() {
        return stainedGlassData;
    }
}
