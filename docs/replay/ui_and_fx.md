# Dead End UI, Protocol Formatting, Items, Sounds, and Particles

This document records exact Minecraft 1.8.8 (protocol 47) UI strings, color codes (`§`), timings, item NBT/lores, sounds, and particles observed in the three Dead End matches.

## Scoreboards

Hypixel uses one 1.8 Scoreboard Team (`team_1`..`team_15`) per sidebar row with unique hidden entries (emojis / color codes) so each line supports up to 32 characters (16-char prefix + 16-char suffix) without flickering. The objective title alternates between `§e§lZOMBIES` and `§f§lZOMBIES`.

### Pre-Game Lobby (`PreScoreboard`, 8 lines)

| Score | Team | Raw Line Format |
|---|---|---|
| 8 | `team_8` | `§712/26/26  §8m73AC` |
| 7 | `team_7` | *(blank)* |
| 6 | `team_6` | `Map: §aDead End` |
| 5 | `team_5` | `Players: §a4/4` |
| 4 | `team_4` | *(blank)* |
| 3 | `team_3` | `Starting in §a17s` |
| 2 | `team_2` | *(blank)* |
| 1 | `team_1` | `§e<server-domain>` |

### In-Game (`ZScoreboard`, 15 lines)

| Score | Team | Raw Line Format | Update Trigger |
|---|---|---|---|
| 15 | `team_15` | `§712/26/26  §8m73AC` | Static |
| 14 | `team_14` | *(blank)* | Static |
| 13 | `team_13` | `§c§lRound <N>` | Every round start |
| 12 | `team_12` | `Zombies Left: §a<N>` | Every enemy kill or split spawn |
| 11 | `team_11` | *(blank)* | Static |
| 10 | `team_10` | `§7<Player1>§f: §6<Gold>` (or `§cREVIVE` / `§cDEAD`) | Every gold/status change |
| 9 | `team_9` | `§7<Player2>§f: §6<Gold>` | Every gold/status change |
| 8 | `team_8` | `§7<Player3>§f: §6<Gold>` | Every gold/status change |
| 7 | `team_7` | `§7<Player4>§f: §6<Gold>` | Every gold/status change |
| 6 | `team_6` | *(blank)* | Static |
| 5 | `team_5` | `Difficulty: §aNormal` (or `§cHard`) | Static |
| 4 | `team_4` | `Time: §a<M:SS> §fKills: §a<K>` | Every 1s and on kill |
| 3 | `team_3` | `Area: §a<CurrentArea>` | On room change |
| 2 | `team_2` | *(blank)* | Static |
| 1 | `team_1` | `§e<server-domain>` | Static |

## Tablist (`0x47`)

- Header: `§bYou are playing on §e§l<server-domain>`
- Footer: `§aRanks, Boosters & MORE! §c§l<shop-domain>`

## Titles and Subtitles (`0x45`)

Every title packet sends `Action 2` (`fadeIn`, `stay`, `fadeOut` in ticks) followed by `Action 0` (Title) and `Action 1` (Subtitle).

| Event | Title (Raw) | Subtitle (Raw) | Timings `(in, stay, out)` |
|---|---|---|---|
| Lobby join | `§cZombies` | `§7Be afraid.` | `(20, 100, 20)` |
| Countdown 10 / 5–4 / 3–1 | `§a10` / `§e5`..`§e4` / `§c3`..`§c1` | *(empty)* | `(0, 20, 20)` |
| Round start | `§cRound <N>` | *(empty)* | `(20, 100, 20)` |
| Door opened | *(empty)* | `§7<Player> §7opened §a§l<Area>§7!` | `(20, 60, 20)` |
| Power activated | `§7<Player> §7activated the Power!` | `§7You can now use machines!` | `(20, 60, 20)` |
| Power-up picked up | *(empty)* | `§cInsta Kill` / `§6Double Gold` / `§9Max Ammo` | `(20, 60, 20)` |
| Player knocked down | *(empty)* | `§7<Player> §7is down in §a§l<Area>§7!` | `(20, 60, 20)` |
| Game Over | `§cGame Over!` | *(empty)* | `(20, 100, 20)` |

## Actionbars (`0x02`, `position = 2`)

| Context | Raw Text |
|---|---|
| Standing near broken window | `§eHold SNEAK to repair.` |
| Reloading gun | `§c§lRELOADING` |
| Firing empty gun | `§c§lOUT OF AMMO` |
| Looking at closed door | `§eRIGHT-CLICK to open door.` |
| Looking at shop / perk / machine | `§eRIGHT-CLICK to purchase.` |
| Looking at owned weapon wall-buy | `§eRIGHT-CLICK to refill.` |
| Reviving a downed teammate | `§aReviving §7<Player> §7- §c<X.X>s` |

## Bossbar (Invisible Wither `0x0F` type `64`)

Hypixel uses a client-tracked invisible Wither to render timed power-up countdowns on the 1.8 boss bar, updated every 0.1s (`2` ticks):

- Insta Kill: `§c§lInsta Kill§7 - §a§l<10.0..0.0>s`
- Double Gold: `§6§lDouble Gold§7 - §a§l<30.0..0.0>s`
- Idle (no timed power-up active): `§e§lPlaying §f§lZOMBIES §e§lon §b§l<server-domain>`

## Exact Chat Message Templates (`0x02`, `position = 0`)

- **Join**: `<Player>§e has joined (§b<N>§e/§b4§e)!§e`
- **Countdown**: `§e§eThe game starts in §a§e20§e seconds!§e` (`§610`, `§c5`..`§c2`, `§c1 second!`)
- **Game start banner**:
  - `§e§a§l▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬`
  - `§e§f                                   §f§lZombies`
  - `§e§f        §e§lFight with your teammates against oncoming`
  - `§e§f          §e§lhordes of Zombies and other dangerous`
  - `§e§f           §e§lmobs. Progress through the map to buy`
  - `§e§f            §e§lbetter weapons and armor in order to`
  - `§e§f         §e§ldefend against upgraded enemies. Survive`
  - `§e§f                   §e§las many rounds as possible!`
  - (Hard mode appends: `§f                             §c§lHard Difficulty`)
- **Gold gain**: `§6+<N> Gold` and `§6+<N> Gold (Critical Hit)`
- **Doors**: `§7<Player> §7opened §a§l<Area>§7!`
- **Purchases**: `§aYou purchased §9<Item>§a!`, `§aYou refilled your §9<Weapon>§a!`, `§cYou don't have enough Gold!`
- **Perks**: `§eYou activated §9<PerkName> Perk§e!`
- **Power**: `§cThe Power has already been activated!`
- **Ultimate Machine**: `§eYou have upgraded your §9<Weapon> §eto §9Ultimate§e!`
- **Lucky Chest**:
  - `§cThis Lucky Chest is not active right now! Find the active Lucky Chest in the <Area>!`
  - `§7You found §6<Weapon> §7in the §5Lucky Chest§7! You have §c10s §7to claim it before it disappears!`
  - `§7You claimed §6<Weapon> §7in the §5Lucky Chest§7!`
- **Team Machine**:
  - `§7<Player> §7activated §a§lAmmo Supply§7 from the §aTeam Machine§7!`
  - `§7<Player> §7activated §a§lFull Revive§7 from the §aTeam Machine§7!`
  - `§eYou revived §a<N> §eplayers!`
- **Power-ups**:
  - `§7<Player> §eactivated §9§lMax Ammo§e!`
  - `§7<Player> §eactivated §c§lInsta Kill§e for §c10s§e!`
  - `§7<Player> §eactivated §6§lDouble Gold§e for §c30s§e!`
- **Window repair**:
  - `§aRepairing windows. Keep holding SNEAK to continue repairing.`
  - `§aYou have fully repaired this window!`
  - `§cStopped repairing. Hold SNEAK to continue repairing!`
  - `§cStopped repairing. There are enemies nearby!`
  - `§cYou can't repair windows while enemies are nearby!`
- **Ammo empty**: `§c§lThis weapon is out of ammo! You can refill ammo at the place that you purchased the weapon or through collecting the §9§lMax Ammo Power Up§c§l.`
- **Downed / Death / Revive**:
  - `§7<Player> §ewas knocked down by <ColoredMob> §ein §a§l<Area>§e! You have §c25s §eto revive them!`
  - `§7<Player> §erevived §7<Target>§e!`
  - `§7<Player> §7was killed by <ColoredMob>§7!`
- **Bosses**: `§6§lBombie §7has spawned!`, `§7<Player> §7killed §6§lBombie§7!`, `§7<Player> §7killed §c§lInferno§7!`
- **Round milestones**: `§f                     §eYou completed §cRound 10 §ein §a<M:SS>§e!` (also Round 20)
- **Game Over summary**:
  - `§f                    §e§lZombies §7- §f§l<M:SS> §7(§c§lRound <N>§7)`
  - `§f                           §f§lZombie Kills§7 - §a<K>`
  - `§f                          §f§lGun Accuracy§7 - §a<P>%`
  - `§f                      §f§lHeadshot Accuracy§7 - §a<P>%`
  - `§f                         §f§lPlayers Revived§7 - §a<R>`
  - `§f                            §f§lDoors Opened§7 - §a<D>`
  - `§f                       §f§lTimes Knocked Down§7 - §a<KD>`
  - `§f                                 §f§lDeaths§7 - §a<X>`

## Hotbar Layout and Custom Items

Player hotbar slots (`0..8`, window 0 packet indices `36..44`):

| Hotbar Slot | Window 0 Slot | Contents |
|---|---|---|
| `0` | `36` | `§aKnife` (Iron Sword `267`) |
| `1` | `37` | Gun #1 (starts as `§6Pistol`, Wooden Hoe `290`) |
| `2` | `38` | Gun #2 (starts as Light Gray Dye `351:7` named `§6Gun #2`) |
| `3` | `39` | Gun #3 (unlocked by Extra Weapon perk; Gray/Light Gray Dye `351:7` named `§6Gun #3`) |
| `4–5` | `40–41` | Empty |
| `6` | `42` | Perk #1 (starts as Gray Dye `351:8` named `§ePerk #1`) |
| `7` | `43` | Perk #2 (`351:8` named `§ePerk #2`) |
| `8` | `44` | Perk #3 (`351:8` named `§ePerk #3`) |

### Observed Weapon Items and Exact Lores

| Item ID | Name (Raw) | Lore Stats (Observed Verbatim) |
|---|---|---|
| `267` | `§aKnife` | `Basic melee weapon. It is not recommended to use this regularly.` |
| `290` | `§6Pistol` | Damage `6.0 HP`, Ammo `300`, Clip `10`, Fire Rate `0.50s`, Reload `1.5s` |
| `290` | `§6§lPistol Ultimate` | Damage `6.0 HP`, Ammo `300 -> 450`, Clip `10 -> 14`, Fire Rate `0.50s -> 0.40s`, Reload `1.5s -> 1.0s`, Bullets Per Burst `1 -> 2` |
| `291` | `§6Rifle` | Damage `6.0 HP`, Ammo `288`, Clip `32`, Fire Rate `0.20s`, Reload `1.5s` |
| `291` | `§6§lRifle Ultimate` | Damage `6.0 -> 8.0 HP`, Ammo `288 -> 315`, Clip `32 -> 35`, Fire Rate `0.20s`, Reload `1.5s -> 1.0s` |
| `292` | `§6Shotgun` | Damage `4.5 HP`, Ammo `65`, Clip `5`, Fire Rate `1.40s`, Reload `1.5s` |
| `269` | `§6Sniper` | Damage `30.0 HP`, Ammo `40`, Clip `4`, Fire Rate `1.00s`, Reload `2.0s` (penetrating) |
| `269` | `§6§lSniper Ultimate` | Damage `30.0 -> 40.0 HP`, Ammo `40 -> 60`, Clip `4 -> 5`, Fire Rate `1.00s`, Reload `2.0s -> 1.5s` |
| `278` | `§6Zombie Zapper` | Damage `12.0 HP`, Ammo `100`, Clip `10`, Fire Rate `0.50s`, Reload `2.0s` (electrifies nearby enemies) |
| `278` | `§6§lZombie Zapper Ultimate` | Damage `12.0 -> 18.0 HP`, Ammo `100 -> 120`, Clip `10`, Fire Rate `0.50s`, Reload `2.0s -> 1.5s` |

All guns end their lore with:
`§eLEFT-CLICK §7to reload.`
`§eRIGHT-CLICK §7to shoot.`

### Gun HUD Encoding (XP Bar + Stack Size + Durability)

1. **Clip ammo**: Item stack size (`count = 1..clipMax`).
2. **Total remaining ammo (held gun)**: Experience level (`0x1F Set Experience`, `level` field). Switches dynamically whenever the player changes hotbar slot.
3. **Fire-rate cooldown**: Experience progress bar (`0x1F`, `expBar` field). Resets to `0.0` on shot and increments linearly every tick (`+1 / cooldownTicks`) back to `0.99`.
4. **Reload progress**: Item durability damage (`0x2F Set Slot`). Counts down from `maxDurability - step` to `0` over `reloadTicks` (for example, Wooden Hoe `max=59`: `56 -> 54 -> ... -> 2 -> 0` over 30 ticks = 1.5s) while displaying `§c§lRELOADING` on the Actionbar.

## Sound Effects (`0x29`, Protocol 47 Names)

Pitch in protocol 47 is encoded as `ubyte / 63.0` (standard Bukkit `playSound` clamps pitch to `0.5..2.0`, while NMS packets can send up to `4.0`).

| Event | Exact 1.8 Sound Name | Volume | Pitch |
|---|---|---|---|
| Pistol fire | `mob.irongolem.hit` | `1.0` | `2.492` (`~2.5`) |
| Rifle fire | `fireworks.largeblast` | `1.0` | `2.492` (`~2.5`) |
| Shotgun fire | `random.explode` | `1.0` | `2.492` (`~2.5`) |
| Sniper fire | `fireworks.blast_far` | `1.0` | `0.492` (`0.5`) |
| Zombie Zapper fire / chain | `fire.ignite` + `mob.zombie.metal` | `1.0` / `1.0` | `0.492` / `2.0` |
| Body hit feedback | `random.successful_hit` | `1.0` | `1.492` (`1.5`) |
| Critical / Headshot feedback | `random.successful_hit` | `1.0` | `2.0` |
| Reload finish / click | `mob.horse.gallop` | `1.0` | `0.492` (`0.5`) |
| Round start | `mob.wither.spawn` | `1.0` | `0.492` (`0.5`) |
| Door open | `random.door_open` + `mob.enderdragon.growl` | `0.75` / `0.5` | `3.0` / `0.492` |
| Power Switch activated | `mob.blaze.death` + `note.pling` + `mob.endermen.portal` | `1.0` / `5.0` / `8.0` | `0.492` / `4.0` / `0.0` |
| Window plank broken | `mob.zombie.woodbreak` (+ Effect `0x28` `2001`, data `126`) | `0.5` | `1.0` |
| Window plank repaired | `mob.zombie.wood` | `1.0` | `1.492` (`1.5`) |
| Armor purchased | `mob.horse.armor` | `1.0` | `0.492` (`0.5`) |
| Perk / Upgrade / Purchase | `random.levelup` | `1.0` | `1.492` or `1.0` |
| Countdown tick | `note.hat` / `note.pling` | `20.0` / `2.0` | `1.0` |
| Lucky Chest open / close / spin | `random.chestopen` / `random.chestclosed` / `note.pling` | `1.0` / `1.0` / `2.0` | `1.0` / `1.0` / `0.635..1.0` |
| Power-up spawn / pickup | `fireworks.twinkle` | `1.0` | `1.0` |
| Thunder / Lightning (Zapper / Boss) | `ambient.weather.thunder` | `2.0` | `2.0` |
| Game Over | `mob.enderdragon.end` | `50.0` | `0.492` (`0.5`) |

## Particle Effects (`0x2A`) and World Effects (`0x28`)

| Particle Name (1.8) | ID | Packet Count | Primary Usage |
|---|---|---|---|
| `EXPLOSION_NORMAL` | `0` | 31,622 | Mob death / explosion smoke bursts |
| `FIREWORKS_SPARK` | `3` | 27,957 | Rifle bullet ray trail (1.0-block step) |
| `CRIT` | `9` | 17,798 | Pistol bullet ray trail (1.0-block step) |
| `NOTE` | `23` | 12,514 | Power-up / active machine / Lucky Chest ambient indicator (`cnt=2, data=1.0`) |
| `DRIP_LAVA` | `19` | 12,167 | Fire Zombie / Magma Zombie / Inferno / Flame Bullets trail |
| `SMOKE_LARGE` | `12` | 7,910 | Shotgun multi-pellet cone rays |
| `VILLAGER_ANGRY` | `20` | 3,720 | Angry / empowered mob aura |
| `CRIT_MAGIC` | `10` | 1,256 | Zombie Zapper primary ray & chain-lightning arcs |
| `SMOKE_NORMAL` | `11` | 471 | Smoke / Bombie fuse |
| `EXPLOSION_LARGE` | `1` | 130 | Lil Bombie / Bombie explosion |
| `EXPLOSION_HUGE` | `2` | 77 | Boss / Bombie heavy explosion |
| `BLOCK_DUST` | `38` | 44 | Bullet impact dust |

World Effects (`0x28`):
- `id = 2001, data = 126` (1,519 occurrences): Block break particle + sound for Oak Slab (`126`) when zombies break window barricades.
- `id = 1009, data = 0` (26 occurrences): Blaze fireball launch sound/effect.
