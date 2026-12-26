package com.zombies.model.map;

import com.zombies.model.AreaId;
import com.zombies.model.Vec3;
import com.zombies.model.WeaponId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Wall-buy weapon shop definition.
 */
public final class WallBuyDef {
    private final String id;
    private final WeaponId weapon;
    private final String weaponName;
    private final AreaId area;
    private final int cost;
    private final int ammoRefillCost;
    private final Vec3 hologramPos;
    private final List<String> linesRaw;
    private final List<String> ammoLinesRaw;
    private final int itemId;

    public WallBuyDef(
            String id,
            WeaponId weapon,
            String weaponName,
            AreaId area,
            int cost,
            int ammoRefillCost,
            Vec3 hologramPos,
            List<String> linesRaw,
            List<String> ammoLinesRaw,
            int itemId) {
        this.id = Objects.requireNonNull(id, "id");
        this.weapon = Objects.requireNonNull(weapon, "weapon");
        this.weaponName = Objects.requireNonNull(weaponName, "weaponName");
        this.area = Objects.requireNonNull(area, "area");
        this.cost = cost;
        this.ammoRefillCost = ammoRefillCost;
        this.hologramPos = Objects.requireNonNull(hologramPos, "hologramPos");
        this.linesRaw = Collections.unmodifiableList(new ArrayList<String>(linesRaw));
        this.ammoLinesRaw = ammoLinesRaw != null
                ? Collections.unmodifiableList(new ArrayList<String>(ammoLinesRaw))
                : Collections.<String>emptyList();
        this.itemId = itemId;
    }

    public String getId() {
        return id;
    }

    public WeaponId getWeapon() {
        return weapon;
    }

    public String getWeaponName() {
        return weaponName;
    }

    public AreaId getArea() {
        return area;
    }

    public int getCost() {
        return cost;
    }

    public int getAmmoRefillCost() {
        return ammoRefillCost;
    }

    public Vec3 getHologramPos() {
        return hologramPos;
    }

    public List<String> getLinesRaw() {
        return linesRaw;
    }

    public List<String> getAmmoLinesRaw() {
        return ammoLinesRaw;
    }

    public int getItemId() {
        return itemId;
    }
}
