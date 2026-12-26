package com.zombies.model.map;

import com.zombies.model.AreaId;
import com.zombies.model.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Ultimate Machine definition in Garden.
 */
public final class UltimateMachineDef {
    private final String name;
    private final AreaId area;
    private final int cost;
    private final boolean requiresPower;
    private final Vec3 hologramPos;
    private final List<String> linesRaw;

    public UltimateMachineDef(
            String name,
            AreaId area,
            int cost,
            boolean requiresPower,
            Vec3 hologramPos,
            List<String> linesRaw) {
        this.name = Objects.requireNonNull(name, "name");
        this.area = Objects.requireNonNull(area, "area");
        this.cost = cost;
        this.requiresPower = requiresPower;
        this.hologramPos = Objects.requireNonNull(hologramPos, "hologramPos");
        this.linesRaw = Collections.unmodifiableList(new ArrayList<String>(linesRaw));
    }

    public String getName() {
        return name;
    }

    public AreaId getArea() {
        return area;
    }

    public int getCost() {
        return cost;
    }

    public boolean isRequiresPower() {
        return requiresPower;
    }

    public Vec3 getHologramPos() {
        return hologramPos;
    }

    public List<String> getLinesRaw() {
        return linesRaw;
    }
}
