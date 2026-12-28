"""Extract static decorative ArmorStands (machines, props, skulls) from Dead End Match 1 replay."""

from __future__ import annotations

import json
import sys
from typing import Any, Dict, List, Optional, Tuple

sys.path.insert(0, "/home/hqt/projects/minecraft-hypixel-zombies/tools")
from mcpr_parser import Buffer, iter_mcpr_packets

MCPR = "/home/hqt/projects/minecraft-hypixel-zombies/20261226-165344Z_jp-tyo1_23aa6c978_Elpro2012_p47_449bafa0312c.mcpr.zip"
INTERACTABLES = "/home/hqt/projects/minecraft-hypixel-zombies/docs/replay/interactables.json"
OUT_JSON = "/home/hqt/projects/minecraft-hypixel-zombies/src/main/resources/maps/dead_end_decorations.json"


def extract_skull_texture(nbt: Any) -> Optional[str]:
    if not isinstance(nbt, dict):
        return None
    owner = nbt.get("SkullOwner")
    if not isinstance(owner, dict):
        return None
    props = owner.get("Properties")
    if not isinstance(props, dict):
        return None
    textures = props.get("textures")
    if isinstance(textures, list) and textures:
        first = textures[0]
        if isinstance(first, dict) and isinstance(first.get("Value"), str):
            return first["Value"]
    return None


def main() -> None:
    inter = json.load(open(INTERACTABLES))
    armor_shop_coords = [tuple(a["display_stand_pos"]) for a in inter["armor_shops"]]

    session_idx = -1
    stands: Dict[int, Dict[str, Any]] = {}
    destroyed: set = set()

    for ts, pid, data, off in iter_mcpr_packets(MCPR, wanted_play_ids={0x01, 0x0E, 0x0F, 0x13, 0x18, 0x1C, 0x04}):
        buf = Buffer(data, off)
        if pid == 0x01:
            session_idx += 1
            if session_idx > 5:
                break
            continue
        if session_idx != 5:
            continue
        try:
            if pid == 0x0E:
                eid = buf.read_varint()
                otype = buf.read_byte()
                if otype == 78:
                    x = buf.read_int() / 32.0
                    y = buf.read_int() / 32.0
                    z = buf.read_int() / 32.0
                    _pitch = buf.read_byte()
                    yaw = buf.read_byte()
                    stands[eid] = {"pos": [x, y, z], "yaw": yaw, "meta": {}, "equip": {}, "moved": False}
            elif pid == 0x0F:
                eid = buf.read_varint()
                mtype = buf.read_ubyte()
                if mtype == 30:
                    x = buf.read_int() / 32.0
                    y = buf.read_int() / 32.0
                    z = buf.read_int() / 32.0
                    yaw = buf.read_byte()
                    buf.read_byte()
                    buf.read_byte()
                    buf.read_short()
                    buf.read_short()
                    buf.read_short()
                    meta = buf.read_entity_metadata()
                    stands[eid] = {"pos": [x, y, z], "yaw": yaw, "meta": meta, "equip": {}, "moved": False}
            elif pid == 0x18:
                eid = buf.read_varint()
                if eid in stands:
                    x = buf.read_int() / 32.0
                    y = buf.read_int() / 32.0
                    z = buf.read_int() / 32.0
                    yaw = buf.read_byte()
                    old = stands[eid]["pos"]
                    if abs(old[0] - x) > 0.05 or abs(old[1] - y) > 0.05 or abs(old[2] - z) > 0.05:
                        stands[eid]["moved"] = True
                    stands[eid]["pos"] = [x, y, z]
                    stands[eid]["yaw"] = yaw
            elif pid == 0x1C:
                eid = buf.read_varint()
                if eid in stands:
                    stands[eid]["meta"].update(buf.read_entity_metadata())
            elif pid == 0x04:
                eid = buf.read_varint()
                slot = buf.read_short()
                item = buf.read_slot()
                if eid in stands and item:
                    stands[eid]["equip"][slot] = item
            elif pid == 0x13:
                cnt = buf.read_varint()
                for _ in range(cnt):
                    destroyed.add(buf.read_varint())
        except Exception:
            pass

    results: List[Dict[str, Any]] = []
    seen = set()
    for eid, s in sorted(stands.items()):
        # Skip named holograms, empty stands, moving projectiles (fire charges 385), or practice dummy
        name = s["meta"].get(2, (None, ""))[1]
        if name:
            continue
        if not s["equip"]:
            continue
        if s["moved"]:
            continue
        if 0 in s["equip"] and s["equip"][0].get("id") == 385:
            continue
        pos = s["pos"]
        # Skip Practice Dummy (20.5, 68.0, 26.5) and the 5 Armor Shop display stands (managed by ArmorShopManager)
        if abs(pos[0] - 20.5) < 0.2 and abs(pos[1] - 68.0) < 0.2 and abs(pos[2] - 26.5) < 0.2:
            continue
        if any(abs(pos[0] - ax) < 0.2 and abs(pos[1] - ay) < 0.2 and abs(pos[2] - az) < 0.2 for ax, ay, az in armor_shop_coords):
            continue

        f0 = int(s["meta"].get(0, (0, 0))[1])
        f10 = int(s["meta"].get(10, (0, 0))[1])
        visible = (f0 & 0x20) == 0
        small = (f10 & 0x01) != 0
        arms = (f10 & 0x04) != 0
        no_base_plate = (f10 & 0x08) != 0
        marker = (f10 & 0x10) != 0

        poses: Dict[str, List[float]] = {}
        pose_map = {11: "head", 12: "body", 13: "left_arm", 14: "right_arm", 15: "left_leg", 16: "right_leg"}
        for idx, pname in pose_map.items():
            if idx in s["meta"]:
                val = s["meta"][idx][1]
                if isinstance(val, (list, tuple)) and len(val) == 3:
                    poses[pname] = [round(float(val[0]), 2), round(float(val[1]), 2), round(float(val[2]), 2)]

        equip_out: Dict[str, Dict[str, Any]] = {}
        slot_names = {0: "hand", 1: "boots", 2: "leggings", 3: "chestplate", 4: "helmet"}
        for slot, item in sorted(s["equip"].items()):
            sname = slot_names.get(slot)
            if not sname:
                continue
            entry: Dict[str, Any] = {
                "id": int(item.get("id", 0)),
                "damage": int(item.get("damage", 0)),
            }
            tex = extract_skull_texture(item.get("nbt"))
            if tex:
                entry["skull_texture"] = tex
            nbt = item.get("nbt")
            if isinstance(nbt, dict) and isinstance(nbt.get("display"), dict) and "color" in nbt["display"]:
                entry["leather_color"] = int(nbt["display"]["color"])
            equip_out[sname] = entry

        if not equip_out:
            continue

        yaw_deg = round(float(s["yaw"]) * 360.0 / 256.0, 2)
        dedup_key = (round(pos[0], 2), round(pos[1], 2), round(pos[2], 2))
        if dedup_key in seen:
            continue
        seen.add(dedup_key)

        results.append({
            "pos": [round(pos[0], 4), round(pos[1], 4), round(pos[2], 4)],
            "yaw": yaw_deg,
            "visible": visible,
            "small": small,
            "arms": arms,
            "no_base_plate": no_base_plate,
            "marker": marker,
            "poses": poses,
            "equipment": equip_out,
        })

    with open(OUT_JSON, "w", encoding="utf-8") as f:
        json.dump({"decorations": results}, f, indent=2)
    print(f"Exported {len(results)} static decorative ArmorStands to {OUT_JSON}")
    # Print those near Ultimate Machine to verify!
    for r in results:
        x, y, z = r["pos"]
        if 14 <= x <= 20 and 65 <= y <= 71 and -34 <= z <= -29:
            print("  Ultimate Machine prop:", r["pos"], "small=", r["small"], "equip=", {k: (v["id"], v["damage"], bool(v.get("skull_texture"))) for k, v in r["equipment"].items()})


if __name__ == "__main__":
    main()
