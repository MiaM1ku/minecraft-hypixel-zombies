package com.zombies.model.map;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Lucky Chest system configuration and all 6 preset Dead End sites.
 */
public final class LuckyChestConfig {
    private final int cost;
    private final int claimTimeoutSeconds;
    private final int usesBeforeRelocate;
    private final List<String> hologramLinesRaw;
    private final String rollingLineTemplate;
    private final String claimLineRaw;
    private final List<LuckyChestSiteDef> locations;

    public LuckyChestConfig(
            int cost,
            int claimTimeoutSeconds,
            int usesBeforeRelocate,
            List<String> hologramLinesRaw,
            String rollingLineTemplate,
            String claimLineRaw,
            List<LuckyChestSiteDef> locations) {
        this.cost = cost;
        this.claimTimeoutSeconds = claimTimeoutSeconds;
        this.usesBeforeRelocate = usesBeforeRelocate;
        this.hologramLinesRaw = Collections.unmodifiableList(new ArrayList<String>(hologramLinesRaw));
        this.rollingLineTemplate = Objects.requireNonNull(rollingLineTemplate, "rollingLineTemplate");
        this.claimLineRaw = Objects.requireNonNull(claimLineRaw, "claimLineRaw");
        this.locations = Collections.unmodifiableList(new ArrayList<LuckyChestSiteDef>(locations));
    }

    public int getCost() {
        return cost;
    }

    public int getClaimTimeoutSeconds() {
        return claimTimeoutSeconds;
    }

    public int getUsesBeforeRelocate() {
        return usesBeforeRelocate;
    }

    public List<String> getHologramLinesRaw() {
        return hologramLinesRaw;
    }

    public String getRollingLineTemplate() {
        return rollingLineTemplate;
    }

    public String getClaimLineRaw() {
        return claimLineRaw;
    }

    public List<LuckyChestSiteDef> getLocations() {
        return locations;
    }
}
