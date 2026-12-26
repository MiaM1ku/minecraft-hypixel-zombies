# Dead End Gameplay Mechanics and Round-by-Round Enemy Log

This document records observed enemy spawns, equipment loadouts, timing patterns, power-ups, door unlocks, window mechanics, gun packet traces, and downed/revive behavior across all three Dead End matches.

## Enemy Archetypes Observed (Protocol 47 Signatures)

Hypixel spawns Dead End enemies without visible custom nameplates (`CustomName` empty); each archetype is distinguished by Minecraft 1.8 mob type (`0x0F`), metadata flags (baby/size), held weapon (`slot 0`), armor pieces (`slots 1–4`), leather armor hex dye color, and skull/TNT helmets.

| Archetype | Mob Type | Metadata | Held (`s0`) | Armor (`s1` Boots, `s2` Legs, `s3` Chest, `s4` Helm) | Special Behavior |
|---|---|---|---|---|---|
| Normal Zombie (T1, R1) | `Zombie` (54) | Adult | Wood Axe (`271`) | Black Leather Legs (`300` `#000000`) | Standard melee |
| Normal Zombie (T2, R2–3) | `Zombie` | Adult | Wood Axe (`271`) | Black Leather Legs + Chest (`#000000`) | Standard melee |
| Normal Zombie (T3, R4–5) | `Zombie` | Adult | Wood Axe (`271`) | Full Black Leather Boots/Legs/Chest (`#000000`) | Standard melee |
| Normal Zombie (T4, R6–7) | `Zombie` | Adult | Stone Axe (`275`) | Full Black Leather (`#000000`) | Standard melee |
| Normal Zombie (T5, R8) | `Zombie` | Adult | Stone Axe (`275`) | Black Leather Boots/Legs + Chain Chest (`303`) | Standard melee |
| Normal Zombie (T6, R9–10) | `Zombie` | Adult | Iron Axe (`258`) | Black Leather Boots/Legs + Chain Chest (`303`) | Standard melee |
| Normal Zombie (T7, R11–12) | `Zombie` | Adult | Iron Axe (`258`) | Full Chain Boots/Legs/Chest (`305, 304, 303`) | Standard melee |
| Normal Zombie (T8, R13–15) | `Zombie` | Adult | Iron Axe (`258`) | Chain Boots/Legs (`305, 304`) + Iron Chest (`307`) | Standard melee |
| Normal Zombie (T9, R16–29) | `Zombie` | Adult | Iron Axe (`258`) | Full Iron Boots/Legs/Chest (`309, 308, 307`) | Standard melee |
| Pig Zombie | `PigZombie` (57) | Adult | Gold Sword (`283`) | Full Gold Boots/Legs/Chest (`317, 316, 315`) | High melee damage |
| Zombie Wolf | `Wolf` (95) | Baby (`m12=-1`) | None | None | Fast low hitbox |
| Lil Bombie | `Zombie` | Baby (`m12=1`) | None | Enchanted Black Leather Boots (`301*`), Black Legs/Chest, **TNT Helmet (`46`)** | Explodes on proximity/death |
| **Bombie (R10 Boss)** | `Zombie` | Adult | None | Enchanted Black Leather Boots (`301*`), Black Legs/Chest, **TNT Helmet (`46`)** | Chat: `§6§lBombie §7has spawned!`; TNT explosion |
| Empowered Zombie | `Zombie` | Adult | Diamond Axe (`279`) *(Hard R13+: Diamond Sword `276`)* | Red Leather Boots/Legs/Chest (`#ff5555`) | High HP & damage |
| Fire Zombie | `Zombie` | Adult | Enchanted Blaze Rod (`369*`) | Enchanted Orange Leather Boots/Legs/Chest (`#ffaa00*`) | Fire particles (`DRIP_LAVA`), ignites players |
| Magma Zombie | `Zombie` | Adult | Gold Sword (`283`) *(Hard R14: Diamond Sword `276`)* | Orange Leather (`#ffaa00`) + Magma Skull (`397`) | Splits into **3x `MagmaCube` (`size=2`)** on death |
| Blaze | `Blaze` (61) | Adult / Small | None | None | Fires `SmallFireball` (`0x0E` type `64`) bursts |
| **Inferno (R20 Boss)** | `Zombie` | Adult | Gold Sword (`283`) | Dark Red Boots (`#aa0000`), Red Legs (`#ff5555`), Orange Chest (`#ffaa00`), Custom Skull (`397`) | High HP fire boss; chat on kill |
| Skelefish (Skeleton) | `Skeleton` (51) | `m13=0` | Enchanted Bow (`261*`) | Gray Leather (`#aaaaaa`) + Skull (`397`) | Fires `Arrow` (`0x0E` type `60`); spawns `Silverfish` (60) |
| Guardian Zombie | `Zombie` | Adult | None | Cyan Leather (`#01aaaa`) + Guardian Skull (`397`) | Spawns `Guardian` (68) laser mobs |
| Ender Zombie | `Zombie` | Adult | None | Dark Purple Leather (`#382447`) + Enderman Skull (`397`) | Spawns **1x `Endermite` (67)** on death |

## Round-by-Round Enemy Table (Match 1 — Normal, Rounds 1–29)

On every round, the first wave spawns at exactly **+10.0s** after the `§cRound <N>` title packet. Split-spawned mobs (Magma Cubes, Endermites, Silverfish, Guardians) appear dynamically as their parent enemies die or attack, which extends `last_spawn_rel_s`.

| Round | Spawn Window (`+s`) | Observed Spawns (Parent Mobs + Split Spawns) |
|---|---|---|
| R01 | `10.0..20.0` | `8x` Zombie (T1) |
| R02 | `10.0..20.0` | `9x` Zombie (T2), `1x` Pig Zombie |
| R03 | `10.0..35.1` | `9x` Zombie (T2), `3x` Pig Zombie |
| R04 | `10.0..35.0` | `10x` Zombie (T3), `4x` Zombie Wolf |
| R05 | `10.0..37.0` | `9x` Zombie (T3), `7x` Lil Bombie, `2x` Zombie Wolf |
| R06 | `10.0..44.1` | `9x` Zombie (T4), `5x` Zombie Wolf, `4x` Pig Zombie |
| R07 | `10.0..47.1` | `7x` Zombie (T4), `6x` Empowered Zombie, `3x` Pig Zombie |
| R08 | `10.0..50.1` | `9x` Zombie (T5), `6x` Zombie Wolf, `5x` Empowered Zombie |
| R09 | `10.0..38.0` | `8x` Zombie (T6), `18x` Zombie Wolf |
| R10 | `10.0..67.4` | **`1x` Bombie (Boss)**, `15x` Zombie (T6), `5x` Lil Bombie, `4x` Zombie Wolf, `3x` Pig Zombie |
| R11 | `10.0..48.1` | `13x` Zombie (T7), `8x` Fire Zombie, `5x` Empowered Zombie |
| R12 | `10.0..63.1` | `12x` Zombie (T7), `11x` Magma Zombie (`+24` MagmaCubes), `7x` Empowered Zombie |
| R13 | `10.0..50.1` | `14x` Zombie (T8), `10x` Pig Zombie, `8x` Empowered Zombie |
| R14 | `10.0..71.2` | `14x` Zombie (T8), `11x` Magma Zombie (`+30` MagmaCubes), `10x` Fire Zombie |
| R15 | `10.0..46.1` | `12x` Zombie (T8), `12x` Fire Zombie, `10x` Lil Bombie, `4x` Blaze |
| R16 | `10.0..71.7` | `13x` Zombie (T9), `8x` Pig Zombie, `8x` Magma Zombie (`+24` MagmaCubes), `4x` Fire Zombie, `4x` Empowered Zombie |
| R17 | `10.0..47.1` | `13x` Zombie (T9), `12x` Fire Zombie, `9x` Empowered Zombie, `7x` Zombie Wolf |
| R18 | `10.0..71.3` | `9x` Zombie (T9), `24x` Magma Zombie (`+63` MagmaCubes), `4x` Blaze |
| R19 | `10.0..70.8` | `15x` Zombie (T9), `9x` Pig Zombie, `9x` Fire Zombie, `9x` Magma Zombie (`+24` MagmaCubes) |
| R20 | `10.0..89.3` | **`1x` Inferno (Boss)**, `33x` Fire Zombie, `16x` Magma Zombie (`+45` MagmaCubes) |
| R21 | `10.0..52.0` | `16x` Zombie (T9), `23x` Skelefish (`+4` Silverfish), `22x` Zombie Wolf |
| R22 | `10.0..64.2` | `65x` Guardian Zombie (`+11` Guardians) |
| R23 | `10.0..91.2` | `21x` Zombie (T9), `34x` Ender Zombie (`+34` Endermites) |
| R24 | `10.0..93.6` | `21x` Zombie (T9), `26x` Ender Zombie (`+23` Endermites), `21x` Skelefish |
| R25 | `10.0..49.0` | `21x` Zombie (T9), `33x` Guardian Zombie (`+4` Guardians), `15x` Lil Bombie |
| R26 | `10.0..36.0` | `78x` Zombie Wolf |
| R27 | `10.0..104.3` | `21x` Zombie (T9), `28x` Ender Zombie (`+28` Endermites), `27x` Guardian Zombie (`+3` Guardians) |
| R28 | `10.0..79.9` | `34x` Ender Zombie (`+33` Endermites), `27x` Guardian Zombie (`+13` Guardians), `25x` Skelefish (`+5` Silverfish) |
| R29 | `10.0..53.1` | `24x` Zombie (T9), `33x` Guardian Zombie (`+15` Guardians), `37x` Zombie Wolf *(Game Over mid-round)* |

*Cross-check with Match 3 (Normal, Rounds 1–24)*: Wave compositions and `+10.0s` spawn start match Match 1 within +/- 1–2 entities (due to entity tracking range around the recording player).

## Hard Difficulty Differences Observed (Match 2 — Rounds 1–14)

Hard difficulty increases enemy counts per round starting at Round 1, introduces Pig Zombies on Round 1 (`1x` instead of `0x`), and upgrades weapon tiers on Empowered/Magma Zombies from Round 13 onward (Diamond Sword `276`):

| Round | Normal (Match 1) Parent Count | Hard (Match 2) Parent Count | Key Hard Additions |
|---|---|---|---|
| R01 | 8 | 9 | `+1` Pig Zombie |
| R02 | 10 | 13 | `+1` Zombie, `+2` Pig Zombies |
| R03 | 12 | 16 | `+1` Zombie, `+3` Pig Zombies |
| R04 | 14 | 16 | `+2` Zombie Wolves |
| R05 | 18 | 24 | `+3` Lil Bombies, `+3` Pig Zombies |
| R06 | 18 | 26 | `+5` Zombie Wolves, `+3` Pig Zombies |
| R07 | 16 | 21 | `+2` Empowered, `+3` Pig Zombies |
| R08 | 20 | 22 | `+2` Empowered |
| R09 | 26 | 32 | `+6` Zombie Wolves |
| R10 | 28 | 33 | `+2` Lil Bombies, `+2` Pig Zombies, `+1` Wolf (+ Bombie boss) |
| R11 | 26 | 36 | `+3` Zombies, `+5` Empowered, `+2` Fire Zombies |
| R12 | 30 (+24 cubes) | 34 (+24 cubes) | `+1` Zombie, `+3` Empowered |
| R13 | 32 | 42 | `+5` Pig Zombies, `+4` Empowered (upgraded to Diamond Sword `276`), `+1` Zombie |
| R14 | 35 (+30 cubes) | 46 (+27 cubes) | `+7` Magma Zombies (Diamond Sword `276`), `+4` Fire Zombies |

## Power-Up Drops and Activation Mechanics

- **Representation**: When a power-up drops, the server spawns a floating `ItemStack` (`0x0E` type `2`) and an invisible `ArmorStand` hologram (`0x0F` type `30`) above it: `§c§lINSTA KILL`, `§6§lDOUBLE GOLD`, or `§9§lMAX AMMO`, with ambient `NOTE` particles (`id=23`).
- **Despawn warning**: Before despawning, the hologram color flashes rapidly between its color code and `§f§l` white (observed on `INSTA KILL`: `§c§lINSTA KILL` <-> `§f§lINSTA KILL`).
- **Pickup effects**:
  - Spawns a celebratory `FireworkRocket` (`0x0E` type `76`) and plays `fireworks.twinkle`.
  - Broadcasts chat announcement and subtitle (`fadeIn=20, stay=60, fadeOut=20`).
  - Timed power-ups activate the Wither Bossbar countdown: **Insta Kill = `10.0s`** (`+50 Gold` per kill instead of `+10/+15`), **Double Gold = `30.0s`** (doubles hit/crit/repair gold to `+20/+30`).
  - **Max Ammo** immediately refills clip and reserve ammo for all players' weapons.

## Window Barricade Mechanics (Protocol Ground Truth)

1. **Initial state**: All 174 slabs across 30 windows start as Oak Wood Slab (`126:0`).
2. **Zombie pathfinding**: An invisible baby Villager (`0x0F`, type `120`) stands immediately inside each window at Round 1 start so zombies walk directly to the window.
3. **Breaking slabs**: Zombies break one slab at a time -> server sends `Block Change` (`0x23`) to Air (`0:0`), plays `mob.zombie.woodbreak` (`v=0.5, p=1.0`), and emits World Effect `0x28` (`id=2001, data=126`, wooden slab break particles).
4. **Anti-escape fake Barriers**: For every broken **top-row** window slab, the server periodically sends a client-side `Block Change` (`0x23`) setting the block to **Barrier (`166:0`)** for players while keeping it passable Air on the server. Zombies walk through broken windows freely while players cannot exit the arena.
5. **Repairing windows**:
   - Standing near a broken window shows Actionbar `§eHold SNEAK to repair.`.
   - Holding Sneak starts repair (`§aRepairing windows. Keep holding SNEAK to continue repairing.`) and restores **1 slab (`126:0`) every `1.0s`**, playing `mob.zombie.wood` (`v=1.0, p=1.492`) and awarding **`+10 Gold`** (`+20 Gold` during Double Gold) per slab.
   - Releasing Sneak aborts (`§cStopped repairing. Hold SNEAK to continue repairing!`).
   - Enemies near the window block or interrupt repair (`§cYou can't repair windows while enemies are nearby!` / `§cStopped repairing. There are enemies nearby!`).
   - Completing all slabs prints `§aYou have fully repaired this window!`.

## Gun Firing and Reloading Protocol

Player guns do **not** spawn Snowball or Arrow entities (`0x0E`). Every gun uses server-side hitscan raycasting with 1.0-block particle trails:

- **Firing (`RIGHT-CLICK`)**:
  - Decrements item stack size (`Set Slot 0x2F`) by 1 (or burst count) and decrements XP Level (`Set Experience 0x1F`) by 1.
  - Resets XP bar (`expBar`) to `0.0` and fills linearly every tick (`+1 / fireRateTicks`) back to `0.99`.
  - Emits weapon sound (`0x29`) and particle ray (`0x2A`).
  - On hit: plays `random.successful_hit` (`p=1.492` body hit, `p=2.0` headshot/crit) and awards Gold (`+10g` body, `+15g` crit for Pistol/Rifle; `+50g` during Insta-Kill).
- **Reloading (`LEFT-CLICK` or automatic at 0 clip)**:
  - Displays Actionbar `§c§lRELOADING`.
  - Counts item durability damage down from `maxDurability - step` to `0` across `reloadTicks` via `Set Slot` (`0x2F`), then restores clip stack count and plays `mob.horse.gallop` (`v=1.0, p=0.492`).

## Downed and Revive Protocol

1. **Knocked down**:
   - Server announces chat message (`25s` bleedout timer) and subtitle (`<Player> is down in <Area>!`).
   - Server renders the downed player lying on the ground using the 1.8 sleeping-NPC packet pattern: `Spawn Player` (`0x0C`) + fake Bed `Block Change` at `y = 1` + `Use Bed` (`0x0A`, `63` packets observed across the 3 matches).
   - Server spawns three stacked `ArmorStand` holograms above the downed player:
     - Top: `§e§lHOLD SNEAK TO REVIVE!` (toggles to `§e§lREVIVING...` while a teammate sneaks in range)
     - Middle: `§e■■■■■■■■■■■■■■■` (15-segment progress bar)
     - Bottom: `§c25.0s` counting down by `0.1s` every 2 ticks.
2. **Reviving**:
   - Teammate holds Sneak next to the downed player; reviver receives Actionbar `§aReviving §7<Player> §7- §c<X.X>s`.
   - Observed duration: **`1.5s` base**, **`0.3s` with Fast Revive perk**.
   - On completion: chat broadcasts `§7<Reviver> §erevived §7<Target>§e!`, downed player stands back up at full health.
3. **Bleedout / Death & Full Revive**:
   - If the `25.0s` timer reaches `0.0s`, the player enters spectator mode until the next round starts or a teammate activates **Full Revive** (`2,000 Gold`) at the Team Machine.
