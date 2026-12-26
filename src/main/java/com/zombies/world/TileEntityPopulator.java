package com.zombies.world;

import com.zombies.model.BlockPos;
import com.zombies.model.map.BlockEntityDef;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.PaintingDef;
import com.zombies.model.map.SignDef;
import com.zombies.nms.NmsBridge;
import org.bukkit.Art;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Banner;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.entity.Painting;

import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Applies the 30 signs, 25 tile entities (skulls, banners, beacons), and 1 painting
 * from DeadEndMapData onto a generated Dead End arena world.
 */
public class TileEntityPopulator {

    private final NmsBridge nms;
    private final Logger logger;

    public TileEntityPopulator(NmsBridge nms, Logger logger) {
        this.nms = nms;
        this.logger = logger != null ? logger : Logger.getLogger(TileEntityPopulator.class.getName());
    }

    public void populate(World world, DeadEndMapData mapData) {
        if (world == null || mapData == null) {
            return;
        }
        applySigns(world, mapData.getSigns());
        applyBlockEntities(world, mapData.getBlockEntities());
        applyPaintings(world, mapData.getPaintings());
    }

    private void applySigns(World world, List<SignDef> signs) {
        for (SignDef signDef : signs) {
            try {
                BlockPos pos = signDef.getPos();
                Block block = world.getBlockAt(pos.getX(), pos.getY(), pos.getZ());
                BlockState state = block.getState();
                if (state instanceof Sign) {
                    Sign sign = (Sign) state;
                    List<String> lines = signDef.getLinesRaw();
                    for (int i = 0; i < Math.min(4, lines.size()); i++) {
                        sign.setLine(i, lines.get(i));
                    }
                    sign.update(true, false);
                }
            } catch (Throwable t) {
                logger.warning("Failed to populate sign at " + signDef.getPos() + ": " + t.getMessage());
            }
        }
    }

    @SuppressWarnings("deprecation")
    private void applyBlockEntities(World world, List<BlockEntityDef> entities) {
        for (BlockEntityDef def : entities) {
            try {
                BlockPos pos = def.getPos();
                Block block = world.getBlockAt(pos.getX(), pos.getY(), pos.getZ());
                String type = def.getEntityType();
                if ("Skull".equalsIgnoreCase(type)) {
                    if (def.getSkullTextureBase64() != null && !def.getSkullTextureBase64().isEmpty()) {
                        UUID ownerId = parseUuidOrRandom(def.getSkullOwnerUuid());
                        nms.applySkullBlockTexture(block, def.getSkullTextureBase64(), ownerId, def.getSkullRotation());
                    }
                } else if ("Banner".equalsIgnoreCase(type)) {
                    BlockState state = block.getState();
                    if (state instanceof Banner) {
                        Banner banner = (Banner) state;
                        DyeColor baseColor = DyeColor.getByDyeData((byte) (def.getBannerBase() & 0x0F));
                        if (baseColor != null) {
                            banner.setBaseColor(baseColor);
                        }
                        for (BlockEntityDef.BannerPatternData pat : def.getBannerPatterns()) {
                            PatternType pType = PatternType.getByIdentifier(pat.getPatternCode());
                            DyeColor pColor = DyeColor.getByDyeData((byte) (pat.getColor() & 0x0F));
                            if (pType != null && pColor != null) {
                                banner.addPattern(new Pattern(pColor, pType));
                            }
                        }
                        banner.update(true, false);
                    }
                }
            } catch (Throwable t) {
                logger.warning("Failed to populate block entity " + def.getEntityType()
                        + " at " + def.getPos() + ": " + t.getMessage());
            }
        }
    }

    private void applyPaintings(World world, List<PaintingDef> paintings) {
        for (PaintingDef def : paintings) {
            try {
                BlockPos pos = def.getPos();
                Location loc = new Location(world, pos.getX(), pos.getY(), pos.getZ());
                Painting painting = world.spawn(loc, Painting.class);
                Art art = Art.getByName(def.getTitle());
                if (art != null) {
                    painting.setArt(art, true);
                }
                painting.setFacingDirection(directionToBlockFace(def.getDirection()), true);
            } catch (Throwable t) {
                logger.warning("Failed to populate painting " + def.getTitle()
                        + " at " + def.getPos() + ": " + t.getMessage());
            }
        }
    }

    private static BlockFace directionToBlockFace(int direction) {
        switch (direction & 3) {
            case 0:
                return BlockFace.SOUTH;
            case 1:
                return BlockFace.WEST;
            case 2:
                return BlockFace.NORTH;
            case 3:
                return BlockFace.EAST;
            default:
                return BlockFace.SOUTH;
        }
    }

    private static UUID parseUuidOrRandom(String raw) {
        if (raw == null || raw.isEmpty()) {
            return UUID.randomUUID();
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return UUID.randomUUID();
        }
    }
}
