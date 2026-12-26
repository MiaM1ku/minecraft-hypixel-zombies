package com.zombies.model.map;

import java.util.Objects;

/**
 * Single clickable GUI item inside the Team Machine 27-slot chest menu.
 */
public final class TeamMachineItemDef {
    private final int slot;
    private final int itemId;
    private final String name;
    private final int cost;

    public TeamMachineItemDef(int slot, int itemId, String name, int cost) {
        this.slot = slot;
        this.itemId = itemId;
        this.name = Objects.requireNonNull(name, "name");
        this.cost = cost;
    }

    public int getSlot() {
        return slot;
    }

    public int getItemId() {
        return itemId;
    }

    public String getName() {
        return name;
    }

    public int getCost() {
        return cost;
    }
}
