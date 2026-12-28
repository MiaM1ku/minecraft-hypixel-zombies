package com.zombies.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.zombies.model.AreaId;
import com.zombies.model.ArmorSlotGroup;
import com.zombies.model.ArmorTier;
import com.zombies.model.BlockPos;
import com.zombies.model.BlockStateData;
import com.zombies.model.PerkId;
import com.zombies.model.SpawnPoint;
import com.zombies.model.Vec3;
import com.zombies.model.WeaponId;
import com.zombies.model.map.ArmorShopDef;
import com.zombies.model.map.BlockEntityDef;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.DoorDef;
import com.zombies.model.map.HologramDef;
import com.zombies.model.map.LuckyChestConfig;
import com.zombies.model.map.LuckyChestSiteDef;
import com.zombies.model.map.PaintingDef;
import com.zombies.model.map.PerkMachineDef;
import com.zombies.model.map.PowerSwitchDef;
import com.zombies.model.map.SignDef;
import com.zombies.model.map.TeamMachineDef;
import com.zombies.model.map.TeamMachineItemDef;
import com.zombies.model.map.UltimateMachineDef;
import com.zombies.model.map.WallBuyDef;
import com.zombies.model.map.WindowDef;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Gson 2.2.4 compatible loader for maps/dead_end_interactables.json.
 */
public final class MapDataLoader {

    public static final String DEFAULT_RESOURCE = "maps/dead_end_interactables.json";
    private static final int DEFAULT_LUCKY_CHEST_USES_BEFORE_RELOCATE = 5;

    private MapDataLoader() {
    }

    public static DeadEndMapData loadFromResource() throws IOException {
        return loadFromResource(DEFAULT_RESOURCE);
    }

    public static DeadEndMapData loadFromResource(String resourcePath) throws IOException {
        InputStream stream = MapDataLoader.class.getClassLoader().getResourceAsStream(resourcePath);
        if (stream == null) {
            throw new IOException("Map data resource not found on classpath: " + resourcePath);
        }
        try {
            return load(stream);
        } finally {
            stream.close();
        }
    }

    public static DeadEndMapData load(InputStream inputStream) throws IOException {
        if (inputStream == null) {
            throw new IOException("Input stream cannot be null");
        }
        InputStreamReader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8);
        try {
            JsonElement parsed = new JsonParser().parse(reader);
            if (parsed == null || !parsed.isJsonObject()) {
                throw new IOException("Expected JSON object at root of interactables.json");
            }
            return parseRoot(parsed.getAsJsonObject());
        } catch (RuntimeException e) {
            throw new IOException("Failed to parse interactables.json: " + e.getMessage(), e);
        } finally {
            reader.close();
        }
    }

    private static DeadEndMapData parseRoot(JsonObject root) {
        String mapName = getString(root, "map", "Dead End");
        String mode = getString(root, "mode", "ZOMBIES_DEAD_END");

        JsonObject spawnObj = root.getAsJsonObject("player_spawn");
        SpawnPoint playerSpawn = new SpawnPoint(
                spawnObj.get("x").getAsDouble(),
                spawnObj.get("y").getAsDouble(),
                spawnObj.get("z").getAsDouble(),
                spawnObj.get("yaw").getAsFloat(),
                spawnObj.get("pitch").getAsFloat(),
                requireArea(spawnObj.get("area").getAsString()));

        JsonObject dummyObj = root.getAsJsonObject("pregame_practice_dummy");
        Vec3 practiceDummyPos = parseVec3(dummyObj.getAsJsonArray("pos"));
        List<String> practiceDummyLines = parseStringList(dummyObj.getAsJsonArray("hologram_lines_raw"));

        JsonObject boundsObj = root.getAsJsonObject("map_bounds");
        BlockPos boundsMin = parseBlockPos(boundsObj.getAsJsonArray("min"));
        BlockPos boundsMax = parseBlockPos(boundsObj.getAsJsonArray("max"));

        List<DoorDef> doors = parseDoors(root.getAsJsonArray("doors"));
        List<WindowDef> windows = parseWindows(root.getAsJsonArray("windows"));
        List<WallBuyDef> wallBuys = parseWallBuys(root.getAsJsonArray("weapon_wall_buys"));
        List<ArmorShopDef> armorShops = parseArmorShops(root.getAsJsonArray("armor_shops"));
        List<PerkMachineDef> perkMachines = parsePerkMachines(root.getAsJsonArray("perk_machines"));

        JsonObject machinesObj = root.getAsJsonObject("machines");
        PowerSwitchDef powerSwitch = parsePowerSwitch(machinesObj.getAsJsonObject("power_switch"));
        UltimateMachineDef ultimateMachine = parseUltimateMachine(machinesObj.getAsJsonObject("ultimate_machine"));
        TeamMachineDef teamMachine = parseTeamMachine(machinesObj.getAsJsonObject("team_machine"));

        LuckyChestConfig luckyChestConfig = parseLuckyChests(root.getAsJsonObject("lucky_chests"));
        List<SignDef> signs = parseSigns(root.getAsJsonArray("signs"));
        List<BlockEntityDef> blockEntities = parseBlockEntities(root.getAsJsonArray("block_entities"));
        List<PaintingDef> paintings = parsePaintings(root.getAsJsonArray("paintings"));

        return new DeadEndMapData(
                mapName,
                mode,
                playerSpawn,
                practiceDummyPos,
                practiceDummyLines,
                boundsMin,
                boundsMax,
                doors,
                windows,
                wallBuys,
                armorShops,
                perkMachines,
                powerSwitch,
                ultimateMachine,
                teamMachine,
                luckyChestConfig,
                signs,
                blockEntities,
                paintings);
    }

    private static List<DoorDef> parseDoors(JsonArray array) {
        List<DoorDef> result = new ArrayList<DoorDef>();
        if (array == null) return result;
        for (JsonElement elem : array) {
            JsonObject obj = elem.getAsJsonObject();
            List<AreaId> unlocks = new ArrayList<AreaId>();
            for (JsonElement areaElem : obj.getAsJsonArray("unlocks_areas")) {
                unlocks.add(requireArea(areaElem.getAsString()));
            }
            List<HologramDef> holograms = new ArrayList<HologramDef>();
            for (JsonElement holoElem : obj.getAsJsonArray("holograms")) {
                JsonObject hObj = holoElem.getAsJsonObject();
                holograms.add(new HologramDef(
                        parseVec3(hObj.getAsJsonArray("pos")),
                        getString(hObj, "side", null),
                        parseStringList(hObj.getAsJsonArray("lines_raw")),
                        parseStringList(hObj.getAsJsonArray("lines_plain"))));
            }
            List<BlockStateData> blocks = parseBlocks(obj.getAsJsonArray("blocks"));
            result.add(new DoorDef(
                    obj.get("id").getAsString(),
                    requireArea(obj.get("from_area").getAsString()),
                    requireArea(obj.get("to_area").getAsString()),
                    unlocks,
                    getBoolean(obj, "bidirectional", false),
                    obj.get("cost").getAsInt(),
                    parseBlockPos(obj.getAsJsonArray("box_min")),
                    parseBlockPos(obj.getAsJsonArray("box_max")),
                    holograms,
                    blocks));
        }
        return result;
    }

    private static List<WindowDef> parseWindows(JsonArray array) {
        List<WindowDef> result = new ArrayList<WindowDef>();
        if (array == null) return result;
        for (JsonElement elem : array) {
            JsonObject obj = elem.getAsJsonObject();
            JsonArray normalArr = obj.getAsJsonArray("outward_normal");
            int[] normal = new int[]{
                    normalArr.get(0).getAsInt(),
                    normalArr.get(1).getAsInt(),
                    normalArr.get(2).getAsInt()
            };
            result.add(new WindowDef(
                    obj.get("id").getAsString(),
                    requireArea(obj.get("area").getAsString()),
                    obj.get("plank_count").getAsInt(),
                    parseBlockPos(obj.getAsJsonArray("box_min")),
                    parseBlockPos(obj.getAsJsonArray("box_max")),
                    parseVec3(obj.getAsJsonArray("inside_target")),
                    parseVec3(obj.getAsJsonArray("outside_spawn")),
                    normal,
                    parseBlocks(obj.getAsJsonArray("blocks"))));
        }
        return result;
    }

    private static List<WallBuyDef> parseWallBuys(JsonArray array) {
        List<WallBuyDef> result = new ArrayList<WallBuyDef>();
        if (array == null) return result;
        for (JsonElement elem : array) {
            JsonObject obj = elem.getAsJsonObject();
            String weaponName = obj.get("weapon").getAsString();
            WeaponId weaponId = WeaponId.fromName(weaponName);
            if (weaponId == null) {
                throw new IllegalArgumentException("Unknown weapon name in wall-buy: " + weaponName);
            }
            List<String> ammoLines = obj.has("ammo_lines_raw")
                    ? parseStringList(obj.getAsJsonArray("ammo_lines_raw"))
                    : Collections.<String>emptyList();
            result.add(new WallBuyDef(
                    obj.get("id").getAsString(),
                    weaponId,
                    weaponName,
                    requireArea(obj.get("area").getAsString()),
                    obj.get("cost").getAsInt(),
                    obj.get("ammo_refill_cost").getAsInt(),
                    parseVec3(obj.getAsJsonArray("hologram_pos")),
                    parseStringList(obj.getAsJsonArray("lines_raw")),
                    ammoLines,
                    obj.get("item_id").getAsInt()));
        }
        return result;
    }

    private static List<ArmorShopDef> parseArmorShops(JsonArray array) {
        List<ArmorShopDef> result = new ArrayList<ArmorShopDef>();
        if (array == null) return result;
        for (JsonElement elem : array) {
            JsonObject obj = elem.getAsJsonObject();
            String id = obj.get("id").getAsString();
            String name = obj.get("name").getAsString();
            ArmorTier tier = resolveArmorTier(id, name);
            ArmorSlotGroup slotGroup = resolveArmorSlotGroup(id, name);
            List<Integer> itemIds = new ArrayList<Integer>();
            for (JsonElement itemElem : obj.getAsJsonArray("items")) {
                itemIds.add(itemElem.getAsInt());
            }
            result.add(new ArmorShopDef(
                    id,
                    name,
                    requireArea(obj.get("area").getAsString()),
                    tier,
                    slotGroup,
                    obj.get("cost").getAsInt(),
                    parseVec3(obj.getAsJsonArray("hologram_pos")),
                    parseVec3(obj.getAsJsonArray("display_stand_pos")),
                    obj.get("display_stand_yaw").getAsFloat(),
                    parseStringList(obj.getAsJsonArray("lines_raw")),
                    itemIds));
        }
        return result;
    }

    private static List<PerkMachineDef> parsePerkMachines(JsonArray array) {
        List<PerkMachineDef> result = new ArrayList<PerkMachineDef>();
        if (array == null) return result;
        for (JsonElement elem : array) {
            JsonObject obj = elem.getAsJsonObject();
            String id = obj.get("id").getAsString();
            String name = obj.get("name").getAsString();
            PerkId perkId = PerkId.fromIdOrName(id);
            if (perkId == null) {
                perkId = PerkId.fromIdOrName(name);
            }
            if (perkId == null) {
                throw new IllegalArgumentException("Unknown perk in perk_machines: " + id + " / " + name);
            }
            BlockPos buttonPos = obj.has("button_pos") && !obj.get("button_pos").isJsonNull()
                    ? parseBlockPos(obj.getAsJsonArray("button_pos"))
                    : null;
            result.add(new PerkMachineDef(
                    id,
                    perkId,
                    name,
                    requireArea(obj.get("area").getAsString()),
                    obj.get("cost").getAsInt(),
                    getBoolean(obj, "requires_power", true),
                    parseVec3(obj.getAsJsonArray("hologram_pos")),
                    buttonPos,
                    obj.get("item_id").getAsInt(),
                    parseStringList(obj.getAsJsonArray("lines_raw")),
                    getString(obj, "unpowered_line_raw", "\u00a77\u00a7oRequires Power!")));
        }
        return result;
    }

    private static PowerSwitchDef parsePowerSwitch(JsonObject obj) {
        int[] offState = parseBlockStatePair(getString(obj, "lever_off_state", "69:2"));
        int[] onState = parseBlockStatePair(getString(obj, "lever_on_state", "69:10"));
        return new PowerSwitchDef(
                obj.get("name").getAsString(),
                requireArea(obj.get("area").getAsString()),
                obj.get("cost").getAsInt(),
                parseVec3(obj.getAsJsonArray("hologram_pos")),
                parseBlockPos(obj.getAsJsonArray("lever_pos")),
                offState[0],
                (byte) offState[1],
                onState[0],
                (byte) onState[1],
                parseStringList(obj.getAsJsonArray("lines_raw")),
                getString(obj, "active_line_raw", "\u00a7aACTIVE"));
    }

    private static UltimateMachineDef parseUltimateMachine(JsonObject obj) {
        BlockPos buttonPos = obj.has("button_pos") && !obj.get("button_pos").isJsonNull()
                ? parseBlockPos(obj.getAsJsonArray("button_pos"))
                : null;
        return new UltimateMachineDef(
                obj.get("name").getAsString(),
                requireArea(obj.get("area").getAsString()),
                obj.get("cost").getAsInt(),
                getBoolean(obj, "requires_power", true),
                parseVec3(obj.getAsJsonArray("hologram_pos")),
                buttonPos,
                parseStringList(obj.getAsJsonArray("lines_raw")));
    }

    private static TeamMachineDef parseTeamMachine(JsonObject obj) {
        List<TeamMachineItemDef> items = new ArrayList<TeamMachineItemDef>();
        for (JsonElement elem : obj.getAsJsonArray("items")) {
            JsonObject itemObj = elem.getAsJsonObject();
            items.add(new TeamMachineItemDef(
                    itemObj.get("slot").getAsInt(),
                    itemObj.get("id").getAsInt(),
                    itemObj.get("name").getAsString(),
                    itemObj.has("cost") ? itemObj.get("cost").getAsInt() : 0));
        }
        BlockPos buttonPos = obj.has("button_pos") && !obj.get("button_pos").isJsonNull()
                ? parseBlockPos(obj.getAsJsonArray("button_pos"))
                : null;
        return new TeamMachineDef(
                obj.get("name").getAsString(),
                requireArea(obj.get("area").getAsString()),
                getBoolean(obj, "requires_power", true),
                parseVec3(obj.getAsJsonArray("hologram_pos")),
                buttonPos,
                parseStringList(obj.getAsJsonArray("lines_raw")),
                getString(obj, "gui_title", "Team Machine"),
                obj.has("gui_slots") ? obj.get("gui_slots").getAsInt() : 27,
                items);
    }

    private static LuckyChestConfig parseLuckyChests(JsonObject obj) {
        List<LuckyChestSiteDef> sites = new ArrayList<LuckyChestSiteDef>();
        for (JsonElement elem : obj.getAsJsonArray("locations")) {
            JsonObject locObj = elem.getAsJsonObject();
            List<BlockPos> chestBlocks = new ArrayList<BlockPos>();
            for (JsonElement bElem : locObj.getAsJsonArray("chest_blocks")) {
                chestBlocks.add(parseBlockPos(bElem.getAsJsonArray()));
            }
            sites.add(new LuckyChestSiteDef(
                    locObj.get("id").getAsString(),
                    requireArea(locObj.get("area").getAsString()),
                    chestBlocks,
                    locObj.get("chest_data").getAsByte(),
                    parseVec3(locObj.getAsJsonArray("hologram_pos")),
                    parseBlockPos(locObj.getAsJsonArray("beacon_pos")),
                    parseBlockPos(locObj.getAsJsonArray("stained_glass_pos")),
                    locObj.get("stained_glass_data").getAsByte()));
        }
        int usesBeforeRelocate = obj.has("uses_before_relocate")
                ? obj.get("uses_before_relocate").getAsInt()
                : DEFAULT_LUCKY_CHEST_USES_BEFORE_RELOCATE;
        return new LuckyChestConfig(
                obj.get("cost").getAsInt(),
                obj.get("claim_timeout_seconds").getAsInt(),
                usesBeforeRelocate,
                parseStringList(obj.getAsJsonArray("hologram_lines_raw")),
                getString(obj, "rolling_line_template", "\u00a7e\u00a7l<Player> is rolling..."),
                getString(obj, "claim_line_raw", "\u00a7eRIGHT-CLICK TO CLAIM"),
                sites);
    }

    private static List<SignDef> parseSigns(JsonArray array) {
        List<SignDef> result = new ArrayList<SignDef>();
        if (array == null) return result;
        for (JsonElement elem : array) {
            JsonObject obj = elem.getAsJsonObject();
            result.add(new SignDef(
                    parseBlockPos(obj.getAsJsonArray("pos")),
                    parseStringList(obj.getAsJsonArray("lines_raw")),
                    parseStringList(obj.getAsJsonArray("lines_plain"))));
        }
        return result;
    }

    private static List<BlockEntityDef> parseBlockEntities(JsonArray array) {
        List<BlockEntityDef> result = new ArrayList<BlockEntityDef>();
        if (array == null) return result;
        for (JsonElement elem : array) {
            JsonObject obj = elem.getAsJsonObject();
            BlockPos pos = parseBlockPos(obj.getAsJsonArray("pos"));
            int action = obj.get("action").getAsInt();
            JsonObject nbt = obj.getAsJsonObject("nbt");
            String entityType = getString(nbt, "id", "Unknown");

            int skullType = getInt(nbt, "SkullType", 0);
            int skullRot = getInt(nbt, "Rot", 0);
            String skullOwnerUuid = null;
            String skullTexture = null;
            if (nbt.has("Owner") && nbt.get("Owner").isJsonObject()) {
                JsonObject owner = nbt.getAsJsonObject("Owner");
                skullOwnerUuid = getString(owner, "Id", null);
                if (owner.has("Properties") && owner.get("Properties").isJsonObject()) {
                    JsonObject props = owner.getAsJsonObject("Properties");
                    if (props.has("textures") && props.get("textures").isJsonArray()) {
                        JsonArray textures = props.getAsJsonArray("textures");
                        if (textures.size() > 0 && textures.get(0).isJsonObject()) {
                            skullTexture = getString(textures.get(0).getAsJsonObject(), "Value", null);
                        }
                    }
                }
            }

            int bannerBase = getInt(nbt, "Base", 0);
            List<BlockEntityDef.BannerPatternData> bannerPatterns = new ArrayList<BlockEntityDef.BannerPatternData>();
            if (nbt.has("Patterns") && nbt.get("Patterns").isJsonArray()) {
                for (JsonElement patElem : nbt.getAsJsonArray("Patterns")) {
                    JsonObject patObj = patElem.getAsJsonObject();
                    bannerPatterns.add(new BlockEntityDef.BannerPatternData(
                            getString(patObj, "Pattern", ""),
                            getInt(patObj, "Color", 0)));
                }
            }

            int beaconPrimary = getInt(nbt, "Primary", 0);
            int beaconSecondary = getInt(nbt, "Secondary", 0);
            int beaconLevels = getInt(nbt, "Levels", 0);

            result.add(new BlockEntityDef(
                    pos,
                    action,
                    entityType,
                    skullType,
                    skullRot,
                    skullOwnerUuid,
                    skullTexture,
                    bannerBase,
                    bannerPatterns,
                    beaconPrimary,
                    beaconSecondary,
                    beaconLevels));
        }
        return result;
    }

    private static List<PaintingDef> parsePaintings(JsonArray array) {
        List<PaintingDef> result = new ArrayList<PaintingDef>();
        if (array == null) return result;
        for (JsonElement elem : array) {
            JsonObject obj = elem.getAsJsonObject();
            result.add(new PaintingDef(
                    parseBlockPos(obj.getAsJsonArray("pos")),
                    obj.get("title").getAsString(),
                    obj.get("direction").getAsInt()));
        }
        return result;
    }

    private static List<BlockStateData> parseBlocks(JsonArray array) {
        List<BlockStateData> result = new ArrayList<BlockStateData>();
        if (array == null) return result;
        for (JsonElement elem : array) {
            JsonObject obj = elem.getAsJsonObject();
            result.add(new BlockStateData(
                    parseBlockPos(obj.getAsJsonArray("pos")),
                    obj.get("block_id").getAsInt(),
                    obj.get("data").getAsByte(),
                    getBoolean(obj, "is_top_row", false)));
        }
        return result;
    }

    private static ArmorTier resolveArmorTier(String id, String name) {
        String lower = (id + " " + name).toLowerCase();
        if (lower.contains("iron")) return ArmorTier.IRON;
        if (lower.contains("gold")) return ArmorTier.GOLD;
        if (lower.contains("leather")) return ArmorTier.LEATHER;
        return ArmorTier.NONE;
    }

    private static ArmorSlotGroup resolveArmorSlotGroup(String id, String name) {
        String lower = (id + " " + name).toLowerCase();
        if (lower.contains("lower") || lower.contains("leggings") || lower.contains("boots")) {
            return ArmorSlotGroup.LOWER;
        }
        return ArmorSlotGroup.UPPER;
    }

    private static int[] parseBlockStatePair(String spec) {
        String[] parts = spec.split(":");
        int blockId = Integer.parseInt(parts[0].trim());
        int data = parts.length > 1 ? Integer.parseInt(parts[1].trim()) : 0;
        return new int[]{blockId, data};
    }

    private static AreaId requireArea(String name) {
        AreaId area = AreaId.fromName(name);
        if (area == null) {
            throw new IllegalArgumentException("Unknown Dead End area name: " + name);
        }
        return area;
    }

    private static BlockPos parseBlockPos(JsonArray arr) {
        return new BlockPos(arr.get(0).getAsInt(), arr.get(1).getAsInt(), arr.get(2).getAsInt());
    }

    private static Vec3 parseVec3(JsonArray arr) {
        return new Vec3(arr.get(0).getAsDouble(), arr.get(1).getAsDouble(), arr.get(2).getAsDouble());
    }

    private static List<String> parseStringList(JsonArray arr) {
        if (arr == null) {
            return Collections.emptyList();
        }
        List<String> list = new ArrayList<String>(arr.size());
        for (JsonElement elem : arr) {
            list.add(elem.isJsonNull() ? "" : elem.getAsString());
        }
        return list;
    }

    private static String getString(JsonObject obj, String key, String defaultVal) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return defaultVal;
        }
        return obj.get(key).getAsString();
    }

    private static int getInt(JsonObject obj, String key, int defaultVal) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return defaultVal;
        }
        return obj.get(key).getAsInt();
    }

    private static boolean getBoolean(JsonObject obj, String key, boolean defaultVal) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return defaultVal;
        }
        return obj.get(key).getAsBoolean();
    }
}
