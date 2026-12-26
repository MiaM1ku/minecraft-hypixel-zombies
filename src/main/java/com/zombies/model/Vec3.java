package com.zombies.model;

import org.bukkit.Location;
import org.bukkit.World;

import java.util.Objects;

/**
 * Immutable 3D floating-point position vector.
 */
public final class Vec3 {
    private final double x;
    private final double y;
    private final double z;

    public Vec3(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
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

    public Location toLocation(World world) {
        return new Location(world, x, y, z);
    }

    public Location toLocation(World world, float yaw, float pitch) {
        return new Location(world, x, y, z, yaw, pitch);
    }

    public double distanceSquared(double ox, double oy, double oz) {
        double dx = x - ox;
        double dy = y - oy;
        double dz = z - oz;
        return dx * dx + dy * dy + dz * dz;
    }

    public double distanceSquared(Vec3 other) {
        if (other == null) {
            return Double.MAX_VALUE;
        }
        return distanceSquared(other.x, other.y, other.z);
    }

    public double distanceSquared(Location loc) {
        if (loc == null) {
            return Double.MAX_VALUE;
        }
        return distanceSquared(loc.getX(), loc.getY(), loc.getZ());
    }

    public double distance(Vec3 other) {
        return Math.sqrt(distanceSquared(other));
    }

    public double distance(Location loc) {
        return Math.sqrt(distanceSquared(loc));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Vec3)) return false;
        Vec3 vec3 = (Vec3) o;
        return Double.compare(vec3.x, x) == 0
                && Double.compare(vec3.y, y) == 0
                && Double.compare(vec3.z, z) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y, z);
    }

    @Override
    public String toString() {
        return "Vec3(" + x + ", " + y + ", " + z + ")";
    }
}
