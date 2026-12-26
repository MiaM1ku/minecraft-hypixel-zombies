package com.zombies.model.map;

import com.zombies.model.AreaId;
import com.zombies.model.BlockPos;
import com.zombies.model.BlockStateData;
import com.zombies.model.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Zombie spawn window and barricade definition (4 or 6 oak slabs).
 */
public final class WindowDef {
    private final String id;
    private final AreaId area;
    private final int plankCount;
    private final BlockPos boxMin;
    private final BlockPos boxMax;
    private final Vec3 insideTarget;
    private final Vec3 outsideSpawn;
    private final int[] outwardNormal;
    private final List<BlockStateData> blocks;

    public WindowDef(
            String id,
            AreaId area,
            int plankCount,
            BlockPos boxMin,
            BlockPos boxMax,
            Vec3 insideTarget,
            Vec3 outsideSpawn,
            int[] outwardNormal,
            List<BlockStateData> blocks) {
        this.id = Objects.requireNonNull(id, "id");
        this.area = Objects.requireNonNull(area, "area");
        this.plankCount = plankCount;
        this.boxMin = Objects.requireNonNull(boxMin, "boxMin");
        this.boxMax = Objects.requireNonNull(boxMax, "boxMax");
        this.insideTarget = Objects.requireNonNull(insideTarget, "insideTarget");
        this.outsideSpawn = Objects.requireNonNull(outsideSpawn, "outsideSpawn");
        this.outwardNormal = outwardNormal != null ? Arrays.copyOf(outwardNormal, outwardNormal.length) : new int[]{0, 0, 0};
        this.blocks = Collections.unmodifiableList(new ArrayList<BlockStateData>(blocks));
    }

    public String getId() {
        return id;
    }

    public AreaId getArea() {
        return area;
    }

    public int getPlankCount() {
        return plankCount;
    }

    public BlockPos getBoxMin() {
        return boxMin;
    }

    public BlockPos getBoxMax() {
        return boxMax;
    }

    public Vec3 getInsideTarget() {
        return insideTarget;
    }

    public Vec3 getOutsideSpawn() {
        return outsideSpawn;
    }

    public int[] getOutwardNormal() {
        return Arrays.copyOf(outwardNormal, outwardNormal.length);
    }

    public List<BlockStateData> getBlocks() {
        return blocks;
    }

    public Vec3 getCenter() {
        return new Vec3(
                (boxMin.getX() + boxMax.getX() + 1) * 0.5,
                (boxMin.getY() + boxMax.getY() + 1) * 0.5,
                (boxMin.getZ() + boxMax.getZ() + 1) * 0.5
        );
    }
}
