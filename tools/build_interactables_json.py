"""Build clean, structured docs/replay/interactables.json from extracted replay data."""

from __future__ import annotations

import collections
import gzip
import json
import struct
from typing import Any, Dict, List, Tuple

RAW_ENT = "/home/hqt/projects/minecraft-hypixel-zombies/docs/replay/_raw/entities_and_gameplay.json"
RAW_MAP = "/home/hqt/projects/minecraft-hypixel-zombies/docs/replay/_raw/map_analysis.json"
ZMAP = "/home/hqt/projects/minecraft-hypixel-zombies/docs/replay/dead_end_world.zmap.gz"
OUT_JSON = "/home/hqt/projects/minecraft-hypixel-zombies/docs/replay/interactables.json"


def load_zmap_lookup() -> Dict[Tuple[int, int], Dict[int, Tuple[int, ...]]]:
    with gzip.open(ZMAP, "rb") as gz:
        assert gz.read(4) == b"ZMAP"
        _ver, nchunks = struct.unpack(">Hi", gz.read(6))
        chunks = {}
        for _ in range(nchunks):
            cx, cz, mask = struct.unpack(">iiH", gz.read(10))
            _biomes = gz.read(256)
            secs = {}
            for s in range(16):
                if (mask >> s) & 1:
                    secs[s] = struct.unpack(">4096H", gz.read(8192))
            chunks[(cx, cz)] = secs
    return chunks


def get_block(chunks: Dict[Tuple[int, int], Dict[int, Tuple[int, ...]]], x: int, y: int, z: int) -> int:
    ch = chunks.get((x >> 4, z >> 4))
    if not ch or (y >> 4) not in ch:
        return 0
    return ch[y >> 4][((y & 15) << 8) | ((z & 15) << 4) | (x & 15)]


# Ground-truth window -> area mapping proven by first-break timestamps vs door-open timestamps across Matches 1, 2, 3.
WINDOW_AREA_BY_ID = {
    "W01": "Roof Top", "W02": "Roof Top", "W03": "Roof Top", "W04": "Roof Top",
    "W05": "Apartments", "W07": "Apartments", "W12": "Apartments", "W17": "Apartments",
    "W06": "Power Station", "W10": "Power Station", "W13": "Power Station",
    "W08": "Hotel", "W09": "Hotel", "W11": "Hotel", "W19": "Hotel", "W20": "Hotel", "W21": "Hotel",
    "W14": "Garden", "W23": "Garden", "W25": "Garden",
    "W15": "Alley", "W16": "Alley", "W26": "Alley", "W27": "Alley",
    "W18": "Gallery", "W22": "Gallery", "W24": "Gallery",
    "W28": "Office", "W29": "Office", "W30": "Office",
}


def main() -> None:
    ent = json.load(open(RAW_ENT))
    mp = json.load(open(RAW_MAP))
    chunks = load_zmap_lookup()

    # 1. Doors (8 unique physical doors, 10 holograms due to 2 bidirectional doors)
    door_defs = [
        {
            "id": "door_alley_office",
            "from_area": "Alley",
            "to_area": "Office",
            "unlocks_areas": ["Office"],
            "cost": 500,
            "box_min": [26, 68, 42],
            "box_max": [26, 71, 44],
            "holograms": [
                {"pos": [24.5, 70.0, 43.5], "lines_raw": ["§aOffice", "§6500 Gold"], "lines_plain": ["Office", "500 Gold"]}
            ],
        },
        {
            "id": "door_alley_hotel",
            "from_area": "Alley",
            "to_area": "Hotel",
            "unlocks_areas": ["Hotel"],
            "cost": 750,
            "box_min": [11, 68, 20],
            "box_max": [11, 71, 22],
            "holograms": [
                {"pos": [13.5, 70.0, 21.5], "lines_raw": ["§aHotel", "§6750 Gold"], "lines_plain": ["Hotel", "750 Gold"]}
            ],
        },
        {
            "id": "door_office_gallery",
            "from_area": "Office",
            "to_area": "Gallery",
            "unlocks_areas": ["Gallery"],
            "cost": 750,
            "box_min": [35, 75, 57],
            "box_max": [37, 78, 57],
            "holograms": [
                {"pos": [36.5, 77.0, 55.5], "lines_raw": ["§aGallery", "§6750 Gold"], "lines_plain": ["Gallery", "750 Gold"]}
            ],
        },
        {
            "id": "door_gallery_power",
            "from_area": "Gallery",
            "to_area": "Power Station",
            "unlocks_areas": ["Gallery", "Power Station"],
            "bidirectional": True,
            "cost": 1000,
            "box_min": [14, 75, 53],
            "box_max": [14, 79, 55],
            "holograms": [
                {"pos": [16.5, 77.0, 54.5], "side": "Gallery", "lines_raw": ["§aPower Station", "§61,000 Gold"], "lines_plain": ["Power Station", "1,000 Gold"]},
                {"pos": [12.5, 79.0, 54.5], "side": "Power Station", "lines_raw": ["§aGallery", "§61,000 Gold"], "lines_plain": ["Gallery", "1,000 Gold"]},
            ],
        },
        {
            "id": "door_hotel_apartments",
            "from_area": "Hotel",
            "to_area": "Apartments",
            "unlocks_areas": ["Apartments"],
            "cost": 750,
            "box_min": [6, 75, 3],
            "box_max": [8, 78, 3],
            "holograms": [
                {"pos": [7.5, 77.0, 1.5], "lines_raw": ["§aApartments", "§6750 Gold"], "lines_plain": ["Apartments", "750 Gold"]}
            ],
        },
        {
            "id": "door_apartments_power",
            "from_area": "Apartments",
            "to_area": "Power Station",
            "unlocks_areas": ["Apartments", "Power Station"],
            "bidirectional": True,
            "cost": 1000,
            "box_min": [-9, 76, 30],
            "box_max": [-7, 79, 30],
            "holograms": [
                {"pos": [-7.5, 78.0, 28.5], "side": "Apartments", "lines_raw": ["§aPower Station", "§61,000 Gold"], "lines_plain": ["Power Station", "1,000 Gold"]},
                {"pos": [-7.5, 79.0, 32.5], "side": "Power Station", "lines_raw": ["§aApartments", "§61,000 Gold"], "lines_plain": ["Apartments", "1,000 Gold"]},
            ],
        },
        {
            "id": "door_hotel_garden",
            "from_area": "Hotel",
            "to_area": "Garden",
            "unlocks_areas": ["Garden"],
            "cost": 750,
            "box_min": [16, 68, -8],
            "box_max": [18, 71, -8],
            "holograms": [
                {"pos": [17.5, 70.0, -5.5], "lines_raw": ["§aGarden", "§6750 Gold"], "lines_plain": ["Garden", "750 Gold"]}
            ],
        },
        {
            "id": "door_power_rooftop",
            "from_area": "Power Station",
            "to_area": "Roof Top",
            "unlocks_areas": ["Roof Top"],
            "cost": 1250,
            "box_min": [-14, 82, 53],
            "box_max": [-14, 85, 55],
            "holograms": [
                {"pos": [-11.5, 84.0, 54.5], "lines_raw": ["§aRoof Top", "§61,250 Gold"], "lines_plain": ["Roof Top", "1,250 Gold"]}
            ],
        },
    ]

    for d in door_defs:
        x0, y0, z0 = d["box_min"]
        x1, y1, z1 = d["box_max"]
        blocks = []
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    st = get_block(chunks, x, y, z)
                    blocks.append({"pos": [x, y, z], "block_id": st >> 4, "data": st & 15})
        d["blocks"] = blocks

    # 2. Windows (30 clusters + matched inside Villager targets)
    win_blocks = [
        tb for tb in mp["toggling_blocks"]
        if 126 in {s >> 4 for s in tb["states_seen"]} or 166 in {s >> 4 for s in tb["states_seen"]}
    ]
    pts = [tuple(b["pos"]) for b in win_blocks]
    visited = set()
    clusters = []
    for p in pts:
        if p in visited:
            continue
        comp = []
        stack = [p]
        visited.add(p)
        while stack:
            cur = stack.pop()
            comp.append(cur)
            for q in pts:
                if q not in visited and abs(cur[0] - q[0]) <= 2 and abs(cur[1] - q[1]) <= 3 and abs(cur[2] - q[2]) <= 2:
                    visited.add(q)
                    stack.append(q)
        clusters.append(sorted(comp))

    # Collect the 30 invisible baby villager anchors from Match 1 R00
    r0_spawns = ent["mobs_summary"]["match1_normal_r29"]["rounds"]["0"]["spawn_points"]
    villager_anchors = [sp["pos"] for sp in r0_spawns if sp["pos"] != [20, 68, 26]]  # exclude practice dummy

    windows = []
    for idx, cl in enumerate(sorted(clusters)):
        xs = [p[0] for p in cl]; ys = [p[1] for p in cl]; zs = [p[2] for p in cl]
        cx = (min(xs) + max(xs)) / 2.0
        cy = (min(ys) + max(ys)) / 2.0
        cz = (min(zs) + max(zs)) / 2.0
        wid = f"W{idx + 1:02d}"
        top_y = max(ys)
        bot_y = min(ys)
        # Find nearest villager anchor (inside the arena, just behind window)
        best_v = min(villager_anchors, key=lambda v: (v[0] - cx) ** 2 + (v[1] - cy) ** 2 + (v[2] - cz) ** 2)
        dist = ((best_v[0] - cx) ** 2 + (best_v[1] - cy) ** 2 + (best_v[2] - cz) ** 2) ** 0.5
        if wid == "W06":
            # Power Station north wall window (-11..9, 84..85, 59): inside is south (-Z), outside is north (+Z)
            inside_pt = [-10.0, 82.0, 57.5]
            out_dir = [0, 0, 1]
        else:
            inside_pt = [best_v[0] + 0.5, best_v[1], best_v[2] + 0.5] if dist < 6.0 else None
            # Outward vector points perpendicular to the window wall, away from inside_pt
            is_x_wall = (min(xs) == max(xs))  # wall runs along Z, normal is +/-X
            if is_x_wall:
                out_dir = [1 if cx >= best_v[0] else -1, 0, 0]
            else:
                out_dir = [0, 0, 1 if cz >= best_v[2] else -1]
        spawn_outside = [round(cx + out_dir[0] * 2.0, 1), bot_y - 1, round(cz + out_dir[2] * 2.0, 1)]
        windows.append({
            "id": wid,
            "area": WINDOW_AREA_BY_ID[wid],
            "plank_count": len(cl),
            "box_min": [min(xs), bot_y, min(zs)],
            "box_max": [max(xs), top_y, max(zs)],
            "inside_target": inside_pt,
            "outside_spawn": spawn_outside,
            "outward_normal": out_dir,
            "blocks": [
                {"pos": list(p), "block_id": 126, "data": 0, "is_top_row": (p[1] == top_y)}
                for p in cl
            ],
        })

    # 3. Weapon Wall-Buys
    weapons = [
        {
            "id": "wall_shotgun",
            "weapon": "Shotgun",
            "area": "Office",
            "cost": 500,
            "ammo_refill_cost": 400,
            "hologram_pos": [56.5, 74.0, 41.5],
            "lines_raw": ["§aShotgun", "§6500 Gold"],
            "item_id": 292,
        },
        {
            "id": "wall_rifle",
            "weapon": "Rifle",
            "area": "Hotel",
            "cost": 500,
            "ammo_refill_cost": 400,
            "hologram_pos": [-10.5, 66.0, 30.5],
            "lines_raw": ["§aRifle", "§6500 Gold"],
            "ammo_lines_raw": ["§aRifle Ammo", "§6400 Gold"],
            "item_id": 291,
        },
        {
            "id": "wall_sniper",
            "weapon": "Sniper",
            "area": "Apartments",
            "cost": 700,
            "ammo_refill_cost": 400,
            "hologram_pos": [1.5, 74.0, 24.5],
            "lines_raw": ["§aSniper", "§6700 Gold"],
            "ammo_lines_raw": ["§aSniper Ammo", "§6400 Gold"],
            "item_id": 269,
        },
        {
            "id": "wall_rocket_launcher",
            "weapon": "Rocket Launcher",
            "area": "Power Station",
            "cost": 900,
            "ammo_refill_cost": 450,
            "hologram_pos": [3.5, 81.0, 58.5],
            "lines_raw": ["§aRocket Launcher", "§6900 Gold"],
            "item_id": 284,
            "note": "Ammo refill cost 450g is wiki-derived; Rocket Launcher was not purchased in the replay.",
        },
    ]

    # 4. Armor Shops (all 5 confirmed with display ArmorStand coordinates)
    armor_shops = [
        {
            "id": "armor_leather_lower",
            "name": "Leather Leggings & Boots",
            "area": "Office",
            "cost": 75,
            "hologram_pos": [45.5, 74.0, 46.5],
            "display_stand_pos": [45.5, 76.5, 46.5],
            "display_stand_yaw": -64,
            "lines_raw": ["§aLeather Leggings & Boots", "§675 Gold"],
            "items": [300, 301],
        },
        {
            "id": "armor_leather_upper",
            "name": "Leather Helmet & Chestplate",
            "area": "Hotel",
            "cost": 50,
            "hologram_pos": [-2.5, 74.0, -1.5],
            "display_stand_pos": [-2.5, 76.5, -1.5],
            "display_stand_yaw": -64,
            "lines_raw": ["§aLeather Helmet & Chestplate", "§650 Gold"],
            "items": [298, 299],
        },
        {
            "id": "armor_gold_upper",
            "name": "Gold Helmet & Chestplate",
            "area": "Gallery",
            "cost": 500,
            "hologram_pos": [36.5, 74.0, 73.5],
            "display_stand_pos": [36.5, 76.5, 73.5],
            "display_stand_yaw": -128,
            "lines_raw": ["§aGold Helmet & Chestplate", "§6500 Gold"],
            "items": [314, 315],
            "note": "Gold Helmet & Chestplate hologram only observed after Iron armor unlocked; 500g cost is wiki-derived.",
        },
        {
            "id": "armor_iron_lower",
            "name": "Iron Leggings & Boots",
            "area": "Power Station",
            "cost": 700,
            "hologram_pos": [-4.5, 74.0, 58.5],
            "display_stand_pos": [-4.5, 76.5, 58.5],
            "display_stand_yaw": -128,
            "lines_raw": ["§aIron Leggings & Boots", "§6700 Gold"],
            "items": [308, 309],
        },
        {
            "id": "armor_iron_upper",
            "name": "Iron Helmet & Chestplate",
            "area": "Roof Top",
            "cost": 800,
            "hologram_pos": [-44.5, 81.0, 44.5],
            "display_stand_pos": [-44.5, 83.5, 44.5],
            "display_stand_yaw": -64,
            "lines_raw": ["§aIron Helmet & Chestplate", "§6800 Gold"],
            "items": [306, 307],
        },
    ]

    # 5. Perk Machines (all 7 on Dead End, all require Power)
    perks = [
        {
            "id": "perk_fast_revive",
            "name": "Fast Revive",
            "area": "Alley",
            "cost": 500,
            "requires_power": True,
            "hologram_pos": [10.5, 68.75, 33.0],
            "button_pos": [11, 68, 33],
            "item_id": 357,
            "lines_raw": ["§9§lFast Revive", "§6500 Gold"],
            "unpowered_line_raw": "§7§oRequires Power!",
        },
        {
            "id": "perk_extra_weapon",
            "name": "Extra Weapon",
            "area": "Office",
            "cost": 1500,
            "requires_power": True,
            "hologram_pos": [41.5, 75.75, 46.0],
            "item_id": 265,
            "lines_raw": ["§9§lExtra Weapon", "§61,500 Gold"],
            "unpowered_line_raw": "§7§oRequires Power!",
        },
        {
            "id": "perk_speed",
            "name": "Speed",
            "area": "Gallery",
            "cost": 500,
            "requires_power": True,
            "hologram_pos": [15.5, 75.75, 48.0],
            "item_id": 353,
            "lines_raw": ["§9§lSpeed", "§6500 Gold"],
            "unpowered_line_raw": "§7§oRequires Power!",
        },
        {
            "id": "perk_quick_fire",
            "name": "Quick Fire",
            "area": "Apartments",
            "cost": 1000,
            "requires_power": True,
            "hologram_pos": [-3.5, 76.75, 35.0],
            "button_pos": [-4, 77, 35],
            "item_id": 331,
            "lines_raw": ["§9§lQuick Fire", "§61,000 Gold"],
            "unpowered_line_raw": "§7§oRequires Power!",
        },
        {
            "id": "perk_flame_bullets",
            "name": "Flame Bullets",
            "area": "Hotel",
            "cost": 750,
            "requires_power": True,
            "hologram_pos": [9.5, 68.75, 5.5],
            "button_pos": [9, 69, 5],
            "item_id": 377,
            "lines_raw": ["§9§lFlame Bullets", "§6750 Gold"],
            "unpowered_line_raw": "§7§oRequires Power!",
        },
        {
            "id": "perk_frozen_bullets",
            "name": "Frozen Bullets",
            "area": "Garden",
            "cost": 1000,
            "requires_power": True,
            "hologram_pos": [16.5, 75.75, -11.5],
            "item_id": 332,
            "lines_raw": ["§9§lFrozen Bullets", "§61,000 Gold"],
            "unpowered_line_raw": "§7§oRequires Power!",
        },
        {
            "id": "perk_extra_health",
            "name": "Extra Health",
            "area": "Roof Top",
            "cost": 1000,
            "requires_power": True,
            "hologram_pos": [-15.5, 82.75, 45.5],
            "button_pos": [-16, 83, 45],
            "item_id": 371,
            "lines_raw": ["§9§lExtra Health", "§61,000 Gold"],
            "unpowered_line_raw": "§7§oRequires Power!",
        },
    ]

    # 6. Special Machines
    machines = {
        "power_switch": {
            "name": "Power Switch",
            "area": "Power Station",
            "cost": 1000,
            "hologram_pos": [6.5, 82.75, 43.5],
            "lever_pos": [6, 83, 43],
            "lever_off_state": "69:2",
            "lever_on_state": "69:10",
            "lines_raw": ["§6§lPower Switch", "§61,000 Gold"],
            "active_line_raw": "§aACTIVE",
        },
        "ultimate_machine": {
            "name": "Ultimate Machine",
            "area": "Garden",
            "cost": 1500,
            "requires_power": True,
            "hologram_pos": [17.5, 68.25, -31.5],
            "lines_raw": ["§a§lUltimate Machine", "§61,500 Gold"],
        },
        "team_machine": {
            "name": "Team Machine",
            "area": "Roof Top",
            "requires_power": True,
            "hologram_pos": [-39.5, 82.75, 51.5],
            "button_pos": [-40, 83, 51],
            "lines_raw": ["§a§lTeam Machine", "§eRIGHT-CLICK TO OPEN!"],
            "gui_title": "Team Machine",
            "gui_slots": 27,
            "items": [
                {"slot": 11, "id": 262, "name": "Ammo Supply", "cost": 1000},
                {"slot": 13, "id": 322, "name": "Full Revive", "cost": 2000},
                {"slot": 15, "id": 122, "name": "Dragon's Wrath", "cost": 3000},
                {"slot": 22, "id": 166, "name": "Close"},
            ],
        },
    }

    # 7. Lucky Chest Locations (all 6 placed dynamically at Round 1 start via Block Change!)
    lucky_chests = [
        {
            "id": "lucky_chest_alley",
            "area": "Alley",
            "chest_blocks": [[16, 68, 17], [17, 68, 17]],
            "chest_data": 3,
            "hologram_pos": [17.0, 68.5, 17.5],
            "beacon_pos": [16, 99, 17],
            "stained_glass_pos": [16, 100, 17],
            "stained_glass_data": 10,
        },
        {
            "id": "lucky_chest_hotel",
            "area": "Hotel",
            "chest_blocks": [[-9, 67, 23], [-9, 67, 24]],
            "chest_data": 5,
            "hologram_pos": [-8.5, 67.5, 24.0],
            "beacon_pos": [-9, 88, 24],
            "stained_glass_pos": [-9, 89, 24],
            "stained_glass_data": 10,
        },
        {
            "id": "lucky_chest_apartments",
            "area": "Apartments",
            "chest_blocks": [[-8, 75, 48], [-8, 75, 49]],
            "chest_data": 5,
            "hologram_pos": [-7.5, 75.5, 49.0],
            "beacon_pos": [-8, 94, 49],
            "stained_glass_pos": [-8, 95, 49],
            "stained_glass_data": 10,
        },
        {
            "id": "lucky_chest_power_station",
            "area": "Power Station",
            "chest_blocks": [[5, 82, 49], [5, 82, 50]],
            "chest_data": 4,
            "hologram_pos": [5.5, 82.5, 50.0],
            "beacon_pos": [5, 94, 49],
            "stained_glass_pos": [5, 95, 49],
            "stained_glass_data": 10,
        },
        {
            "id": "lucky_chest_office",
            "area": "Office",
            "chest_blocks": [[33, 75, 53], [33, 75, 54]],
            "chest_data": 5,
            "hologram_pos": [33.5, 75.5, 54.0],
            "beacon_pos": [33, 121, 54],
            "stained_glass_pos": [33, 122, 54],
            "stained_glass_data": 10,
        },
        {
            "id": "lucky_chest_gallery",
            "area": "Gallery",
            "chest_blocks": [[39, 75, 65], [39, 75, 66]],
            "chest_data": 5,
            "hologram_pos": [39.5, 75.5, 66.0],
            "beacon_pos": [39, 83, 65],
            "stained_glass_pos": [39, 84, 65],
            "stained_glass_data": 10,
        },
    ]

    out = {
        "map": "Dead End",
        "mode": "ZOMBIES_DEAD_END",
        "mc_version": "1.8.8",
        "protocol": 47,
        "player_spawn": {"x": 13.5, "y": 68.0, "z": 19.5, "yaw": -45.0, "pitch": 0.0, "area": "Alley"},
        "pregame_practice_dummy": {"pos": [20.5, 68.0, 26.5], "hologram_lines_raw": ["§e§lRIGHT-CLICK §7to shoot!", "§cPractice Dummy"]},
        "map_bounds": mp["non_air_bounds"],
        "doors": door_defs,
        "windows": windows,
        "weapon_wall_buys": weapons,
        "armor_shops": armor_shops,
        "perk_machines": perks,
        "machines": machines,
        "lucky_chests": {
            "cost": 1000,
            "claim_timeout_seconds": 10,
            "hologram_lines_raw": ["§5Lucky Chest", "§e§l1,000 Gold"],
            "rolling_line_template": "§e§l<Player> is rolling...",
            "claim_line_raw": "§eRIGHT-CLICK TO CLAIM",
            "locations": lucky_chests,
        },
        "signs": mp["signs"],
        "block_entities": mp["block_entities"],
        "paintings": mp["paintings"],
    }

    with open(OUT_JSON, "w") as f:
        json.dump(out, f, indent=2, ensure_ascii=False)
    print(f"Wrote {OUT_JSON} ({len(door_defs)} doors, {len(windows)} windows, {len(weapons)} weapons, {len(armor_shops)} armor shops, {len(perks)} perks, {len(lucky_chests)} lucky chests)")


if __name__ == "__main__":
    main()
