package com.zombies.shop;

import com.zombies.api.EconomyService;
import com.zombies.api.EnemyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.MechanicsService;
import com.zombies.api.UiService;
import com.zombies.model.AreaId;
import com.zombies.model.ArmorSlotGroup;
import com.zombies.model.ArmorTier;
import com.zombies.model.BlockPos;
import com.zombies.model.GameState;
import com.zombies.model.PerkId;
import com.zombies.model.PlayerSession;
import com.zombies.model.SpawnPoint;
import com.zombies.model.Vec3;
import com.zombies.model.WeaponId;
import com.zombies.model.WeaponSlotState;
import com.zombies.model.map.ArmorShopDef;
import com.zombies.model.map.BlockEntityDef;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.DoorDef;
import com.zombies.model.map.LuckyChestConfig;
import com.zombies.model.map.LuckyChestSiteDef;
import com.zombies.model.map.PaintingDef;
import com.zombies.model.map.PerkMachineDef;
import com.zombies.model.map.PowerSwitchDef;
import com.zombies.model.map.SignDef;
import com.zombies.model.map.TeamMachineDef;
import com.zombies.model.map.TeamMachineItemDef;
import com.zombies.model.map.UltimateMachineDef;
import com.zombies.model.map.WallBuyDef;
import com.zombies.model.map.WindowDef;
import com.zombies.nms.NmsBridge;
import com.zombies.weapon.WeaponRegistry;
import com.zombies.weapon.WeaponServiceImpl;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ShopAndMachineTest {

    private GameContext context;
    private GameSession gameSession;
    private EconomyService economy;
    private EnemyService enemyService;
    private MechanicsService mechanicsService;
    private UiService uiService;
    private NmsBridge nmsBridge;
    private World world;
    private DeadEndMapData mapData;

    private Player player1;
    private PlayerInventory inv1;
    private PlayerSession session1;
    private Player player2;
    private PlayerInventory inv2;
    private PlayerSession session2;

    private WeaponServiceImpl weaponService;
    private ShopServiceImpl shopService;
    private boolean powerActive;
    private final Map<UUID, Integer> goldBalances = new HashMap<UUID, Integer>();

    @BeforeEach
    void setUp() {
        context = mock(GameContext.class);
        gameSession = mock(GameSession.class);
        economy = mock(EconomyService.class);
        enemyService = mock(EnemyService.class);
        mechanicsService = mock(MechanicsService.class);
        uiService = mock(UiService.class);
        nmsBridge = mock(NmsBridge.class);
        world = mock(World.class);

        Block mockBlock = mock(Block.class);
        when(world.getBlockAt(anyInt(), anyInt(), anyInt())).thenReturn(mockBlock);

        mapData = buildTestDeadEndMapData();

        player1 = mock(Player.class);
        inv1 = mock(PlayerInventory.class);
        UUID p1Id = UUID.randomUUID();
        session1 = new PlayerSession(p1Id, "Alice");
        setupPlayerMock(player1, inv1, p1Id, "Alice", new Location(world, 13.5, 68.0, 19.5));

        player2 = mock(Player.class);
        inv2 = mock(PlayerInventory.class);
        UUID p2Id = UUID.randomUUID();
        session2 = new PlayerSession(p2Id, "Bob");
        setupPlayerMock(player2, inv2, p2Id, "Bob", new Location(world, 20.5, 68.0, 20.5));

        goldBalances.put(p1Id, 10000);
        goldBalances.put(p2Id, 10000);

        when(economy.getGold(any(UUID.class))).thenAnswer(inv -> {
            Integer v = goldBalances.get(inv.getArgument(0));
            return v != null ? v : 0;
        });
        when(economy.canAfford(any(UUID.class), anyInt())).thenAnswer(inv -> {
            UUID id = inv.getArgument(0);
            int cost = inv.getArgument(1);
            return goldBalances.getOrDefault(id, 0) >= cost;
        });
        when(economy.spendGold(any(UUID.class), anyInt())).thenAnswer(inv -> {
            UUID id = inv.getArgument(0);
            int cost = inv.getArgument(1);
            int cur = goldBalances.getOrDefault(id, 0);
            if (cur < cost) {
                return false;
            }
            goldBalances.put(id, cur - cost);
            return true;
        });

        powerActive = false;
        when(gameSession.getState()).thenReturn(GameState.IN_GAME);
        when(gameSession.isPowerActive()).thenAnswer(inv -> powerActive);
        when(gameSession.getPlayerSession(p1Id)).thenReturn(session1);
        when(gameSession.getPlayerSession(p2Id)).thenReturn(session2);
        when(gameSession.getOnlinePlayers()).thenReturn(Arrays.asList(player1, player2));
        when(gameSession.getAlivePlayers()).thenReturn(Arrays.asList(player1, player2));

        when(context.getSession()).thenReturn(gameSession);
        when(context.getEconomy()).thenReturn(economy);
        when(context.getEnemies()).thenReturn(enemyService);
        when(context.getMechanics()).thenReturn(mechanicsService);
        when(context.getUi()).thenReturn(uiService);
        when(context.getNms()).thenReturn(nmsBridge);
        when(context.getArenaWorld()).thenReturn(world);
        when(context.getMapData()).thenReturn(mapData);

        weaponService = new WeaponServiceImpl(context);
        when(context.getWeapons()).thenReturn(weaponService);

        shopService = new ShopServiceImpl(context, new Random(7L));
        when(context.getShops()).thenReturn(shopService);

        weaponService.giveStarterLoadout(player1);
        weaponService.giveStarterLoadout(player2);
        shopService.initArenaShops();
    }

    @Test
    void wallBuyPurchasesIntoEmptySlotReplacesWhenFullAndRefillsPreservingUltimate() {
        // Click outside 2.5 blocks does nothing
        assertFalse(shopService.handleInteract(player1, new Location(world, 100, 74, 100), null));

        // Buy Rifle in Hotel (500g) -> fills Gun #2 (index 1)
        WallBuyDef rifleWall = mapData.getWallBuyById("wall_rifle");
        assertTrue(shopService.handleInteract(player1, rifleWall.getHologramPos().toLocation(world), null));
        assertEquals(9500, goldBalances.get(player1.getUniqueId()));
        assertEquals(WeaponId.RIFLE, session1.getGunSlot(1).getWeaponId());
        assertEquals(288, session1.getGunSlot(1).getTotalAmmo());

        // Upgrade Rifle to Ultimate (315 ammo, 35 clip), shoot some bullets, then refill at wall-buy (400g)
        when(inv1.getHeldItemSlot()).thenReturn(2);
        assertTrue(weaponService.upgradeHeldWeapon(player1));
        assertEquals(1, session1.getGunSlot(1).getUpgradeTier());
        session1.getGunSlot(1).setClipAmmo(10);
        session1.getGunSlot(1).setReserveAmmo(100);

        assertTrue(shopService.handleInteract(player1, rifleWall.getHologramPos().toLocation(world), null));
        assertEquals(9100, goldBalances.get(player1.getUniqueId()));
        assertEquals(1, session1.getGunSlot(1).getUpgradeTier(), "Refill must preserve Ultimate tier");
        assertEquals(315, session1.getGunSlot(1).getTotalAmmo());
        assertEquals(35, session1.getGunSlot(1).getClipAmmo());

        // Buy Sniper (700g) while both base gun slots are full and holding slot 1 (Pistol) -> replaces Pistol
        when(inv1.getHeldItemSlot()).thenReturn(1);
        WallBuyDef sniperWall = mapData.getWallBuyById("wall_sniper");
        assertTrue(shopService.handleInteract(player1, sniperWall.getHologramPos().toLocation(world), null));
        assertEquals(8400, goldBalances.get(player1.getUniqueId()));
        assertEquals(WeaponId.SNIPER, session1.getGunSlot(0).getWeaponId());
    }

    @Test
    void armorShopSupportsNonSequentialUpgradeAndBlocksDowngrade() {
        // Buy Iron Upper directly (800g) without Leather or Gold
        ArmorShopDef ironUpper = mapData.getArmorShopById("armor_iron_upper");
        assertTrue(shopService.handleInteract(player1, ironUpper.getHologramPos().toLocation(world), null));
        assertEquals(9200, goldBalances.get(player1.getUniqueId()));
        assertEquals(ArmorTier.IRON, session1.getUpperArmor());

        ArgumentCaptor<ItemStack> helmetCap = ArgumentCaptor.forClass(ItemStack.class);
        verify(inv1).setHelmet(helmetCap.capture());
        assertEquals(Material.IRON_HELMET, helmetCap.getValue().getType());

        // Hologram updates to UNLOCKED for Iron & superseded Gold/Leather upper shops
        verify(uiService, atLeastOnce()).updateHologram(
                eq(ArmorShopManager.hologramId(ironUpper)),
                argThat(lines -> lines.contains(ArmorShopManager.UNLOCKED_LINE)));

        // Attempting to buy Gold Upper (500g) afterwards must be rejected and spend 0 gold
        ArmorShopDef goldUpper = mapData.getArmorShopById("armor_gold_upper");
        assertTrue(shopService.handleInteract(player1, goldUpper.getHologramPos().toLocation(world), null));
        assertEquals(9200, goldBalances.get(player1.getUniqueId()));
        assertEquals(ArmorTier.IRON, session1.getUpperArmor());
    }

    @Test
    void perkMachinesEnforcePowerGateThreePerkCapNoDuplicatesAndApplyEffects() {
        PerkMachineDef speedPerk = mapData.getPerkMachineById("perk_speed");
        PerkMachineDef extraHealth = mapData.getPerkMachineById("perk_extra_health");
        PerkMachineDef extraWeapon = mapData.getPerkMachineById("perk_extra_weapon");
        PerkMachineDef quickFire = mapData.getPerkMachineById("perk_quick_fire");

        // Before power: blocked, 0 gold spent
        assertTrue(shopService.handleInteract(player1, speedPerk.getHologramPos().toLocation(world), null));
        assertEquals(10000, goldBalances.get(player1.getUniqueId()));
        assertTrue(session1.getActivePerks().isEmpty());
        verify(uiService).sendChat(player1, "\u00a77\u00a7oRequires Power!");

        // Activate power
        powerActive = true;
        shopService.onPowerActivated();
        verify(uiService).updateHologram(eq(PerkMachineManager.hologramId(speedPerk)), eq(speedPerk.getLinesRaw()));

        // Buy 3 distinct perks: Speed (500), Extra Health (1000), Extra Weapon (1500)
        assertTrue(shopService.handleInteract(player1, speedPerk.getHologramPos().toLocation(world), null));
        assertTrue(session1.hasPerk(PerkId.SPEED));
        assertEquals(9500, goldBalances.get(player1.getUniqueId()));

        // Duplicate rejected
        assertTrue(shopService.handleInteract(player1, speedPerk.getHologramPos().toLocation(world), null));
        assertEquals(9500, goldBalances.get(player1.getUniqueId()));

        assertTrue(shopService.handleInteract(player1, extraHealth.getHologramPos().toLocation(world), null));
        assertTrue(session1.hasPerk(PerkId.EXTRA_HEALTH));
        verify(player1).setMaxHealth(30.0);

        assertTrue(shopService.handleInteract(player1, extraWeapon.getHologramPos().toLocation(world), null));
        assertTrue(session1.hasPerk(PerkId.EXTRA_WEAPON));
        assertEquals(3, session1.getAvailableGunSlotCount());
        assertEquals(7000, goldBalances.get(player1.getUniqueId()));

        // 4th perk blocked by 3-perk cap
        assertTrue(shopService.handleInteract(player1, quickFire.getHologramPos().toLocation(world), null));
        assertFalse(session1.hasPerk(PerkId.QUICK_FIRE));
        assertEquals(3, session1.getActivePerks().size());
        assertEquals(7000, goldBalances.get(player1.getUniqueId()));
    }

    @Test
    void luckyChestEnforcesSingleRollerLockClaimWindowAndRelocatesAfterFiveUses() {
        LuckyChestManager chestMgr = shopService.getLuckyChestManager();
        LuckyChestSiteDef initialSite = chestMgr.getActiveSite();
        assertNotNull(initialSite);
        assertEquals(initialSite.getArea(), shopService.getActiveLuckyChestArea());

        // Clicking an inactive chest sends guidance message and spends 0 gold
        LuckyChestSiteDef inactiveSite = findOtherSite(initialSite);
        assertTrue(shopService.handleInteract(player1, inactiveSite.getHologramPos().toLocation(world), null));
        assertEquals(10000, goldBalances.get(player1.getUniqueId()));

        // Player 1 rolls active chest (1,000g)
        assertTrue(shopService.handleInteract(player1, initialSite.getHologramPos().toLocation(world), null));
        assertEquals(9000, goldBalances.get(player1.getUniqueId()));
        assertEquals(LuckyChestManager.ChestState.ROLLING, chestMgr.getState());
        verify(nmsBridge, atLeastOnce()).sendChestLidAnimation(eq(player1), eq(initialSite.getChestBlocks().get(0)), eq(true));

        // Player 2 cannot roll while Player 1 is rolling (single-roller lock)
        assertTrue(shopService.handleInteract(player2, initialSite.getHologramPos().toLocation(world), null));
        assertEquals(10000, goldBalances.get(player2.getUniqueId()));

        // Advance 3.0s (60 ticks) -> enters CLAIMABLE state
        for (int i = 0; i < LuckyChestManager.ROLL_DURATION_TICKS; i++) {
            shopService.tickShops();
        }
        assertEquals(LuckyChestManager.ChestState.CLAIMABLE, chestMgr.getState());
        WeaponId wonWeapon = chestMgr.getRolledWeapon();
        assertNotNull(wonWeapon);
        assertTrue(WeaponRegistry.getLuckyChestPool().contains(wonWeapon));

        // Player 2 cannot claim Player 1's weapon
        assertTrue(shopService.handleInteract(player2, initialSite.getHologramPos().toLocation(world), null));
        assertEquals(LuckyChestManager.ChestState.CLAIMABLE, chestMgr.getState());

        // Player 1 claims weapon
        assertTrue(shopService.handleInteract(player1, initialSite.getHologramPos().toLocation(world), null));
        assertEquals(LuckyChestManager.ChestState.IDLE, chestMgr.getState());
        assertEquals(1, chestMgr.getUsesAtCurrentSite());
        verify(nmsBridge, atLeastOnce()).sendChestLidAnimation(eq(player1), eq(initialSite.getChestBlocks().get(0)), eq(false));

        // Perform 4 more uses (total 5 uses) -> Lucky Chest must relocate to a different site!
        for (int use = 2; use <= 5; use++) {
            assertTrue(shopService.handleInteract(player1, initialSite.getHologramPos().toLocation(world), null));
            for (int t = 0; t < LuckyChestManager.ROLL_DURATION_TICKS; t++) {
                shopService.tickShops();
            }
            assertTrue(shopService.handleInteract(player1, initialSite.getHologramPos().toLocation(world), null));
        }

        assertNotEquals(initialSite.getId(), chestMgr.getActiveSite().getId(),
                "Lucky Chest must relocate to a different site after 5 uses");
        assertEquals(0, chestMgr.getUsesAtCurrentSite());

        // Verify 10.0s (200 tick) claim timeout expires unclaimed weapon and closes chest lid
        LuckyChestSiteDef newSite = chestMgr.getActiveSite();
        assertTrue(shopService.handleInteract(player1, newSite.getHologramPos().toLocation(world), null));
        for (int t = 0; t < LuckyChestManager.ROLL_DURATION_TICKS; t++) {
            shopService.tickShops();
        }
        assertEquals(LuckyChestManager.ChestState.CLAIMABLE, chestMgr.getState());
        for (int t = 0; t < 200; t++) {
            shopService.tickShops();
        }
        assertEquals(LuckyChestManager.ChestState.IDLE, chestMgr.getState());
        verify(nmsBridge, atLeastOnce()).sendChestLidAnimation(eq(player1), eq(newSite.getChestBlocks().get(0)), eq(false));
    }

    @Test
    void ultimateMachineUpgradesGoldDiggerThroughAllFiveTiersAndRefillsAmmo() {
        goldBalances.put(player1.getUniqueId(), 20000);
        weaponService.grantWeapon(player1, WeaponId.GOLD_DIGGER, 2);
        when(inv1.getHeldItemSlot()).thenReturn(2);

        UltimateMachineDef ultDef = mapData.getUltimateMachine();

        // Power required
        assertTrue(shopService.handleInteract(player1, ultDef.getHologramPos().toLocation(world), null));
        assertEquals(0, session1.getGunSlot(1).getUpgradeTier());
        assertEquals(20000, goldBalances.get(player1.getUniqueId()));

        powerActive = true;
        for (int expectedTier = 1; expectedTier <= 5; expectedTier++) {
            session1.getGunSlot(1).setClipAmmo(1);
            assertTrue(shopService.handleInteract(player1, ultDef.getHologramPos().toLocation(world), null));
            assertEquals(expectedTier, session1.getGunSlot(1).getUpgradeTier());
            int expectedMaxAmmo = WeaponRegistry.getStats(WeaponId.GOLD_DIGGER, expectedTier).getMaxAmmo();
            assertEquals(expectedMaxAmmo, session1.getGunSlot(1).getTotalAmmo());
        }
        assertEquals(20000 - (5 * 1500), goldBalances.get(player1.getUniqueId()));

        // 6th upgrade attempt blocked at max tier V, 0 gold spent
        assertTrue(shopService.handleInteract(player1, ultDef.getHologramPos().toLocation(world), null));
        assertEquals(5, session1.getGunSlot(1).getUpgradeTier());
        assertEquals(12500, goldBalances.get(player1.getUniqueId()));
    }

    @Test
    void teamMachineHandlesAmmoSupplyFullReviveAndEscalatingDragonsWrath() {
        goldBalances.put(player1.getUniqueId(), 20000);
        powerActive = true;

        TeamMachineManager teamMgr = shopService.getTeamMachineManager();

        // Drain both players' Pistol ammo
        session1.getGunSlot(0).setClipAmmo(1);
        session1.getGunSlot(0).setReserveAmmo(0);
        session2.getGunSlot(0).setClipAmmo(2);
        session2.getGunSlot(0).setReserveAmmo(10);

        // Slot 11: Ammo Supply (1,000g)
        assertTrue(teamMgr.handleGuiClick(player1, TeamMachineManager.SLOT_AMMO_SUPPLY));
        assertEquals(19000, goldBalances.get(player1.getUniqueId()));
        assertEquals(300, session1.getGunSlot(0).getTotalAmmo());
        assertEquals(300, session2.getGunSlot(0).getTotalAmmo());

        // Slot 13: Full Revive (2,000g)
        when(mechanicsService.fullReviveAll(player1)).thenReturn(2);
        assertTrue(teamMgr.handleGuiClick(player1, TeamMachineManager.SLOT_FULL_REVIVE));
        assertEquals(17000, goldBalances.get(player1.getUniqueId()));
        verify(mechanicsService).fullReviveAll(player1);

        // Slot 15: Dragon's Wrath 1st use = 3,000g
        assertEquals(3000, teamMgr.getCurrentDragonsWrathCost());
        assertTrue(teamMgr.handleGuiClick(player1, TeamMachineManager.SLOT_DRAGONS_WRATH));
        assertEquals(14000, goldBalances.get(player1.getUniqueId()));
        assertEquals(4000, teamMgr.getCurrentDragonsWrathCost());

        // Not struck yet after 39 ticks
        for (int i = 0; i < 39; i++) {
            shopService.tickShops();
        }
        verify(enemyService, never()).killAllEnemiesInRadius(any(), anyDouble(), any());

        // On 40th tick (2.0s buildup), kills enemies within 15 blocks of BOTH players
        shopService.tickShops();
        verify(enemyService).killAllEnemiesInRadius(eq(player1.getLocation()), eq(15.0), eq(player1));
        verify(enemyService).killAllEnemiesInRadius(eq(player2.getLocation()), eq(15.0), eq(player1));

        // 2nd Dragon's Wrath costs 4,000g, escalating next cost to 5,000g
        assertTrue(teamMgr.handleGuiClick(player1, TeamMachineManager.SLOT_DRAGONS_WRATH));
        assertEquals(10000, goldBalances.get(player1.getUniqueId()));
        assertEquals(5000, teamMgr.getCurrentDragonsWrathCost());

        // Slot 22: Close
        assertTrue(teamMgr.handleGuiClick(player1, TeamMachineManager.SLOT_CLOSE));
        verify(player1, atLeastOnce()).closeInventory();
    }

    private LuckyChestSiteDef findOtherSite(LuckyChestSiteDef current) {
        for (LuckyChestSiteDef site : mapData.getLuckyChestConfig().getLocations()) {
            if (!site.getId().equals(current.getId())) {
                return site;
            }
        }
        throw new IllegalStateException("Expected multiple Lucky Chest sites");
    }

    private void setupPlayerMock(Player p, PlayerInventory inv, UUID id, String name, Location loc) {
        when(p.getUniqueId()).thenReturn(id);
        when(p.getName()).thenReturn(name);
        when(p.getInventory()).thenReturn(inv);
        when(p.getLocation()).thenReturn(loc);
        when(p.getMaxHealth()).thenReturn(20.0);
        when(p.getHealth()).thenReturn(20.0);
        when(inv.getHeldItemSlot()).thenReturn(1);
    }

    private DeadEndMapData buildTestDeadEndMapData() {
        List<WallBuyDef> walls = Arrays.asList(
                new WallBuyDef("wall_shotgun", WeaponId.SHOTGUN, "Shotgun", AreaId.OFFICE, 500, 400,
                        new Vec3(56.5, 74.0, 41.5), Arrays.asList("\u00a7aShotgun", "\u00a76500 Gold"), null, 292),
                new WallBuyDef("wall_rifle", WeaponId.RIFLE, "Rifle", AreaId.HOTEL, 500, 400,
                        new Vec3(-10.5, 66.0, 30.5), Arrays.asList("\u00a7aRifle", "\u00a76500 Gold"),
                        Arrays.asList("\u00a7aRifle Ammo", "\u00a76400 Gold"), 291),
                new WallBuyDef("wall_sniper", WeaponId.SNIPER, "Sniper", AreaId.APARTMENTS, 700, 400,
                        new Vec3(1.5, 74.0, 24.5), Arrays.asList("\u00a7aSniper", "\u00a76700 Gold"),
                        Arrays.asList("\u00a7aSniper Ammo", "\u00a76400 Gold"), 269),
                new WallBuyDef("wall_rocket_launcher", WeaponId.ROCKET_LAUNCHER, "Rocket Launcher", AreaId.POWER_STATION, 900, 450,
                        new Vec3(3.5, 81.0, 58.5), Arrays.asList("\u00a7aRocket Launcher", "\u00a76900 Gold"), null, 284)
        );

        List<ArmorShopDef> armors = Arrays.asList(
                new ArmorShopDef("armor_leather_lower", "Leather Leggings & Boots", AreaId.OFFICE,
                        ArmorTier.LEATHER, ArmorSlotGroup.LOWER, 75,
                        new Vec3(45.5, 74.0, 46.5), new Vec3(45.5, 76.5, 46.5), -64,
                        Arrays.asList("\u00a7aLeather Leggings & Boots", "\u00a7675 Gold"), Arrays.asList(300, 301)),
                new ArmorShopDef("armor_leather_upper", "Leather Helmet & Chestplate", AreaId.HOTEL,
                        ArmorTier.LEATHER, ArmorSlotGroup.UPPER, 50,
                        new Vec3(-2.5, 74.0, -1.5), new Vec3(-2.5, 76.5, -1.5), -64,
                        Arrays.asList("\u00a7aLeather Helmet & Chestplate", "\u00a7650 Gold"), Arrays.asList(298, 299)),
                new ArmorShopDef("armor_gold_upper", "Gold Helmet & Chestplate", AreaId.GALLERY,
                        ArmorTier.GOLD, ArmorSlotGroup.UPPER, 500,
                        new Vec3(36.5, 74.0, 73.5), new Vec3(36.5, 76.5, 73.5), -128,
                        Arrays.asList("\u00a7aGold Helmet & Chestplate", "\u00a76500 Gold"), Arrays.asList(314, 315)),
                new ArmorShopDef("armor_iron_lower", "Iron Leggings & Boots", AreaId.POWER_STATION,
                        ArmorTier.IRON, ArmorSlotGroup.LOWER, 700,
                        new Vec3(-4.5, 74.0, 58.5), new Vec3(-4.5, 76.5, 58.5), -128,
                        Arrays.asList("\u00a7aIron Leggings & Boots", "\u00a76700 Gold"), Arrays.asList(308, 309)),
                new ArmorShopDef("armor_iron_upper", "Iron Helmet & Chestplate", AreaId.ROOF_TOP,
                        ArmorTier.IRON, ArmorSlotGroup.UPPER, 800,
                        new Vec3(-44.5, 81.0, 44.5), new Vec3(-44.5, 83.5, 44.5), -64,
                        Arrays.asList("\u00a7aIron Helmet & Chestplate", "\u00a76800 Gold"), Arrays.asList(306, 307))
        );

        List<PerkMachineDef> perks = Arrays.asList(
                new PerkMachineDef("perk_fast_revive", PerkId.FAST_REVIVE, "Fast Revive", AreaId.ALLEY, 500, true,
                        new Vec3(10.5, 68.75, 33.0), new BlockPos(11, 68, 33), 357,
                        Arrays.asList("\u00a79\u00a7lFast Revive", "\u00a76500 Gold"), "\u00a77\u00a7oRequires Power!"),
                new PerkMachineDef("perk_extra_weapon", PerkId.EXTRA_WEAPON, "Extra Weapon", AreaId.OFFICE, 1500, true,
                        new Vec3(41.5, 75.75, 46.0), null, 265,
                        Arrays.asList("\u00a79\u00a7lExtra Weapon", "\u00a761,500 Gold"), "\u00a77\u00a7oRequires Power!"),
                new PerkMachineDef("perk_speed", PerkId.SPEED, "Speed", AreaId.GALLERY, 500, true,
                        new Vec3(15.5, 75.75, 48.0), null, 353,
                        Arrays.asList("\u00a79\u00a7lSpeed", "\u00a76500 Gold"), "\u00a77\u00a7oRequires Power!"),
                new PerkMachineDef("perk_quick_fire", PerkId.QUICK_FIRE, "Quick Fire", AreaId.APARTMENTS, 1000, true,
                        new Vec3(-3.5, 76.75, 35.0), new BlockPos(-4, 77, 35), 331,
                        Arrays.asList("\u00a79\u00a7lQuick Fire", "\u00a761,000 Gold"), "\u00a77\u00a7oRequires Power!"),
                new PerkMachineDef("perk_flame_bullets", PerkId.FLAME_BULLETS, "Flame Bullets", AreaId.HOTEL, 750, true,
                        new Vec3(9.5, 68.75, 5.5), new BlockPos(9, 69, 5), 377,
                        Arrays.asList("\u00a79\u00a7lFlame Bullets", "\u00a76750 Gold"), "\u00a77\u00a7oRequires Power!"),
                new PerkMachineDef("perk_frozen_bullets", PerkId.FROZEN_BULLETS, "Frozen Bullets", AreaId.GARDEN, 1000, true,
                        new Vec3(16.5, 75.75, -11.5), null, 332,
                        Arrays.asList("\u00a79\u00a7lFrozen Bullets", "\u00a761,000 Gold"), "\u00a77\u00a7oRequires Power!"),
                new PerkMachineDef("perk_extra_health", PerkId.EXTRA_HEALTH, "Extra Health", AreaId.ROOF_TOP, 1000, true,
                        new Vec3(-15.5, 82.75, 45.5), new BlockPos(-16, 83, 45), 371,
                        Arrays.asList("\u00a79\u00a7lExtra Health", "\u00a761,000 Gold"), "\u00a77\u00a7oRequires Power!")
        );

        PowerSwitchDef powerSwitch = new PowerSwitchDef("Power Switch", AreaId.POWER_STATION, 1000,
                new Vec3(6.5, 82.75, 43.5), new BlockPos(6, 83, 43), 69, (byte) 2, 69, (byte) 10,
                Arrays.asList("\u00a76\u00a7lPower Switch", "\u00a761,000 Gold"), "\u00a7aACTIVE");

        UltimateMachineDef ultimate = new UltimateMachineDef("Ultimate Machine", AreaId.GARDEN, 1500, true,
                new Vec3(17.5, 68.25, -31.5), Arrays.asList("\u00a7a\u00a7lUltimate Machine", "\u00a761,500 Gold"));

        TeamMachineDef team = new TeamMachineDef("Team Machine", AreaId.ROOF_TOP, true,
                new Vec3(-39.5, 82.75, 51.5), new BlockPos(-40, 83, 51),
                Arrays.asList("\u00a7a\u00a7lTeam Machine", "\u00a7eRIGHT-CLICK TO OPEN!"),
                "Team Machine", 27,
                Arrays.asList(
                        new TeamMachineItemDef(11, 262, "Ammo Supply", 1000),
                        new TeamMachineItemDef(13, 322, "Full Revive", 2000),
                        new TeamMachineItemDef(15, 122, "Dragon's Wrath", 3000),
                        new TeamMachineItemDef(22, 166, "Close", 0)
                ));

        List<LuckyChestSiteDef> sites = Arrays.asList(
                new LuckyChestSiteDef("lucky_chest_alley", AreaId.ALLEY,
                        Arrays.asList(new BlockPos(16, 68, 17), new BlockPos(17, 68, 17)), (byte) 3,
                        new Vec3(17.0, 68.5, 17.5), new BlockPos(16, 99, 17), new BlockPos(16, 100, 17), (byte) 10),
                new LuckyChestSiteDef("lucky_chest_hotel", AreaId.HOTEL,
                        Arrays.asList(new BlockPos(-9, 67, 23), new BlockPos(-9, 67, 24)), (byte) 5,
                        new Vec3(-8.5, 67.5, 24.0), new BlockPos(-9, 88, 24), new BlockPos(-9, 89, 24), (byte) 10),
                new LuckyChestSiteDef("lucky_chest_apartments", AreaId.APARTMENTS,
                        Arrays.asList(new BlockPos(-8, 75, 48), new BlockPos(-8, 75, 49)), (byte) 5,
                        new Vec3(-7.5, 75.5, 49.0), new BlockPos(-8, 94, 49), new BlockPos(-8, 95, 49), (byte) 10),
                new LuckyChestSiteDef("lucky_chest_power_station", AreaId.POWER_STATION,
                        Arrays.asList(new BlockPos(5, 82, 49), new BlockPos(5, 82, 50)), (byte) 4,
                        new Vec3(5.5, 82.5, 50.0), new BlockPos(5, 94, 49), new BlockPos(5, 95, 49), (byte) 10),
                new LuckyChestSiteDef("lucky_chest_office", AreaId.OFFICE,
                        Arrays.asList(new BlockPos(33, 75, 53), new BlockPos(33, 75, 54)), (byte) 5,
                        new Vec3(33.5, 75.5, 54.0), new BlockPos(33, 121, 54), new BlockPos(33, 122, 54), (byte) 10),
                new LuckyChestSiteDef("lucky_chest_gallery", AreaId.GALLERY,
                        Arrays.asList(new BlockPos(39, 75, 65), new BlockPos(39, 75, 66)), (byte) 5,
                        new Vec3(39.5, 75.5, 66.0), new BlockPos(39, 83, 65), new BlockPos(39, 84, 65), (byte) 10)
        );
        LuckyChestConfig chestConfig = new LuckyChestConfig(
                1000, 10, 5,
                Arrays.asList("\u00a75Lucky Chest", "\u00a7e\u00a7l1,000 Gold"),
                "\u00a7e\u00a7l<Player> is rolling...",
                "\u00a7eRIGHT-CLICK TO CLAIM",
                sites);

        return new DeadEndMapData(
                "Dead End",
                "ZOMBIES_DEAD_END",
                new SpawnPoint(13.5, 68.0, 19.5, -45.0F, 0.0F, AreaId.ALLEY),
                new Vec3(20.5, 68.0, 26.5),
                Arrays.asList("\u00a7e\u00a7lRIGHT-CLICK \u00a77to shoot!", "\u00a7cPractice Dummy"),
                new BlockPos(-54, 63, -37),
                new BlockPos(92, 121, 79),
                Collections.<DoorDef>emptyList(),
                Collections.<WindowDef>emptyList(),
                walls,
                armors,
                perks,
                powerSwitch,
                ultimate,
                team,
                chestConfig,
                Collections.<SignDef>emptyList(),
                Collections.<BlockEntityDef>emptyList(),
                Collections.<PaintingDef>emptyList());
    }
}
