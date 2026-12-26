package com.zombies.model.map;

import com.zombies.model.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Tile entity definition (Skull, Banner, or Beacon) extracted from replay packet 0x35.
 */
public final class BlockEntityDef {
    public static final class BannerPatternData {
        private final String patternCode;
        private final int color;

        public BannerPatternData(String patternCode, int color) {
            this.patternCode = Objects.requireNonNull(patternCode, "patternCode");
            this.color = color;
        }

        public String getPatternCode() {
            return patternCode;
        }

        public int getColor() {
            return color;
        }
    }

    private final BlockPos pos;
    private final int action;
    private final String entityType;
    private final int skullType;
    private final int skullRotation;
    private final String skullOwnerUuid;
    private final String skullTextureBase64;
    private final int bannerBase;
    private final List<BannerPatternData> bannerPatterns;
    private final int beaconPrimary;
    private final int beaconSecondary;
    private final int beaconLevels;

    public BlockEntityDef(
            BlockPos pos,
            int action,
            String entityType,
            int skullType,
            int skullRotation,
            String skullOwnerUuid,
            String skullTextureBase64,
            int bannerBase,
            List<BannerPatternData> bannerPatterns,
            int beaconPrimary,
            int beaconSecondary,
            int beaconLevels) {
        this.pos = Objects.requireNonNull(pos, "pos");
        this.action = action;
        this.entityType = Objects.requireNonNull(entityType, "entityType");
        this.skullType = skullType;
        this.skullRotation = skullRotation;
        this.skullOwnerUuid = skullOwnerUuid;
        this.skullTextureBase64 = skullTextureBase64;
        this.bannerBase = bannerBase;
        this.bannerPatterns = bannerPatterns != null
                ? Collections.unmodifiableList(new ArrayList<BannerPatternData>(bannerPatterns))
                : Collections.<BannerPatternData>emptyList();
        this.beaconPrimary = beaconPrimary;
        this.beaconSecondary = beaconSecondary;
        this.beaconLevels = beaconLevels;
    }

    public BlockPos getPos() {
        return pos;
    }

    public int getAction() {
        return action;
    }

    public String getEntityType() {
        return entityType;
    }

    public int getSkullType() {
        return skullType;
    }

    public int getSkullRotation() {
        return skullRotation;
    }

    public String getSkullOwnerUuid() {
        return skullOwnerUuid;
    }

    public String getSkullTextureBase64() {
        return skullTextureBase64;
    }

    public int getBannerBase() {
        return bannerBase;
    }

    public List<BannerPatternData> getBannerPatterns() {
        return bannerPatterns;
    }

    public int getBeaconPrimary() {
        return beaconPrimary;
    }

    public int getBeaconSecondary() {
        return beaconSecondary;
    }

    public int getBeaconLevels() {
        return beaconLevels;
    }
}
