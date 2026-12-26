"""Summarize all server/game sessions in the MCPR replay."""

from __future__ import annotations

import json
from mcpr_parser import Buffer, chat_json_to_legacy, iter_mcpr_packets, strip_color

MCPR = "/home/hqt/projects/minecraft-hypixel-zombies/20261226-165344Z_jp-tyo1_23aa6c978_Elpro2012_p47_449bafa0312c.mcpr.zip"


def fmt(ms: int) -> str:
    s = ms / 1000.0
    return f"{int(s // 60):02d}:{s % 60:06.3f}"


def main() -> None:
    sessions = []
    cur = None

    for ts, pid, data, off in iter_mcpr_packets(MCPR, wanted_play_ids={0x01, 0x02, 0x45, 0x38}):
        buf = Buffer(data, off)
        if pid == 0x01:
            eid = buf.read_int()
            cur = {
                "start": ts,
                "end": ts,
                "eid": eid,
                "locraw": None,
                "rounds": [],
                "events": [],
                "players": set(),
            }
            sessions.append(cur)
        elif cur is not None:
            cur["end"] = ts
            if pid == 0x02:
                raw = buf.read_string()
                pos = buf.read_byte()
                if pos != 2:
                    txt = strip_color(chat_json_to_legacy(raw))
                    if txt.startswith('{"server":'):
                        try:
                            cur["locraw"] = json.loads(txt)
                        except Exception:
                            pass
                    elif any(
                        k in txt
                        for k in (
                            "has joined",
                            "Game Over",
                            "You Win",
                            "WIN",
                            "survived",
                            "Round ",
                            "opened ",
                            "activated the Power",
                            "Team Machine",
                            "Ultimate",
                            "You purchased",
                            "Difficulty",
                            "Mode:",
                            "You won",
                            "defeated",
                            "knocked down",
                            "revived",
                            "Lucky Chest",
                            "Zombie Kills",
                            "Congratulations",
                        )
                    ):
                        cur["events"].append((fmt(ts), txt))
            elif pid == 0x45:
                act = buf.read_varint()
                if act in (0, 1):
                    txt = strip_color(chat_json_to_legacy(buf.read_string()))
                    if txt and (
                        txt.startswith("Round ")
                        or any(k in txt for k in ("Game Over", "Win", "WIN", "Victory", "Defeat", "Over", "Zombies"))
                    ):
                        cur["rounds"].append((fmt(ts), "T" if act == 0 else "S", txt))

    for i, s in enumerate(sessions):
        dur = (s["end"] - s["start"]) / 1000.0
        st, en, eid, loc = fmt(s["start"]), fmt(s["end"]), s["eid"], s["locraw"]
        print(f"=== Session {i} [{st} -> {en}] ({dur:.1f}s) eid={eid} locraw={loc} ===")
        if s["rounds"]:
            print(f"  Rounds/Titles ({len(s['rounds'])}):")
            for r in s["rounds"]:
                print(f"    {r[0]} [{r[1]}] {r[2]}")
        if s["events"]:
            print(f"  Notable Events ({len(s['events'])} total):")
            for ev in s["events"][:20]:
                print(f"    {ev[0]}: {ev[1]}")
            if len(s["events"]) > 20:
                print(f"    ... ({len(s['events']) - 30} omitted) ...")
                for ev in s["events"][-10:]:
                    print(f"    {ev[0]}: {ev[1]}")


if __name__ == "__main__":
    main()
