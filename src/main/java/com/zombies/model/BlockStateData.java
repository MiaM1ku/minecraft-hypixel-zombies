package com.zombies.model;

import java.util.Objects;

/**
 * Immutable block position and 1.8.8 numeric block ID + data value.
 */
public final class BlockStateData {
    private final BlockPos pos;
    private final int blockId;
    private final byte data;
    private final boolean topRow;

    public BlockStateData(BlockPos pos, int blockId, byte data, boolean topRow) {
        this.pos = Objects.requireNonNull(pos, "pos");
        this.blockId = blockId;
        this.data = data;
        this.topRow = topRow;
    }

    public BlockStateData(BlockPos pos, int blockId, byte data) {
        this(pos, blockId, data, false);
    }

    public BlockPos getPos() {
        return pos;
    }

    public int getBlockId() {
        return blockId;
    }

    public byte getData() {
        return data;
    }

    public boolean isTopRow() {
        return topRow;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BlockStateData)) return false;
        BlockStateData that = (BlockStateData) o;
        return blockId == that.blockId
                && data == that.data
                && topRow == that.topRow
                && pos.equals(that.pos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(pos, blockId, data, topRow);
    }

    @Override
    public String toString() {
        return "BlockStateData(" + pos + ", " + blockId + ":" + data + ", topRow=" + topRow + ")";
    }
}
