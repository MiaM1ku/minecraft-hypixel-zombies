package com.zombies.model.map;

import com.zombies.model.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Static or door-side hologram definition from interactables.json.
 */
public final class HologramDef {
    private final Vec3 pos;
    private final String side;
    private final List<String> linesRaw;
    private final List<String> linesPlain;

    public HologramDef(Vec3 pos, String side, List<String> linesRaw, List<String> linesPlain) {
        this.pos = Objects.requireNonNull(pos, "pos");
        this.side = side;
        this.linesRaw = linesRaw != null
                ? Collections.unmodifiableList(new ArrayList<String>(linesRaw))
                : Collections.<String>emptyList();
        this.linesPlain = linesPlain != null
                ? Collections.unmodifiableList(new ArrayList<String>(linesPlain))
                : Collections.<String>emptyList();
    }

    public Vec3 getPos() {
        return pos;
    }

    public String getSide() {
        return side;
    }

    public List<String> getLinesRaw() {
        return linesRaw;
    }

    public List<String> getLinesPlain() {
        return linesPlain;
    }
}
