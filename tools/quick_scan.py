"""Quick triage scan of the .mcpr.zip replay to identify map(s), sessions, rounds, chat, titles, scoreboard."""

from __future__ import annotations

import collections
import sys
from mcpr_parser import (
    Buffer,
    chat_json_to_legacy,
    iter_mcpr_packets,
    strip_color,
)

MCPR = "/home/hqt/projects/minecraft-hypixel-zombies/20261226-165344Z_jp-tyo1_23aa6c978_Elpro2012_p47_449bafa0312c.mcpr.zip"

WANTED = {
    0x01,  # Join Game
    0x02,  # Chat Message
    0x07,  # Respawn
    0x08,  # Player Position And Look
    0x38,  # Player List Item
    0x3B,  # Scoreboard Objective
    0x3C,  # Update Score
    0x3D,  # Display Scoreboard
    0x3E,  # Teams
    0x45,  # Title
    0x47,  # Player List Header And Footer
}


def fmt_ts(ms: int) -> str:
    s = ms / 1000.0
    m = int(s // 60)
    rem = s - m * 60
    return f"{m:02d}:{rem:06.3f}"


def main() -> None:
    pkt_counts = collections.Counter()
    joins = []
    respawns = []
    chats = []
    actionbars = []
    titles = []
    objectives = []
    teams = {}
    scores = {}
    players_seen = {}

    for ts, pid, data, off in iter_mcpr_packets(MCPR, wanted_play_ids=WANTED):
        pkt_counts[pid] += 1
        buf = Buffer(data, off)
        try:
            if pid == 0x01:  # Join Game
                eid = buf.read_int()
                gm = buf.read_ubyte()
                dim = buf.read_byte()
                diff = buf.read_ubyte()
                maxp = buf.read_ubyte()
                lvl = buf.read_string()
                joins.append((ts, eid, gm, dim, diff, maxp, lvl))
            elif pid == 0x07:  # Respawn
                dim = buf.read_int()
                diff = buf.read_ubyte()
                gm = buf.read_ubyte()
                lvl = buf.read_string()
                respawns.append((ts, dim, diff, gm, lvl))
            elif pid == 0x02:  # Chat
                raw = buf.read_string()
                pos = buf.read_byte()
                text = chat_json_to_legacy(raw)
                if pos == 2:
                    if len(actionbars) < 30 or text != actionbars[-1][1]:
                        actionbars.append((ts, text))
                else:
                    chats.append((ts, pos, text))
            elif pid == 0x45:  # Title
                action = buf.read_varint()
                if action in (0, 1):
                    txt = chat_json_to_legacy(buf.read_string())
                    titles.append((ts, "TITLE" if action == 0 else "SUBTITLE", txt))
            elif pid == 0x3B:  # Scoreboard Objective
                name = buf.read_string()
                mode = buf.read_byte()
                val = buf.read_string() if mode in (0, 2) else ""
                objectives.append((ts, name, mode, val))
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
                    teams[tname] = (pref, suff, members)
                elif mode == 2:
                    disp = buf.read_string()
                    pref = buf.read_string()
                    suff = buf.read_string()
                    ff = buf.read_byte()
                    nv = buf.read_string()
                    col = buf.read_byte()
                    old = teams.get(tname, ("", "", []))
                    teams[tname] = (pref, suff, old[2])
                    # Record notable scoreboard lines
                    line = strip_color(pref + suff)
                    if any(k in line for k in ("Round", "Map", "Dead End", "Bad Blood", "Alien", "Prison", "Zombies Left", "Time")):
                        scores.setdefault(tname, [])
                        if not scores[tname] or scores[tname][-1][1] != line:
                            scores[tname].append((ts, line))
                elif mode == 3:
                    cnt = buf.read_varint()
                    members = [buf.read_string() for _ in range(cnt)]
                    old = teams.get(tname, ("", "", []))
                    teams[tname] = (old[0], old[1], old[2] + members)
            elif pid == 0x38:  # Player List Item
                action = buf.read_varint()
                cnt = buf.read_varint()
                if action == 0:
                    for _ in range(cnt):
                        u = buf.read_uuid()
                        name = buf.read_string()
                        pcount = buf.read_varint()
                        for _ in range(pcount):
                            _pn = buf.read_string()
                            _pv = buf.read_string()
                            if buf.read_bool():
                                _ps = buf.read_string()
                        gm = buf.read_varint()
                        ping = buf.read_varint()
                        has_disp = buf.read_bool()
                        disp = chat_json_to_legacy(buf.read_string()) if has_disp else ""
                        if not name.startswith("§") and len(name) <= 16:
                            players_seen[u] = (ts, name, disp)
        except Exception as e:
            print(f"WARN parse err pid=0x{pid:02x} ts={ts}: {e}", file=sys.stderr)

    print("=== PACKET COUNTS (filtered) ===")
    for k, v in sorted(pkt_counts.items()):
        print(f"  0x{k:02x}: {v}")

    print("\n=== JOINS ===")
    for j in joins:
        print(f"  [{fmt_ts(j[0])}] eid={j[1]} gm={j[2]} dim={j[3]} diff={j[4]} maxp={j[5]} lvl={j[6]}")

    print("\n=== RESPAWNS ===")
    for r in respawns:
        print(f"  [{fmt_ts(r[0])}] dim={r[1]} diff={r[2]} gm={r[3]} lvl={r[4]}")

    print("\n=== SCOREBOARD OBJECTIVES ===")
    for o in objectives[:50]:
        print(f"  [{fmt_ts(o[0])}] name={o[1]!r} mode={o[2]} val={strip_color(o[3])!r} raw={o[3]!r}")

    print("\n=== TITLES ===")
    for t in titles[:80]:
        print(f"  [{fmt_ts(t[0])}] {t[1]}: {strip_color(t[2])!r} (raw={t[2]!r})")

    print(f"\n=== CHAT MESSAGES (total {len(chats)}) ===")
    for ts, pos, txt in chats[:150]:
        print(f"  [{fmt_ts(ts)}] (pos={pos}) {strip_color(txt)}")
    if len(chats) > 150:
        print(f"  ... ({len(chats) - 150} more) ...")
        for ts, pos, txt in chats[-50:]:
            print(f"  [{fmt_ts(ts)}] (pos={pos}) {strip_color(txt)}")

    print("\n=== NOTABLE SCOREBOARD TEAM UPDATES ===")
    for tname, hist in sorted(scores.items()):
        print(f"  team={tname}: {len(hist)} changes, first={hist[0]}, last={hist[-1]}")
        for item in hist[:10]:
            print(f"    [{fmt_ts(item[0])}] {item[1]}")
        if len(hist) > 10:
            print(f"    ... last 5:")
            for item in hist[-5:]:
                print(f"    [{fmt_ts(item[0])}] {item[1]}")

    print(f"\n=== UNIQUE ACTIONBARS (total {len(actionbars)}, first 15) ===")
    for ts, txt in actionbars[:15]:
        print(f"  [{fmt_ts(ts)}] {strip_color(txt)}")


if __name__ == "__main__":
    main()
