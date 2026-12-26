package com.zombies.model.map;

import com.zombies.model.AreaId;
import com.zombies.model.BlockPos;
import com.zombies.model.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Power Switch lever machine definition in Power Station.
 */
public final class PowerSwitchDef {
    private final String name;
    private final AreaId area;
    private final int cost;
    private final Vec3 hologramPos;
    private final BlockPos leverPos;
    private final int leverOffBlockId;
    private final byte leverOffData;
    private final int leverOnBlockId;
    private final byte leverOnData;
    private final List<String> linesRaw;
    private final String activeLineRaw;

    public PowerSwitchDef(
            String name,
            AreaId area,
            int cost,
            Vec3 hologramPos,
            BlockPos leverPos,
            int leverOffBlockId,
            byte leverOffData,
            int leverOnBlockId,
            byte leverOnData,
            List<String> linesRaw,
            String activeLineRaw) {
        this.name = Objects.requireNonNull(name, "name");
        this.area = Objects.requireNonNull(area, "area");
        this.cost = cost;
        this.hologramPos = Objects.requireNonNull(hologramPos, "hologramPos");
        this.leverPos = Objects.requireNonNull(leverPos, "leverPos");
        this.leverOffBlockId = leverOffBlockId;
        this.leverOffData = leverOffData;
        this.leverOnBlockId = leverOnBlockId;
        this.leverOnData = leverOnData;
        this.linesRaw = Collections.unmodifiableList(new ArrayList<String>(linesRaw));
        this.activeLineRaw = activeLineRaw;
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

    public Vec3 getHologramPos() {
        return hologramPos;
    }

    public BlockPos getLeverPos() {
        return leverPos;
    }

    public int getLeverOffBlockId() {
        return leverOffBlockId;
    }

    public byte getLeverOffData() {
        return leverOffData;
    }

    public int getLeverOnBlockId() {
        return leverOnBlockId;
    }

    public byte getLeverOnData() {
        return leverOnData;
    }

    public List<String> getLinesRaw() {
        return linesRaw;
    }

    public String getActiveLineRaw() {
        return activeLineRaw;
    }
}
