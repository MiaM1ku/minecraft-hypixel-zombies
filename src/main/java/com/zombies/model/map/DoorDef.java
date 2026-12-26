package com.zombies.model.map;

import com.zombies.model.AreaId;
import com.zombies.model.BlockPos;
import com.zombies.model.BlockStateData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Unlockable Dead End door definition.
 */
public final class DoorDef {
    private final String id;
    private final AreaId fromArea;
    private final AreaId toArea;
    private final List<AreaId> unlocksAreas;
    private final boolean bidirectional;
    private final int cost;
    private final BlockPos boxMin;
    private final BlockPos boxMax;
    private final List<HologramDef> holograms;
    private final List<BlockStateData> blocks;

    public DoorDef(
            String id,
            AreaId fromArea,
            AreaId toArea,
            List<AreaId> unlocksAreas,
            boolean bidirectional,
            int cost,
            BlockPos boxMin,
            BlockPos boxMax,
            List<HologramDef> holograms,
            List<BlockStateData> blocks) {
        this.id = Objects.requireNonNull(id, "id");
        this.fromArea = Objects.requireNonNull(fromArea, "fromArea");
        this.toArea = Objects.requireNonNull(toArea, "toArea");
        this.unlocksAreas = Collections.unmodifiableList(new ArrayList<AreaId>(unlocksAreas));
        this.bidirectional = bidirectional;
        this.cost = cost;
        this.boxMin = Objects.requireNonNull(boxMin, "boxMin");
        this.boxMax = Objects.requireNonNull(boxMax, "boxMax");
        this.holograms = Collections.unmodifiableList(new ArrayList<HologramDef>(holograms));
        this.blocks = Collections.unmodifiableList(new ArrayList<BlockStateData>(blocks));
    }

    public String getId() {
        return id;
    }

    public AreaId getFromArea() {
        return fromArea;
    }

    public AreaId getToArea() {
        return toArea;
    }

    public List<AreaId> getUnlocksAreas() {
        return unlocksAreas;
    }

    public boolean isBidirectional() {
        return bidirectional;
    }

    public int getCost() {
        return cost;
    }

    public BlockPos getBoxMin() {
        return boxMin;
    }

    public BlockPos getBoxMax() {
        return boxMax;
    }

    public List<HologramDef> getHolograms() {
        return holograms;
    }

    public List<BlockStateData> getBlocks() {
        return blocks;
    }

    public boolean containsBlock(int x, int y, int z) {
        return x >= boxMin.getX() && x <= boxMax.getX()
                && y >= boxMin.getY() && y <= boxMax.getY()
                && z >= boxMin.getZ() && z <= boxMax.getZ();
    }
}
