package com.zombies.model.map;

import com.zombies.model.BlockPos;

import java.util.Objects;

/**
 * Painting definition extracted from replay packet 0x10.
 */
public final class PaintingDef {
    private final BlockPos pos;
    private final String title;
    private final int direction;

    public PaintingDef(BlockPos pos, String title, int direction) {
        this.pos = Objects.requireNonNull(pos, "pos");
        this.title = Objects.requireNonNull(title, "title");
        this.direction = direction;
    }

    public BlockPos getPos() {
        return pos;
    }

    public String getTitle() {
        return title;
    }

    public int getDirection() {
        return direction;
    }
}
