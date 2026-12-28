package com.zombies.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.zombies.model.BlockPos;
import com.zombies.model.map.BlockEntityDef;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.PaintingDef;
import com.zombies.model.map.SignDef;
import com.zombies.nms.NmsBridge;
import org.bukkit.Art;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Banner;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.Painting;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.util.EulerAngle;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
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
        clearStaleStaticEntities(world);
        applySigns(world, mapData.getSigns());
        applyBlockEntities(world, mapData.getBlockEntities());
        applyPaintings(world, mapData.getPaintings());
        applyDecorativeArmorStands(world);
    }

    private void clearStaleStaticEntities(World world) {
        for (Entity entity : world.getEntities()) {
            if (entity instanceof ArmorStand || entity instanceof Painting || entity instanceof Item) {
                entity.remove();
            }
        }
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

    @SuppressWarnings("deprecation")
    private void applyDecorativeArmorStands(World world) {
        InputStream stream = TileEntityPopulator.class.getClassLoader()
                .getResourceAsStream("maps/dead_end_decorations.json");
        if (stream == null) {
            return;
        }
        int spawnedCount = 0;
        try {
            InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8);
            JsonObject root = new JsonParser().parse(reader).getAsJsonObject();
            JsonArray arr = root.getAsJsonArray("decorations");
            if (arr == null) {
                return;
            }
            for (JsonElement elem : arr) {
                JsonObject obj = elem.getAsJsonObject();
                JsonArray pos = obj.getAsJsonArray("pos");
                double x = pos.get(0).getAsDouble();
                double y = pos.get(1).getAsDouble();
                double z = pos.get(2).getAsDouble();
                float yaw = obj.has("yaw") ? obj.get("yaw").getAsFloat() : 0.0f;

                Location loc = new Location(world, x, y, z, yaw, 0.0f);
                Entity spawned = world.spawnEntity(loc, EntityType.ARMOR_STAND);
                if (!(spawned instanceof ArmorStand)) {
                    continue;
                }
                ArmorStand stand = (ArmorStand) spawned;
                stand.setGravity(false);
                stand.setVisible(obj.has("visible") && obj.get("visible").getAsBoolean());
                stand.setSmall(obj.has("small") && obj.get("small").getAsBoolean());
                stand.setArms(obj.has("arms") && obj.get("arms").getAsBoolean());
                stand.setBasePlate(!(obj.has("no_base_plate") && obj.get("no_base_plate").getAsBoolean()));
                // Always marker=true so static decorative props never block button/lever clicks or gun raycasts
                stand.setMarker(true);
                stand.setCanPickupItems(false);

                if (obj.has("poses") && obj.get("poses").isJsonObject()) {
                    JsonObject poses = obj.getAsJsonObject("poses");
                    if (poses.has("head")) stand.setHeadPose(toEuler(poses.getAsJsonArray("head")));
                    if (poses.has("body")) stand.setBodyPose(toEuler(poses.getAsJsonArray("body")));
                    if (poses.has("left_arm")) stand.setLeftArmPose(toEuler(poses.getAsJsonArray("left_arm")));
                    if (poses.has("right_arm")) stand.setRightArmPose(toEuler(poses.getAsJsonArray("right_arm")));
                    if (poses.has("left_leg")) stand.setLeftLegPose(toEuler(poses.getAsJsonArray("left_leg")));
                    if (poses.has("right_leg")) stand.setRightLegPose(toEuler(poses.getAsJsonArray("right_leg")));
                }

                if (obj.has("equipment") && obj.get("equipment").isJsonObject()) {
                    JsonObject eq = obj.getAsJsonObject("equipment");
                    if (eq.has("hand")) stand.setItemInHand(buildDecoItem(eq.getAsJsonObject("hand")));
                    if (eq.has("boots")) stand.setBoots(buildDecoItem(eq.getAsJsonObject("boots")));
                    if (eq.has("leggings")) stand.setLeggings(buildDecoItem(eq.getAsJsonObject("leggings")));
                    if (eq.has("chestplate")) stand.setChestplate(buildDecoItem(eq.getAsJsonObject("chestplate")));
                    if (eq.has("helmet")) stand.setHelmet(buildDecoItem(eq.getAsJsonObject("helmet")));
                }
                spawnedCount++;
            }
            logger.info("Populated " + spawnedCount + " static Dead End decorative ArmorStands.");
        } catch (Throwable t) {
            logger.warning("Failed to populate decorative ArmorStands: " + t.getMessage());
        } finally {
            try {
                stream.close();
            } catch (Throwable ignored) {
            }
        }
    }

    private static EulerAngle toEuler(JsonArray deg) {
        return new EulerAngle(
                Math.toRadians(deg.get(0).getAsDouble()),
                Math.toRadians(deg.get(1).getAsDouble()),
                Math.toRadians(deg.get(2).getAsDouble()));
    }

    @SuppressWarnings("deprecation")
    private ItemStack buildDecoItem(JsonObject itemObj) {
        int id = itemObj.get("id").getAsInt();
        short damage = itemObj.has("damage") ? (short) itemObj.get("damage").getAsInt() : 0;
        if (id == 397 && itemObj.has("skull_texture") && nms != null) {
            String tex = itemObj.get("skull_texture").getAsString();
            ItemStack skull = nms.applySkullTexture(
                    new ItemStack(Material.SKULL_ITEM, 1, (short) 3), tex, UUID.randomUUID());
            if (skull != null) {
                return skull;
            }
        }
        Material mat = Material.getMaterial(id);
        if (mat == null || mat == Material.AIR) {
            return null;
        }
        ItemStack stack = new ItemStack(mat, 1, damage);
        if (itemObj.has("leather_color") && Bukkit.getServer() != null && stack.getItemMeta() instanceof LeatherArmorMeta) {
            LeatherArmorMeta meta = (LeatherArmorMeta) stack.getItemMeta();
            meta.setColor(Color.fromRGB(itemObj.get("leather_color").getAsInt() & 0xFFFFFF));
            stack.setItemMeta(meta);
        }
        return stack;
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
