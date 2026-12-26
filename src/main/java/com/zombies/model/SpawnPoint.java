package com.zombies.model;

import org.bukkit.Location;
import org.bukkit.World;

import java.util.Objects;

/**
 * Immutable spawn point with orientation and area metadata.
 */
public final class SpawnPoint {
    private final double x;
    private final double y;
    private final double z;
    private final float yaw;
    private final float pitch;
    private final AreaId area;

    public SpawnPoint(double x, double y, double z, float yaw, float pitch, AreaId area) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.area = area;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public AreaId getArea() {
        return area;
    }

    public Location toLocation(World world) {
        return new Location(world, x, y, z, yaw, pitch);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SpawnPoint)) return false;
        SpawnPoint that = (SpawnPoint) o;
        return Double.compare(that.x, x) == 0
                && Double.compare(that.y, y) == 0
                && Double.compare(that.z, z) == 0
                && Float.compare(that.yaw, yaw) == 0
                && Float.compare(that.pitch, pitch) == 0
                && area == that.area;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y, z, yaw, pitch, area);
    }
}
