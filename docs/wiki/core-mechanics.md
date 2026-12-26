# Hypixel Zombies — Core Mechanics Specification

Reference target: Minecraft 1.8.8 (Protocol 47) Hypixel Arcade **Zombies** (primary focus: **Dead End**).
Primary sources: Hypixel Fandom Wiki (`Zombies`, `Dead End (Zombies)`), cross-referenced with open-source Hypixel Zombies client data (`Seosean/ShowSpawnTime`, `GongSunFangYun/NoMoreZombies`) and Hypixel community documentation.

---

## 1. Game Loop and Win/Loss Conditions

1. **Lobby and Team Size**: Standard matches require **4 players** to start. Party leaders with at least 3 players can select difficulty (**Normal**, **Hard**, or **RIP**) in the pre-game lobby on Dead End and Bad Blood.
2. **Round Structure (Dead End)**: A match consists of **30 rounds**. Each round spawns enemies across **2 waves** (Rounds 1–2) or **3 waves** (Rounds 3–30) at fixed second offsets from round start (see [rounds-and-mobs.md](file:///home/hqt/projects/minecraft-hypixel-zombies/docs/wiki/rounds-and-mobs.md)).
3. **Round Completion**: A round ends when every enemy spawned for that round dies (`Zombies Left: 0`). After a brief intermission, the next round starts automatically.
4. **Win Condition (Dead End)**: The team wins when it clears Round 30 (including the final boss, **Broodmother**).
5. **Loss Condition (Game Over)**: The match ends in defeat if all 4 players are simultaneously Downed or Dead.

---

## 2. Controls and Hotbar Layout

### Controls
- **Right-Click** (with firearm): Fire weapon.
- **Left-Click** (with firearm): Reload weapon manually (auto-reloads when the clip empties).
- **Left-Click** (with melee weapon): Attack (Knife / The Puncher).
- **Hold Sneak (`Shift`)**: Repair an adjacent damaged window, or revive an adjacent Downed teammate.
- **Right-Click** (on shop/machine/door/chest): Buy weapon, refill ammo, buy armor, unlock door, toggle Power Switch, roll Lucky Chest, upgrade weapon, or activate Team Machine.

### Standard Hotbar Layout (Dead End)
| Hotbar Slot | Index (0-based) | Purpose |
| :--- | :--- | :--- |
| Slot 1 | `0` | Melee weapon (**Knife**, or **The Puncher** from Lucky Chest) |
| Slot 2 | `1` | Primary firearm slot (starts with **Pistol**) |
| Slot 3 | `2` | Secondary firearm slot (empty at start) |
| Slot 4 | `3` | Third firearm slot (unlocked only while holding the **Extra Weapon** perk) |
| Slot 5 | `4` | Skill slot (used on Alien Arcadium / Prison; verify if unused on Dead End) |
| Slots 6–8 | `5–7` | Active **Perks** (maximum **3 perks** simultaneously) |
| Slot 9 | `8` | Reserved / utility (verify against replay hotbar packets) |

---

## 3. Gold Economy

Gold is a per-player currency earned during combat and window repair. Players spend Gold on doors, wall weapons, ammo refills, armor, perks, the Lucky Chest, the Ultimate Machine, and the Team Machine.

### Gold Sources
| Source | Base Gold | With Double Gold (2x) | Notes |
| :--- | :--- | :--- | :--- |
| Firearm body hit | Weapon-specific (4–30) | 2x | Paid per hit (per pellet for Shotgun). See [weapons-and-perks.md](file:///home/hqt/projects/minecraft-hypixel-zombies/docs/wiki/weapons-and-perks.md). |
| Firearm headshot (Critical Hit) | Weapon-specific (~1.5x base) | 2x | Triggers `random.successful_hit` at pitch `2.0F` (vs `1.5F` for normal hit). |
| Melee hit (Knife / Puncher) | 10 | 20 | No separate headshot bonus listed on wiki. |
| Insta-Kill kill | 50 flat | 100 | Overrides normal hit gold on non-immune enemies during Insta-Kill. |
| Window plank repair | 10 per plank (community) | 20 per plank | Full window repair cited as +60 Gold (+120 with Double Gold) in community guides; verify plank count and gold per tick in replay. |
| Map Easter Eggs (Dead End) | Varies | 2x | Hotel secret chest room and Apartments button (+100 Gold) scale with Double Gold. |
| Carpenter Power-Up | 200 to all players | N/A / verify | Listed as Alien Arcadium exclusive on wiki. |
| Bonus Gold Power-Up | 500 to all players | N/A / verify | Listed as Alien Arcadium exclusive on wiki. |

### Headshot (Critical Hit) Rules
- Hitting a zombie's head region registers a **Critical Hit**.
- Critical Hits award the weapon's Critical Hit Gold value (typically **1.5x** base hit gold, except Zombie Zapper `15 -> 20` and Zombie Soaker `5 -> 10`).
- Community guides report that Critical Hits bypass enemy armor reduction. Verify exact headshot damage multiplier (1.0x vs 1.5x) and armor formula against replay combat logs.
- **Sniper** headshots pierce through up to **2 enemies**.

---

## 4. Health, Downed State, Bleedout, and Revive

### Player Health
- **Base Health**: 20 HP (10 hearts).
- **Extra Health Perk**: Adds +10 HP (+5 hearts) on Dead End, raising max HP to 30 HP (15 hearts).
- **Natural Regeneration**: Players regenerate health after avoiding damage (no hunger drain). Verify exact regen delay and rate from replay health metadata packets.

### Downed and Bleedout State
1. When a player's health reaches 0 HP, the player enters the **Downed** state instead of dying immediately (unless all 4 players are now Downed/Dead, which triggers Game Over).
2. A Downed player cannot fire weapons and begins a **25-second Bleedout timer**.
3. **Manual Revive**: Any living teammate can stand near a Downed player and hold **Sneak (`Shift`)** to revive them.
   - **Base revive time**: **1.5 seconds** (wiki; some forum sources cite 1.8 seconds).
   - **With Fast Revive perk**: **0.3 seconds** (-80%).
   - Note: `ShowSpawnTime` (`FastReviveCoolDown.java`) tracks a **5-second (`5000 ms`)** post-revive timer per player; verify whether Fast Revive has an internal 5-second cooldown or whether this is a revive invulnerability window.
4. **Death (Bleedout Expiry)**: If the 25-second timer expires without a revive, the player **dies**:
   - The player loses **all active Perks** (including **Extra Weapon** and the weapon stored in the 3rd gun slot).
   - The player **keeps** their remaining weapons (including Ultimate upgrades), armor, and Gold.
5. **Respawn**:
   - **Next-Round Respawn**: When the surviving teammates finish the current round, all Dead and Downed players automatically respawn at the map spawn (Alley) at the start of the next round.
   - **Team Machine Full Revive (2,000 Gold)**: Instantly revives all Dead and Downed players (even after the 25-second bleedout) and heals every player to full health.

---

## 5. Weapon System (Ammo, Clip, Fire Rate, Reload)

- **Clip and Reserve Ammo**: Every firearm has a **Clip Size** and **Total Ammo** pool (see [weapons-and-perks.md](file:///home/hqt/projects/minecraft-hypixel-zombies/docs/wiki/weapons-and-perks.md)).
- **Reloading**: Left-clicking a firearm or emptying its clip starts a reload timer (**1.0s to 3.0s**, depending on weapon and Ultimate level). Switching away cancels or pauses reload behavior—verify exact item durability/stack countdown representation from replay packets.
- **Fire Rate / Cooldown**: Each firearm enforces a per-shot cooldown (**0.1s to 2.0s**).
  - **Quick Fire perk**: Reduces shot cooldown / increases fire rate by **~25%**.
  - **Weapon Swapping**: Players can switch between firearm slots between shots to bypass individual weapon cooldowns (standard Hypixel Zombies mechanic).
- **Ammo Refill Methods**:
  1. **Max Ammo** power-up (refills all clips and reserve ammo for all players).
  2. **Team Machine — Ammo Supply** (1,000 Gold; refills all clips and reserve ammo for all players).
  3. **Wall-Buy Refill**: Right-clicking a wall-buy weapon you already own refills its ammo for a Gold fee (verify exact cost on Dead End from replay).
  4. **Ultimate Machine**: Upgrading a weapon refills its ammo (verify in replay).

---

## 6. Windows (Barricades) and Doors

### Windows
- Enemies spawn behind map windows sealed by wooden slab barricades.
- Enemies break planks sequentially to enter the room. **Zombie Wolves** require fewer broken planks to pass through than standard zombies.
- Players standing next to a damaged window hold **Sneak (`Shift`)** to rebuild planks one at a time (~1.0s per plank), earning Gold per repair action.
- Windows cannot be repaired while enemies actively block or break them.
- **Active Spawn Windows**: Enemies only spawn from windows in rooms that are currently unlocked (starting with Alley's 4 windows, expanding as doors open). Verify if Hypixel also restricts spawns to rooms near players.

### Doors
- Doors block passage between adjacent rooms and display a hologram with the destination room name and Gold cost.
- Right-clicking a closed door with sufficient Gold deducts the cost from the buyer and permanently opens that door for the match.
- Opening a room unlocks its shops, armor stands, machines, Easter eggs, and enemy spawn windows.

---

## 7. Map Machines

### Power Switch
- Located in the **Power Station** on Dead End.
- Before activation, Perk Machines, the Ultimate Machine, and the Team Machine cannot be used (verify which machines display "Requires Power" in replay).
- Once activated, power stays on for the remainder of the match.

### Perk Machines
- Require power to operate.
- Each player can hold at most **3 perks** simultaneously.
- All perks are lost on full Death (bleedout expiry).

### Lucky Chest (Mystery Box)
- **Cost**: **1,000 Gold** per roll (reduced to **100 Gold** during Shopping Spree on Alien Arcadium).
- **Concurrency**: Only one player can roll the chest at a time.
- **Roll Behavior**: Cycles through random chest-exclusive weapons, then offers the rolled item to the buyer to claim (right-click) before a timeout. Claiming replaces the currently held firearm slot (or fills an empty firearm slot).
- **Relocation**: On Dead End and Bad Blood, the Lucky Chest spawns at one preset chest site and moves to another location after **5 uses**.

### Ultimate Machine
- Located in the **Garden** on Dead End. Requires power.
- **Cost**: **1,500 Gold** per upgrade.
- Upgrades the held weapon to its **Ultimate** variant (higher damage, larger clip/ammo, faster reload/fire rate, or extra burst/chain targets).
- **Gold Digger** supports **5 upgrade tiers** (Ultimate I through V).
- **Knife** upgrades to **Smite II** (verify exact damage change in replay).
- Upgraded weapons are **kept on death** (unless stored in the 3rd slot granted by Extra Weapon when that perk is lost).

### Team Machine
- Located on the **Roof Top** on Dead End. Requires power.
- Provides three shared team purchases:
  1. **Ammo Supply — 1,000 Gold**: Refills all ammo and clips for all players.
  2. **Full Revive — 2,000 Gold**: Revives all Dead and Downed players and heals all players to full HP.
  3. **Dragon's Wrath** (also called Dragon's Breath on Dead End wiki) — **3,000 Gold** (increases by **+1,000 Gold** after each use): After a short delay, kills all zombies within a **15-block radius** (note discrepancy below: radius around Team Machine vs around every player).

---

## 8. Power-Ups

Power-ups drop as glowing floating ArmorStand holograms when enemies die. Walking into a power-up activates it for the **entire team**.

### Despawn and Boss-Round Rules
- **Ground Lifetime**: **60 seconds** (`1200 ticks`, confirmed in `Powerup.java`). Flashes during the final 10 seconds before despawning.
- **Boss Rounds**: Power-ups **do not spawn** during boss rounds, and uncollected power-ups despawn when a boss round starts.

### Power-Up Catalog
| Power-Up | Duration | Effect | Map Availability |
| :--- | :--- | :--- | :--- |
| **Insta-Kill** | **10 seconds** | One-hit kills normal enemies; awards flat **50 Gold** per kill. Bosses (Bombie, Inferno, Broodmother) and certain special mobs are immune. | All maps (including Dead End) |
| **Max Ammo** | Instant | Refills clip and reserve ammo for all weapons of all players. | All maps (including Dead End) |
| **Double Gold** | **30 seconds** | Doubles Gold earned from combat hits, kills, window repairs, and Gold Easter eggs. | All maps (including Dead End) |
| **Carpenter** | Instant | Repairs all windows on the map and awards **200 Gold** to all players. | Wiki states Alien Arcadium exclusive (verify in Dead End replay) |
| **Shopping Spree** | **20 seconds** | Reduces Lucky Chest price to **100 Gold** and speeds up roll time. | Alien Arcadium exclusive |
| **Bonus Gold** | Instant | Grants **500 Gold** to all players once per match (Rounds 1–15). | Alien Arcadium exclusive |

### Dead End Deterministic Power-Up Patterns
From `ShowSpawnTime` (`PowerupDetect.java`) and `NoMoreZombies` (`powerup_patterns.json`), **Insta-Kill** and **Max Ammo** follow two fixed round schedules selected independently at match start (Pattern A starting on Round 2, or Pattern B starting on Round 3):

- **Insta-Kill (Dead End)**:
  - **Pattern A (Round 2 start)**: Rounds `2, 8, 11, 14, 17, 23`
  - **Pattern B (Round 3 start)**: Rounds `3, 6, 9, 12, 18, 21, 24`
- **Max Ammo (Dead End)**:
  - **Pattern A (Round 2 start)**: Rounds `2, 8, 12, 16, 21, 26`
  - **Pattern B (Round 3 start)**: Rounds `3, 6, 9, 13, 17, 22, 27`
- **Double Gold (Dead End)**: Random drop on non-boss rounds (not on a fixed Round 2/3 pattern).

---

## 9. Discrepancies and Replay Cross-Check Items for `@architect`

1. **Dragon's Wrath radius origin**: `Zombies` main wiki says 15-block radius **of the Team Machine**; `Dead End (Zombies)` wiki says 15-block radius **of every player**. Verify exact behavior if used, or check Team Machine GUI lore in replay.
2. **Base revive time and Fast Revive cooldown**: Wiki states **1.5s** base (`0.3s` with Fast Revive); some forum posts cite **1.8s**. `ShowSpawnTime` tracks a **5.0s** timer (`FastReviveCoolDown.java`) after revives. Verify exact sneak-to-revive duration and any cooldown from Match 1–3 packets.
3. **Window plank count and repair Gold**: Verify exact number of slab/plank blocks per Dead End window, repair tick time, and Gold awarded per plank/window from `gameplay_log.md`.
4. **Headshot damage multiplier**: Confirm whether headshots deal 1.0x damage (only bypassing armor + 1.5x Gold) or 1.5x damage, using hit counts vs mob HP in replay.
5. **Carpenter / Bonus Gold on Dead End**: Confirm whether only Insta-Kill, Max Ammo, and Double Gold drop across Matches 1–3.
6. **Natural health regeneration**: Extract exact regen delay and HP/sec from player health metadata packets.
7. **Wall-buy ammo refill cost**: Confirm exact Gold cost to refill a wall weapon on Dead End (and whether reloading/buying while holding an Ultimate gun preserves Ultimate status).
