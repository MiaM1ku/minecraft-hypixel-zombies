"""Extract ArmorStand holograms, display stands, enemy spawns per round, power-ups, projectiles, and revive/downed entities."""

from __future__ import annotations

import collections
import json
import os
import sys
from typing import Any, Dict, List, Optional, Tuple

from mcpr_parser import Buffer, chat_json_to_legacy, iter_mcpr_packets, strip_color

MCPR = "/home/hqt/projects/minecraft-hypixel-zombies/20261226-165344Z_jp-tyo1_23aa6c978_Elpro2012_p47_449bafa0312c.mcpr.zip"
OUT_DIR = "/home/hqt/projects/minecraft-hypixel-zombies/docs/replay/_raw"

DEAD_END_SESSIONS = {5: "match1_normal_r29", 7: "match2_hard_r14", 9: "match3_normal_r25"}

MOB_TYPES_1_8 = {
    30: "ArmorStand",
    50: "Creeper", 51: "Skeleton", 52: "Spider", 53: "Giant", 54: "Zombie",
    55: "Slime", 56: "Ghast", 57: "PigZombie", 58: "Enderman", 59: "CaveSpider",
    60: "Silverfish", 61: "Blaze", 62: "MagmaCube", 63: "EnderDragon", 64: "Wither",
    65: "Bat", 66: "Witch", 67: "Endermite", 68: "Guardian", 90: "Pig",
    91: "Sheep", 92: "Cow", 93: "Chicken", 94: "Squid", 95: "Wolf",
    96: "Mooshroom", 97: "Snowman", 98: "Ocelot", 99: "IronGolem", 100: "Horse",
    101: "Rabbit", 120: "Villager",
}

OBJECT_TYPES_1_8 = {
    1: "Boat", 2: "ItemStack", 10: "Minecart", 50: "PrimedTNT", 51: "EnderCrystal",
    60: "Arrow", 61: "Snowball", 62: "Egg", 63: "Fireball", 64: "SmallFireball",
    65: "EnderPearl", 66: "WitherSkull", 70: "FallingBlock", 71: "ItemFrame",
    72: "EyeOfEnder", 73: "ThrownPotion", 75: "ThrownExpBottle", 76: "FireworkRocket",
    77: "LeashKnot", 78: "ArmorStand", 90: "FishingFloat",
}

WANTED = {
    0x01,  # Join Game
    0x04,  # Entity Equipment
    0x0A,  # Use Bed
    0x0C,  # Spawn Player
    0x0E,  # Spawn Object
    0x0F,  # Spawn Mob
    0x13,  # Destroy Entities
    0x18,  # Entity Teleport
    0x1B,  # Attach Entity
    0x1C,  # Entity Metadata
    0x45,  # Title (for round tracking)
}


def fmt(ms: int) -> str:
    s = ms / 1000.0
    return f"{int(s // 60):02d}:{s % 60:06.3f}"


def slot_brief(slot: Optional[Dict[str, Any]]) -> Optional[Dict[str, Any]]:
    if slot is None:
        return None
    nbt = slot.get("nbt") or {}
    disp = nbt.get("display") or {}
    out: Dict[str, Any] = {"id": slot["id"], "dmg": slot["damage"]}
    if slot["count"] != 1:
        out["cnt"] = slot["count"]
    if "Name" in disp:
        out["name"] = disp["Name"]
    if "color" in disp:
        out["color"] = f"#{disp['color']:06x}"
    if "ench" in nbt:
        out["ench"] = True
    if "SkullOwner" in nbt:
        so = nbt["SkullOwner"]
        out["skull"] = so.get("Name") if isinstance(so, dict) else str(so)
    return out


def main() -> None:
    os.makedirs(OUT_DIR, exist_ok=True)
    session_idx = -1
    cur_label: Optional[str] = None
    cur_round = 0
    cur_round_start_ms = 0

    # Per-session live entity tracking
    # armor_stands: eid -> dict
    armor_stands: Dict[int, Dict[str, Any]] = {}
    mobs: Dict[int, Dict[str, Any]] = {}
    objects_count: Dict[str, collections.Counter] = {}
    use_beds: List[Dict[str, Any]] = []
    npc_players: List[Dict[str, Any]] = []
    attaches: List[Dict[str, Any]] = []
    bossbars: List[Dict[str, Any]] = []

    # Aggregated across matches
    all_armor_stands_by_match: Dict[str, List[Dict[str, Any]]] = {}
    all_mobs_by_match: Dict[str, List[Dict[str, Any]]] = {}
    powerup_events: List[Dict[str, Any]] = []
    projectile_samples: Dict[str, List[Dict[str, Any]]] = collections.defaultdict(list)

    def flush_session() -> None:
        if cur_label is None:
            return
        all_armor_stands_by_match[cur_label] = list(armor_stands.values())
        all_mobs_by_match[cur_label] = list(mobs.values())

    for ts, pid, data, off in iter_mcpr_packets(MCPR, wanted_play_ids=WANTED):
        buf = Buffer(data, off)
        try:
            if pid == 0x01:
                flush_session()
                session_idx += 1
                armor_stands.clear()
                mobs.clear()
                cur_round = 0
                cur_round_start_ms = ts
                if session_idx in DEAD_END_SESSIONS:
                    cur_label = DEAD_END_SESSIONS[session_idx]
                    objects_count[cur_label] = collections.Counter()
                else:
                    cur_label = None
                continue

            if cur_label is None:
                continue

            if pid == 0x45:
                act = buf.read_varint()
                if act == 0:
                    txt = strip_color(chat_json_to_legacy(buf.read_string()))
                    if txt.startswith("Round "):
                        try:
                            cur_round = int(txt.split()[1])
                            cur_round_start_ms = ts
                        except Exception:
                            pass

            elif pid == 0x0A:  # Use Bed
                eid = buf.read_varint()
                pos = buf.read_position()
                use_beds.append({"match": cur_label, "ts": fmt(ts), "round": cur_round, "eid": eid, "pos": pos})

            elif pid == 0x0C:  # Spawn Player
                eid = buf.read_varint()
                u = buf.read_uuid()
                x = round(buf.read_int() / 32.0, 3)
                y = round(buf.read_int() / 32.0, 3)
                z = round(buf.read_int() / 32.0, 3)
                yaw = buf.read_byte()
                pitch = buf.read_byte()
                item = buf.read_short()
                meta = buf.read_entity_metadata()
                cname = meta.get(2, (None, None))[1]
                npc_players.append({
                    "match": cur_label, "ts": fmt(ts), "round": cur_round,
                    "eid": eid, "uuid": u, "pos": [x, y, z], "item": item, "custom_name": cname,
                })

            elif pid == 0x0E:  # Spawn Object
                eid = buf.read_varint()
                otype = buf.read_byte()
                x = round(buf.read_int() / 32.0, 3)
                y = round(buf.read_int() / 32.0, 3)
                z = round(buf.read_int() / 32.0, 3)
                pitch = buf.read_byte()
                yaw = buf.read_byte()
                odata = buf.read_int()
                vel = None
                if odata != 0:
                    vel = [buf.read_short(), buf.read_short(), buf.read_short()]
                oname = OBJECT_TYPES_1_8.get(otype, f"Obj_{otype}")
                objects_count[cur_label][oname] += 1
                if otype == 78:  # ArmorStand
                    armor_stands[eid] = {
                        "eid": eid,
                        "spawn_ts": fmt(ts),
                        "spawn_ms": ts,
                        "destroy_ms": None,
                        "round": cur_round,
                        "pos": [x, y, z],
                        "yaw": yaw,
                        "names": [],
                        "flags": None,
                        "as_flags": None,
                        "equipment": {},
                        "teleports": 0,
                    }
                else:
                    if len(projectile_samples[oname]) < 15:
                        projectile_samples[oname].append({
                            "match": cur_label, "ts": fmt(ts), "round": cur_round,
                            "eid": eid, "pos": [x, y, z], "data": odata, "vel": vel,
                        })

            elif pid == 0x0F:  # Spawn Mob
                eid = buf.read_varint()
                mtype = buf.read_ubyte()
                x = round(buf.read_int() / 32.0, 3)
                y = round(buf.read_int() / 32.0, 3)
                z = round(buf.read_int() / 32.0, 3)
                yaw = buf.read_byte()
                pitch = buf.read_byte()
                hpitch = buf.read_byte()
                vx = buf.read_short()
                vy = buf.read_short()
                vz = buf.read_short()
                meta = buf.read_entity_metadata()
                mname = MOB_TYPES_1_8.get(mtype, f"Mob_{mtype}")
                cname = meta.get(2, (None, None))[1]
                if mtype == 30:  # ArmorStand spawned via Spawn Mob (0x0F)!
                    armor_stands[eid] = {
                        "eid": eid,
                        "source": "0x0F",
                        "spawn_ts": fmt(ts),
                        "spawn_ms": ts,
                        "destroy_ms": None,
                        "round": cur_round,
                        "pos": [x, y, z],
                        "yaw": yaw,
                        "names": [cname] if cname else [],
                        "flags": meta.get(0, (None, None))[1],
                        "as_flags": meta.get(10, (None, None))[1],
                        "equipment": {},
                        "teleports": 0,
                    }
                    continue
                extra_meta = {}
                for k in (0, 6, 12, 13, 14, 16, 17, 18):
                    if k in meta:
                        extra_meta[str(k)] = meta[k][1]
                rec = {
                    "eid": eid,
                    "type": mname,
                    "type_id": mtype,
                    "round": cur_round,
                    "rel_ms": ts - cur_round_start_ms,
                    "spawn_ts": fmt(ts),
                    "spawn_ms": ts,
                    "destroy_ms": None,
                    "pos": [x, y, z],
                    "names": [cname] if cname else [],
                    "meta": extra_meta,
                    "equipment": {},
                }
                mobs[eid] = rec
                if mtype in (63, 64):  # EnderDragon or Wither (bossbar!)
                    bossbars.append({"match": cur_label, "ts": fmt(ts), "type": mname, "eid": eid, "names": [cname] if cname else [], "pos": [x, y, z]})

            elif pid == 0x1C:  # Entity Metadata
                eid = buf.read_varint()
                meta = buf.read_entity_metadata()
                if eid in armor_stands:
                    st = armor_stands[eid]
                    if 2 in meta:
                        nm = meta[2][1]
                        if nm and (not st["names"] or st["names"][-1] != nm):
                            st["names"].append(nm)
                    if 0 in meta:
                        st["flags"] = meta[0][1]
                    if 10 in meta:
                        st["as_flags"] = meta[10][1]
                elif eid in mobs:
                    mb = mobs[eid]
                    if 2 in meta:
                        nm = meta[2][1]
                        if nm and (not mb["names"] or mb["names"][-1] != nm):
                            mb["names"].append(nm)
                            if mb["type_id"] in (63, 64):
                                for bb in bossbars:
                                    if bb["eid"] == eid and bb["match"] == cur_label:
                                        if nm not in bb["names"]:
                                            bb["names"].append(nm)
                    for k in (12, 13, 16, 17):
                        if k in meta:
                            mb["meta"][str(k)] = meta[k][1]

            elif pid == 0x04:  # Entity Equipment
                eid = buf.read_varint()
                slot_idx = buf.read_short()
                item = slot_brief(buf.read_slot())
                if eid in armor_stands and item is not None:
                    armor_stands[eid]["equipment"][str(slot_idx)] = item
                elif eid in mobs and item is not None:
                    mobs[eid]["equipment"][str(slot_idx)] = item

            elif pid == 0x18:  # Entity Teleport
                eid = buf.read_varint()
                if eid in armor_stands:
                    x = round(buf.read_int() / 32.0, 3)
                    y = round(buf.read_int() / 32.0, 3)
                    z = round(buf.read_int() / 32.0, 3)
                    armor_stands[eid]["teleports"] += 1
                    armor_stands[eid]["last_pos"] = [x, y, z]

            elif pid == 0x1B:  # Attach Entity
                eid = buf.read_varint() if False else buf.read_int()
                vid = buf.read_int()
                leash = buf.read_bool()
                if len(attaches) < 50:
                    attaches.append({"match": cur_label, "ts": fmt(ts), "round": cur_round, "eid": eid, "vid": vid, "leash": leash})

            elif pid == 0x13:  # Destroy Entities
                cnt = buf.read_varint()
                for _ in range(cnt):
                    eid = buf.read_varint()
                    if eid in armor_stands and armor_stands[eid]["destroy_ms"] is None:
                        armor_stands[eid]["destroy_ms"] = ts
                    if eid in mobs and mobs[eid]["destroy_ms"] is None:
                        mobs[eid]["destroy_ms"] = ts

        except Exception as e:
            print(f"WARN pid=0x{pid:02x} ts={ts}: {e}", file=sys.stderr)

    flush_session()

    # Deduplicate static ArmorStands across all 3 matches by rounded (x, y, z)
    static_stands: Dict[Tuple[float, float, float], Dict[str, Any]] = {}
    dynamic_stands: List[Dict[str, Any]] = []

    for mlabel, slist in all_armor_stands_by_match.items():
        for st in slist:
            life_ms = (st["destroy_ms"] - st["spawn_ms"]) if st["destroy_ms"] else 999999
            has_text = bool(st["names"])
            has_equip = bool(st["equipment"])
            # Static interactable holograms or display stands stay stationary (teleports == 0)
            # Power-ups / floating damage / revive timers are short-lived or teleporting
            plain_names = [strip_color(n) for n in st["names"]]
            is_powerup_or_temp = (
                st["teleports"] > 2
                or any(k in " ".join(plain_names) for k in ("INSTA KILL", "MAX AMMO", "DOUBLE GOLD", "CARPENTER", "BONUS GOLD", "SHOPPING SPREE", "REVIVING", "HOLD SNEAK", "s left", "Downed"))
            )
            if is_powerup_or_temp:
                dynamic_stands.append({"match": mlabel, **st})
            elif has_text or has_equip:
                key = (round(st["pos"][0], 2), round(st["pos"][1], 2), round(st["pos"][2], 2))
                if key not in static_stands:
                    static_stands[key] = {
                        "pos": list(key),
                        "yaw": st["yaw"],
                        "names_raw": [],
                        "names_plain": [],
                        "equipment": {},
                        "matches_seen": [],
                        "flags": st["flags"],
                        "as_flags": st["as_flags"],
                        "first_round": st["round"],
                        "life_ms_max": life_ms,
                    }
                ent = static_stands[key]
                if mlabel not in ent["matches_seen"]:
                    ent["matches_seen"].append(mlabel)
                for n in st["names"]:
                    if n not in ent["names_raw"]:
                        ent["names_raw"].append(n)
                        ent["names_plain"].append(strip_color(n))
                for sk, sv in st["equipment"].items():
                    if sk not in ent["equipment"]:
                        ent["equipment"][sk] = sv
                ent["life_ms_max"] = max(ent["life_ms_max"], life_ms)

    # Group static stands by (round(x,1), round(z,1)) column to assemble multi-line holograms!
    columns: Dict[Tuple[float, float], List[Dict[str, Any]]] = collections.defaultdict(list)
    for ent in static_stands.values():
        ckey = (round(ent["pos"][0], 1), round(ent["pos"][2], 1))
        columns[ckey].append(ent)

    grouped_holograms = []
    for (cx, cz), ents in sorted(columns.items()):
        ents.sort(key=lambda e: -e["pos"][1])  # Top line first
        grouped_holograms.append({
            "x": cx,
            "z": cz,
            "lines": ents,
        })

    # Summarize mobs per match per round
    mob_summary_by_match: Dict[str, Any] = {}
    for mlabel, mlist in all_mobs_by_match.items():
        by_round: Dict[int, List[Dict[str, Any]]] = collections.defaultdict(list)
        for mb in mlist:
            by_round[mb["round"]].append(mb)
        mob_summary_by_match[mlabel] = {
            "total_mobs_spawned": len(mlist),
            "rounds": {},
        }
        for r, rlist in sorted(by_round.items()):
            # Group by signature: (type, name, equipment_key, baby/size)
            sig_counts = collections.Counter()
            sig_examples = {}
            spawn_coords = collections.Counter()
            for mb in rlist:
                nm = mb["names"][-1] if mb["names"] else ""
                eq_str = json.dumps(mb["equipment"], sort_keys=True)
                baby = mb["meta"].get("12")
                skel = mb["meta"].get("13")
                size = mb["meta"].get("16")
                sig = f"{mb['type']}|name={strip_color(nm)}|baby={baby}|m13={skel}|m16={size}|eq={eq_str}"
                sig_counts[sig] += 1
                if sig not in sig_examples:
                    sig_examples[sig] = {
                        "type": mb["type"],
                        "name_raw": nm,
                        "name_plain": strip_color(nm),
                        "meta": mb["meta"],
                        "equipment": mb["equipment"],
                        "first_rel_ms": mb["rel_ms"],
                        "sample_pos": mb["pos"],
                    }
                spawn_coords[(round(mb["pos"][0]), round(mb["pos"][1]), round(mb["pos"][2]))] += 1
            mob_summary_by_match[mlabel]["rounds"][str(r)] = {
                "count": len(rlist),
                "first_spawn_rel_ms": min(mb["rel_ms"] for mb in rlist),
                "last_spawn_rel_ms": max(mb["rel_ms"] for mb in rlist),
                "variants": [
                    {"count": c, **sig_examples[sig]}
                    for sig, c in sig_counts.most_common()
                ],
                "spawn_points": [
                    {"pos": list(p), "count": c}
                    for p, c in spawn_coords.most_common(30)
                ],
            }

    with open(f"{OUT_DIR}/entities_and_gameplay.json", "w") as f:
        json.dump(
            {
                "grouped_static_armor_stands": grouped_holograms,
                "dynamic_armor_stands_sample": dynamic_stands[:200],
                "dynamic_armor_stands_total": len(dynamic_stands),
                "objects_count": {k: dict(v) for k, v in objects_count.items()},
                "projectile_samples": dict(projectile_samples),
                "use_beds": use_beds,
                "npc_players": npc_players[:80],
                "attaches": attaches,
                "bossbars": bossbars,
                "mobs_summary": mob_summary_by_match,
            },
            f,
            indent=2,
            ensure_ascii=False,
        )
    print("Wrote entities_and_gameplay.json successfully.")
    print(f"  Static ArmorStand columns: {len(grouped_holograms)}, Dynamic stands: {len(dynamic_stands)}")
    print(f"  UseBed packets: {len(use_beds)}, Bossbars: {len(bossbars)}")
    for k, v in mob_summary_by_match.items():
        print(f"  {k}: {v['total_mobs_spawned']} mobs across {len(v['rounds'])} rounds")


if __name__ == "__main__":
    main()
