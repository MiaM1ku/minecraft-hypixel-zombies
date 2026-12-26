package com.zombies.model.map;

import com.zombies.model.AreaId;
import com.zombies.model.ArmorSlotGroup;
import com.zombies.model.ArmorTier;
import com.zombies.model.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Armor shop stand definition.
 */
public final class ArmorShopDef {
    private final String id;
    private final String name;
    private final AreaId area;
    private final ArmorTier tier;
    private final ArmorSlotGroup slotGroup;
    private final int cost;
    private final Vec3 hologramPos;
    private final Vec3 displayStandPos;
    private final float displayStandYaw;
    private final List<String> linesRaw;
    private final List<Integer> itemIds;

    public ArmorShopDef(
            String id,
            String name,
            AreaId area,
            ArmorTier tier,
            ArmorSlotGroup slotGroup,
            int cost,
            Vec3 hologramPos,
            Vec3 displayStandPos,
            float displayStandYaw,
            List<String> linesRaw,
            List<Integer> itemIds) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        this.area = Objects.requireNonNull(area, "area");
        this.tier = Objects.requireNonNull(tier, "tier");
        this.slotGroup = Objects.requireNonNull(slotGroup, "slotGroup");
        this.cost = cost;
        this.hologramPos = Objects.requireNonNull(hologramPos, "hologramPos");
        this.displayStandPos = Objects.requireNonNull(displayStandPos, "displayStandPos");
        this.displayStandYaw = displayStandYaw;
        this.linesRaw = Collections.unmodifiableList(new ArrayList<String>(linesRaw));
        this.itemIds = Collections.unmodifiableList(new ArrayList<Integer>(itemIds));
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public AreaId getArea() {
        return area;
    }

    public ArmorTier getTier() {
        return tier;
    }

    public ArmorSlotGroup getSlotGroup() {
        return slotGroup;
    }

    public int getCost() {
        return cost;
    }

    public Vec3 getHologramPos() {
        return hologramPos;
    }

    public Vec3 getDisplayStandPos() {
        return displayStandPos;
    }

    public float getDisplayStandYaw() {
        return displayStandYaw;
    }

    public List<String> getLinesRaw() {
        return linesRaw;
    }

    public List<Integer> getItemIds() {
        return itemIds;
    }
}
