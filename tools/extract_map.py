"""Extract Dead End 1.8 chunks, tile entities, door/window dynamic block footprints, and prototype .zmap.gz snapshot."""

from __future__ import annotations

import collections
import gzip
import json
import os
import struct
import sys
from typing import Any, Dict, List, Optional, Set, Tuple

from mcpr_parser import Buffer, chat_json_to_legacy, iter_mcpr_packets, strip_color

MCPR = "/home/hqt/projects/minecraft-hypixel-zombies/20261226-165344Z_jp-tyo1_23aa6c978_Elpro2012_p47_449bafa0312c.mcpr.zip"
OUT_RAW = "/home/hqt/projects/minecraft-hypixel-zombies/docs/replay/_raw"
OUT_ZMAP = "/home/hqt/projects/minecraft-hypixel-zombies/docs/replay/dead_end_world.zmap.gz"

DEAD_END_SESSIONS = {5: "match1_normal_r29", 7: "match2_hard_r14", 9: "match3_normal_r25"}

WANTED = {
    0x01,  # Join Game
    0x02,  # Chat (for door opens / power switch correlation)
    0x0E,  # Spawn Object (ItemFrames = 71)
    0x10,  # Spawn Painting
    0x1C,  # Entity Metadata (ItemFrame item)
    0x21,  # Chunk Data
    0x22,  # Multi Block Change
    0x23,  # Block Change
    0x24,  # Block Action (Chests!)
    0x26,  # Map Chunk Bulk
    0x33,  # Update Sign
    0x35,  # Update Block Entity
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


def parse_chunk_sections(raw: bytes, bitmask: int, ground_up: bool, has_sky: bool) -> Tuple[Dict[int, List[int]], Optional[bytes]]:
    """Parse 1.8 chunk raw data into {section_y: list_of_4096_uint16}, biomes."""
    set_bits = [s for s in range(16) if (bitmask >> s) & 1]
    n = len(set_bits)
    pos = 0
    sections: Dict[int, List[int]] = {}
    for s in set_bits:
        vals = list(struct.unpack_from("<4096H", raw, pos))
        pos += 8192
        sections[s] = vals
    # Skip block light (2048 * n) and sky light (2048 * n if has_sky)
    pos += 2048 * n
    if has_sky:
        pos += 2048 * n
    biomes = None
    if ground_up and pos + 256 <= len(raw):
        biomes = raw[pos:pos + 256]
    return sections, biomes


def main() -> None:
    os.makedirs(OUT_RAW, exist_ok=True)
    session_idx = -1
    cur_label: Optional[str] = None

    # Per-match live world state: (cx, cz) -> {sec_y: list[4096]}
    cur_world: Dict[Tuple[int, int], Dict[int, List[int]]] = {}
    cur_biomes: Dict[Tuple[int, int], bytes] = {}
    # Earliest chunk snapshot per match (before any block changes in that match):
    match_initial_chunks: Dict[str, Dict[Tuple[int, int], Dict[int, List[int]]]] = {v: {} for v in DEAD_END_SESSIONS.values()}
    match_initial_biomes: Dict[str, Dict[Tuple[int, int], bytes]] = {v: {} for v in DEAD_END_SESSIONS.values()}
    match_chunk_load_ts: Dict[str, Dict[Tuple[int, int], int]] = {v: {} for v in DEAD_END_SESSIONS.values()}

    # Track all block changes with timestamps & before/after states!
    block_changes: List[Dict[str, Any]] = []
    door_events: List[Dict[str, Any]] = []
    power_events: List[Dict[str, Any]] = []
    chest_actions: Dict[Tuple[int, int, int], Dict[str, Any]] = {}
    signs: Dict[Tuple[int, int, int], Dict[str, Any]] = {}
    block_entities: Dict[Tuple[int, int, int], Dict[str, Any]] = {}
    item_frames: Dict[int, Dict[str, Any]] = {}
    paintings: Dict[Tuple[int, int, int], Dict[str, Any]] = {}

    def get_block(x: int, y: int, z: int) -> Optional[int]:
        if y < 0 or y >= 256:
            return None
        cx, cz = x >> 4, z >> 4
        sy = y >> 4
        ch = cur_world.get((cx, cz))
        if not ch or sy not in ch:
            return 0
        idx = ((y & 15) << 8) | ((z & 15) << 4) | (x & 15)
        return ch[sy][idx]

    def set_block(x: int, y: int, z: int, state: int) -> None:
        if y < 0 or y >= 256:
            return
        cx, cz = x >> 4, z >> 4
        sy = y >> 4
        ch = cur_world.setdefault((cx, cz), {})
        if sy not in ch:
            ch[sy] = [0] * 4096
        idx = ((y & 15) << 8) | ((z & 15) << 4) | (x & 15)
        ch[sy][idx] = state

    def record_chunk(ts: int, cx: int, cz: int, sections: Dict[int, List[int]], biomes: Optional[bytes], ground_up: bool) -> None:
        key = (cx, cz)
        if ground_up and not sections:
            # Unload chunk
            cur_world.pop(key, None)
            return
        if ground_up:
            cur_world[key] = {s: list(arr) for s, arr in sections.items()}
            if biomes is not None:
                cur_biomes[key] = biomes
        else:
            ch = cur_world.setdefault(key, {})
            for s, arr in sections.items():
                ch[s] = list(arr)
        # Save earliest snapshot in this match
        assert cur_label is not None
        if key not in match_initial_chunks[cur_label]:
            match_initial_chunks[cur_label][key] = {s: list(arr) for s, arr in sections.items()}
            if biomes is not None:
                match_initial_biomes[cur_label][key] = biomes
            match_chunk_load_ts[cur_label][key] = ts

    for ts, pid, data, off in iter_mcpr_packets(MCPR, wanted_play_ids=WANTED):
        buf = Buffer(data, off)
        try:
            if pid == 0x01:
                session_idx += 1
                cur_world.clear()
                cur_biomes.clear()
                cur_label = DEAD_END_SESSIONS.get(session_idx)
                continue

            if cur_label is None:
                continue

            if pid == 0x02:
                raw = buf.read_string()
                pos_b = buf.read_byte()
                if pos_b != 2:
                    txt = strip_color(chat_json_to_legacy(raw))
                    if " opened " in txt and txt.endswith("!"):
                        door_events.append({"match": cur_label, "ts_ms": ts, "ts": fmt(ts), "text": txt})
                    elif "activated the Power!" in txt:
                        power_events.append({"match": cur_label, "ts_ms": ts, "ts": fmt(ts), "text": txt})

            elif pid == 0x21:  # Chunk Data
                cx = buf.read_int()
                cz = buf.read_int()
                ground_up = buf.read_bool()
                bitmask = buf.read_ushort()
                size = buf.read_varint()
                raw = buf.read_bytes(size)
                n_sec = bin(bitmask).count("1")
                expected_sky = n_sec * (8192 + 2048 + 2048) + (256 if ground_up else 0)
                has_sky = (size == expected_sky)
                sections, biomes = parse_chunk_sections(raw, bitmask, ground_up, has_sky)
                record_chunk(ts, cx, cz, sections, biomes, ground_up)

            elif pid == 0x26:  # Map Chunk Bulk
                sky = buf.read_bool()
                cnt = buf.read_varint()
                metas = []
                for _ in range(cnt):
                    cx = buf.read_int()
                    cz = buf.read_int()
                    bm = buf.read_ushort()
                    metas.append((cx, cz, bm))
                for cx, cz, bm in metas:
                    n_sec = bin(bm).count("1")
                    chunk_bytes = n_sec * (8192 + 2048 + (2048 if sky else 0)) + 256
                    raw = buf.read_bytes(chunk_bytes)
                    sections, biomes = parse_chunk_sections(raw, bm, True, sky)
                    record_chunk(ts, cx, cz, sections, biomes, True)

            elif pid == 0x23:  # Block Change
                x, y, z = buf.read_position()
                new_state = buf.read_varint()
                old_state = get_block(x, y, z)
                set_block(x, y, z, new_state)
                if old_state != new_state:
                    block_changes.append({
                        "match": cur_label, "ts_ms": ts, "ts": fmt(ts),
                        "pos": [x, y, z], "old": old_state, "new": new_state,
                    })

            elif pid == 0x22:  # Multi Block Change
                cx = buf.read_int()
                cz = buf.read_int()
                cnt = buf.read_varint()
                for _ in range(cnt):
                    hp = buf.read_ubyte()
                    y = buf.read_ubyte()
                    new_state = buf.read_varint()
                    x = (cx << 4) | ((hp >> 4) & 0xF)
                    z = (cz << 4) | (hp & 0xF)
                    old_state = get_block(x, y, z)
                    set_block(x, y, z, new_state)
                    if old_state != new_state:
                        block_changes.append({
                            "match": cur_label, "ts_ms": ts, "ts": fmt(ts),
                            "pos": [x, y, z], "old": old_state, "new": new_state,
                        })

            elif pid == 0x24:  # Block Action
                pos = buf.read_position()
                b1 = buf.read_ubyte()
                b2 = buf.read_ubyte()
                btype = buf.read_varint()
                e = chest_actions.setdefault(pos, {"pos": list(pos), "block_type": btype, "count": 0, "first_ts": fmt(ts), "match": cur_label})
                e["count"] += 1

            elif pid == 0x33:  # Update Sign
                pos = buf.read_position()
                lines_raw = [chat_json_to_legacy(buf.read_string()) for _ in range(4)]
                lines_plain = [strip_color(l) for l in lines_raw]
                if any(lines_plain):
                    signs[pos] = {"pos": list(pos), "lines_raw": lines_raw, "lines_plain": lines_plain, "match": cur_label}

            elif pid == 0x35:  # Update Block Entity
                pos = buf.read_position()
                action = buf.read_ubyte()
                nbt = sanitize_nbt(buf.read_nbt())
                if pos not in block_entities:
                    block_entities[pos] = {"pos": list(pos), "action": action, "nbt": nbt, "match": cur_label}

            elif pid == 0x0E:  # Spawn Object (ItemFrame = 71)
                eid = buf.read_varint()
                otype = buf.read_byte()
                if otype == 71:
                    x = buf.read_int() / 32.0
                    y = buf.read_int() / 32.0
                    z = buf.read_int() / 32.0
                    pitch = buf.read_byte()
                    yaw = buf.read_byte()
                    facing = buf.read_int()
                    item_frames[eid] = {"eid": eid, "pos": [x, y, z], "facing": facing, "match": cur_label, "item": None}

            elif pid == 0x1C:  # Entity Metadata for ItemFrames
                eid = buf.read_varint()
                if eid in item_frames:
                    meta = buf.read_entity_metadata()
                    if 8 in meta:
                        item_frames[eid]["item"] = sanitize_nbt(meta[8][1])
                    if 9 in meta:
                        item_frames[eid]["rotation"] = meta[9][1]

            elif pid == 0x10:  # Spawn Painting
                eid = buf.read_varint()
                title = buf.read_string()
                pos = buf.read_position()
                direction = buf.read_ubyte()
                paintings[pos] = {"pos": list(pos), "title": title, "direction": direction, "match": cur_label}

        except Exception as e:
            print(f"WARN pid=0x{pid:02x} ts={ts}: {e}", file=sys.stderr)

    # Merge initial chunks across all 3 matches!
    # Check if chunks match between Match 1, Match 2, Match 3 and pick the earliest-relative-to-match-start version!
    all_chunk_keys: Set[Tuple[int, int]] = set()
    for d in match_initial_chunks.values():
        all_chunk_keys.update(d.keys())

    merged_chunks: Dict[Tuple[int, int], Dict[int, List[int]]] = {}
    merged_biomes: Dict[Tuple[int, int], bytes] = {}
    chunk_diffs_between_matches = []

    # Sort matches by preference: pick chunk loaded earliest relative to match start (or Match 1 -> Match 2 -> Match 3)
    match_starts = {
        "match1_normal_r29": 31650,
        "match2_hard_r14": 2020958,
        "match3_normal_r25": 2956096,
    }
    for key in sorted(all_chunk_keys):
        candidates = []
        for ml in ("match1_normal_r29", "match2_hard_r14", "match3_normal_r25"):
            if key in match_initial_chunks[ml]:
                rel = match_chunk_load_ts[ml][key] - match_starts[ml]
                candidates.append((rel, ml))
        candidates.sort()
        best_rel, best_ml = candidates[0]
        merged_chunks[key] = match_initial_chunks[best_ml][key]
        merged_biomes[key] = match_initial_biomes[best_ml].get(key, bytes([1] * 256))
        # Check if any other match had differences in this chunk
        if len(candidates) > 1:
            base = merged_chunks[key]
            for _, other_ml in candidates[1:]:
                other = match_initial_chunks[other_ml][key]
                diff_cnt = 0
                for sy in set(base.keys()) | set(other.keys()):
                    a = base.get(sy)
                    b = other.get(sy)
                    if a is None or b is None:
                        diff_cnt += sum(1 for v in (a or b) if v != 0)
                    else:
                        for i in range(4096):
                            if a[i] != b[i]:
                                diff_cnt += 1
                if diff_cnt > 0:
                    chunk_diffs_between_matches.append({"chunk": list(key), "best": best_ml, "other": other_ml, "diff_blocks": diff_cnt})

    # Compute exact non-air bounding box and block palette across merged_chunks
    min_x = min_y = min_z = 10**9
    max_x = max_y = max_z = -10**9
    non_air_total = 0
    block_palette = collections.Counter()
    # Also find all chests (54, 146), signs (63, 68), buttons (77, 143), levers (69), iron doors (71), wood doors (64), slabs, fences, ender chests (130), brewing stands (117), enchantment tables (116), beacons (138), skulls (144)
    interesting_ids = {54, 63, 68, 69, 77, 116, 117, 130, 138, 143, 144, 146, 154}
    interesting_blocks: Dict[int, List[List[int]]] = collections.defaultdict(list)

    for (cx, cz), secs in merged_chunks.items():
        bx0 = cx << 4
        bz0 = cz << 4
        for sy, arr in secs.items():
            by0 = sy << 4
            for idx, state in enumerate(arr):
                if state == 0:
                    continue
                non_air_total += 1
                bid = state >> 4
                bdata = state & 0xF
                block_palette[bid] += 1
                x = bx0 + (idx & 15)
                z = bz0 + ((idx >> 4) & 15)
                y = by0 + (idx >> 8)
                if x < min_x: min_x = x
                if x > max_x: max_x = x
                if y < min_y: min_y = y
                if y > max_y: max_y = y
                if z < min_z: min_z = z
                if z > max_z: max_z = z
                if bid in interesting_ids:
                    interesting_blocks[bid].append([x, y, z, bdata])

    # Correlate block changes with door events (within +/- 1500 ms of door event!)
    door_footprints = []
    for ev in door_events:
        ets = ev["ts_ms"]
        em = ev["match"]
        nearby = [
            bc for bc in block_changes
            if bc["match"] == em and abs(bc["ts_ms"] - ets) <= 1500
        ]
        door_footprints.append({
            **ev,
            "changed_blocks_count": len(nearby),
            "blocks": nearby,
        })

    # Correlate block changes with power switch events
    power_footprints = []
    for ev in power_events:
        ets = ev["ts_ms"]
        em = ev["match"]
        nearby = [
            bc for bc in block_changes
            if bc["match"] == em and abs(bc["ts_ms"] - ets) <= 2000
        ]
        power_footprints.append({
            **ev,
            "changed_blocks_count": len(nearby),
            "blocks": nearby,
        })

    # Identify window barricade blocks: positions that toggle multiple times (e.g. wood slabs/planks/fences <-> air)
    pos_history: Dict[Tuple[int, int, int], List[Dict[str, Any]]] = collections.defaultdict(list)
    for bc in block_changes:
        pos_history[tuple(bc["pos"])].append(bc)

    toggling_blocks = []
    for pos, hist in sorted(pos_history.items()):
        states = set()
        for h in hist:
            states.add(h["old"])
            states.add(h["new"])
        # Check if it toggles (changes >= 2 times in a single match) or involves wooden slabs (126)/planks (5)/fences (85)
        match_counts = collections.Counter(h["match"] for h in hist)
        if max(match_counts.values()) >= 2 or any((s >> 4) in (5, 85, 126, 188, 189, 190, 191, 192) for s in states if s is not None):
            toggling_blocks.append({
                "pos": list(pos),
                "total_changes": len(hist),
                "per_match": dict(match_counts),
                "states_seen": sorted([s for s in states if s is not None]),
                "first_change": hist[0],
            })

    # Write prototype .zmap.gz snapshot!
    # Format:
    #   magic "ZMAP" (4B)
    #   version uint16 = 1
    #   chunk_count int32
    #   For each chunk:
    #     cx int32, cz int32, section_mask uint16, biomes 256B
    #     For each set bit s in section_mask: 4096 * uint16 big-endian (blockId << 4 | data)
    non_empty_chunks = []
    for (cx, cz), secs in sorted(merged_chunks.items()):
        mask = 0
        kept_secs = []
        for s in range(16):
            arr = secs.get(s)
            if arr and any(v != 0 for v in arr):
                mask |= (1 << s)
                kept_secs.append(arr)
        if mask != 0:
            non_empty_chunks.append((cx, cz, mask, merged_biomes[(cx, cz)], kept_secs))

    with gzip.open(OUT_ZMAP, "wb", compresslevel=9) as gz:
        gz.write(b"ZMAP")
        gz.write(struct.pack(">Hi", 1, len(non_empty_chunks)))
        for cx, cz, mask, biomes, kept_secs in non_empty_chunks:
            gz.write(struct.pack(">iiH", cx, cz, mask))
            gz.write(biomes if len(biomes) == 256 else bytes([1] * 256))
            for arr in kept_secs:
                gz.write(struct.pack(">4096H", *arr))

    zmap_size = os.path.getsize(OUT_ZMAP)

    # Deduplicate item frames by rounded pos
    unique_item_frames = {}
    for fr in item_frames.values():
        k = tuple(round(v, 2) for v in fr["pos"])
        if k not in unique_item_frames or (fr["item"] and not unique_item_frames[k]["item"]):
            unique_item_frames[k] = fr

    with open(f"{OUT_RAW}/map_analysis.json", "w") as f:
        json.dump(
            {
                "chunks_per_match": {k: len(v) for k, v in match_initial_chunks.items()},
                "merged_chunks_total": len(merged_chunks),
                "non_empty_chunks": len(non_empty_chunks),
                "chunk_bounds": {
                    "min_cx": min(c[0] for c in merged_chunks),
                    "max_cx": max(c[0] for c in merged_chunks),
                    "min_cz": min(c[1] for c in merged_chunks),
                    "max_cz": max(c[1] for c in merged_chunks),
                },
                "non_air_bounds": {"min": [min_x, min_y, min_z], "max": [max_x, max_y, max_z]},
                "non_air_blocks_total": non_air_total,
                "zmap_path": OUT_ZMAP,
                "zmap_size_bytes": zmap_size,
                "chunk_diffs_between_matches": chunk_diffs_between_matches,
                "block_palette_top50": block_palette.most_common(50),
                "interesting_blocks_counts": {str(k): len(v) for k, v in interesting_blocks.items()},
                "interesting_blocks": {str(k): v for k, v in interesting_blocks.items()},
                "signs": list(signs.values()),
                "block_entities_count": len(block_entities),
                "block_entities": list(block_entities.values()),
                "chest_actions": list(chest_actions.values()),
                "item_frames": list(unique_item_frames.values()),
                "paintings": list(paintings.values()),
                "total_block_changes": len(block_changes),
                "door_footprints": door_footprints,
                "power_footprints": power_footprints,
                "toggling_blocks_count": len(toggling_blocks),
                "toggling_blocks": toggling_blocks,
            },
            f,
            indent=2,
            ensure_ascii=False,
        )

    print(f"Wrote map_analysis.json and {OUT_ZMAP} ({zmap_size:,} bytes)")
    print(f"  Merged chunks: {len(merged_chunks)} (non-empty: {len(non_empty_chunks)}), non-air blocks: {non_air_total:,}")
    print(f"  Bounds: ({min_x},{min_y},{min_z}) -> ({max_x},{max_y},{max_z})")
    print(f"  Signs: {len(signs)}, BlockEntities: {len(block_entities)}, ItemFrames: {len(unique_item_frames)}, Paintings: {len(paintings)}")
    print(f"  Total block changes: {len(block_changes)}, Door events: {len(door_footprints)}, Toggling blocks: {len(toggling_blocks)}")


if __name__ == "__main__":
    main()
