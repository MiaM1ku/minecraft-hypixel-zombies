# Dead End Replay Overview

This document summarizes the Minecraft 1.8.9 (protocol 47) ReplayMod capture `20261226-165344Z_jp-tyo1_23aa6c978_Elpro2012_p47_449bafa0312c.mcpr.zip` recorded by player `Elpro2012`.

## Recording Metadata

| Field | Value |
|---|---|
| File | `20261226-165344Z_jp-tyo1_23aa6c978_Elpro2012_p47_449bafa0312c.mcpr.zip` |
| Format | MCPR v14 (`recording.tmcpr` uncompressed size: 536,881,500 bytes) |
| Minecraft version | 1.8.9 (protocol 47) |
| Recorder | `Elpro2012` (`selfId: 1584`, generator: `transit-ng`) |
| Server | `mc.hypixel.net:25565` (connected via proxy `fisproxy.org`) |
| Total duration | 4,670,340 ms (77m 50.34s) |
| Map | **Dead End** (`mode: ZOMBIES_DEAD_END`, `gametype: ARCADE`) |

## Session Timeline

The capture contains 10 `Join Game` (`0x01`) server transitions: lobby hops, one 10.5s aborted Bad Blood pre-game lobby visit, and three full Dead End matches.

| Session | Time Range | Duration | Server | Mode / Map | Outcome |
|---|---|---|---|---|---|
| 0–1 | `00:00.000`–`00:10.031` | 10.0s | `dynamiclobby26B` | Main Lobby (`lobby5`) | Switched language to English |
| 2 | `00:10.103`–`00:16.260` | 6.2s | `dynamiclobby1F` | Arcade Lobby (`arcadelobby3`) | Queued Zombies |
| 3 | `00:16.347`–`00:26.871` | 10.5s | `mini9CD` | `ZOMBIES_BAD_BLOOD` (`Bad Blood`) | Left lobby (`1/4`), no game started |
| 4 | `00:26.957`–`00:31.611` | 4.7s | `dynamiclobby1F` | Arcade Lobby (`arcadelobby3`) | Re-queued Dead End |
| **5 (Match 1)** | `00:31.650`–`33:35.981` | **33m 04.3s** | `mini73AC` | **Dead End (Normal)** | **Round 29 Game Over** (32:37 in-game) |
| 6 | `33:36.080`–`33:40.892` | 4.8s | `dynamiclobby1F` | Arcade Lobby (`arcadelobby3`) | Re-queued Dead End |
| **7 (Match 2)** | `33:40.958`–`49:10.021` | **15m 29.1s** | `mini70CK` | **Dead End (Hard)** | **Round 14 Game Over** (15:03 in-game) |
| 8 | `49:10.060`–`49:16.010` | 6.0s | `dynamiclobby7B` | Arcade Lobby (`arcadelobby1`) | Re-queued Dead End |
| **9 (Match 3)** | `49:16.096`–`77:45.226` | **28m 29.1s** | `mini78CU` | **Dead End (Normal)** | **Reached Round 25** (28:03 in-game; recording ends at R25 start) |

## Match Details

### Match 1 (`mini73AC`, Normal Difficulty)

- **Players (4/4)**: `Elpro2012`, `nettlone`, `NExorapor`, `Torpedo45`.
- **Countdown**: Joined as 4/4 at `00:31.697`; 20s countdown started at `00:32.694`; Round 1 started at `00:52.761`.
- **Door unlock order**: Office (`02:26.7`, R4) -> Hotel (`04:26.6`, R6) -> Gallery (`04:48.6`, R6) -> Power Station via Gallery (`07:18.3`, R9) -> Power activated (`09:34.4`, R11) -> Garden (`11:27.9`, R13) -> Roof Top (`11:53.1`, R13) -> Apartments (`20:01.5`, R20).
- **Milestones**: Completed Round 10 in `8:15`; completed Round 20 in `20:37`; Game Over at Round 29 (`32:37`, 1,059 team kills, 74% gun accuracy, 37% headshot accuracy, 14 revives, 4 doors opened by Elpro2012).

### Match 2 (`mini70CK`, Hard Difficulty)

- **Players (4/4)**: `Elpro2012`, `Trydentza37`, `ScenicFoil55378`, `imAlbee`.
- **Countdown**: Joined as 4/4 at `33:41.010`; Round 1 started at `34:02.481` with `§f                             §c§lHard Difficulty` banner.
- **Door unlock order**: Hotel (`36:27.7`, R4) -> Office (`36:46.9`, R5) -> Apartments (`39:36.1`, R7) -> Power Station via Apartments (`41:42.6`, R9) -> Garden (`42:50.1`, R9) -> Roof Top (`47:59.0`, R13). Gallery remained closed.
- **Milestones**: Completed Round 10 in `10:25`; Game Over at Round 14 (`15:03`, 281 team kills, 67% gun accuracy, 31% headshot accuracy, 9 revives, 5 doors opened by Elpro2012).

### Match 3 (`mini78CU`, Normal Difficulty)

- **Players (4/4)**: `Elpro2012`, `trocatroca`, `Xkelvin33`, `imAlbee`.
- **Countdown**: Joined as 3/4 at `49:16.146`; `imAlbee` joined as 4/4 at `49:21.323`; Round 1 started at `49:42.385`.
- **Door unlock order**: Office (`52:55.1`, R5) -> Hotel (`55:40.3`, R8) -> Apartments (`56:34.9`, R9) -> Power Station via Apartments (`57:17.2`, R10) -> Roof Top (`58:40.8`, R11) -> Garden (`59:04.3`, R11) -> Gallery (`68:17.8`, R18).
- **Milestones**: Completed Round 10 in `8:30`; completed Round 20 in `21:36`; recording ends at Round 25 start (`77:45.226`, in-game timer `28:03`, 526 kills).

## Lobby, Game Start, and Game End Sequence

1. **Join pre-game lobby**:
   - Server sends `Join Game` (`0x01`, gamemode 0 Survival, dimension 0, difficulty 3, levelType `flat`) followed by dimension-reset `Respawn` (`0x07`) packets.
   - Server teleports the player to `(13.5, 68.0, 19.5)`, `yaw = -45.0`, `pitch = 0.0` (Alley spawn).
   - Server sends Title `§cZombies` / Subtitle `§7Be afraid.` (`fadeIn=20, stay=100, fadeOut=20`) and displays `PreScoreboard`.
   - Player receives hotbar items: Slot 0 `§aKnife` (Iron Sword `267`), Slot 1 `§6Practice Gun` (Wooden Hoe `290`, 1000 ammo, 10 clip), Slot 8 `§c§lReturn to Lobby §7(Right Click)` (Bed `355`).
   - A `Practice Dummy` zombie stands at `(20.5, 68.0, 26.5)` with hologram lines `§e§lRIGHT-CLICK §7to shoot!` and `§cPractice Dummy`. Two leaderboard holograms stand at `(17.5, 65.5..71.5, 41.5)` and `(32.5, 67.4..72.8, 19.5)`.
2. **Countdown (4/4 players)**:
   - Chat announces 20s, 10s, 5s, 4s, 3s, 2s, 1s.
   - Titles show `§a10`, `§e5`, `§e4`, `§c3`, `§c2`, `§c1` (`fadeIn=0, stay=20, fadeOut=20`) with sound `note.hat` (`v=20.0, p=1.0`).
3. **Game Start (Round 1)**:
   - Server removes pre-game leaderboards and Practice Dummy.
   - Server teleports players back to `(13.5, 68.0, 19.5, yaw=-45.0, pitch=0.0)`.
   - Server applies permanent hidden potion effects: **Mining Fatigue V** (`effect=4, amp=4, dur=32767, hideParticles=true`) and **Regeneration III** (`effect=10, amp=2, dur=32767, hideParticles=true`), refreshed every 30s.
   - Server replaces `PreScoreboard` with `ZScoreboard`, sets hotbar to Knife + Pistol + empty Gun #2/Perk placeholders, spawns all 6 Lucky Chest double-chests (`54`) and 1 active sky Beacon (`138:0`) via `Block Change`, spawns 30 invisible baby Villagers inside the 30 windows, and sends Title `§cRound 1` (`fadeIn=20, stay=100, fadeOut=20`) with sound `mob.wither.spawn` (`v=1.0, p=0.492`).
   - First zombies spawn at **+10.0s** after the `Round N` title on every round.
4. **Game Over**:
   - When all 4 players are downed or dead, server sends Title `§cGame Over!` (or `§c§lGame Over!`), prints the centered summary banner (elapsed time, round reached, difficulty if Hard, Zombie Kills, Gun Accuracy, Headshot Accuracy, Players Revived, Doors Opened, Times Knocked Down, Deaths), and gives spectator hotbar items: Slot 0 `Teleporter` (Compass `345`), Slot 4 `Spectator Settings` (Comparator `404`), Slot 7 `Play Again` (Paper `339`), Slot 8 `Return to Lobby` (Bed `355`).

## Coordinates and Map Bounding Box

All three Dead End matches use identical world coordinates.

| Metric | Coordinates |
|---|---|
| Player spawn (lobby & Round 1) | `x = 13.5`, `y = 68.0`, `z = 19.5`, `yaw = -45.0`, `pitch = 0.0` (Alley) |
| Non-air map bounding box | `(-54, 63, -37)` to `(92, 121, 79)` (`147 x 59 x 117` blocks) |
| Observed player movement bounds | `(-44.7, 65.0, -31.7)` to `(56.4, 86.1, 71.6)` |
| Non-empty chunk grid | 52 non-empty chunks (`cx` in `-4..5`, `cz` in `-3..4`, surrounded by empty void chunks) |
| Builder template room (outside playable bounds) | `x = 43..50, y = 80..83, z = -23..2` (contains Hypixel builder reference signs and decorative skull ArmorStands; unreachable during play) |

## Wiki Discrepancy Resolutions (Ground Truth from Replay)

Cross-checking the open discrepancies flagged by `@wiki-researcher` in `docs/wiki/`:

| Item | Replay Ground Truth | Evidence Source |
|---|---|---|
| Sniper damage | **30.0 HP** base / **40.0 HP** Ultimate | Item lore in `Set Slot` (`0x2F`) / `Window Items` (`0x30`) |
| Office Leather Leggings & Boots cost | **75 Gold** | Scoreboard gold drop `1,160 -> 1,085` at `36:54.691` |
| Hotel Leather Helmet & Chestplate cost | **50 Gold** | Hologram `§650 Gold` + scoreboard drop `1,117 -> 1,067` |
| Iron Leggings & Boots cost | **700 Gold** (Power Station) | Hologram at `(-4.5, 74.0, 58.5)` |
| Iron Helmet & Chestplate cost | **800 Gold** (Roof Top) | Hologram at `(-44.5, 81.0, 44.5)` |
| Power Switch activation cost | **1,000 Gold** | Hologram `§61,000 Gold` at `(6.5, 82.75, 43.5)` |
| Rocket Launcher location & price | **Power Station** `(3.5, 81.0, 58.5)`, **900 Gold** | Hologram at `(3.5, 81.0, 58.5)` |
| Wall-buy & ammo refill prices | Shotgun `500g`; Rifle `500g` (Ammo `400g`); Sniper `700g` (Ammo `400g`); Rocket Launcher `900g` | Holograms across Matches 1–3 |
| Base revive time vs Fast Revive | **1.5s** base; **0.3s** with Fast Revive | Actionbar `Reviving <Player> - 1.5s` (1.44s elapsed) vs `0.3s` (0.29s elapsed) |
| Window plank count & repair reward | **6 slabs** (`126:0`) on 27 windows; **4 slabs** on 3 Roof Top windows (`W01, W02, W04`); **+10 Gold** per slab (+20g in Double Gold), 1.0s per slab | Block changes (`0x23`) + gold chat timestamps |
| Window counts per area | **30 total**: Alley 4, Office 3, Hotel 6, Gallery 3, Apartments 4, Power Station 3, Garden 3, Roof Top 4 | First-break timestamps vs door-open timestamps across all 3 matches |
