package com.zombies.model.map;

import com.zombies.model.AreaId;
import com.zombies.model.BlockPos;
import com.zombies.model.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Team Machine definition on Roof Top.
 */
public final class TeamMachineDef {
    private final String name;
    private final AreaId area;
    private final boolean requiresPower;
    private final Vec3 hologramPos;
    private final BlockPos buttonPos;
    private final List<String> linesRaw;
    private final String guiTitle;
    private final int guiSlots;
    private final List<TeamMachineItemDef> items;

    public TeamMachineDef(
            String name,
            AreaId area,
            boolean requiresPower,
            Vec3 hologramPos,
            BlockPos buttonPos,
            List<String> linesRaw,
            String guiTitle,
            int guiSlots,
            List<TeamMachineItemDef> items) {
        this.name = Objects.requireNonNull(name, "name");
        this.area = Objects.requireNonNull(area, "area");
        this.requiresPower = requiresPower;
        this.hologramPos = Objects.requireNonNull(hologramPos, "hologramPos");
        this.buttonPos = buttonPos;
        this.linesRaw = Collections.unmodifiableList(new ArrayList<String>(linesRaw));
        this.guiTitle = Objects.requireNonNull(guiTitle, "guiTitle");
        this.guiSlots = guiSlots;
        this.items = Collections.unmodifiableList(new ArrayList<TeamMachineItemDef>(items));
    }

    public String getName() {
        return name;
    }

    public AreaId getArea() {
        return area;
    }

    public boolean isRequiresPower() {
        return requiresPower;
    }

    public Vec3 getHologramPos() {
        return hologramPos;
    }

    public BlockPos getButtonPos() {
        return buttonPos;
    }

    public List<String> getLinesRaw() {
        return linesRaw;
    }

    public String getGuiTitle() {
        return guiTitle;
    }

    public int getGuiSlots() {
        return guiSlots;
    }

    public List<TeamMachineItemDef> getItems() {
        return items;
    }
}
