# Dead End Interactables and Coordinates

Machine-readable data for every interactable, door block footprint, window barricade, shop, perk, machine, Lucky Chest, sign, and tile entity is stored in [interactables.json](file:///home/hqt/projects/minecraft-hypixel-zombies/docs/replay/interactables.json).

All static text holograms in the replay are spawned as invisible `ArmorStand` entities via `Spawn Mob` (`0x0F`, mob type `30`). Line spacing between hologram rows is `0.25` blocks vertically.

## Doors (8 Physical Doors, 10 Holograms)

Each door consists of Quartz Pillar (`155:1`, `155:3`, or `155:4`) and White Stained Glass Pane (`160:0`) blocks. When purchased, all door blocks change to Air (`0:0`), the buyer receives Speed I for 5s (`100` ticks), and the hologram despawns. Two doors (`Gallery <-> Power Station` and `Apartments <-> Power Station`) are bidirectional and display holograms on both sides.

| Door ID | Connection | Cost | Block Footprint (`min` .. `max`) | Block Count & Initial Materials | Hologram Coordinates |
|---|---|---|---|---|---|
| `door_alley_office` | Alley -> Office | 500g | `(26, 68, 42)` .. `(26, 71, 44)` | 12 (`9x 155:4`, `3x 160:0`) | `(24.5, 70.0 / 69.75, 43.5)` |
| `door_alley_hotel` | Alley -> Hotel | 750g | `(11, 68, 20)` .. `(11, 71, 22)` | 12 (`9x 155:4`, `3x 160:0`) | `(13.5, 70.0 / 69.75, 21.5)` |
| `door_office_gallery` | Office -> Gallery | 750g | `(35, 75, 57)` .. `(37, 78, 57)` | 12 (`9x 155:3`, `3x 160:0`) | `(36.5, 77.0 / 76.75, 55.5)` |
| `door_gallery_power` | Gallery <-> Power Station | 1,000g | `(14, 75, 53)` .. `(14, 79, 55)` | 15 (`12x 155:1`, `3x 160:0`) | Gallery side `(16.5, 77.0 / 76.75, 54.5)`; Power side `(12.5, 79.0 / 78.75, 54.5)` |
| `door_hotel_apartments` | Hotel -> Apartments | 750g | `(6, 75, 3)` .. `(8, 78, 3)` | 12 (`9x 155:3`, `3x 160:0`) | `(7.5, 77.0 / 76.75, 1.5)` |
| `door_apartments_power` | Apartments <-> Power Station | 1,000g | `(-9, 76, 30)` .. `(-7, 79, 30)` | 12 (`9x 155:3`, `3x 160:0`) | Apt side `(-7.5, 78.0 / 77.75, 28.5)`; Power side `(-7.5, 79.0 / 78.75, 32.5)` |
| `door_hotel_garden` | Hotel -> Garden | 750g | `(16, 68, -8)` .. `(18, 71, -8)` | 12 (`9x 155:3`, `3x 160:0`) | `(17.5, 70.0 / 69.75, -5.5)` |
| `door_power_rooftop` | Power Station -> Roof Top | 1,250g | `(-14, 82, 53)` .. `(-14, 85, 55)` | 12 (`6x 155:4`, `6x 160:0`) | `(-11.5, 84.0 / 83.75, 54.5)` |

Hologram format: Line 1 `§a<Area Name>`, Line 2 `§6<Cost> Gold`.

## Weapon Wall-Buys (4)

| Weapon | Area | Buy Cost | Ammo Cost | Hologram Coordinates | Hologram Text (Raw) |
|---|---|---|---|---|---|
| Shotgun | Office | 500g | 400g | `(56.5, 74.0 / 73.75, 41.5)` | `§aShotgun` / `§6500 Gold` |
| Rifle | Hotel | 500g | 400g | `(-10.5, 66.0 / 65.75, 30.5)` | `§aRifle` (`§aRifle Ammo`) / `§6500 Gold` (`§6400 Gold`, `§6UNLOCKED`) |
| Sniper | Apartments | 700g | 400g | `(1.5, 74.0 / 73.75, 24.5)` | `§aSniper` (`§aSniper Ammo`) / `§6700 Gold` (`§6400 Gold`) |
| Rocket Launcher | Power Station | 900g | 450g (wiki) | `(3.5, 81.0 / 80.75, 58.5)` | `§aRocket Launcher` / `§6900 Gold` |

## Armor Shops (5)

Each armor shop has a display `ArmorStand` (`0x0E` type `78`) wearing the sold armor pieces (`y = hologram_y + 2.5`) and a two-line hologram below it. After a player buys the armor (or a higher tier), line 2 changes from `§6<Cost> Gold` to `§6UNLOCKED`.

| Armor Set | Area | Cost | Hologram Coordinates | Display Stand Coordinates & Yaw |
|---|---|---|---|---|
| Leather Leggings & Boots | Office | 75g | `(45.5, 74.0 / 73.75, 46.5)` | `(45.5, 76.5, 46.5)`, `yaw = -64` |
| Leather Helmet & Chestplate | Hotel | 50g | `(-2.5, 74.0 / 73.75, -1.5)` | `(-2.5, 76.5, -1.5)`, `yaw = -64` |
| Gold Helmet & Chestplate | Gallery | 500g (wiki) | `(36.5, 74.0 / 73.75, 73.5)` | `(36.5, 76.5, 73.5)`, `yaw = -128` |
| Iron Leggings & Boots | Power Station | 700g | `(-4.5, 74.0 / 73.75, 58.5)` | `(-4.5, 76.5, 58.5)`, `yaw = -128` |
| Iron Helmet & Chestplate | Roof Top | 800g | `(-44.5, 81.0 / 80.75, 44.5)` | `(-44.5, 83.5, 44.5)`, `yaw = -64` |

## Perk Machines (7)

All 7 Perk Machines require Power to be active. Before Power is activated, line 2 shows `§7§oRequires Power!`. After Power is activated, line 2 shows `§6<Cost> Gold`. After purchase, line 2 shows `§aACTIVE`.

| Perk | Area | Cost | Item ID | Hologram Coordinates | Stone Button Block |
|---|---|---|---|---|---|
| Fast Revive | Alley | 500g | `357` (Cookie) | `(10.5, 68.75 / 68.50, 33.0)` | `(11, 68, 33)` |
| Extra Weapon | Office | 1,500g | `265` (Iron Ingot) | `(41.5, 75.75 / 75.50, 46.0)` | — |
| Speed | Gallery | 500g | `353` (Sugar) | `(15.5, 75.75 / 75.50, 48.0)` | — |
| Quick Fire | Apartments | 1,000g | `331` (Redstone) | `(-3.5, 76.75 / 76.50, 35.0)` | `(-4, 77, 35)` |
| Flame Bullets | Hotel | 750g | `377` (Blaze Powder) | `(9.5, 68.75 / 68.50, 5.5)` | `(9, 69, 5)` |
| Frozen Bullets | Garden | 1,000g | `332` (Snowball) | `(16.5, 75.75 / 75.50, -11.5)` | — |
| Extra Health | Roof Top | 1,000g | `371` (Gold Nugget) | `(-15.5, 82.75 / 82.50, 45.5)` | `(-16, 83, 45)` |

## Special Machines (3)

| Machine | Area | Cost / Notes | Hologram Coordinates | Control Block | Hologram Text (Raw) |
|---|---|---|---|---|---|
| Power Switch | Power Station | `1,000 Gold`; flips lever `69:2` -> `69:10` | `(6.5, 82.75 / 82.50, 43.5)` | Lever `(6, 83, 43)` | `§6§lPower Switch` / `§61,000 Gold` -> `§aACTIVE` |
| Ultimate Machine | Garden | `1,500 Gold` per weapon upgrade; requires Power | `(17.5, 68.25 / 68.00, -31.5)` | — | `§a§lUltimate Machine` / `§61,500 Gold` |
| Team Machine | Roof Top | Opens 27-slot Chest GUI `Team Machine`; requires Power | `(-39.5, 82.75 / 82.50, 51.5)` | Stone Button `(-40, 83, 51)` | `§a§lTeam Machine` / `§eRIGHT-CLICK TO OPEN!` |

### Team Machine GUI Layout (27-slot `minecraft:chest`, title `Team Machine`)

- Slot `11`: Arrow (`262`) — `§aAmmo Supply` (`§cAmmo Supply` when unaffordable) — `1,000 Gold`
- Slot `13`: Golden Apple (`322`) — `§aFull Revive` (`§cFull Revive` when unaffordable) — `2,000 Gold`
- Slot `15`: Dragon Egg (`122`) — `§aDragon's Wrath` (`§cDragon's Wrath` when unaffordable) — `3,000 Gold`
- Slot `22`: Barrier (`166`) — `§cClose`

## Lucky Chest Locations (6)

At Round 1 start, the server dynamically places all 6 double chests (`54`) and their purple stained glass blocks (`95:10`), then places an active Beacon (`138:0`) directly below the stained glass at the currently active Lucky Chest location so a purple beam marks it from anywhere on the map.

| ID | Area | Double Chest Blocks (`54`) | Facing Data | Hologram Coordinates | Sky Beacon (`138:0`) / Purple Glass (`95:10`) |
|---|---|---|---|---|---|
| `lucky_chest_alley` | Alley | `(16, 68, 17)`, `(17, 68, 17)` | `3` (South) | `(17.0, 68.5, 17.5)` | `(16, 99, 17)` / `(16, 100, 17)` |
| `lucky_chest_hotel` | Hotel | `(-9, 67, 23)`, `(-9, 67, 24)` | `5` (East) | `(-8.5, 67.5, 24.0)` | `(-9, 88, 24)` / `(-9, 89, 24)` |
| `lucky_chest_apartments` | Apartments | `(-8, 75, 48)`, `(-8, 75, 49)` | `5` (East) | `(-7.5, 75.5, 49.0)` | `(-8, 94, 49)` / `(-8, 95, 49)` |
| `lucky_chest_power_station` | Power Station | `(5, 82, 49)`, `(5, 82, 50)` | `4` (West) | `(5.5, 82.5, 50.0)` | `(5, 94, 49)` / `(5, 95, 49)` |
| `lucky_chest_office` | Office | `(33, 75, 53)`, `(33, 75, 54)` | `5` (East) | `(33.5, 75.5, 54.0)` | `(33, 121, 54)` / `(33, 122, 54)` |
| `lucky_chest_gallery` | Gallery | `(39, 75, 65)`, `(39, 75, 66)` | `5` (East) | `(39.5, 75.5, 66.0)` | `(39, 83, 65)` / `(39, 84, 65)` |

Active Lucky Chest hologram states:
- Idle: `§5Lucky Chest` / `§e§l1,000 Gold`
- Rolling: `§5Lucky Chest` / `§e§l<Player> is rolling...` / `§6<Cycling Weapon Name>` (with `Block Action 0x24` keeping chest lid open)
- Claimable (10s window): `§5Lucky Chest` / `§eRIGHT-CLICK TO CLAIM` / `§6<Won Weapon Name>`

## Windows / Barricades (30 Total)

Every window starts intact with Oak Wood Slabs (`126:0`): 27 windows have 6 slabs (`3 wide x 2 high`), and 3 Roof Top windows (`W01`, `W02`, `W04`) have 4 slabs (`2 wide x 2 high`), totaling **174 slab blocks**. At Round 1 start, the server spawns an invisible baby Villager (`0x0F`, type `120`, `meta[0]=0x20`, `meta[12]=-1`) just inside each window so zombies pathfind toward the window.

Area distribution (proven by first-break timestamps against door-open timestamps across all 3 matches): **Alley (4)**, **Office (3)**, **Hotel (6)**, **Gallery (3)**, **Apartments (4)**, **Power Station (3)**, **Garden (3)**, **Roof Top (4)**.

| ID | Area | Slabs | Slab Box (`min` .. `max`) | Inside Villager Anchor | Outside Spawn Point |
|---|---|---|---|---|---|
| `W15` | Alley | 6 | `(10, 70, 26)` .. `(10, 71, 28)` | `(12.5, 68.0, 28.5)` | `(8.0, 69.0, 27.0)` |
| `W16` | Alley | 6 | `(10, 70, 38)` .. `(10, 71, 40)` | `(12.5, 68.0, 40.5)` | `(8.0, 69.0, 39.0)` |
| `W26` | Alley | 6 | `(35, 71, 14)` .. `(37, 72, 14)` | `(36.5, 69.0, 16.5)` | `(36.0, 70.0, 12.0)` |
| `W27` | Alley | 6 | `(37, 71, 24)` .. `(37, 72, 26)` | `(36.5, 69.0, 26.5)` | `(39.0, 70.0, 25.0)` |
| `W28` | Office | 6 | `(39, 77, 34)` .. `(41, 78, 34)` | `(40.5, 75.0, 36.5)` | `(40.0, 76.0, 32.0)` |
| `W29` | Office | 6 | `(46, 77, 34)` .. `(48, 78, 34)` | `(48.5, 75.0, 36.5)` | `(47.0, 76.0, 32.0)` |
| `W30` | Office | 6 | `(51, 77, 58)` .. `(53, 78, 58)` | `(52.5, 75.0, 58.5)` | `(52.0, 76.0, 60.0)` |
| `W08` | Hotel | 6 | `(-8, 69, 18)` .. `(-6, 70, 18)` | `(-5.5, 67.0, 20.5)` | `(-7.0, 68.0, 16.0)` |
| `W09` | Hotel | 6 | `(-5, 69, 37)` .. `(-3, 70, 37)` | `(-3.5, 67.0, 36.5)` | `(-4.0, 68.0, 39.0)` |
| `W11` | Hotel | 6 | `(-1, 77, -16)` .. `(1, 78, -16)` | `(0.5, 75.0, -13.5)` | `(0.0, 76.0, -18.0)` |
| `W19` | Hotel | 6 | `(20, 77, -2)` .. `(20, 78, 0)` | `(20.5, 75.0, 0.5)` | `(18.0, 76.0, -1.0)` |
| `W20` | Hotel | 6 | `(22, 70, -2)` .. `(22, 71, 0)` | `(22.5, 68.0, 0.5)` | `(24.0, 69.0, -1.0)` |
| `W21` | Hotel | 6 | `(25, 70, 9)` .. `(25, 71, 11)` | `(24.5, 68.0, 10.5)` | `(27.0, 69.0, 10.0)` |
| `W18` | Gallery | 6 | `(19, 77, 63)` .. `(21, 78, 63)` | `(20.5, 75.0, 62.5)` | `(20.0, 76.0, 65.0)` |
| `W22` | Gallery | 6 | `(25, 77, 70)` .. `(25, 78, 72)` | `(26.5, 75.0, 72.5)` | `(23.0, 76.0, 71.0)` |
| `W24` | Gallery | 6 | `(27, 77, 49)` .. `(27, 78, 51)` | `(26.5, 75.0, 50.5)` | `(29.0, 76.0, 50.0)` |
| `W05` | Apartments | 6 | `(-12, 77, 20)` .. `(-12, 78, 22)` | `(-9.5, 75.0, 22.5)` | `(-14.0, 76.0, 21.0)` |
| `W07` | Apartments | 6 | `(-10, 77, 44)` .. `(-10, 78, 46)` | `(-7.5, 75.0, 46.5)` | `(-12.0, 76.0, 45.0)` |
| `W12` | Apartments | 6 | `(1, 77, 59)` .. `(3, 78, 59)` | `(2.5, 75.0, 58.5)` | `(2.0, 76.0, 61.0)` |
| `W17` | Apartments | 6 | `(14, 77, 5)` .. `(14, 78, 7)` | `(14.5, 75.0, 6.5)` | `(12.0, 76.0, 6.0)` |
| `W06` | Power Station | 6 | `(-11, 84, 59)` .. `(-9, 85, 59)` | `(-10.0, 82.0, 57.5)` | `(-10.0, 83.0, 61.0)` |
| `W10` | Power Station | 6 | `(-3, 84, 59)` .. `(-1, 85, 59)` | `(-1.5, 82.0, 58.5)` | `(-2.0, 83.0, 61.0)` |
| `W13` | Power Station | 6 | `(1, 84, 36)` .. `(3, 85, 36)` | `(2.5, 82.0, 38.5)` | `(2.0, 83.0, 34.0)` |
| `W14` | Garden | 6 | `(4, 69, -14)` .. `(4, 70, -12)` | `(6.5, 67.0, -11.5)` | `(2.0, 68.0, -13.0)` |
| `W23` | Garden | 6 | `(26, 69, -29)` .. `(28, 70, -29)` | `(28.5, 67.0, -27.5)` | `(27.0, 68.0, -31.0)` |
| `W25` | Garden | 6 | `(30, 69, -14)` .. `(30, 70, -12)` | `(30.5, 67.0, -11.5)` | `(32.0, 68.0, -13.0)` |
| `W01` | Roof Top | 4 | `(-46, 84, 32)` .. `(-46, 85, 33)` | `(-43.5, 82.0, 34.5)` | `(-48.0, 83.0, 32.5)` |
| `W02` | Roof Top | 4 | `(-33, 84, 29)` .. `(-32, 85, 29)` | `(-31.5, 82.0, 30.5)` | `(-32.5, 83.0, 27.0)` |
| `W03` | Roof Top | 6 | `(-21, 84, 58)` .. `(-19, 85, 58)` | `(-19.5, 82.0, 58.5)` | `(-20.0, 83.0, 60.0)` |
| `W04` | Roof Top | 4 | `(-19, 84, 34)` .. `(-18, 85, 34)` | `(-17.5, 82.0, 36.5)` | `(-18.5, 83.0, 32.0)` |
