"""Extract overview, UI (scoreboard, tablist, chat, titles, actionbar), FX (sounds, particles), and inventory/items from Dead End sessions."""

from __future__ import annotations

import collections
import json
import os
import re
import sys
from typing import Any, Dict, List, Optional, Tuple

from mcpr_parser import Buffer, chat_json_to_legacy, iter_mcpr_packets, strip_color

MCPR = "/home/hqt/projects/minecraft-hypixel-zombies/20261226-165344Z_jp-tyo1_23aa6c978_Elpro2012_p47_449bafa0312c.mcpr.zip"
OUT_DIR = "/home/hqt/projects/minecraft-hypixel-zombies/docs/replay/_raw"

# Dead End match session indices (0-based Join Game index): 5, 7, 9
DEAD_END_SESSIONS = {5: "match1_normal_r29", 7: "match2_hard_r14", 9: "match3_normal_r25"}

PARTICLE_NAMES_1_8 = {
    0: "EXPLOSION_NORMAL", 1: "EXPLOSION_LARGE", 2: "EXPLOSION_HUGE",
    3: "FIREWORKS_SPARK", 4: "WATER_BUBBLE", 5: "WATER_SPLASH", 6: "WATER_WAKE",
    7: "SUSPENDED", 8: "SUSPENDED_DEPTH", 9: "CRIT", 10: "CRIT_MAGIC",
    11: "SMOKE_NORMAL", 12: "SMOKE_LARGE", 13: "SPELL", 14: "SPELL_INSTANT",
    15: "SPELL_MOB", 16: "SPELL_MOB_AMBIENT", 17: "SPELL_WITCH",
    18: "DRIP_WATER", 19: "DRIP_LAVA", 20: "VILLAGER_ANGRY", 21: "VILLAGER_HAPPY",
    22: "TOWN_AURA", 23: "NOTE", 24: "PORTAL", 25: "ENCHANTMENT_TABLE",
    26: "FLAME", 27: "LAVA", 28: "FOOTSTEP", 29: "CLOUD", 30: "REDSTONE",
    31: "SNOWBALL", 32: "SNOW_SHOVEL", 33: "SLIME", 34: "HEART", 35: "BARRIER",
    36: "ITEM_CRACK", 37: "BLOCK_CRACK", 38: "BLOCK_DUST", 39: "WATER_DROP",
    40: "ITEM_TAKE", 41: "MOB_APPEARANCE",
}

WANTED = {
    0x01, 0x02, 0x05, 0x06, 0x08, 0x09, 0x0C, 0x15, 0x17, 0x18,
    0x1D, 0x1F, 0x28, 0x29, 0x2A, 0x2D, 0x2F, 0x30,
    0x38, 0x3B, 0x3C, 0x3D, 0x3E, 0x45, 0x47,
}


def fmt(ms: int) -> str:
    s = ms / 1000.0
    return f"{int(s // 60):02d}:{s % 60:06.3f}"


def sanitize_nbt(obj: Any) -> Any:
    if isinstance(obj, bytes):
        return f"<bytes:{len(obj)}>"
    if isinstance(obj, dict):
        return {k: sanitize_nbt(v) for k, v in obj.items()}
    if isinstance(obj, list):
        return [sanitize_nbt(x) for x in obj]
    return obj


def slot_summary(slot: Optional[Dict[str, Any]]) -> Optional[Dict[str, Any]]:
    if slot is None:
        return None
    nbt = slot.get("nbt") or {}
    disp = nbt.get("display") or {}
    out: Dict[str, Any] = {
        "id": slot["id"],
        "count": slot["count"],
        "damage": slot["damage"],
    }
    if "Name" in disp:
        out["name"] = disp["Name"]
    if "Lore" in disp:
        out["lore"] = disp["Lore"]
    if "color" in disp:
        out["leather_color"] = disp["color"]
    if "ench" in nbt:
        out["ench"] = nbt["ench"]
    if "HideFlags" in nbt:
        out["HideFlags"] = nbt["HideFlags"]
    if "Unbreakable" in nbt:
        out["Unbreakable"] = nbt["Unbreakable"]
    if "SkullOwner" in nbt:
        so = nbt["SkullOwner"]
        out["SkullOwner"] = so.get("Name") if isinstance(so, dict) else so
    return out


def normalize_chat(raw_legacy: str) -> str:
    """Group similar chat messages by replacing player names / numbers."""
    s = raw_legacy
    if s.startswith('{"server":'):
        return '{"server":...}'
    if "Gold" in s and s.startswith("§6+"):
        return re.sub(r"\d+", "<N>", s)
    if "coins!" in s:
        return "COINS_REWARD"
    return s


def main() -> None:
    os.makedirs(OUT_DIR, exist_ok=True)
    session_idx = -1
    cur_label: Optional[str] = None
    cur_self_eid: Optional[int] = None

    matches: Dict[str, Any] = {}
    all_sounds: Dict[str, Any] = {}
    all_particles: Dict[str, Any] = {}
    all_effects_28: Dict[str, Any] = {}
    all_chat_templates: Dict[str, Dict[str, Any]] = {}
    all_actionbars: Dict[str, Dict[str, Any]] = {}
    all_titles: List[Dict[str, Any]] = []
    all_items_catalog: Dict[str, Dict[str, Any]] = {}
    all_open_windows: List[Dict[str, Any]] = []

    # Scoreboard state per session
    sb_objectives: Dict[str, str] = {}
    sb_scores: Dict[str, Dict[str, int]] = {}
    sb_teams: Dict[str, Dict[str, Any]] = {}
    sb_sidebar: Optional[str] = None

    def snapshot_scoreboard() -> Dict[str, Any]:
        if not sb_sidebar or sb_sidebar not in sb_scores:
            return {}
        title = sb_objectives.get(sb_sidebar, "")
        # Map member -> (prefix, suffix)
        member_team = {}
        for tn, td in sb_teams.items():
            for m in td["members"]:
                member_team[m] = (tn, td["prefix"], td["suffix"])
        lines = []
        for entry, val in sorted(sb_scores[sb_sidebar].items(), key=lambda kv: -kv[1]):
            tn, pref, suff = member_team.get(entry, ("", "", ""))
            full = pref + entry + suff
            lines.append({
                "score": val,
                "team": tn,
                "entry": entry,
                "prefix": pref,
                "suffix": suff,
                "full_raw": full,
                "full_plain": strip_color(full),
            })
        return {"objective": sb_sidebar, "title_raw": title, "title_plain": strip_color(title), "lines": lines}

    # Track player self position & reload/gun traces in Match 1
    self_pos = [0.0, 0.0, 0.0]
    m1_hotbar_snapshots: List[Dict[str, Any]] = []
    m1_xp_trace: List[Dict[str, Any]] = []
    m1_slot_trace: List[Dict[str, Any]] = []
    m1_health_trace: List[Dict[str, Any]] = []
    m1_potion_effects: List[Dict[str, Any]] = []
    m1_window_contents: List[Dict[str, Any]] = []
    pending_open_window: Optional[Dict[str, Any]] = None

    for ts, pid, data, off in iter_mcpr_packets(MCPR, wanted_play_ids=WANTED):
        buf = Buffer(data, off)
        try:
            if pid == 0x01:
                session_idx += 1
                eid = buf.read_int()
                gm = buf.read_ubyte()
                dim = buf.read_byte()
                diff = buf.read_ubyte()
                maxp = buf.read_ubyte()
                lvl = buf.read_string()
                cur_self_eid = eid
                sb_objectives.clear()
                sb_scores.clear()
                sb_teams.clear()
                sb_sidebar = None
                if session_idx in DEAD_END_SESSIONS:
                    cur_label = DEAD_END_SESSIONS[session_idx]
                    matches[cur_label] = {
                        "session_idx": session_idx,
                        "start_ms": ts,
                        "end_ms": ts,
                        "self_eid": eid,
                        "spawn_pos": None,
                        "pos_and_looks": [],
                        "self_pos_bounds": {"min": [1e9, 1e9, 1e9], "max": [-1e9, -1e9, -1e9]},
                        "players": {},
                        "tablist_header_footer": [],
                        "scoreboard_snapshots": [],
                        "rounds": [],
                        "events": [],
                        "game_start_ms": None,
                    }
                else:
                    cur_label = None
                continue

            if cur_label is None:
                continue

            m = matches[cur_label]
            m["end_ms"] = ts

            if pid == 0x05:  # Spawn Position
                m["spawn_pos"] = buf.read_position()

            elif pid == 0x08:  # Player Position And Look
                x = buf.read_double()
                y = buf.read_double()
                z = buf.read_double()
                yaw = buf.read_float()
                pitch = buf.read_float()
                flags = buf.read_byte()
                self_pos = [x, y, z]
                m["pos_and_looks"].append({
                    "ts_ms": ts, "ts": fmt(ts),
                    "x": round(x, 4), "y": round(y, 4), "z": round(z, 4),
                    "yaw": round(yaw, 2), "pitch": round(pitch, 2), "flags": flags,
                })
                for i, v in enumerate(self_pos):
                    m["self_pos_bounds"]["min"][i] = min(m["self_pos_bounds"]["min"][i], v)
                    m["self_pos_bounds"]["max"][i] = max(m["self_pos_bounds"]["max"][i], v)

            elif pid == 0x0C:  # Spawn Player
                eid = buf.read_int() if False else buf.read_varint()
                u = buf.read_uuid()
                x = buf.read_int() / 32.0
                y = buf.read_int() / 32.0
                z = buf.read_int() / 32.0
                if eid == cur_self_eid:
                    self_pos = [x, y, z]
                if u in m["players"]:
                    m["players"][u].setdefault("spawn_pos", [round(x, 3), round(y, 3), round(z, 3)])
                    m["players"][u]["eid"] = eid

            elif pid == 0x15:  # Relative Move
                eid = buf.read_varint()
                if eid == cur_self_eid:
                    self_pos[0] += buf.read_byte() / 32.0
                    self_pos[1] += buf.read_byte() / 32.0
                    self_pos[2] += buf.read_byte() / 32.0
                    for i, v in enumerate(self_pos):
                        m["self_pos_bounds"]["min"][i] = min(m["self_pos_bounds"]["min"][i], v)
                        m["self_pos_bounds"]["max"][i] = max(m["self_pos_bounds"]["max"][i], v)

            elif pid == 0x17:  # Look and Relative Move
                eid = buf.read_varint()
                if eid == cur_self_eid:
                    self_pos[0] += buf.read_byte() / 32.0
                    self_pos[1] += buf.read_byte() / 32.0
                    self_pos[2] += buf.read_byte() / 32.0
                    for i, v in enumerate(self_pos):
                        m["self_pos_bounds"]["min"][i] = min(m["self_pos_bounds"]["min"][i], v)
                        m["self_pos_bounds"]["max"][i] = max(m["self_pos_bounds"]["max"][i], v)

            elif pid == 0x18:  # Entity Teleport
                eid = buf.read_varint()
                if eid == cur_self_eid:
                    self_pos[0] = buf.read_int() / 32.0
                    self_pos[1] = buf.read_int() / 32.0
                    self_pos[2] = buf.read_int() / 32.0
                    for i, v in enumerate(self_pos):
                        m["self_pos_bounds"]["min"][i] = min(m["self_pos_bounds"]["min"][i], v)
                        m["self_pos_bounds"]["max"][i] = max(m["self_pos_bounds"]["max"][i], v)

            elif pid == 0x38:  # Player List Item
                action = buf.read_varint()
                cnt = buf.read_varint()
                if action == 0:
                    for _ in range(cnt):
                        u = buf.read_uuid()
                        name = buf.read_string()
                        pc = buf.read_varint()
                        for _ in range(pc):
                            buf.read_string()
                            buf.read_string()
                            if buf.read_bool():
                                buf.read_string()
                        gm = buf.read_varint()
                        ping = buf.read_varint()
                        disp = chat_json_to_legacy(buf.read_string()) if buf.read_bool() else ""
                        if not name.startswith("§") and len(name) <= 16 and name.isprintable():
                            m["players"][u] = {"name": name, "gm": gm, "disp": disp, "first_ts": fmt(ts)}

            elif pid == 0x47:  # Tablist Header/Footer
                hdr = chat_json_to_legacy(buf.read_string())
                ftr = chat_json_to_legacy(buf.read_string())
                m["tablist_header_footer"].append({"ts": fmt(ts), "header": hdr, "footer": ftr})

            elif pid == 0x02:  # Chat / Actionbar
                raw_json = buf.read_string()
                pos = buf.read_byte()
                leg = chat_json_to_legacy(raw_json)
                plain = strip_color(leg)
                if pos == 2:
                    if leg not in all_actionbars:
                        all_actionbars[leg] = {"plain": plain, "count": 0, "first_ts": fmt(ts), "match": cur_label}
                    all_actionbars[leg]["count"] += 1
                else:
                    norm = normalize_chat(leg)
                    if norm not in all_chat_templates:
                        all_chat_templates[norm] = {
                            "raw": leg, "plain": plain, "count": 0, "first_ts": fmt(ts), "match": cur_label
                        }
                    all_chat_templates[norm]["count"] += 1
                    # Keep non-gold-spam events
                    if not (plain.startswith("+") and "Gold" in plain) and not plain.startswith('{"server":'):
                        m["events"].append({"ts_ms": ts, "ts": fmt(ts), "raw": leg, "plain": plain})

            elif pid == 0x45:  # Title
                act = buf.read_varint()
                rec: Dict[str, Any] = {"ts_ms": ts, "ts": fmt(ts), "match": cur_label, "action": act}
                if act in (0, 1):
                    leg = chat_json_to_legacy(buf.read_string())
                    rec["raw"] = leg
                    rec["plain"] = strip_color(leg)
                    if act == 0 and rec["plain"].startswith("Round "):
                        if rec["plain"] == "Round 1" and m["game_start_ms"] is None:
                            m["game_start_ms"] = ts
                        m["rounds"].append({"round": rec["plain"], "ts_ms": ts, "ts": fmt(ts)})
                        # Capture scoreboard snapshot ~2s after Round 1, Round 10, etc.
                elif act == 2:
                    rec["fadeIn"] = buf.read_int()
                    rec["stay"] = buf.read_int()
                    rec["fadeOut"] = buf.read_int()
                all_titles.append(rec)

            elif pid == 0x3B:  # Scoreboard Objective
                name = buf.read_string()
                mode = buf.read_byte()
                if mode == 0:
                    val = buf.read_string()
                    _tp = buf.read_string()
                    sb_objectives[name] = val
                    sb_scores.setdefault(name, {})
                elif mode == 1:
                    sb_objectives.pop(name, None)
                    sb_scores.pop(name, None)
                elif mode == 2:
                    val = buf.read_string()
                    _tp = buf.read_string()
                    sb_objectives[name] = val

            elif pid == 0x3C:  # Update Score
                sname = buf.read_string()
                act = buf.read_byte()
                oname = buf.read_string()
                if act == 0:
                    val = buf.read_varint()
                    sb_scores.setdefault(oname, {})[sname] = val
                elif act == 1:
                    if oname in sb_scores:
                        sb_scores[oname].pop(sname, None)
                    else:
                        for d in sb_scores.values():
                            d.pop(sname, None)

            elif pid == 0x3D:  # Display Scoreboard
                pos = buf.read_byte()
                name = buf.read_string()
                if pos == 1:
                    sb_sidebar = name

            elif pid == 0x3E:  # Teams
                tname = buf.read_string()
                mode = buf.read_byte()
                if mode == 0:
                    disp = buf.read_string()
                    pref = buf.read_string()
                    suff = buf.read_string()
                    ff = buf.read_byte()
                    nv = buf.read_string()
                    col = buf.read_byte()
                    cnt = buf.read_varint()
                    members = [buf.read_string() for _ in range(cnt)]
                    sb_teams[tname] = {"display": disp, "prefix": pref, "suffix": suff, "members": set(members)}
                elif mode == 1:
                    sb_teams.pop(tname, None)
                elif mode == 2:
                    disp = buf.read_string()
                    pref = buf.read_string()
                    suff = buf.read_string()
                    ff = buf.read_byte()
                    nv = buf.read_string()
                    col = buf.read_byte()
                    td = sb_teams.setdefault(tname, {"display": "", "prefix": "", "suffix": "", "members": set()})
                    td["display"] = disp
                    td["prefix"] = pref
                    td["suffix"] = suff
                    # Take periodic scoreboard snapshots at key moments
                    plain_line = strip_color(pref + suff)
                    if len(m["scoreboard_snapshots"]) < 12:
                        # Capture lobby, R1 start, R5, R10, R20, etc.
                        snaps = m["scoreboard_snapshots"]
                        if not snaps or (ts - snaps[-1]["ts_ms"] > 5000 and (
                            "Map:" in plain_line or "Round 1" == plain_line or "Round 2" == plain_line
                            or "Round 10" == plain_line or "Round 20" == plain_line or "Zombies Left:" in plain_line
                        )):
                            if not snaps or (ts - snaps[-1]["ts_ms"] > 15000) or (len(snaps) < 4 and ts - snaps[-1]["ts_ms"] > 3000):
                                snap = snapshot_scoreboard()
                                if snap and snap.get("lines"):
                                    snap["ts_ms"] = ts
                                    snap["ts"] = fmt(ts)
                                    snaps.append(snap)
                elif mode == 3:
                    cnt = buf.read_varint()
                    members = [buf.read_string() for _ in range(cnt)]
                    td = sb_teams.setdefault(tname, {"display": "", "prefix": "", "suffix": "", "members": set()})
                    td["members"].update(members)
                elif mode == 4:
                    cnt = buf.read_varint()
                    members = [buf.read_string() for _ in range(cnt)]
                    if tname in sb_teams:
                        sb_teams[tname]["members"].difference_update(members)

            elif pid == 0x29:  # Sound Effect
                sname = buf.read_string()
                sx = buf.read_int() / 8.0
                sy = buf.read_int() / 8.0
                sz = buf.read_int() / 8.0
                vol = round(buf.read_float(), 3)
                pitch_raw = buf.read_ubyte()
                pitch = round(pitch_raw / 63.0, 3)
                entry = all_sounds.setdefault(sname, {"count": 0, "vol_pitch": collections.Counter(), "first_ts": fmt(ts), "sample_pos": [sx, sy, sz]})
                entry["count"] += 1
                entry["vol_pitch"][f"v={vol},p={pitch}"] += 1

            elif pid == 0x28:  # Effect (world sound/particle effect)
                eff_id = buf.read_int()
                pos = buf.read_position()
                edata = buf.read_int()
                dis = buf.read_bool()
                key = f"{eff_id}:{edata}"
                e = all_effects_28.setdefault(key, {"effect_id": eff_id, "data": edata, "count": 0, "first_ts": fmt(ts), "sample_pos": pos})
                e["count"] += 1

            elif pid == 0x2A:  # Particle
                part_id = buf.read_int()
                long_d = buf.read_bool()
                px = buf.read_float()
                py = buf.read_float()
                pz = buf.read_float()
                ox = round(buf.read_float(), 3)
                oy = round(buf.read_float(), 3)
                oz = round(buf.read_float(), 3)
                pdata = round(buf.read_float(), 3)
                pcount = buf.read_int()
                extra = []
                if part_id == 36:
                    extra = [buf.read_varint(), buf.read_varint()]
                elif part_id in (37, 38):
                    extra = [buf.read_varint()]
                pname = PARTICLE_NAMES_1_8.get(part_id, f"UNKNOWN_{part_id}")
                e = all_particles.setdefault(pname, {"id": part_id, "count_packets": 0, "variants": collections.Counter(), "first_ts": fmt(ts)})
                e["count_packets"] += 1
                e["variants"][f"cnt={pcount},data={pdata},off=({ox},{oy},{oz}),extra={extra}"] += 1

            elif pid == 0x2D:  # Open Window
                wid = buf.read_ubyte()
                wtype = buf.read_string()
                wtitle = chat_json_to_legacy(buf.read_string())
                wslots = buf.read_ubyte()
                rec = {"ts": fmt(ts), "match": cur_label, "wid": wid, "type": wtype, "title_raw": wtitle, "title_plain": strip_color(wtitle), "slots": wslots}
                all_open_windows.append(rec)
                pending_open_window = rec

            elif pid == 0x30:  # Window Items
                wid = buf.read_ubyte()
                cnt = buf.read_short()
                items = {}
                for slot_idx in range(cnt):
                    s = slot_summary(buf.read_slot())
                    if s is not None:
                        items[slot_idx] = s
                        k = f"{s['id']}:{s.get('name', '')}"
                        if k not in all_items_catalog or (len(str(s)) > len(str(all_items_catalog[k]))):
                            all_items_catalog[k] = {**s, "sample_slot": slot_idx, "sample_wid": wid, "sample_ts": fmt(ts), "match": cur_label}
                if wid == 0 and cur_label == "match1_normal_r29" and len(m1_hotbar_snapshots) < 20:
                    m1_hotbar_snapshots.append({"ts": fmt(ts), "ts_ms": ts, "items": items})
                elif wid != 0 and pending_open_window and pending_open_window["wid"] == wid:
                    m1_window_contents.append({"window": pending_open_window, "items": items})
                    pending_open_window = None

            elif pid == 0x2F:  # Set Slot
                wid = buf.read_byte()
                slot_idx = buf.read_short()
                s = slot_summary(buf.read_slot())
                if s is not None:
                    k = f"{s['id']}:{s.get('name', '')}"
                    if k not in all_items_catalog or (len(str(s)) > len(str(all_items_catalog[k]))):
                        all_items_catalog[k] = {**s, "sample_slot": slot_idx, "sample_wid": wid, "sample_ts": fmt(ts), "match": cur_label}
                # Record a clean firing & reloading window from Match 1 (01:02 to 01:22 = Round 1 pistol combat!)
                if cur_label == "match1_normal_r29" and 62000 <= ts <= 82000 and wid == 0:
                    m1_slot_trace.append({"ts_ms": ts, "ts": fmt(ts), "slot": slot_idx, "item": s})
                # Also capture Rifle combat around 05:10-05:25
                if cur_label == "match1_normal_r29" and 310000 <= ts <= 325000 and wid == 0:
                    m1_slot_trace.append({"ts_ms": ts, "ts": fmt(ts), "slot": slot_idx, "item": s})

            elif pid == 0x1F:  # Set Experience
                bar = round(buf.read_float(), 4)
                lvl = buf.read_varint()
                tot = buf.read_varint()
                if cur_label == "match1_normal_r29" and (62000 <= ts <= 82000 or 310000 <= ts <= 325000):
                    m1_xp_trace.append({"ts_ms": ts, "ts": fmt(ts), "bar": bar, "level": lvl, "total": tot})

            elif pid == 0x06:  # Update Health
                hp = round(buf.read_float(), 2)
                food = buf.read_varint()
                sat = round(buf.read_float(), 2)
                if cur_label == "match1_normal_r29" and len(m1_health_trace) < 40:
                    m1_health_trace.append({"ts": fmt(ts), "hp": hp, "food": food, "sat": sat})

            elif pid == 0x1D:  # Entity Effect
                eid = buf.read_varint()
                eff = buf.read_byte()
                amp = buf.read_byte()
                dur = buf.read_varint()
                hide = buf.read_bool()
                if cur_label == "match1_normal_r29" and eid == cur_self_eid:
                    m1_potion_effects.append({"ts": fmt(ts), "effect": eff, "amp": amp, "dur": dur, "hide": hide})

        except Exception as e:
            print(f"WARN pid=0x{pid:02x} ts={ts}: {e}", file=sys.stderr)

    # Convert counters for JSON
    sounds_out = {}
    for k, v in sorted(all_sounds.items(), key=lambda kv: -kv[1]["count"]):
        sounds_out[k] = {
            "count": v["count"],
            "first_ts": v["first_ts"],
            "top_vol_pitch": v["vol_pitch"].most_common(8),
        }
    particles_out = {}
    for k, v in sorted(all_particles.items(), key=lambda kv: -kv[1]["count_packets"]):
        particles_out[k] = {
            "id": v["id"],
            "count_packets": v["count_packets"],
            "first_ts": v["first_ts"],
            "top_variants": v["variants"].most_common(6),
        }

    with open(f"{OUT_DIR}/overview_and_ui.json", "w") as f:
        json.dump(
            {
                "matches": matches,
                "sounds": sounds_out,
                "effects_0x28": all_effects_28,
                "particles": particles_out,
                "chat_templates": all_chat_templates,
                "actionbars": all_actionbars,
                "titles": all_titles,
                "items_catalog": all_items_catalog,
                "open_windows": all_open_windows,
                "window_contents": m1_window_contents,
                "m1_hotbar_snapshots": m1_hotbar_snapshots,
                "m1_slot_trace": m1_slot_trace,
                "m1_xp_trace": m1_xp_trace,
                "m1_health_trace": m1_health_trace,
                "m1_potion_effects": m1_potion_effects,
            },
            f,
            indent=2,
            ensure_ascii=False,
        )
    print("Wrote overview_and_ui.json successfully.")
    print(f"  Sounds: {len(sounds_out)}, Particles: {len(particles_out)}, Chat templates: {len(all_chat_templates)}")
    print(f"  Actionbars: {len(all_actionbars)}, Items: {len(all_items_catalog)}, Open windows: {len(all_open_windows)}")


if __name__ == "__main__":
    main()
