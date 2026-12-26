package com.zombies.model;

import org.bukkit.Location;
import org.bukkit.World;

import java.util.Objects;

/**
 * Immutable integer block coordinate.
 */
public final class BlockPos {
    private final int x;
    private final int y;
    private final int z;

    public BlockPos(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    public Location toLocation(World world) {
        return new Location(world, x, y, z);
    }

    public Location toCenterLocation(World world) {
        return new Location(world, x + 0.5, y + 0.5, z + 0.5);
    }

    public double distanceSquared(double ox, double oy, double oz) {
        double dx = (x + 0.5) - ox;
        double dy = (y + 0.5) - oy;
        double dz = (z + 0.5) - oz;
        return dx * dx + dy * dy + dz * dz;
    }

    public double distanceSquared(Location loc) {
        if (loc == null) {
            return Double.MAX_VALUE;
        }
        return distanceSquared(loc.getX(), loc.getY(), loc.getZ());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BlockPos)) return false;
        BlockPos blockPos = (BlockPos) o;
        return x == blockPos.x && y == blockPos.y && z == blockPos.z;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y, z);
    }

    @Override
    public String toString() {
        return "BlockPos(" + x + ", " + y + ", " + z + ")";
    }
}
