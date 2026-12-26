package com.zombies.model.map;

import com.zombies.model.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Decorative or map-plaque sign text extracted from replay packet 0x33.
 */
public final class SignDef {
    private final BlockPos pos;
    private final List<String> linesRaw;
    private final List<String> linesPlain;

    public SignDef(BlockPos pos, List<String> linesRaw, List<String> linesPlain) {
        this.pos = Objects.requireNonNull(pos, "pos");
        this.linesRaw = Collections.unmodifiableList(new ArrayList<String>(linesRaw));
        this.linesPlain = Collections.unmodifiableList(new ArrayList<String>(linesPlain));
    }

    public BlockPos getPos() {
        return pos;
    }

    public List<String> getLinesRaw() {
        return linesRaw;
    }

    public List<String> getLinesPlain() {
        return linesPlain;
    }
}
