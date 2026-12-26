# Hypixel Zombies (Dead End) — Spigot 1.8.8 Plugin Architecture

## 1. System Boundary and Scope

This document defines the build system, module architecture, shared Java interfaces, map deployment pipeline, and test plan for a standalone Minecraft 1.8.8 (Spigot `1.8.8-R0.1-SNAPSHOT`, Protocol 47) server plugin that reproduces Hypixel Arcade **Zombies — Dead End** (`ZOMBIES_DEAD_END`).

### Ground-Truth Inputs

- **Replay packet extraction**: [docs/replay/overview.md](file:///home/hqt/projects/minecraft-hypixel-zombies/docs/replay/overview.md), [docs/replay/interactables.md](file:///home/hqt/projects/minecraft-hypixel-zombies/docs/replay/interactables.md), [docs/replay/interactables.json](file:///home/hqt/projects/minecraft-hypixel-zombies/docs/replay/interactables.json), [docs/replay/ui_and_fx.md](file:///home/hqt/projects/minecraft-hypixel-zombies/docs/replay/ui_and_fx.md), [docs/replay/gameplay_log.md](file:///home/hqt/projects/minecraft-hypixel-zombies/docs/replay/gameplay_log.md), [docs/replay/map_extraction.md](file:///home/hqt/projects/minecraft-hypixel-zombies/docs/replay/map_extraction.md), and [docs/replay/dead_end_world.zmap.gz](file:///home/hqt/projects/minecraft-hypixel-zombies/docs/replay/dead_end_world.zmap.gz).
- **Game mechanics reference**: [docs/wiki/core-mechanics.md](file:///home/hqt/projects/minecraft-hypixel-zombies/docs/wiki/core-mechanics.md), [docs/wiki/map-spec.md](file:///home/hqt/projects/minecraft-hypixel-zombies/docs/wiki/map-spec.md), [docs/wiki/weapons-and-perks.md](file:///home/hqt/projects/minecraft-hypixel-zombies/docs/wiki/weapons-and-perks.md), and [docs/wiki/rounds-and-mobs.md](file:///home/hqt/projects/minecraft-hypixel-zombies/docs/wiki/rounds-and-mobs.md).

Where wiki documentation and replay packets disagree, the replay packets are authoritative (for example: Sniper damage `30/40 HP` and price `700g`; Office Leather Leggings & Boots `75g`; Iron Leggings & Boots in Power Station `700g`; Rocket Launcher in Power Station `900g`; Frozen Bullets in Garden `1,000g`; Power Switch cost `1,000g`; base revive `1.5s` and Fast Revive `0.3s`).

### In Scope (v1.0 — Dead End)

- Complete Dead End map auto-generation and sub-millisecond arena reset from the bundled `.zmap.gz` snapshot.
- 30-round match loop supporting `Normal`, `Hard`, and `RIP` difficulties, lobby countdown, Practice Dummy, Game Over, Victory, and solo/party testing overrides.
- All Dead End weapons (Knife, Pistol, Shotgun, Rifle, Sniper, Rocket Launcher, plus all 7 Lucky Chest weapons: Zombie Zapper, Elder Gun, Flamethrower, Zombie Soaker, Blow Dart, Gold Digger I–V, The Puncher) and Ultimate Machine upgrades.
- All 8 doors, 30 windows (174 slabs + anti-escape fake Barriers), 5 armor shops, 7 perk machines, Power Switch, 6 dynamic Lucky Chest sites with sky Beacons, Team Machine GUI, 4 map Easter eggs, Power-Ups (Insta-Kill, Max Ammo, Double Gold), and Downed/Bleedout/Revive system.
- All 11 regular/special enemy archetypes, split spawns (Magma Cubes, Silverfish, Endermites, Guardians), and 3 bosses (Bombie, Inferno, Broodmother).
- Exact 1.8 UI and FX: flicker-free `PreScoreboard`/`ZScoreboard`, Titles/Subtitles with exact timings, Actionbars, Wither Bossbar power-up countdowns, XP-bar cooldown and durability-bar reload HUD, exact 1.8 wire sounds, and particle trails.

### Out of Scope (v1.0)

- Other Hypixel Zombies maps (Bad Blood, Alien Arcadium, Prison) and their map-exclusive weapons/power-ups (Rainbow Rifle, Double Barrel Shotgun, Carpenter, Shopping Spree, Bonus Gold).
- Persistent SQL/network statistics, cross-server BungeeCord matchmaking, and Hypixel cosmetic leaderboards.

---

## 2. Verified Build Environment and Dependency Strategy

### Observed Environment Facts

The local toolchain was tested with a clean Maven project in `/tmp`:

| Component | Verified Result |
|---|---|
| JDK | OpenJDK `17.0.20.1` (`javac 17.0.20.1`) |
| Maven | Apache Maven `3.8.7` |
| Java 8 compilation | `maven-compiler-plugin:3.11.0` with `<release>8</release>` outputs classfile `major version: 52` (verified via `javap -v`) |
| Spigot 1.8.8 API | `org.spigotmc:spigot-api:1.8.8-R0.1-SNAPSHOT` resolves and compiles cleanly |
| Repository constraint | `oss.sonatype.org` no longer serves `net.md-5:bungeecord-chat:1.8-SNAPSHOT`. Adding PaperMC's public repository (`https://repo.papermc.io/repository/maven-public/`) resolves `bungeecord-chat:1.8-SNAPSHOT` reliably |
| Transitive `provided` libraries | Spigot 1.8.8 server runtime already includes `gson:2.2.4`, `guava:17.0`, `snakeyaml:1.15`, `commons-lang:2.6`, and `bungeecord-chat:1.8-SNAPSHOT` |
| Test stack | `org.junit.jupiter:junit-jupiter:5.10.2` + `org.mockito:mockito-core:4.11.0` compile under `<release>8</release>` and execute cleanly on Java 17 via `maven-surefire-plugin:3.2.5` |

### Build Decisions and Tradeoffs

1. **Zero external plugin dependencies**: The plugin ships as one standalone JAR (`target/hypixel-zombies-1.0.0-SNAPSHOT.jar`) with no ProtocolLib, WorldEdit, WorldGuard, Citizens, or HolographicDisplays requirement.
2. **Zero shaded runtime jars**: Because Spigot 1.8.8 already supplies Gson `2.2.4`, Guava `17.0`, and SnakeYAML `1.15`, the build uses `maven-jar-plugin` with `scope=provided` for `spigot-api`. **Constraint**: code MUST use Gson `2.2.4` APIs (`new JsonParser().parse(reader)`, not `JsonParser.parseString`) and Java 8 standard library APIs only (enforced by `<release>8</release>`).
3. **Maven `pom.xml` coordinates and repositories**:
   - `groupId`: `com.zombies`
   - `artifactId`: `hypixel-zombies`
   - `version`: `1.0.0-SNAPSHOT`
   - Required `<repositories>`:
     - `spigot-repo`: `https://hub.spigotmc.org/nexus/content/repositories/snapshots/`
     - `papermc`: `https://repo.papermc.io/repository/maven-public/`
   - Required `<dependencies>`:
     - `org.spigotmc:spigot-api:1.8.8-R0.1-SNAPSHOT` (`provided`)
     - `org.junit.jupiter:junit-jupiter:5.10.2` (`test`)
     - `org.mockito:mockito-core:4.11.0` (`test`)

---

## 3. Spigot 1.8.8 API vs Lightweight NMS Reflection (`com.zombies.nms`)

### Decision

Use pure Spigot 1.8.8 API wherever it provides the required behavior. Isolate every missing 1.8.8 packet or entity feature behind a single interface, `com.zombies.nms.NmsBridge`, with two implementations:

1. `ReflectionNmsBridge`: Caches `net.minecraft.server.v1_8_R3` and `org.bukkit.craftbukkit.v1_8_R3` class/method handles at startup. Never imports `net.minecraft.server.*` directly so the plugin compiles against public `spigot-api` without requiring a local BuildTools server JAR.
2. `NoOpNmsBridge`: Safe fallback used automatically in headless JUnit tests and if reflection initialization fails on a non-`v1_8_R3` server.

### Rejected Alternative

- **ProtocolLib dependency**: Rejected because it violates the standalone single-JAR goal and adds deployment friction for a 1.8.8 server.
- **Direct NMS compilation (`spigot-1.8.8.jar`)**: Rejected because `spigot-1.8.8` server JARs are not published to public Maven repositories and would break reproducible builds.

### Capability Split

| Feature | Implementation Mechanism | Reason |
|---|---|---|
| Dead End terrain generation | Pure Spigot `ChunkGenerator.ChunkData.setBlock(x, y, z, blockId, data)` | Verified present in `spigot-api:1.8.8` |
| Static/dynamic text holograms | Pure Spigot `ArmorStand` (`visible=false`, `gravity=false`, `marker=true`) | Native 1.8.8 API |
| Flicker-free sidebar scoreboard | Pure Spigot `Scoreboard` + 15 `Team` entries (prefix + suffix) | Native 1.8.8 API |
| Unbreakable weapons & armor | Pure Spigot `ItemMeta.spigot().setUnbreakable(true)` | Verified present in `spigot-api:1.8.8` |
| Window anti-escape fake Barriers | Pure Spigot `Player.sendBlockChange(loc, Material.BARRIER, (byte) 0)` | Verified present in `spigot-api:1.8.8` |
| Multi-pellet / rapid-fire damage | Pure Spigot `LivingEntity.setNoDamageTicks(0)` | Bypasses 10-tick vanilla invulnerability |
| Block-break effect (`0x28` id `2001`) | Pure Spigot `World.playEffect(loc, Effect.STEP_SOUND, 126)` | Native 1.8.8 API |
| Titles & Subtitles with fade timings | `NmsBridge` (`PacketPlayOutTitle` `TIMES`, `TITLE`, `SUBTITLE`) | `Player.sendTitle` in 1.8.8 lacks timing arguments |
| ActionBar text | `NmsBridge` (`PacketPlayOutChat` with `byte 2`) | `ChatMessageType` did not exist in 1.8.8 |
| Tablist header & footer | `NmsBridge` (`PacketPlayOutPlayerListHeaderFooter`) | No Bukkit API in 1.8.8 |
| Exact pitch sounds (`> 2.0F`) | `NmsBridge` (`PacketPlayOutNamedSoundEffect`, fallback `Player.playSound(loc, String, v, p)`) | Bukkit clamps pitch to `0.5..2.0`; replay uses `2.492`, `3.0`, `4.0` |
| Exact 1.8 particles (`0x2A`) | `NmsBridge` (`PacketPlayOutWorldParticles` + `EnumParticle`) | Supports all 12 replay particles with exact count/offset/speed |
| Mob speed, follow range (`96.0`), knockback resistance, path navigation, NoAI/Silent | `NmsBridge` (`EntityInsentient`, `GenericAttributes`, `NavigationAbstract`, `NBTTagCompound`) | `Attribute` and `setAI` APIs were added in 1.9 |
| Lucky Chest open-lid animation | `NmsBridge` (`PacketPlayOutBlockAction`, action `1`, param `1`/`0`) | No Bukkit chest-lid API in 1.8.8 |
| Downed sleeping-player corpse | `NmsBridge` (`PacketPlayOutNamedEntitySpawn` + fake bed at `y=1` + `PacketPlayOutBed` + `PacketPlayOutEntityDestroy`) | Matches replay `Use Bed (0x0A)` protocol |
| Power-up countdown Bossbar | `NmsBridge` (client-side invisible packet Wither `id=64` positioned 32 blocks ahead of player look vector) | No `BossBar` API in 1.8.8; avoids real server-side Wither entities |
| Custom Base64 skull textures | `NmsBridge` (`GameProfile` + `Property("textures", base64)`) | Required for 21 map skulls and Magma/Skelefish/Guardian/Ender/Boss heads |

---

## 4. Package Architecture and Disjoint Worker Ownership

All Java source lives under `src/main/java/com/zombies/` and tests under `src/test/java/com/zombies/`.

```text
com.zombies
├── api/          [Phase 1 - Shared Contracts] Service interfaces and event callbacks
├── model/        [Phase 1 - Shared Models]    Immutable definitions, enums, mutable PlayerState
├── nms/          [Phase 1 - NMS Layer]        NmsBridge, ReflectionNmsBridge, NoOpNmsBridge
├── core/         [Worker 1: core-world]       Plugin bootstrap, GameSession, GameStateMachine, Economy, AreaTracker
├── world/        [Worker 1: core-world]       ZmapLoader, DeadEndChunkGenerator, MapDataLoader, ArenaResetter
├── weapon/       [Worker 2: weapons-shops]    WeaponRegistry, HitscanRaycaster, Reload, FireRate, Melee, Gun HUD
├── shop/         [Worker 2: weapons-shops]    Wall-Buy, Armor, Perks, Lucky Chest, Ultimate Machine, Team Machine GUI
├── enemy/        [Worker 3: enemies-waves]    EnemyRegistry, EnemyManager, Equipment, AI/Window nav, Boss abilities
├── wave/         [Worker 3: enemies-waves]    RoundTableRegistry (R1-30), WaveSpawner, DifficultyScaler
├── mechanics/    [Worker 4: mechanics-ui]     Doors, Windows/Barricades, Power Switch, Power-Ups, Downed/Revive, Easter Eggs
├── ui/           [Worker 4: mechanics-ui]     Scoreboards, Holograms, BossBar, Titles/ActionBar, Sounds/Particles, Chat, Practice Dummy
└── command/      [Worker 4: mechanics-ui]     /zombies admin and player commands
```

### Parallel Execution Protocol (Strict Ownership Rules)

1. **Phase 1 (Contracts Freeze)**: Worker 1 (`core-world`) creates `pom.xml`, copies `docs/replay/dead_end_world.zmap.gz` and `docs/replay/interactables.json` into `src/main/resources/maps/`, implements `com.zombies.api.*`, `com.zombies.model.*`, and `com.zombies.nms.*`, verifies `mvn test-compile`, and posts `@coordinator [contracts-ready]` on the board.
2. **Phase 2 (Parallel Implementation)**: Workers 1, 2, 3, and 4 implement their disjoint packages simultaneously.
   - Each worker MUST edit ONLY files in its assigned package directories and matching `src/test/java/` directories.
   - No worker may modify `com.zombies.api.*` or `com.zombies.model.*` after Phase 1 without announcing a breaking-change notice on `@all` and getting coordinator approval.
   - Workers 2, 3, and 4 register their Bukkit listeners and tick callbacks through `ZombiesModuleRegistry` (a single contract interface in `com.zombies.api`) or standard constructors that Worker 1 wires inside `ZombiesPlugin.onEnable()` during final wiring.
3. **Phase 3 (Wiring and Verification)**: Worker 1 (or a dedicated integration/verifier worker) connects the 4 concrete module implementations in `ZombiesPlugin`, runs `mvn clean verify`, verifies Java 8 bytecode (`major version: 52`), and executes end-to-end headless integration tests.

---

## 5. Shared Data Contracts (`com.zombies.model` and `com.zombies.api`)

### 5.1 Core Enums and Value Objects (`com.zombies.model`)

- `GameState`: `LOBBY`, `COUNTDOWN`, `IN_GAME`, `VICTORY`, `GAME_OVER`, `RESETTING`.
- `Difficulty`: `NORMAL` (boss rounds `[10, 20, 30]`), `HARD` (boss rounds `[10, 15, 20, 25, 30]`), `RIP` (boss rounds `[5, 10, 15, 20, 25, 30]`).
- `AreaId`: `ALLEY`, `OFFICE`, `HOTEL`, `GALLERY`, `APARTMENTS`, `POWER_STATION`, `GARDEN`, `ROOF_TOP`. Each enum constant stores its exact display name (`"Alley"`, `"Power Station"`, `"Roof Top"`, etc.) and maps directly from JSON area strings.
- `PlayerLifeState`: `ALIVE`, `DOWNED`, `DEAD` (spectator), `SPECTATOR`.
- `WeaponId`: `KNIFE`, `THE_PUNCHER`, `PISTOL`, `SHOTGUN`, `RIFLE`, `SNIPER`, `ROCKET_LAUNCHER`, `ZOMBIE_ZAPPER`, `ELDER_GUN`, `FLAMETHROWER`, `ZOMBIE_SOAKER`, `BLOW_DART`, `GOLD_DIGGER`.
- `PerkId`: `FAST_REVIVE`, `EXTRA_WEAPON`, `SPEED`, `QUICK_FIRE`, `FLAME_BULLETS`, `FROZEN_BULLETS`, `EXTRA_HEALTH`.
- `ArmorSlotGroup`: `UPPER` (helmet + chestplate), `LOWER` (leggings + boots); `ArmorTier`: `NONE`, `LEATHER`, `GOLD`, `IRON`.
- `PowerUpType`: `INSTA_KILL` (`10s`, `§c§lINSTA KILL`), `DOUBLE_GOLD` (`30s`, `§6§lDOUBLE GOLD`), `MAX_AMMO` (`instant`, `§9§lMAX AMMO`).
- `EnemyType`: `NORMAL_ZOMBIE`, `PIG_ZOMBIE`, `ZOMBIE_WOLF`, `LIL_BOMBIE`, `EMPOWERED_ZOMBIE`, `FIRE_ZOMBIE`, `MAGMA_ZOMBIE`, `MAGMA_CUBE_SPLIT`, `BLAZE`, `SKELEFISH`, `SILVERFISH_SPLIT`, `GUARDIAN_ZOMBIE`, `GUARDIAN_SPLIT`, `ENDER_ZOMBIE`, `ENDERMITE_SPLIT`, `BOMBIE_BOSS`, `INFERNO_BOSS`, `BROODMOTHER_BOSS`.
- `BlockPos(int x, int y, int z)` and `BlockStateData(BlockPos pos, int blockId, byte data, boolean topRow)`.
- `Vec3(double x, double y, double z)` and `SpawnPoint(double x, double y, double z, float yaw, float pitch, AreaId area)`.

### 5.2 Map Configuration DTOs (`com.zombies.model.map`)

Loaded directly from `maps/dead_end_interactables.json` by `MapDataLoader` using Gson `2.2.4`:

- `DeadEndMapData`: `mapName`, `mode`, `playerSpawn`, `practiceDummyPos`, `practiceDummyLines`, `boundsMin`, `boundsMax`, `List<DoorDef>`, `List<WindowDef>`, `List<WallBuyDef>`, `List<ArmorShopDef>`, `List<PerkMachineDef>`, `PowerSwitchDef`, `UltimateMachineDef`, `TeamMachineDef`, `LuckyChestConfig`, `List<SignDef>`, `List<BlockEntityDef>`, `List<PaintingDef>`.
- `DoorDef`: `id`, `fromArea`, `toArea`, `List<AreaId> unlocksAreas`, `cost`, `boxMin`, `boxMax`, `List<HologramDef> holograms`, `List<BlockStateData> blocks`.
- `WindowDef`: `id`, `area`, `plankCount` (`6` or `4`), `boxMin`, `boxMax`, `Vec3 insideTarget`, `Vec3 outsideSpawn`, `int[] outwardNormal`, `List<BlockStateData> blocks` (each with `is_top_row`).
- `WallBuyDef`: `id`, `WeaponId weapon`, `area`, `cost`, `ammoRefillCost`, `Vec3 hologramPos`, `List<String> linesRaw`, `int itemId`.
- `ArmorShopDef`: `id`, `name`, `area`, `ArmorTier tier`, `ArmorSlotGroup slotGroup`, `cost`, `Vec3 hologramPos`, `Vec3 displayStandPos`, `float displayStandYaw`, `List<String> linesRaw`, `List<Integer> itemIds`.
- `PerkMachineDef`: `id`, `PerkId perk`, `name`, `area`, `cost`, `requiresPower`, `Vec3 hologramPos`, `BlockPos buttonPos` (nullable), `int itemId`, `List<String> linesRaw`, `String unpoweredLineRaw`.
- `LuckyChestConfig`: `cost` (`1000`), `claimTimeoutSeconds` (`10`), `usesBeforeRelocate` (`5`), `List<LuckyChestSiteDef>` (each with `id`, `area`, `List<BlockPos> chestBlocks`, `byte chestData`, `Vec3 hologramPos`, `BlockPos beaconPos`, `BlockPos stainedGlassPos`, `byte stainedGlassData`).

### 5.3 Mutable Per-Player State (`com.zombies.model.PlayerSession`)

Owned by `core`, read and updated via service interfaces by all modules:

- `UUID playerId`, `String playerName`
- `PlayerLifeState lifeState` (`ALIVE`, `DOWNED`, `DEAD`)
- `int gold`
- `AreaId currentArea`
- `ArmorTier upperArmor`, `ArmorTier lowerArmor`
- `WeaponSlotState meleeSlot` (Slot 0), `WeaponSlotState[] gunSlots` (Slots 1, 2, 3 — Slot 3 active only with `EXTRA_WEAPON`)
- `List<PerkId> activePerks` (max 3; mapped to hotbar Slots 6, 7, 8)
- `double bleedoutRemainingSeconds` (0..25.0), `double reviveProgressSeconds`, `UUID currentReviver`
- Match stats: `kills`, `shotsFired`, `shotsHit`, `headshots`, `revives`, `doorsOpened`, `timesDowned`, `deaths`

### 5.4 Cross-Module Service Interfaces (`com.zombies.api`)

Every module depends ONLY on `com.zombies.api.*`, `com.zombies.model.*`, and `com.zombies.nms.NmsBridge`.

```java
// Central lookup container passed into every module constructor
public interface GameContext {
    JavaPlugin getPlugin();
    NmsBridge getNms();
    DeadEndMapData getMapData();
    World getArenaWorld();
    GameSession getSession();
    EconomyService getEconomy();
    WeaponService getWeapons();
    ShopService getShops();
    EnemyService getEnemies();
    WaveService getWaves();
    MechanicsService getMechanics();
    UiService getUi();
}
```

| Interface | Owner | Key Methods |
|---|---|---|
| `GameSession` | `core` | `getState()`, `getDifficulty()`, `setDifficulty(Difficulty)`, `getCurrentRound()`, `getElapsedSeconds()`, `isPowerActive()`, `setPowerActive(boolean)`, `getUnlockedAreas()`, `unlockArea(AreaId)`, `getPlayers()`, `getPlayerSession(UUID)`, `getAlivePlayers()`, `joinPlayer(Player)`, `leavePlayer(Player)`, `forceStart(Difficulty)`, `stopMatch()`, `onAllEnemiesCleared()`, `checkGameOver()`, `resetArena()` |
| `EconomyService` | `core` | `getGold(UUID)`, `addGold(UUID, int baseAmount, GoldReason reason, boolean applyDoubleGold)`, `spendGold(UUID, int cost)`, `canAfford(UUID, int cost)` |
| `WeaponService` | `weapon` | `giveStarterLoadout(Player)`, `givePracticeLoadout(Player)`, `grantWeapon(Player, WeaponId, int preferredSlot)`, `refillWeaponAmmo(Player, WeaponId)`, `refillAllAmmo(Player)`, `upgradeHeldWeapon(Player)`, `canUpgradeHeldWeapon(Player)`, `clearThirdGunSlot(Player)`, `tickWeapons()`, `onPlayerShoot(Player)`, `onPlayerReload(Player)`, `onPlayerSlotChange(Player, int newSlot)` |
| `ShopService` | `shop` | `initArenaShops()`, `resetArenaShops()`, `onPowerActivated()`, `tickShops()`, `handleInteract(Player, Location clickLoc, Block clickedBlock)`, `openTeamMachineGui(Player)`, `updateShopHologramsForPlayer(Player)` |
| `EnemyService` | `enemy` | `spawnEnemy(EnemyType, Location, int round, Difficulty, WindowDef assignedWindow)`, `damageEnemy(UUID entityId, Player attacker, double damage, boolean headshot, WeaponId weapon, boolean fireBonus)`, `killAllEnemiesInRadius(Location center, double radius, Player credit)`, `getAliveEnemyCount()`, `isGameEnemy(Entity)`, `hasEnemyNear(Location loc, double radius)`, `tickEnemies()`, `clearAllEnemies()` |
| `WaveService` | `wave` | `startRound(int round, Difficulty)`, `tickWaves()`, `isRoundSpawningComplete()`, `getTotalPlannedForRound()`, `reset()` |
| `MechanicsService` | `mechanics` | `initArenaMechanics()`, `resetArenaMechanics()`, `tickMechanics()`, `isAreaUnlocked(AreaId)`, `getActiveWindows()`, `damageWindowSlab(String windowId)`, `isWindowPassable(String windowId, boolean isWolf)`, `handleInteract(Player, Block, Location)`, `onEnemyKilled(EnemyType, Location, Player killer)`, `onPlayerFatalDamage(Player, String killerColoredName)`, `fullReviveAll(Player activator)`, `respawnDeadPlayersForNextRound()`, `isInstaKillActive()`, `isDoubleGoldActive()`, `getInstaKillRemaining()`, `getDoubleGoldRemaining()` |
| `UiService` | `ui` | `initArenaUi()`, `resetArenaUi()`, `tickUi()`, `updateScoreboard(Player)`, `updateAllScoreboards()`, `sendTitle(Player, String title, String subtitle, int in, int stay, int out)`, `broadcastTitle(String title, String subtitle, int in, int stay, int out)`, `sendActionBar(Player, String text)`, `broadcastChat(String rawMessage)`, `sendChat(Player, String rawMessage)`, `playSound(Location, String soundName, float volume, float pitch)`, `playSoundForPlayer(Player, String soundName, float volume, float pitch)`, `spawnParticle(Location, String particleName, float ox, float oy, float oz, float speed, int count)`, `createHologram(String id, Location topPos, List<String> lines)`, `updateHologram(String id, List<String> lines)`, `removeHologram(String id)`, `spawnPracticeDummy()`, `removePracticeDummy()`, `sendGameOverSummary(boolean victory)` |

---

## 6. Subsystem Design Details

### 6.1 Core Lifecycle, Economy, and Area Tracking (`com.zombies.core`)

- **Game State Machine**:
  - `LOBBY`: Players teleport to `(13.5, 68.0, 19.5, yaw=-45, pitch=0)`, receive `PreScoreboard`, Knife + Practice Gun + Return Bed, and see the Practice Dummy at `(20.5, 68.0, 26.5)`.
  - `COUNTDOWN`: Triggered when player count reaches `min-players-to-start` (default `4`; configurable to `1` via `/zombies start` or `config.yml` for solo testing). Counts down 20s with exact chat and title ticks (`10, 5, 4, 3, 2, 1`).
  - `IN_GAME`: Removes Practice Dummy, teleports players to Alley spawn, applies permanent hidden `Mining Fatigue V` (`amp=4`) and `Regeneration III` (`amp=2`, refreshed every 30s), unlocks `ALLEY`, selects independent Power-Up Patterns A/B, initializes Lucky Chests and window baby-Villager anchors, switches to `ZScoreboard`, and starts Round 1.
  - **Round progression**: Round `N` finishes when `WaveService.isRoundSpawningComplete() && EnemyService.getAliveEnemyCount() == 0`. After a 5-second intermission, dead/downed players respawn at Alley spawn, milestones print on Round 10 and 20, and Round `N+1` starts. Clearing Round 30 enters `VICTORY`.
  - `GAME_OVER` / `VICTORY`: Sends title (`§cGame Over!` or `§6§lVICTORY!`), plays `mob.enderdragon.end`, prints centered summary banner, gives spectator hotbar, and transitions to `RESETTING -> LOBBY` after 15 seconds (or immediately on `/zombies reset`).
- **Area Tracking (`AreaTracker`)**:
  - Computes each player's `AreaId` every 5 ticks using deterministic room bounding boxes calibrated from `interactables.json` coordinates, with nearest-room-landmark fallback so no coordinate inside the playable bounds ever returns `null`:
    - `ALLEY`: `x in [11, 38], y in [65, 74], z in [13, 45]`
    - `OFFICE`: `x in [27, 58], y in [71, 82], z in [33, 59]`
    - `GALLERY`: `x in [15, 43], y in [72, 82], z in [47, 75]`
    - `HOTEL`: `x in [-13, 26], y in [65, 79], z in [-16, 40]` (excluding `ALLEY` box)
    - `GARDEN`: `x in [3, 33], y in [65, 79], z in [-34, -9]`
    - `APARTMENTS`: `x in [-14, 15], y in [73, 81], z in [3, 60]` (when west of Gallery/Power split)
    - `POWER_STATION`: `x in [-13, 14], y in [72, 87], z in [31, 61]` (elevated `y >= 80` or east of `-14` near Power Station coordinates)
    - `ROOF_TOP`: `x in [-49, -15], y in [79, 90], z in [27, 61]`
  - To prevent edge-case overlap between stacked floors (e.g., Hotel lower vs Apartments upper, Gallery stairs vs Power Station), `AreaTracker` checks exact priority-ordered 3D boxes first and falls back to nearest unlocked-room shop/window anchor distance.

### 6.2 Weapons, Raycasting, and Shops (`com.zombies.weapon`, `com.zombies.shop`)

- **Weapon Data Table (`WeaponRegistry`)**: Hardcodes all Dead End weapons with exact replay/wiki stats:
  - Starter/Wall: `Knife` (6.0 / Ultimate Smite II +5.0 vs undead), `Pistol` (`WOOD_HOE`, 6.0 / Ult 6.0×2 burst, 300/450 ammo, 10/14 clip, 0.50s/0.40s, 1.5s/1.0s), `Shotgun` (`IRON_HOE`, 4.5×10 pellets, 65/80, 5, 1.40s/1.00s, 1.5s/1.0s, `500g`/`400g`), `Rifle` (`STONE_HOE`, 6.0/8.0, 288/315, 32/35, 0.20s, 1.5s/1.0s, `500g`/`400g`), `Sniper` (`WOOD_SPADE`, 30.0/40.0, 40/60, 4/5, 1.00s, 2.0s/1.5s, 2-enemy pierce, `700g`/`400g`), `Rocket Launcher` (`GOLD_SPADE`, 15.0/20.0 AoE radius 4.0, 20/32, 4, 2.00s/1.50s, 3.0s/2.0s, `900g`/`450g`).
  - Lucky Chest: `Zombie Zapper` (`DIAMOND_PICKAXE`, 12/18, 100/120, 10, 0.50s, 2.0s/1.5s, chains to 4/5 enemies within 5 blocks), `Elder Gun` (`SHEARS`, 15/20, 60/100, 4, 0.90s/0.80s, 2.0s/1.5s, pierces + stuns/Slowness IV 1.5s except Ender Zombie), `Flamethrower` (`GOLD_HOE`, 2.0, 350/500, 50, 0.10s, 3.0s/1.8s, ignites non-fire-immune mobs), `Zombie Soaker` (`DIAMOND_HOE`, 5.0/8.0, 256/320, 32, 0.20s, 1.5s/1.0s, 3x/4x damage vs fire mobs), `Blow Dart` (`IRON_SPADE`, 10.0, 100/150, 10, 0.50s/0.30s, 3.0s/1.8s, Poison II + Slowness II), `Gold Digger` (`GOLD_PICKAXE`, 5 Ultimate tiers: `6/8/10/12/15/20` dmg, `70/100/130/160/200/250` ammo, `7/10/13/16/20/25` clip, `0.50..0.20s`, `1.5..1.0s`), `The Puncher` (`BLAZE_ROD`, 6.0 melee AoE 3/5 mobs + 5s/3s heavy knockback cooldown).
- **Hitscan Raycaster (`HitscanRaycaster`)**:
  - Marches from `player.getEyeLocation()` along look direction (plus spread cone for Shotgun) in `0.25`-block steps up to max range (`64` blocks; `16` for Flamethrower).
  - Stops on solid opaque blocks; passes through `AIR`, `BARRIER`, `WOOD_STEP` (when ray Y is above bottom half `y % 1.0 >= 0.5`), and non-solid blocks so players shoot cleanly through windows.
  - Emits weapon particle every `1.0` block (`CRIT`, `FIREWORKS_SPARK`, `SMOKE_LARGE`, `CRIT_MAGIC`, `DRIP_LAVA`).
  - Tests enemy AABB hitboxes (`width=0.7` expanded slightly for 1.8 hit feel, `height=1.95` adult / `1.0` baby / `0.85` wolf); classifies hits with `hitY >= entityY + 1.35` (adult) or `entityY + 0.60` (baby) as **Critical Hits (Headshots)**.
  - Applies perks on hit: `Flame Bullets` ignites non-fire-immune targets; `Frozen Bullets` applies Slowness II (`-25%` speed) for `24 ticks` (`1.2s`).
- **HUD & Cooldowns**:
  - Fire cooldown is tracked per `WeaponSlotState` (enabling weapon-swapping). `Quick Fire` multiplies cooldown ticks by `0.75`.
  - XP level shows total remaining ammo of held gun; XP bar shows cooldown fill (`0.0..0.99`); item stack count shows clip ammo (`1..clipMax`); item durability animates reload countdown while showing `§c§lRELOADING` on Actionbar.
- **Shops & Machines (`com.zombies.shop`)**:
  - Right-clicking within `2.5` blocks of a shop hologram, button, display stand, or chest triggers the matching handler.
  - **Wall-Buy**: Grants weapon into active empty gun slot (or replaces held gun if full); if player already owns that weapon, refills ammo for `ammoRefillCost` while preserving Ultimate status.
  - **Armor Shop**: Non-sequential permanent upgrades; displays `§6UNLOCKED` once owned or surpassed.
  - **Perk Machines**: Blocked with `§7§oRequires Power!` until `session.isPowerActive()`. Enforces 3-perk limit and no duplicate perks; populates hotbar Slots 6–8 with the exact replay perk items (`Cookie`, `Iron Ingot`, `Sugar`, `Redstone`, `Blaze Powder`, `Snowball`, `Gold Nugget`).
  - **Lucky Chest**: Only one active chest at a time (marked by `138:0` Beacon + `95:10` Purple Glass overhead). One player rolls at a time (`1,000g`): plays lid-open packet (`0x24`), cycles weapon hologram names with `note.pling` for `3.0s`, holds claimable weapon for `10.0s`, and relocates to a different preset site after `5` uses.
  - **Ultimate Machine**: Requires Power, costs `1,500g`, upgrades held weapon by 1 tier (up to V for Gold Digger), refills ammo, and broadcasts upgrade feedback.
  - **Team Machine**: Requires Power, opens 27-slot Chest GUI (`Team Machine`) with `Ammo Supply` (`1,000g`, Slot 11), `Full Revive` (`2,000g`, Slot 13), `Dragon's Wrath` (`3,000g` + `1,000g` per use, Slot 15 — kills enemies within 15 blocks of every player after 2s lightning buildup), and `Close` (Slot 22).

### 6.3 Enemies, AI, and Wave Spawner (`com.zombies.enemy`, `com.zombies.wave`)

- **Round Table (`RoundTableRegistry`)**:
  - Embeds exact Round 1–29 Normal compositions from [docs/replay/gameplay_log.md](file:///home/hqt/projects/minecraft-hypixel-zombies/docs/replay/gameplay_log.md), Round 30 (`70` Normal T9 + `15` Guardian + `15` Ender + `1` Broodmother = `100 + Boss`), and exact wave spawn offsets (`[10,20]`, `[10,20,35]`, ..., `[10,24,45]`) from [docs/wiki/rounds-and-mobs.md](file:///home/hqt/projects/minecraft-hypixel-zombies/docs/wiki/rounds-and-mobs.md).
  - `DifficultyScaler` applies Hard (exact Match 2 R1–14 additions + `+30%` count / `+25%` HP / Diamond Sword R13+ / 5 boss rounds / 2× Broodmother R30) and RIP (`+50%` count / `+50%` HP / 6 boss rounds / 3× Broodmother R30).
  - Power Station Blazes (R15–18) spawn inside Power Station once unlocked (or at active unlocked windows if Power Station remains closed).
- **Enemy Equipment & Custom AI (`EnemyEquipmentBuilder`, `EnemyAiController`)**:
  - Builds exact replay leather hex colors (`#000000` Normal T1–T5, `#ff5555` Empowered, `#ffaa00` Fire/Magma, `#aaaaaa` Skelefish, `#01aaaa` Guardian, `#382447` Ender, `#aa0000/#ff5555/#ffaa00` Inferno), chain/iron armor progression T5–T9, enchanted weapons/armor, TNT helmets (`46`), and Base64 mob heads via `NmsBridge`.
  - Sets `FOLLOW_RANGE = 96.0`, archetype movement speed, and knockback resistance (`1.0` for Ender Zombie and all 3 Bosses) via `NmsBridge.setMobAttributes`.
  - **Window Breach AI**: Newly spawned mobs start at `window.outsideSpawn` in `APPROACHING_WINDOW` state and navigate to `window.insideTarget`. While blocked by slabs, the mob breaks 1 slab every `30 ticks` (`1.5s`) via `MechanicsService.damageWindowSlab`. Once `isWindowPassable(windowId, isWolf)` returns true, the mob transitions to `CHASING_PLAYER`, walks through the opening, and targets the nearest `ALIVE` player (ignoring `DOWNED`/`DEAD` players).
  - **Special & Boss Abilities (`BossAbilityController`)**:
    - `Lil Bombie`: explodes on death (radius `3.0`, deals player damage, does not break terrain).
    - `Magma Zombie`: spawns `3x` `MAGMA_CUBE_SPLIT` (`size=2`, `5 HP`, `0 Gold`) on death unless killed outside a window.
    - `Skelefish`: spawns `1x` `SILVERFISH_SPLIT` when its arrow hits a player.
    - `Guardian Zombie`: periodically spawns a short-lived `GUARDIAN_SPLIT` laser attack or direct laser beam damage to nearby players.
    - `Ender Zombie`: immune to knockback and Elder Gun stun; gains Speed II (`+40%` speed) on first hit; spawns `1x` `ENDERMITE_SPLIT` on death that teleports toward distant players.
    - `Bombie` (R10): `240 / 550 / 750 HP`; explodes every `2.5s` (particle + sound + AoE player damage) and summons `Lil Bombie` every `5.0s`.
    - `Inferno` (R20): `330 / 550 / 750 HP`; ignites on melee, fires fireballs, and leaves temporary fire particles/damage zones behind it.
    - `Broodmother` (R30): `550 / 550x2 / 750x3 HP`; fires simultaneous laser beams at nearby players with Guardian laser sound/particles.

### 6.4 Map Mechanics, UI/FX, and Commands (`com.zombies.mechanics`, `com.zombies.ui`, `com.zombies.command`)

- **Doors (`DoorManagerImpl`)**: Restores exact 99 door blocks on reset. Right-clicking a closed door deducts cost, sets all door blocks to Air, grants buyer Speed I for 5s, unlocks `door.unlocksAreas`, removes both side holograms, plays `random.door_open` + `mob.enderdragon.growl`, and broadcasts title + chat.
- **Windows (`WindowManagerImpl`)**:
  - Manages all 30 windows (174 Oak Slabs `126:0`).
  - Spawns 30 invisible NoAI/Silent baby Villagers at `insideTarget` on Round 1 start (matching replay) and despawns them on reset.
  - Sends client-side `Material.BARRIER` (`166:0`) for every broken `topRow` slab to all players every 10 ticks so players cannot jump through broken windows while zombies pass freely.
  - Sneaking within `2.5` blocks of a damaged window repairs `1` slab per `20 ticks` (`1.0s`), awarding `+10 Gold` (`+20 Gold` in Double Gold), playing `mob.zombie.wood`, and sending exact replay start/complete/cancel/enemy-nearby chat messages.
- **Power Switch (`PowerSwitchManagerImpl`)**: Lever `(6, 83, 43)` toggles `69:2 -> 69:10` for `1,000 Gold`, sets `session.setPowerActive(true)`, calls `ShopService.onPowerActivated()`, plays the 3-sound activation chord, and broadcasts the Power title.
- **Power-Ups (`PowerUpManagerImpl`, `PowerUpPatternScheduler`)**:
  - Independently picks Pattern A or B for Insta-Kill and Max Ammo at match start, plus random Double Gold drops on non-boss rounds.
  - Suppresses drops and despawns uncollected power-ups when a boss round starts.
  - Tracks `1200`-tick (`60s`) ground lifetime with white-flash warning in the last `200` ticks (`10s`), floating item + hologram + `NOTE` particles, firework burst on pickup, and drives the Wither Bossbar every `2 ticks`.
- **Downed & Revive (`DownedReviveManagerImpl`)**:
  - Intercepts lethal damage via `EntityDamageEvent`, transitions player to `DOWNED`, checks `session.checkGameOver()`, spawns sleeping-bed NPC via `NmsBridge` + 3-line hologram (`HOLD SNEAK TO REVIVE!`, 15-segment bar, `25.0s` timer), and teleports/immobilizes real player invisibly at the downed spot.
  - Teammate sneaking within `2.5` blocks advances revive (`1.5s` base, `0.3s` with `FAST_REVIVE`), updates actionbar `§aReviving §7<Player> §7- §c<X.X>s`, and restores player on completion.
  - Bleedout expiry transitions to `DEAD` (spectator), clears all perks and Gun #3, and awaits next-round respawn or Team Machine `Full Revive`.
- **Commands (`ZombiesCommand`)**:
  - `/zombies join` (`zombies.play`): Join the Dead End lobby world and pre-game queue.
  - `/zombies leave` (`zombies.play`): Leave the match and return to default world spawn.
  - `/zombies start [normal|hard|rip]` (`zombies.admin`): Force-start the match immediately with 1–4 players on the selected difficulty.
  - `/zombies stop` / `/zombies reset` (`zombies.admin`): End the active match and restore the Dead End arena cleanly.
  - `/zombies setup` (`zombies.admin`): Verify or regenerate the `zombies_dead_end` world from the bundled `.zmap.gz` snapshot.
  - `/zombies round <1-30>` / `/zombies gold <player> <amount>` / `/zombies status` (`zombies.admin`): Debug and QA commands for live server testing.

---

## 7. Map Deployment and Reset Procedure

### Startup and World Creation Procedure

1. On `ZombiesPlugin.onEnable()`, `ZmapLoader` reads `maps/dead_end_world.zmap.gz` from the plugin JAR into an in-memory map of 52 `ChunkSnapshot` objects (`~450 KB` RAM, `< 10 ms` load time).
2. `MapDataLoader` parses `maps/dead_end_interactables.json` into a `DeadEndMapData` instance.
3. `ArenaWorldManager` creates or loads world `zombies_dead_end` with `DeadEndChunkGenerator`, sets `WorldType.FLAT`, disables weather/daylight/mob-spawning gamerules (`doDaylightCycle=false`, `doMobSpawning=false`, `doFireTick=false`, `keepInventory=true`), and loads the 52 arena chunks.
4. `TileEntityPopulator` applies the 30 Signs, 25 Block Entities (21 Base64 Skulls, 2 Banners, 2 Beacons), and 1 Painting on first world generation.
5. `ArenaResetter` verifies initial door blocks (`99`), window slabs (`174`), Power Switch lever (`69:2`), Armor display stands (`5`), and static holograms.

### Between-Match Reset Procedure (< 1 ms, Zero World Reload)

1. Despawn all active enemies, split mobs, baby-Villager anchors, dropped power-ups, downed NPCs, and dynamic holograms.
2. Restore all `99` door blocks from `DeadEndMapData.doors[*].blocks` to their exact `block_id:data`.
3. Restore all `174` window blocks from `DeadEndMapData.windows[*].blocks` to Oak Wood Slab (`126:0`) and clear fake Barriers.
4. Reset Power Switch lever `(6, 83, 43)` to `69:2`.
5. Clear active Lucky Chest sky Beacons (`0:0`), reset chest states, respawn initial door/shop/perk holograms, and restore Lobby state.

---

## 8. Verification and Testing Plan

### Automated Build and Bytecode Gates

Run from workspace root after every phase:

```bash
mvn -B clean verify
```

Verify Java 8 bytecode compatibility across every compiled class:

```bash
find target/classes -name '*.class' -exec javap -v {} + | grep 'major version' | sort -u
# Expected output: major version: 52
```

Verify standalone JAR packaging:

```bash
jar tf target/hypixel-zombies-1.0.0-SNAPSHOT.jar | grep -E 'plugin\.yml|config\.yml|dead_end_world\.zmap\.gz|dead_end_interactables\.json'
```

### Required Unit and Integration Test Suites (JUnit 5 + Mockito 4.11)

| Test Suite | Owner | Must Verify |
|---|---|---|
| `ZmapLoaderTest` | `core-world` | Loads real `dead_end_world.zmap.gz`; verifies magic `"ZMAP"`, version `1`, `52` chunks, `165,743` non-air blocks, all `99` door blocks closed, all `174` window slabs = `126:0`, lever `(6,83,43)` = `69:2` |
| `MapDataLoaderTest` | `core-world` | Parses real `dead_end_interactables.json`; verifies 8 doors, 30 windows, 4 wall-buys, 5 armor shops, 7 perks, 3 machines, 6 Lucky Chests, 30 signs, 25 block entities |
| `GameStateMachineTest` | `core-world` | Transitions `LOBBY -> COUNTDOWN -> IN_GAME -> VICTORY/GAME_OVER -> RESETTING -> LOBBY`; solo force-start; Game Over only when all players are Downed/Dead; next-round respawn |
| `EconomyAndAreaTest` | `core-world` | Body/crit/melee/repair/Insta-Kill gold; Double Gold 2x scaling; insufficient gold rejection; `AreaTracker` returns exact `AreaId` for all 8 room landmarks |
| `WeaponAndRaycasterTest` | `weapons-shops` | Exact stats for all 13 Dead End weapons + Ultimate upgrades + Gold Digger I–V; Sniper `30/40` & 2-enemy pierce; Shotgun 10-pellet spread; Zombie Zapper 4/5 chain; Zombie Soaker 3x/4x vs fire mobs; Quick Fire `-25%` cooldown; independent per-slot weapon swapping; reload cancel on slot switch |
| `ShopAndMachineTest` | `weapons-shops` | Wall-buy + ammo refill preserving Ultimate; non-sequential armor unlock; 3-perk cap + power gating; Lucky Chest single-roller lock + 5-use relocation; Ultimate Machine `1,500g`; Team Machine Ammo Supply / Full Revive / Dragon's Wrath escalating cost |
| `RoundTableAndWaveTest` | `enemies-waves` | Exact R1–30 wave spawn timers; exact Normal R1–29 counts from replay; Hard/RIP boss round schedules and scaling; spawns restricted to unlocked areas |
| `EnemyAiAndBossTest` | `enemies-waves` | Window-approach -> slab-break -> chase transition; Magma Zombie 3-cube split (suppressed outside window); Ender Zombie knockback/stun immunity + enrage + Endermite split; Skelefish Silverfish spawn; Bombie/Inferno/Broodmother boss abilities and Insta-Kill immunity |
| `MechanicsTest` | `mechanics-ui` | Door unlock & area expansion; Window 6-slab vs 4-slab break/repair (`+10g`/`+20g`), top-row fake Barrier tracking, enemy-nearby repair block; Power Switch `1,000g`; Power-Up Patterns A/B, boss-round suppression, 60s despawn; Downed 25s bleedout, 1.5s vs 0.3s Fast Revive, perk + Gun #3 loss on death |
| `UiAndCommandTest` | `mechanics-ui` | Scoreboard 16+16 line split with zero overflow; exact chat/title/actionbar templates; `/zombies` subcommand permissions and argument validation |
| `FullMatchIntegrationTest` | Phase 3 Verifier | Headless multi-module simulation with `NoOpNmsBridge`: lobby join -> force start -> R1 spawn -> window break -> shoot/headshot -> door open -> power switch -> perk buy -> downed/revive -> power-up pickup -> R30 clear -> reset |

---

## 9. Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Gson `2.2.4` API mismatch | Compile or runtime failure on Spigot 1.8.8 | Compile strictly against `spigot-api:1.8.8` (`provided`); forbid post-2.2.4 Gson methods in `MapDataLoader` |
| NMS reflection failure on custom 1.8.8 forks (PaperSpigot / TacoSpigot) | Missing titles, actionbars, or custom mob speed | Resolve NMS package dynamically from `Bukkit.getServer().getClass().getPackage().getName()`, log clear startup diagnostics, and degrade safely per method without crashing the game loop |
| Zombies getting stuck outside windows or losing player aggro | Unfinishable rounds | Set `FOLLOW_RANGE = 96.0`, keep invisible inside-window anchors, and add a stuck-mob watchdog (if an outside mob makes zero progress for 10s, nudge toward its window opening; if an indoor mob stalls for 15s, re-issue pathfinding toward nearest alive player) |
| Parallel merge conflicts across 4 implementation workers | Broken builds or overwritten code | Freeze `com.zombies.api.*` and `com.zombies.model.*` in Phase 1 before parallel Phase 2 starts; enforce strict disjoint package ownership |
