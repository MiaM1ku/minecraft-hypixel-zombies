# Hypixel Zombies — Weapons, Perks, and Machines Specification (Dead End)

Reference target: **Dead End** (`ZOMBIES_DEAD_END`), Minecraft 1.8.8 (Protocol 47).
Primary sources: Hypixel Fandom Wiki (`Zombies`, `Dead End (Zombies)`), cross-referenced with `Seosean/ShowSpawnTime` (`DPSCounter.java`).

---

## 1. Starter and Melee Weapons

| Weapon | 1.8 Item ID | Damage | Ammo / Clip | Cooldown | Gold / Hit | Special / Upgrade |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| **Knife** | `iron_sword` (verify) | 6.0 | ∞ / ∞ | ~0.5s | 10 | Starter melee weapon. **Ultimate**: adds **Smite II** (extra damage to undead; verify exact Ultimate stats in replay). |
| **The Puncher** | Verify (`blaze_rod` / `stick` / `iron_shovel`?) | 6.0 | ∞ / ∞ | ~0.5s | 10 | **Lucky Chest** melee replacement. AoE hits up to **3 zombies**; every **5s** deals heavy AoE knockback. |
| **Ultimate Puncher** | Same | 6.0 | ∞ / ∞ | ~0.5s | 10 | AoE hits up to **5 zombies**; every **3s** deals heavy AoE knockback. |

---

## 2. Starter and Wall-Buy Firearms (Dead End)

| Weapon | Source (Room) | 1.8 Item ID | Sound & Pitch | Damage | Total Ammo | Clip | Fire Rate | Reload | Gold (Crit) | Special Mechanics |
| :--- | :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :--- |
| **Pistol** | Starter | `wooden_hoe` | `mob.irongolem.hit` @ `2.5F` | 6.0 | 300 | 10 | 0.5s | 1.5s | 10 (15) | Starter firearm. |
| **Ultimate Pistol** | Ultimate (1,500g) | `wooden_hoe` | `mob.irongolem.hit` @ `2.5F` | 6.0 × 2 | 450 | 14 | 0.4s | 1.0s | 10 (15) | Fires a **2-round burst** per shot. |
| **Shotgun** | Wall (Office) | `iron_hoe` | `random.explode` @ `2.5F` | 4.5 × 10 | 65 | 5 | 1.4s | 1.5s | 8 (12) / pellet | Fires **10 pellets** in a spread cone; close-range falloff. |
| **Ultimate Shotgun** | Ultimate (1,500g) | `iron_hoe` | `random.explode` @ `2.5F` | 4.5 × 10 | 80 | 5 | 1.0s | 1.0s | 8 (12) / pellet | Fires **10 pellets**; faster fire rate and reload. |
| **Rifle** | Wall (Hotel) | `stone_hoe` | `fireworks.largeBlast` @ `2.5F` | 6.0 | 288 | 32 | 0.2s | 1.5s | 7 (10) | Automatic / high fire rate. |
| **Ultimate Rifle** | Ultimate (1,500g) | `stone_hoe` | `fireworks.largeBlast` @ `2.5F` | 8.0 | 320 | 35 | 0.2s | 1.0s | 7 (10) | Higher damage, clip, and faster reload. |
| **Sniper** | Wall (Apartments) | `wooden_shovel` | `fireworks.blast_far` @ `0.5F` | **20.0** (wiki) / **30.0** (SST)* | 40 | 4 | 1.5s | 2.0s | 30 (45) | Pierces up to **2 enemies** on headshot (verify if always pierces or headshot-only). |
| **Ultimate Sniper** | Ultimate (1,500g) | `wooden_shovel` | `fireworks.blast_far` @ `0.5F` | **30.0** (wiki) / **40.0** (SST)* | 60 | 5 | 1.5s | 1.0s | 30 (45) | Pierces up to **2 enemies**; larger clip and 1.0s reload. |
| **Rocket Launcher** | Wall (Power Station) / Verify | Verify | Verify | 15.0 | 20 | 4 | 2.0s | 3.0s | 20 (30) | Explosive AoE splash damage. |
| **Ultimate Rocket Launcher** | Ultimate (1,500g) | Verify | Verify | 20.0 | 32 | 4 | 1.5s | 2.0s | 20 (30) | Higher AoE damage, ammo, and faster cycle/reload. |

\* **Sniper Damage Discrepancy**: The Hypixel Wiki lists `20 / 30`, whereas `ShowSpawnTime` (`DPSCounter.java`) lists `30 / 40` (reflecting a later Hypixel balance buff). Cross-check Sniper item lore in `@replay-analyst`'s `ui_and_fx.md`.

---

## 3. Lucky Chest Firearms (Dead End Pool)

All weapons below are obtained exclusively from the **Lucky Chest** (1,000 Gold per roll) and upgraded via the **Ultimate Machine** (1,500 Gold per tier).
*(Note: **Rainbow Rifle** is Alien Arcadium exclusive; **Double Barrel Shotgun** is Alien Arcadium and Prison exclusive. Neither spawns on Dead End.)*

| Weapon | 1.8 Item ID | Sound & Pitch | Damage | Total Ammo | Clip | Fire Rate | Reload | Gold (Crit) | Special Mechanics |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :--- |
| **Zombie Zapper** | `diamond_pickaxe` | `fire.ignite` @ `0.5F` | 12.0 | 100 | 10 | 0.5s | 2.0s | 15 (20) | Chains lightning damage to nearby enemies on hit (**4 enemies total**). |
| **Ultimate Zombie Zapper** | `diamond_pickaxe` | `fire.ignite` @ `0.5F` | 18.0 | 120 | 10 | 0.5s | 1.5s | 15 (20) | Chains to **5 enemies total**; higher damage and faster reload. |
| **Elder Gun** | `shears` | `ambient.weather.thunder` @ `2.0F` | 15.0 | 60 | 4 | 0.9s | 2.0s | 20 (30) | Pierces enemies in a line and stuns/slows them (Ender Zombies are immune to stun). |
| **Ultimate Elder Gun** | `shears` | `ambient.weather.thunder` @ `2.0F` | 20.0 | 100 | 4 | 0.8s | 2.0s | 20 (30) | Higher damage, larger ammo pool, faster fire rate. |
| **Flamethrower** | `golden_hoe` | `fire.fire` @ `2.0F` | 2.0 | 350 | 50 | 0.1s | 3.0s | 4 (6) | Ignites enemies (reduced/no fire effect on Pig, Fire, and Magma Zombies). |
| **Ultimate Flamethrower** | `golden_hoe` | `fire.fire` @ `2.0F` | 2.0 | 500 | 50 | 0.1s | 1.8s | 4 (6) | Higher ammo and faster reload. |
| **Zombie Soaker** | `diamond_hoe` | `mob.slime.attack` @ `2.0F` | 5.0 | 256 | 32 | 0.2s | 1.5s | 5 (10) | Deals **3x damage** to fire-type enemies (Fire Zombies, Blazes, Inferno — verify exact list). |
| **Ultimate Zombie Soaker** | `diamond_hoe` | `mob.slime.attack` @ `2.0F` | 8.0 | 320 | 32 | 0.2s | 1.0s | 5 (10) | Deals **4x damage** to fire-type enemies. |
| **Blow Dart** | `iron_shovel` | `random.bow` @ `0.5F` | 10.0 | 100 | 10 | 0.5s | 3.0s | 20 (30) | Applies Poison and Slowness to hit enemies. |
| **Ultimate Blow Dart** | `iron_shovel` | `random.bow` @ `0.5F` | 10.0 | 150 | 10 | 0.3s | 1.8s | 20 (30) | Higher ammo, faster fire rate, and faster reload. |
| **Gold Digger** | `golden_pickaxe` | `dig.stone` @ `2.0F` | 6.0 | 70 | 7 | 0.5s | 1.5s | 10 (15) | Supports **5 Ultimate tiers** (total 7,500g in upgrades). |
| **Ultimate Gold Digger I** | `golden_pickaxe` | `dig.stone` @ `2.0F` | 8.0 | 100 | 10 | 0.45s | 1.4s | 10 (15) | Tier 1 upgrade. |
| **Ultimate Gold Digger II** | `golden_pickaxe` | `dig.stone` @ `2.0F` | 10.0 | 130 | 13 | 0.4s | 1.3s | 10 (15) | Tier 2 upgrade. |
| **Ultimate Gold Digger III** | `golden_pickaxe` | `dig.stone` @ `2.0F` | 12.0 | 160 | 16 | 0.3s | 1.2s | 10 (15) | Tier 3 upgrade. |
| **Ultimate Gold Digger IV** | `golden_pickaxe` | `dig.stone` @ `2.0F` | 15.0 | 200 | 20 | 0.3s | 1.1s | 10 (15) | Tier 4 upgrade. |
| **Ultimate Gold Digger V** | `golden_pickaxe` | `dig.stone` @ `2.0F` | 20.0 | 250 | 25 | 0.2s | 1.0s | 10 (15) | Max tier; high sustained boss DPS. |

### Observed in Replay (from `#5`)
- Match 2: **Flamethrower** rolled from Lucky Chest.
- Match 3: **The Puncher**, **Gold Digger**, and **Zombie Zapper** rolled from Lucky Chest.
- Cross-check exact item lore, damage, ammo, reload, and fire-rate tooltips from these items in `@replay-analyst`'s `ui_and_fx.md`.

---

## 4. Perks (Dead End)

Players can hold a maximum of **3 perks** at once. All perk machines require the **Power Switch** to be turned on. All perks are lost upon full Death (bleedout expiry).

| Perk | Room | Cost | Effect | Notes |
| :--- | :--- | :---: | :--- | :--- |
| **Fast Revive** | Alley (Spawn) | **500 Gold** | Reduces teammate revive time from **1.5s** to **0.3s** (-80%). | Verify if 5s post-revive cooldown applies (`FastReviveCoolDown.java`). |
| **Speed** | Gallery | **500 Gold** | Grants permanent **Speed I** potion effect until death. | Helps kite Zombie Wolves and Ender Zombies. |
| **Flame Bullets** | Hotel | **750 Gold** | Sets hit enemies on fire for damage over time. | **Dead End exclusive.** No effect on fire-immune enemies (Pig Zombie, Fire Zombie, Magma Zombie, Blaze, Inferno). Burning zombies can ignite players on melee contact. |
| **Frozen Bullets** | Hotel | **1,000 Gold** | Slows hit enemies by **-25%** for **~1.2 seconds** (community value; wiki says "a few seconds"). | Verify slowness level and duration against replay entity potion packets. |
| **Quick Fire** (Fast-Fire) | Apartments | **1,000 Gold** | Increases weapon fire rate by **~25%** (reduces shot cooldown). | Applies to all standard firearms. |
| **Extra Health** | Roof Top | **1,000 Gold** | Increases max HP by **+5 hearts (+10 HP)** to 30 HP total. | Dead End has 1 tier (unlike Alien Arcadium's multi-tier Extra Health). |
| **Extra Weapon** | Office | **1,500 Gold** | Unlocks a **3rd firearm slot** (Hotbar Slot 4). | If lost on death, the weapon in the 3rd slot is also lost. |

---

## 5. Machines Summary (Dead End)

| Machine | Room | Power Required? | Action / Cost |
| :--- | :--- | :---: | :--- |
| **Power Switch** | Power Station | N/A | Activates map power. Verify cost (0g vs 1,000g). |
| **Lucky Chest** | Rotates (5 uses) | No | Roll random chest weapon (**1,000 Gold**). |
| **Ultimate Machine** | Garden | Yes | Upgrade held weapon by 1 tier (**1,500 Gold**). |
| **Team Machine** | Roof Top | Yes | **Ammo Supply** (1,000g); **Full Revive** (2,000g); **Dragon's Wrath** (3,000g, +1,000g per use). |

---

## 6. Discrepancies and Replay Cross-Check Items for `@architect`

1. **Sniper damage**: Wiki `20 / 30` vs `ShowSpawnTime` `30 / 40`. Verify from item lore in replay.
2. **Exact hitscan vs projectile mechanics**: Confirm from replay packets whether guns use instant raycast + particle trails (or snowballs/arrows for specific weapons like Rocket Launcher / Blow Dart / Flamethrower).
3. **Reload & cooldown UI**: Verify from replay item metadata/durability/stack-size/XP-bar packets how clip count, reserve ammo, fire cooldown, and reload progress are rendered to the client.
4. **Hit feedback sounds**: `DPSCounter.java` reports `random.successful_hit` @ `1.5F` (body) and `2.0F` (critical headshot). Verify exact volume and pitch values in `ui_and_fx.md`.
5. **The Puncher & Rocket Launcher item IDs/sounds**: Verify 1.8 `Material` and sound names from Match 3 (`The Puncher` observed) and Match 1 (`Rocket Launcher` if purchased).
6. **Knife Ultimate stats**: Confirm exact damage bonus of Ultimate Knife (Smite II = +5.0 damage to undead in vanilla 1.8, total 11.0 against Zombies/Skeletons/Pigmen; verify against replay).
7. **Perk icons and hotbar slot representation**: Confirm exact 1.8 item materials, names, and lores shown in Hotbar Slots 6–8 when perks are bought.
