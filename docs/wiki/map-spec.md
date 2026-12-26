# Hypixel Zombies — Dead End Map Specification

Map ID: `ZOMBIES_DEAD_END` (**Dead End**).
Theme: Ruined urban city center surrounded by high-rise buildings (released July 6, 2017; Hypixel Build Team).
Primary sources: Hypixel Fandom Wiki (`Dead End (Zombies)`, `Zombies`), cross-referenced with Hypixel community guides.

> **Coordinate Ground Truth Note**: Exact block coordinates for doors, windows, shops, armor stands, machines, and Lucky Chest sites must be imported from `@replay-analyst`'s `docs/replay/interactables.json` and `docs/replay/overview.md`. This document specifies the logical map graph, room contents, window counts, prices, and interactive secrets.

---

## 1. Room Graph and Door Prices

Dead End contains **8 rooms** (1 starting room + 7 unlockable rooms) and **30 windows** total.

### Room Connectivity Diagram
```
                  [Roof Top]
                      | (1,250g)
               [Power Station]
                /            \
      (1,000g) /              \ (1,000g)
         [Gallery]        [Apartments]
             |                  |
      (750g) |                  | (750g)
         [Office]            [Hotel] ---- (750g) ---- [Garden]
              \                /
        (500g) \              / (750g)
                [Alley (Spawn)]
```

### Room Summary Table
| Room | Windows | Door Cost(s) | Connects To | Power Required to Open Door? |
| :--- | :---: | :--- | :--- | :---: |
| **Alley** (Spawn) | 4 | Free (Spawn) | Office, Hotel | No |
| **Office** | 3 | **500 Gold** (from Alley) | Alley, Gallery | No |
| **Hotel** | 6 | **750 Gold** (from Alley) | Alley, Apartments, Garden | No |
| **Gallery** | 3 | **750 Gold** (from Office) | Office, Power Station | No |
| **Apartments** | 4 | **750 Gold** (from Hotel) | Hotel, Power Station | No |
| **Power Station** | 3 | **1,000 Gold** (from Gallery or Apartments) | Gallery, Apartments, Roof Top | No |
| **Roof Top** | 4 | **1,250 Gold** (from Power Station) | Power Station | Verify (check replay) |
| **Garden** | 3 | **750 Gold** (from Hotel) | Hotel | Verify (check replay) |

**Total Windows**: `4 + 3 + 6 + 3 + 4 + 3 + 4 + 3 = 30 windows`.

> **Cross-check note**: Verify from `interactables.json` whether each door displays a single cost regardless of side (e.g., Office↔Gallery = 750g, Gallery↔Power Station = 1,000g, Apartments↔Power Station = 1,000g) and whether opening the **Garden** or **Roof Top** door requires the Power Switch to be active first (or if only the machines inside them require power).

---

## 2. Room-by-Room Contents (Weapons, Armor, Perks, Machines)

### 2.1 Alley (Spawn Room)
- **Windows**: 4
- **Perks**:
  - **Fast Revive** — **500 Gold** (requires Power)
- **Easter Eggs**:
  - **Brown Mushroom** (near Hotel door): Clicking grants **Absorption II** (4 temporary hearts).
  - **Red Car Button** (lower red car, not on tires): Right-clicking heals the player to full HP with chat message `"There you go, sir! Fully healed."` (usable once).

### 2.2 Office
- **Windows**: 3
- **Wall Weapon**:
  - **Shotgun** — **500 Gold** (verify 500 vs 400 Gold in replay)
- **Armor**:
  - **Leather Leggings & Boots** — **75 Gold** (`Zombies` wiki) or **100 Gold** (`Dead End` wiki) — **verify exact price in replay**
- **Perks**:
  - **Extra Weapon** — **1,500 Gold** (requires Power)

### 2.3 Hotel
- **Windows**: 6
- **Wall Weapon**:
  - **Rifle** — **500 Gold** (verify exact price in replay)
- **Armor**:
  - **Leather Helmet & Chestplate** — **50 Gold**
- **Perks**:
  - **Flame Bullets** — **750 Gold** (requires Power; Dead End exclusive)
  - **Frozen Bullets** — **1,000 Gold** (requires Power)
- **Easter Egg**:
  - **Two Levers** (Hotel side of the Alley–Hotel door): One lever teleports the player to a secret chest room underneath the Office for a short duration. Opening chests awards random Gold (scaled by Double Gold) before teleporting the player back (usable once).

### 2.4 Gallery (Art Gallery)
- **Windows**: 3
- **Armor**:
  - **Gold Helmet & Chestplate** — **500 Gold**
- **Perks**:
  - **Speed** — **500 Gold** (requires Power)
- **Tactical Note**: The stairwell connecting Gallery and Power Station ("G-Step") is a primary defensive choke point when one Gallery door remains closed.

### 2.5 Apartments
- **Windows**: 4
- **Wall Weapon**:
  - **Sniper** — **900 Gold** (verify 900 vs 750 Gold in replay)
- **Armor**:
  - **Iron Leggings & Boots** — **700 Gold**
- **Perks**:
  - **Quick Fire** (also listed as Fast-Fire) — **1,000 Gold** (requires Power)
- **Easter Egg**:
  - **Stone Buttons** (near Iron Leggings & Boots shop): One button grants **100 Gold** (scaled by Double Gold); wrong buttons display `"Not this one!"` (usable once).

### 2.6 Power Station
- **Windows**: 3
- **Core Objective**:
  - **Power Switch** — Activates map power, enabling all Perk Machines, the Ultimate Machine, and the Team Machine. (Verify whether flipping the Power Switch costs **1,000 Gold** or **0 Gold** in replay.)
- **Wall Weapon**:
  - **Rocket Launcher** — **1,000 Gold** (verify whether Rocket Launcher is a Power Station wall-buy, a Lucky Chest drop, or both, and confirm exact price in replay)
- **Special Spawns**:
  - **Blazes** spawn directly inside the Power Station starting on Round 15 (4 Blazes on Round 15 per `Dead End` wiki).

### 2.7 Roof Top
- **Windows**: 4
- **Armor**:
  - **Iron Helmet & Chestplate** — **800 Gold**
- **Perks**:
  - **Extra Health** — **1,000 Gold** (requires Power)
- **Machines**:
  - **Team Machine** (requires Power):
    - **Ammo Supply**: 1,000 Gold
    - **Full Revive**: 2,000 Gold
    - **Dragon's Wrath**: 3,000 Gold (+1,000 Gold per subsequent use)

### 2.8 Garden
- **Windows**: 3
- **Machines**:
  - **Ultimate Machine** — **1,500 Gold** per upgrade (requires Power)

---

## 3. Armor Shop Summary (Dead End)

Armor pieces on Dead End are **not sequential**: a player may skip Leather or Gold armor and purchase Iron pieces directly once the relevant room is open. Purchased armor is **kept permanently**, even after death/bleedout.

| Armor Pair | Room | Wiki Price | Notes |
| :--- | :--- | :--- | :--- |
| Leather Helmet & Chestplate | Hotel | **50 Gold** | Matches both wiki pages |
| Leather Leggings & Boots | Office | **75 Gold** or **100 Gold** | **Discrepancy**: `Zombies` says 75g; `Dead End` says 100g |
| Gold Helmet & Chestplate | Gallery | **500 Gold** | Matches both wiki pages |
| Iron Leggings & Boots | Apartments | **700 Gold** | Matches both wiki pages |
| Iron Helmet & Chestplate | Roof Top | **800 Gold** | Matches both wiki pages |

*(Dead End has no Gold Leggings & Boots shop and no Diamond Armor.)*

---

## 4. Lucky Chest on Dead End

- **Cost**: **1,000 Gold** per roll.
- **Relocation**: Moves to another preset chest spot after **5 uses**.
- **Active Site Indicator**: Inactive chest sites show a hologram telling players where the active Lucky Chest is located (e.g., `"Lucky Chest is not active here!"` or room hint — verify exact hologram strings in `interactables.json`).
- **Preset Sites**: Distributed across unlocked rooms (Office, Hotel, Gallery, Apartments, Power Station, Garden, Roof Top — **not** Alley). Exact chest block coordinates and room assignments must be taken from `@replay-analyst`'s `interactables.json` across Matches 1–3.

---

## 5. Discrepancies and Replay Cross-Check Items for `@architect`

1. **Leather Leggings & Boots price**: 75 Gold (`Zombies`) vs 100 Gold (`Dead End`). Check Office armor stand hologram in `interactables.json`.
2. **Wall-buy weapon prices & Rocket Launcher placement**: Verify exact purchase and ammo-refill prices for Shotgun (Office), Rifle (Hotel), Sniper (Apartments), and Rocket Launcher (Power Station vs Lucky Chest).
3. **Power Switch cost**: Confirm whether activating the Power Switch costs 1,000 Gold or is free after paying 1,000 Gold for the Power Station door.
4. **Door power-gating**: Confirm whether Garden or Roof Top doors require power to unlock, or only require Gold.
5. **Lucky Chest coordinates & initial room**: Extract all inactive + active Lucky Chest hologram locations observed across Matches 1–3.
6. **Window count & coordinates**: Confirm exact count of 30 windows across the 8 rooms and verify initial plank block states.
7. **Easter eggs**: Confirm whether the 4 wiki Easter eggs (Spawn mushroom, red car button, Hotel levers, Apartments buttons) are present on the replay map geometry.
