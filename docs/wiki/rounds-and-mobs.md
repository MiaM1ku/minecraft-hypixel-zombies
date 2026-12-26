# Hypixel Zombies — Dead End Rounds, Waves, and Enemies Specification

Map: **Dead End** (`ZOMBIES_DEAD_END`), 30 rounds total.
Primary sources: Hypixel Fandom Wiki (`Zombies`, `Dead End (Zombies)`), exact wave timers from `GongSunFangYun/NoMoreZombies` (`wave_times.json`, `boss_rounds.json`), and community guides (`atwiki.jp`, `namu.wiki`, `hypixel.net`).

---

## 1. Difficulty Modes (Dead End)

Dead End supports **3 difficulties** (Normal is default; Hard and RIP require a party of 3+ players in lobby). The user's replay contains both **Normal** (Matches 1 & 3, reaching Round 29) and **Hard** (Match 2, reaching Round 14).

| Difficulty | Boss Rounds (`boss_rounds.json`) | Key Scaling Differences |
| :--- | :--- | :--- |
| **Normal** | **10, 20, 30** | Baseline mob HP, damage, speed, and counts. Single boss per boss round (R10 Bombie, R20 Inferno, R30 Broodmother). |
| **Hard** | **10, 15, 20, 25, 30** | Higher enemy HP, damage, speed, and counts; bosses also spawn on R15 and R25; R30 spawns **2 Broodmothers** (community report). Boss HP scales to ~550 HP. |
| **RIP** | **5, 10, 15, 20, 25, 30** | Maximum enemy HP, damage, speed, knockback resistance, and counts; Bombie starts on R5; R30 spawns **3 Broodmothers** (community report). Boss HP scales to ~750 HP. |

> **Cross-check note**: Match 1 (Normal) and Match 2 (Hard) in the replay cover Rounds 1–14 on both difficulties. `@architect` should derive exact Normal-vs-Hard HP, count, and equipment multipliers directly from `@replay-analyst`'s `gameplay_log.md`.

---

## 2. Enemy Catalog (Dead End)

### 2.1 Standard and Special Enemies (11 Types)

| Enemy | Base Entity (1.8) | Rounds (Normal) | Equipment / Appearance | Approx. Normal HP | Behavior and Special Abilities |
| :--- | :--- | :---: | :--- | :---: | :--- |
| **Normal Zombie** | `Zombie` | 1–30 | Scales across 8 armor/weapon tiers by round (see Section 2.3). | 20–24+ (scales) | Standard melee attacker; breaks window barricades. Appears in large swarms in late rounds. |
| **Pig Zombie** | `PigZombie` | 2–19 | Gold chestplate, leggings, boots (no helmet); Golden Sword. Hostile to all players. | ~24–36 | Slightly faster than Normal Zombie. **Immune to fire** (Flame Bullets, Flamethrower). Wiki notes high vulnerability to Critical Hits. |
| **Zombie Wolf** | `Wolf` (angry) | 4–29 (only mob on R26) | Angry wolf (`setAngry(true)`). | ~16–18 | Much faster than Normal Zombies, lower damage. Can climb through windows after breaking **fewer planks** than standard zombies. |
| **Li'l Bombie** | `Zombie` (baby) | 5–25 (+ Bombie summons) | Baby zombie wearing a **TNT block** on its head. | ~12 | **Explodes on death** (damages nearby players). Lower HP than vanilla baby zombies. |
| **Empowered Zombie** | `Zombie` | 7–17 | Reddish-pink dyed leather armor; **smoke particles** around head; wields **Diamond Axe** -> **Diamond Sword** in later waves. | Higher than Normal | Faster and deals significantly higher melee damage than Normal Zombies. |
| **Fire Zombie** | `Zombie` | 11–20 | Orange dyed leather armor; wields **Blaze Rod**. | Mid-tier (verify) | Melee hits **set players on fire**. Immune to fire; takes **3x/4x damage** from Zombie Soaker. |
| **Magma Zombie** | `Zombie` | 12–20 | Orange-yellow armor, Golden Sword, **Magma Cube** skull on head. | Mid-tier (verify) | **Splits into 3 small Magma Cubes on death** (unless killed inside a window). Spawned Magma Cubes have **< 6 HP** and award **0 Gold**. |
| **Blaze** | `Blaze` | 15–18 | Vanilla Blaze. | ~40 (highest non-boss HP) | Stationary unless provoked (does not fly freely; no melee attack); shoots fireballs. **4 Blazes spawn directly in Power Station on Round 15**. |
| **Skelefish** | `Skeleton` | 21–28 | Greyish-white armor, Vex-like skull head, **Bow**. | ~24–34 | Fires arrows like a vanilla skeleton. **If an arrow hits a player, spawns a Silverfish** near the player. |
| **Guardian Zombie** | `Zombie` | 22–30 | Guardian-themed head/armor (verify exact equipment in replay). | High (verify) | Periodically fires **Guardian laser beams** at players from range. Second most dangerous regular zombie. |
| **Ender Zombie** | `Zombie` | 23–30 | Enderman-themed head/dark armor (verify exact equipment in replay). | High (verify) | **Immune to knockback** and **Elder Gun stun**. **Enrages (gains high speed — faster than Speed I player)** when damaged. **Spawns an Endermite on death** (Endermites teleport to distant players). |

### 2.2 Bosses (3 Types)

All three bosses are **immune to knockback** and **immune to Insta-Kill**.

| Boss | Normal Round | Normal HP | Hard HP | RIP HP | Appearance and Abilities |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **Bombie** | Round 10 | **240 HP** | **550 HP** | **750 HP** | Adult zombie with TNT block head. **Explodes every ~2.0–2.5 seconds** and **summons Li'l Bombies** periodically (wiki `Zombies`: with each explosion; wiki `Dead End`: every 5 seconds — verify interval in replay). |
| **Inferno** | Round 20 | **330 HP** | **550 HP** | **750 HP** | Adult zombie with Blaze head. Melee hits ignite players, periodically **shoots fireballs**, and **leaves a temporary trail of fire** behind it as it walks. Vulnerable to Zombie Soaker (verify). |
| **Broodmother** | Round 30 | **520–550 HP** | **550 HP** (×2) | **750 HP** (×3) | Final boss (Elder Guardian-themed). Periodically fires **simultaneous laser beams** at all nearby players and deals heavy melee damage. |

### 2.3 Normal Zombie Armor & Weapon Progression (`Dead End` Wiki)
Normal Zombies scale through 8 equipment tiers across the 30 rounds (never wearing a helmet, preserving headshot clarity):
1. Leather Boots + Wooden Axe (Round 1)
2. Leather Chestplate, Leggings, Boots + Stone Axe (~Round 2)
3. Chainmail Chestplate (with lower leather pieces / transition, ~Round 5)
4. Chainmail Chestplate + Leggings
5. Chainmail Chestplate + Leggings + Boots + Iron Axe
6. Iron Chestplate + Chainmail Leggings + Boots
7. Iron Chestplate + Leggings + Chainmail Boots
8. Full Iron (Chestplate + Leggings + Boots, no helmet)

*(Verify exact round cutoffs and weapon transitions from Match 1 `gameplay_log.md`.)*

---

## 3. Complete Round-by-Round Wave Table (Rounds 1–30, Normal Mode)

**Wave Timings** are exact seconds after round start from `NoMoreZombies` (`wave_times.json`, matching `ShowSpawnTime`).
**Total Counts** for Rounds 1–7 are directly from the `Dead End (Zombies)` wiki; Rounds 8–20 and 26–30 are from community tables (`atwiki.jp`, `namu.wiki`, `hypixel.net`); Rounds 21–25 exact counts are marked for replay verification (Match 1 covers Rounds 1–29!).

| Round | Waves | Wave Spawn Times (sec) | Approx. Total Mobs (Normal) | Enemy Composition (Normal) | Notable Events / Bosses |
| :---: | :---: | :--- | :---: | :--- | :--- |
| **1** | 2 | `10, 20` | **8** | Normal Zombie | Starting round (Alley windows only). |
| **2** | 2 | `10, 20` | **10** | Normal Zombie, Pig Zombie | Pig Zombie debut. Power-up Pattern A start (`Insta-Kill` / `Max Ammo`). |
| **3** | 3 | `10, 20, 35` | **12** | Normal Zombie, Pig Zombie | First 3-wave round. Power-up Pattern B start. |
| **4** | 3 | `10, 20, 35` | **14** | Normal Zombie, Zombie Wolf | Zombie Wolf debut. |
| **5** | 3 | `10, 22, 37` | **18** | Normal Zombie, Li'l Bombie | Li'l Bombie debut. *(RIP: Bombie boss round.)* |
| **6** | 3 | `10, 22, 44` | **18** | Normal Zombie, Pig Zombie, Zombie Wolf | Mixed early wave. |
| **7** | 3 | `10, 25, 47` | **16** | Normal Zombie, Pig Zombie, Empowered Zombie | Empowered Zombie debut. |
| **8** | 3 | `10, 25, 50` | ~20 | Normal Zombie, Empowered Zombie, Zombie Wolf, Pig Zombie | Heavy early-mid mix. |
| **9** | 3 | `10, 22, 38` | ~26 | Normal Zombie, Zombie Wolf, Empowered Zombie, Li'l Bombie | Heavy pre-boss wolf/mixed wave. |
| **10** | 3 | `10, 24, 45` | ~26 + Boss | Normal Zombie, Li'l Bombie, **Bombie** | **Boss Round 1: Bombie** (no power-ups spawn). |
| **11** | 3 | `10, 25, 48` | ~26 | Normal Zombie, Fire Zombie, Pig Zombie, Empowered Zombie | Fire Zombie debut. |
| **12** | 3 | `10, 25, 50` | ~30 | Normal Zombie, Magma Zombie, Fire Zombie | Magma Zombie debut (splits into 3 Magma Cubes). |
| **13** | 3 | `10, 25, 50` | ~32 | Normal Zombie, Fire Zombie, Magma Zombie, Empowered Zombie | Escalating fire/magma pressure. |
| **14** | 3 | `10, 25, 45` | ~35 | Normal Zombie, Fire Zombie, Magma Zombie, Zombie Wolf | Pre-Blaze transition wave. |
| **15** | 3 | `10, 25, 46` | ~38 | Normal Zombie, Fire Zombie, Magma Zombie, **Blaze (4 in Power Station)** | Blaze debut. *(Hard/RIP: Boss round.)* |
| **16** | 3 | `10, 24, 47` | ~37 | Normal Zombie, Fire Zombie, Magma Zombie, Blaze, Empowered Zombie | Post-Blaze mixed wave. |
| **17** | 3 | `10, 24, 47` | ~41 | Normal Zombie, Empowered Zombie (final round), Fire/Magma, Zombie Wolf, Blaze | Final Empowered Zombie round (wiki). |
| **18** | 3 | `10, 24, 47` | ~37 | Normal Zombie, Fire Zombie, Magma Zombie, Blaze (final round), Pig Zombie | Final Blaze round (wiki). |
| **19** | 3 | `10, 24, 47` | ~42 | Normal Zombie, Pig Zombie (final round), Fire Zombie, Magma Zombie | Pre-Inferno heavy wave. |
| **20** | 3 | `10, 24, 49` | ~50 + Boss | Normal Zombie, Fire Zombie, Magma Zombie, **Inferno** | **Boss Round 2: Inferno** (no power-ups spawn). Final Fire/Magma round. |
| **21** | 3 | `10, 23, 44` | Verify* | Normal Zombie, **Skelefish**, Zombie Wolf, Li'l Bombie | Skelefish debut. |
| **22** | 3 | `10, 23, 45` | Verify* | Normal Zombie, **Guardian Zombie**, Skelefish | Guardian Zombie debut. |
| **23** | 3 | `10, 23, 42` | Verify* | Normal Zombie, **Ender Zombie**, Guardian Zombie, Skelefish | Ender Zombie debut (spawns Endermites). |
| **24** | 3 | `10, 23, 43` | Verify* | Normal Zombie, Skelefish, Guardian Zombie, Ender Zombie | Dense ranged + rusher mix. |
| **25** | 3 | `10, 23, 43` | Verify* | Normal Zombie, Li'l Bombie (final round), Guardian Zombie, Ender Zombie | *(Hard/RIP: Boss round.)* |
| **26** | 3 | `10, 23, 36` | ~86–100 | **Zombie Wolf only** | "Wolf Round" — exclusively fast Zombie Wolves. |
| **27** | 3 | `10, 24, 44` | **76** | Normal Zombie, Guardian Zombie, Ender Zombie | Late-game heavy wave. |
| **28** | 3 | `10, 24, 42` | **86** | Normal Zombie, Skelefish (final round), Guardian Zombie, Ender Zombie | Heavy late-game wave. |
| **29** | 3 | `10, 24, 42` | **94** | Normal Zombie, Zombie Wolf (final round), Guardian Zombie | No Ender Zombies (community table). |
| **30** | 3 | `10, 24, 45` | **100 + Boss** | Normal Zombie, Guardian Zombie, Ender Zombie, **Broodmother** | **Final Boss Round: Broodmother** (Hard: ×2, RIP: ×3). Victory on clear. |

\* Exact Normal mob counts and per-wave splits for Rounds 1–29 are recorded in Replay Match 1 (`mini73AC`), and Rounds 1–14 Hard are recorded in Replay Match 2 (`mini70CK`).

---

## 4. Discrepancies and Replay Cross-Check Items for `@architect`

1. **Exact mob counts & per-wave splits (Rounds 1–29)**: The Hypixel Wiki stops its table at Round 7. Use `@replay-analyst`'s `gameplay_log.md` (Match 1 Normal R1–R29, Match 2 Hard R1–R14, Match 3 Normal R1–R25) as ground truth for exact per-wave spawn counts, mob type ratios, and equipment tiers; use the community values (`100 + 1 Broodmother`) for Round 30.
2. **Exact mob HP and attack damage per round**: Wiki omits numeric HP/damage for Fire, Magma, Guardian, and Ender Zombies and gives only approximate baseline values for early mobs. Cross-check damage taken by players and hit counts to kill mobs in replay.
3. **Bombie summon & explosion cadence**: `Zombies` wiki says Bombie explodes and summons Li'l Bombies together every 2.5s; `Dead End` wiki says explodes every ~2s and summons Li'l Bombie every 5s. Verify exact interval in Match 1/3 Round 10 and Match 2 Round 10.
4. **Hard & RIP boss lineup on Rounds 5, 15, 25**: `boss_rounds.json` confirms Dead End Hard has boss rounds `[10, 15, 20, 25, 30]` and RIP has `[5, 10, 15, 20, 25, 30]`. Community guides vary on whether R15 Hard spawns Bombie or Inferno; verify exact boss(es) if reached (Match 2 reaches R14 Hard).
5. **Blaze spawn behavior**: Wiki says Blazes spawn in Power Station on R15–18. Verify what happens if Power Station is still locked on Round 15 (do Blazes still spawn inside Power Station, or only once opened?).
6. **Skelefish vs Skeleton naming**: `Zombies` wiki calls the R21–28 mob `Skelefish` (spawns Silverfish when arrows hit players); `Dead End` wiki calls it `Skeleton`. Verify exact entity display name and Silverfish spawn trigger in Match 1 Rounds 21–28.
7. **Wave timing synchronization**: Verify `wave_times.json` timestamps (`[10,20]`, `[10,20,35]`, etc.) against actual entity-spawn timestamps relative to round-start sound/title in Match 1–3!
