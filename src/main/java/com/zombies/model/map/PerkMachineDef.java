package com.zombies.model.map;

import com.zombies.model.AreaId;
import com.zombies.model.BlockPos;
import com.zombies.model.PerkId;
import com.zombies.model.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Perk vending machine definition.
 */
public final class PerkMachineDef {
    private final String id;
    private final PerkId perk;
    private final String name;
    private final AreaId area;
    private final int cost;
    private final boolean requiresPower;
    private final Vec3 hologramPos;
    private final BlockPos buttonPos;
    private final int itemId;
    private final List<String> linesRaw;
    private final String unpoweredLineRaw;

    public PerkMachineDef(
            String id,
            PerkId perk,
            String name,
            AreaId area,
            int cost,
            boolean requiresPower,
            Vec3 hologramPos,
            BlockPos buttonPos,
            int itemId,
            List<String> linesRaw,
            String unpoweredLineRaw) {
        this.id = Objects.requireNonNull(id, "id");
        this.perk = Objects.requireNonNull(perk, "perk");
        this.name = Objects.requireNonNull(name, "name");
        this.area = Objects.requireNonNull(area, "area");
        this.cost = cost;
        this.requiresPower = requiresPower;
        this.hologramPos = Objects.requireNonNull(hologramPos, "hologramPos");
        this.buttonPos = buttonPos;
        this.itemId = itemId;
        this.linesRaw = Collections.unmodifiableList(new ArrayList<String>(linesRaw));
        this.unpoweredLineRaw = unpoweredLineRaw;
    }

    public String getId() {
        return id;
    }

    public PerkId getPerk() {
        return perk;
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

    public BlockPos getButtonPos() {
        return buttonPos;
    }

    public int getItemId() {
        return itemId;
    }

    public List<String> getLinesRaw() {
        return linesRaw;
    }

    public String getUnpoweredLineRaw() {
        return unpoweredLineRaw;
    }
}
