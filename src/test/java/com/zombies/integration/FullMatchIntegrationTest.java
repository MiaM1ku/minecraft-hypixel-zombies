package com.zombies.integration;

import com.zombies.command.ZombiesCommand;
import com.zombies.core.AreaTracker;
import com.zombies.core.EconomyServiceImpl;
import com.zombies.core.GameContextImpl;
import com.zombies.core.GameSessionImpl;
import com.zombies.enemy.EnemyServiceImpl;
import com.zombies.mechanics.MechanicsServiceImpl;
import com.zombies.mechanics.PowerUpManagerImpl;
import com.zombies.model.AreaId;
import com.zombies.model.ArmorTier;
import com.zombies.model.BlockPos;
import com.zombies.model.Difficulty;
import com.zombies.model.EnemyType;
import com.zombies.model.GameState;
import com.zombies.model.PerkId;
import com.zombies.model.PlayerLifeState;
import com.zombies.model.PlayerSession;
import com.zombies.model.PowerUpType;
import com.zombies.model.WeaponId;
import com.zombies.model.WeaponSlotState;
import com.zombies.model.map.ArmorShopDef;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.DoorDef;
import com.zombies.model.map.LuckyChestSiteDef;
import com.zombies.model.map.PerkMachineDef;
import com.zombies.model.map.PowerSwitchDef;
import com.zombies.model.map.UltimateMachineDef;
import com.zombies.model.map.WallBuyDef;
import com.zombies.model.map.WindowDef;
import com.zombies.nms.NmsBridge;
import com.zombies.nms.NoOpNmsBridge;
import com.zombies.shop.LuckyChestManager;
import com.zombies.shop.ShopListener;
import com.zombies.shop.ShopServiceImpl;
import com.zombies.shop.TeamMachineManager;
import com.zombies.ui.PracticeDummyManager;
import com.zombies.ui.UiServiceImpl;
import com.zombies.wave.WaveServiceImpl;
import com.zombies.weapon.WeaponListener;
import com.zombies.weapon.WeaponServiceImpl;
import com.zombies.world.ArenaResetter;
import com.zombies.world.MapDataLoader;
import com.zombies.world.ZmapData;
import com.zombies.world.ZmapLoader;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Blaze;
import org.bukkit.entity.Endermite;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Guardian;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.MagmaCube;
import org.bukkit.entity.PigZombie;
import org.bukkit.entity.Player;
import org.bukkit.entity.Silverfish;
import org.bukkit.entity.Skeleton;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.Zombie;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * End-to-end headless integration test wiring ALL real Dead End concrete services
 * against the real bundled dead_end_world.zmap.gz and dead_end_interactables.json assets.
 */
public class FullMatchIntegrationTest {

    private ZmapData zmapData;
    private DeadEndMapData mapData;

    private World world;
    private NmsBridge nmsBridge;
    private GameContextImpl context;
    private EconomyServiceImpl economyService;
    private AreaTracker areaTracker;
    private GameSessionImpl gameSession;
    private WeaponServiceImpl weaponService;
    private ShopServiceImpl shopService;
    private EnemyServiceImpl enemyService;
    private WaveServiceImpl waveService;
    private MechanicsServiceImpl mechanicsService;
    private UiServiceImpl uiService;
    private ZombiesCommand zombiesCommand;

    private ShopListener shopListener;
    private WeaponListener weaponListener;
    private Command mockCommand;
    private CommandSender adminSender;

    private final Map<BlockPos, MockBlockState> worldBlocks = new HashMap<BlockPos, MockBlockState>();
    private final List<Entity> worldEntities = new ArrayList<Entity>();

    private MockPlayerHandle alice;
    private MockPlayerHandle bob;

    @BeforeEach
    void setUp() throws IOException {
        zmapData = ZmapLoader.loadFromResource();
        mapData = MapDataLoader.loadFromResource();

        worldBlocks.clear();
        worldEntities.clear();
        world = createStatefulWorldMock();

        nmsBridge = spy(new NoOpNmsBridge());
        context = new GameContextImpl(null, nmsBridge, mapData, world);
        areaTracker = new AreaTracker(mapData);
        economyService = new EconomyServiceImpl(context);
        gameSession = new GameSessionImpl(
                context,
                areaTracker,
                new ArenaResetter(),
                null,
                4,
                4,
                20,
                Difficulty.NORMAL);

        context.setEconomy(economyService);
        context.setSession(gameSession);

        weaponService = new WeaponServiceImpl(context);
        shopService = new ShopServiceImpl(context, new Random(42L));
        enemyService = new EnemyServiceImpl(context);
        waveService = new WaveServiceImpl(context);
        mechanicsService = new MechanicsServiceImpl(context);
        uiService = new UiServiceImpl(context);
        zombiesCommand = new ZombiesCommand(context);

        context.setWeapons(weaponService);
        context.setShops(shopService);
        context.setEnemies(enemyService);
        context.setWaves(waveService);
        context.setMechanics(mechanicsService);
        context.setUi(uiService);

        shopListener = new ShopListener(context, shopService);
        weaponListener = new WeaponListener(context, weaponService);

        mockCommand = mock(Command.class);
        adminSender = mock(CommandSender.class);
        when(adminSender.hasPermission(ZombiesCommand.PERM_PLAY)).thenReturn(true);
        when(adminSender.hasPermission(ZombiesCommand.PERM_ADMIN)).thenReturn(true);

        alice = createMockPlayer("Alice", new Location(world, 13.5, 68.0, 19.5));
        bob = createMockPlayer("Bob", new Location(world, 14.5, 68.0, 19.5));

        gameSession.resetArena();
    }

    @Test
    void fullDeadEndMatchLifecycleFromLobbyToRound30VictoryAndReset() {
        // 1. Verify bundled map assets loaded cleanly
        assertEquals(52, zmapData.getChunkCount());
        assertEquals(8, mapData.getDoors().size());
        assertEquals(30, mapData.getWindows().size());
        assertEquals(4, mapData.getWallBuys().size());
        assertEquals(5, mapData.getArmorShops().size());
        assertEquals(7, mapData.getPerkMachines().size());
        assertEquals(6, mapData.getLuckyChestConfig().getLocations().size());

        // 2. Lobby Join via /zombies join
        assertEquals(GameState.LOBBY, gameSession.getState());
        assertTrue(uiService.getHologramManager().hasHologram(PracticeDummyManager.DUMMY_HOLOGRAM_ID));

        assertTrue(zombiesCommand.onCommand(alice.player, mockCommand, "zombies", new String[]{"join"}));
        assertTrue(zombiesCommand.onCommand(bob.player, mockCommand, "zombies", new String[]{"join"}));
        assertTrue(gameSession.isInMatch(alice.id));
        assertTrue(gameSession.isInMatch(bob.id));
        assertEquals(GameState.LOBBY, gameSession.getState());
        assertEquals(8, uiService.getScoreboardManager().buildLinesForPlayer(alice.player).size());
        assertEquals(Material.WOOD_HOE, alice.hotbar[1].getType());
        assertEquals(Material.BED, alice.hotbar[8].getType());

        // 3. Force start via /zombies start normal
        assertTrue(zombiesCommand.onCommand(adminSender, mockCommand, "zombies", new String[]{"start", "normal"}));
        assertEquals(GameState.IN_GAME, gameSession.getState());
        assertEquals(1, gameSession.getCurrentRound());
        assertEquals(Difficulty.NORMAL, gameSession.getDifficulty());
        assertFalse(uiService.getHologramManager().hasHologram(PracticeDummyManager.DUMMY_HOLOGRAM_ID));
        assertEquals(15, uiService.getScoreboardManager().buildLinesForPlayer(alice.player).size());

        PlayerSession aliceSession = gameSession.getPlayerSession(alice.id);
        PlayerSession bobSession = gameSession.getPlayerSession(bob.id);
        assertNotNull(aliceSession);
        assertNotNull(bobSession);
        assertEquals(WeaponId.PISTOL, aliceSession.getGunSlot(0).getWeaponId());
        assertEquals(300, aliceSession.getGunSlot(0).getTotalAmmo());
        int alleyWindowCount = mapData.getWindowsInArea(AreaId.ALLEY).size();
        assertEquals(4, alleyWindowCount, "Dead End Alley has 4 windows");
        assertEquals(alleyWindowCount, mechanicsService.getActiveWindows().size(), "Only Alley windows active at R1 start");

        // 4. Advance ticks for R1 wave spawns (t=10s=200t & t=20s=400t -> 8 Normal Zombies at Alley windows)
        for (int t = 0; t < 405; t++) {
            gameSession.tick();
        }
        assertTrue(waveService.isRoundSpawningComplete());
        assertEquals(8, enemyService.getAliveEnemyCount());
        for (LivingEntity e : enemyService.getAliveEnemies()) {
            WindowDef assigned = enemyService.getTrackedEnemy(e.getUniqueId()).getAssignedWindow();
            assertNotNull(assigned);
            assertEquals(AreaId.ALLEY, assigned.getArea(), "R1 zombies must spawn only at Alley windows");
        }

        // 5. Window slab break via AI & sneak repair (+10g)
        WindowDef damagedWindow = null;
        for (WindowDef w : mapData.getWindowsInArea(AreaId.ALLEY)) {
            if (mechanicsService.getIntactSlabCount(w.getId()) < w.getPlankCount()) {
                damagedWindow = w;
                break;
            }
        }
        assertNotNull(damagedWindow, "Alley zombies should have broken at least 1 window slab during R1");
        int intactBeforeRepair = mechanicsService.getIntactSlabCount(damagedWindow.getId());

        // Move enemies away so Alice can repair without enemy-nearby block
        for (LivingEntity e : enemyService.getAliveEnemies()) {
            e.teleport(new Location(world, 80.0, 68.0, 80.0));
        }
        alice.setLocation(damagedWindow.getInsideTarget().toLocation(world));
        alice.sneaking = true;
        int goldBeforeRepair = economyService.getGold(alice.id);
        for (int t = 0; t < 20; t++) {
            mechanicsService.tickMechanics();
        }
        assertEquals(intactBeforeRepair + 1, mechanicsService.getIntactSlabCount(damagedWindow.getId()));
        assertEquals(goldBeforeRepair + 10, economyService.getGold(alice.id));
        alice.sneaking = false;

        // 6. Shoot & Headshot Enemy (+15g Critical Hit) + Regression check: RIGHT_CLICK_AIR near shop still shoots!
        LivingEntity targetZombie = enemyService.getAliveEnemies().iterator().next();
        Location shootOrigin = new Location(world, 20.0, 68.0, 20.0);
        shootOrigin.setDirection(new Vector(1.0, 0.0, 0.0));
        alice.setLocation(shootOrigin);
        alice.heldSlot = 1;
        // Place zombie 4 blocks ahead so eye ray (y=69.62) hits adult head (y >= 68.0 + 1.35 = 69.35)
        targetZombie.teleport(new Location(world, 24.0, 68.0, 20.0));

        // Verify RIGHT_CLICK_AIR even near an Alley interactable (Fast Revive) does NOT steal gunfire
        PerkMachineDef alleyPerk = mapData.getPerkMachineById("perk_fast_revive");
        assertNotNull(alleyPerk);
        Location nearShop = alleyPerk.getHologramPos().toLocation(world);
        nearShop.setDirection(new Vector(1.0, 0.0, 0.0));
        alice.setLocation(nearShop);
        targetZombie.teleport(nearShop.clone().add(4.0, 0.0, 0.0));

        int goldBeforeShot = economyService.getGold(alice.id);
        PlayerInteractEvent airShoot = new PlayerInteractEvent(
                alice.player, Action.RIGHT_CLICK_AIR, alice.hotbar[1], null, null);
        shopListener.onPlayerInteract(airShoot);
        mechanicsService.onPlayerInteract(airShoot);
        weaponListener.onPlayerInteract(airShoot);

        assertEquals(goldBeforeShot + 15, economyService.getGold(alice.id), "Pistol headshot must award +15g");
        assertEquals(1, aliceSession.getHeadshots());
        assertEquals(9, aliceSession.getGunSlot(0).getClipAmmo());

        // Clear remaining R1 zombies -> 5s intermission -> Round 2
        List<LivingEntity> r1Remaining = new ArrayList<LivingEntity>(enemyService.getAliveEnemies());
        for (LivingEntity e : r1Remaining) {
            enemyService.damageEnemy(e.getUniqueId(), alice.player, 100.0, false, WeaponId.PISTOL, false);
        }
        assertEquals(0, enemyService.getAliveEnemyCount());
        for (int t = 0; t < GameSessionImpl.INTERMISSION_TICKS; t++) {
            gameSession.tick();
        }
        assertEquals(2, gameSession.getCurrentRound());

        // 7. Grant Gold via /zombies gold and Open Office Door (500g)
        assertTrue(zombiesCommand.onCommand(adminSender, mockCommand, "zombies", new String[]{"gold", "Alice", "25000"}));
        int goldAfterGrant = economyService.getGold(alice.id);
        assertTrue(goldAfterGrant >= 25000);

        DoorDef officeDoor = mapData.getDoorById("door_alley_office");
        assertNotNull(officeDoor);
        BlockPos doorBlockPos = officeDoor.getBlocks().get(0).getPos();
        Block officeDoorBlock = world.getBlockAt(doorBlockPos.getX(), doorBlockPos.getY(), doorBlockPos.getZ());
        assertTrue(mechanicsService.handleInteract(alice.player, officeDoorBlock, officeDoorBlock.getLocation()));
        assertTrue(mechanicsService.isDoorOpen("door_alley_office"));
        assertTrue(gameSession.isAreaUnlocked(AreaId.OFFICE));
        assertEquals(goldAfterGrant - 500, economyService.getGold(alice.id));
        assertEquals(0, worldBlocks.get(doorBlockPos).typeId, "Opened door block must become AIR");
        assertTrue(mechanicsService.getActiveWindows().size() > alleyWindowCount, "Unlocking Office must expand active windows");

        // 8. Verify Perk is power-gated before Power Switch, then activate Power Switch (1,000g)
        int goldBeforePowerCheck = economyService.getGold(alice.id);
        assertTrue(shopService.handleInteract(alice.player, alleyPerk.getHologramPos().toLocation(world), null));
        assertFalse(aliceSession.hasPerk(PerkId.FAST_REVIVE), "Perk must remain blocked before Power Switch");
        assertEquals(goldBeforePowerCheck, economyService.getGold(alice.id));

        PowerSwitchDef powerSwitch = mapData.getPowerSwitch();
        BlockPos leverPos = powerSwitch.getLeverPos();
        Block leverBlock = world.getBlockAt(leverPos.getX(), leverPos.getY(), leverPos.getZ());
        assertTrue(mechanicsService.handleInteract(alice.player, leverBlock, leverBlock.getLocation()));
        assertTrue(gameSession.isPowerActive());
        assertEquals(goldBeforePowerCheck - 1000, economyService.getGold(alice.id));
        assertEquals(powerSwitch.getLeverOnBlockId(), worldBlocks.get(leverPos).typeId);
        assertEquals(powerSwitch.getLeverOnData(), worldBlocks.get(leverPos).data);

        // 9. Buy Perks (Fast Revive, Speed, Extra Weapon) + Wall-Buy (Shotgun) + Armor (Iron Upper)
        PerkMachineDef speedPerk = mapData.getPerkMachineById("perk_speed");
        PerkMachineDef extraWeaponPerk = mapData.getPerkMachineById("perk_extra_weapon");
        assertTrue(shopService.handleInteract(alice.player, alleyPerk.getHologramPos().toLocation(world), null));
        assertTrue(shopService.handleInteract(alice.player, speedPerk.getHologramPos().toLocation(world), null));
        assertTrue(shopService.handleInteract(alice.player, extraWeaponPerk.getHologramPos().toLocation(world), null));
        assertTrue(aliceSession.hasPerk(PerkId.FAST_REVIVE));
        assertTrue(aliceSession.hasPerk(PerkId.SPEED));
        assertTrue(aliceSession.hasPerk(PerkId.EXTRA_WEAPON));
        assertEquals(3, aliceSession.getAvailableGunSlotCount());

        // Regression check #7: Opening another door while owning Speed perk must NOT overwrite Speed I with 100-tick duration
        DoorDef hotelDoor = mapData.getDoorById("door_alley_hotel");
        assertNotNull(hotelDoor);
        BlockPos hotelDoorPos = hotelDoor.getBlocks().get(0).getPos();
        Block hotelDoorBlock = world.getBlockAt(hotelDoorPos.getX(), hotelDoorPos.getY(), hotelDoorPos.getZ());
        clearInvocations(alice.player);
        assertTrue(mechanicsService.handleInteract(alice.player, hotelDoorBlock, hotelDoorBlock.getLocation()));
        verify(alice.player, never()).addPotionEffect(
                argThat(eff -> eff != null && eff.getType() == PotionEffectType.SPEED && eff.getDuration() == 100),
                anyBoolean());

        WallBuyDef shotgunWall = mapData.getWallBuyById("wall_shotgun");
        assertTrue(shopService.handleInteract(alice.player, shotgunWall.getHologramPos().toLocation(world), null));
        assertEquals(WeaponId.SHOTGUN, aliceSession.getGunSlot(1).getWeaponId());

        ArmorShopDef ironUpper = mapData.getArmorShopById("armor_iron_upper");
        assertTrue(shopService.handleInteract(alice.player, ironUpper.getHologramPos().toLocation(world), null));
        assertEquals(ArmorTier.IRON, aliceSession.getUpperArmor());
        assertNotNull(alice.armor[3]);
        assertEquals(Material.IRON_HELMET, alice.armor[3].getType());

        // Regression check #8: Armor display stands must be protected from manipulation and damage
        ArmorStand displayStand = null;
        for (Entity entity : worldEntities) {
            if (entity instanceof ArmorStand && shopService.getArmorShopManager().isDisplayStand(entity)) {
                displayStand = (ArmorStand) entity;
                break;
            }
        }
        assertNotNull(displayStand, "Armor shop display stand should be spawned in arena");
        PlayerArmorStandManipulateEvent manipEvent = new PlayerArmorStandManipulateEvent(
                alice.player, displayStand, null, null, null);
        shopListener.onArmorStandManipulate(manipEvent);
        assertTrue(manipEvent.isCancelled(), "Display ArmorStand must block armor theft");

        EntityDamageEvent standDamage = new EntityDamageEvent(displayStand, EntityDamageEvent.DamageCause.ENTITY_ATTACK, 5.0);
        shopListener.onDisplayStandDamage(standDamage);
        assertTrue(standDamage.isCancelled(), "Display ArmorStand must block damage");

        // 10. Lucky Chest -> Roll (1,000g) -> 60 ticks -> Claim into Gun #3
        LuckyChestManager chestMgr = shopService.getLuckyChestManager();
        LuckyChestSiteDef activeSite = chestMgr.getActiveSite();
        assertNotNull(activeSite);
        assertTrue(shopService.handleInteract(alice.player, activeSite.getHologramPos().toLocation(world), null));
        assertEquals(LuckyChestManager.ChestState.ROLLING, chestMgr.getState());
        for (int t = 0; t < LuckyChestManager.ROLL_DURATION_TICKS; t++) {
            shopService.tickShops();
        }
        assertEquals(LuckyChestManager.ChestState.CLAIMABLE, chestMgr.getState());
        WeaponId wonWeapon = chestMgr.getRolledWeapon();
        assertNotNull(wonWeapon);
        assertTrue(shopService.handleInteract(alice.player, activeSite.getHologramPos().toLocation(world), null));
        assertEquals(LuckyChestManager.ChestState.IDLE, chestMgr.getState());
        if (wonWeapon.isMelee()) {
            assertEquals(wonWeapon, aliceSession.getMeleeSlot().getWeaponId());
        } else {
            assertTrue(aliceSession.findGunSlotIndex(wonWeapon) >= 0);
        }

        // 11. Ultimate Machine (1,500g) upgrades held Pistol -> Pistol Ultimate
        UltimateMachineDef ultimate = mapData.getUltimateMachine();
        alice.heldSlot = 1;
        assertTrue(shopService.handleInteract(alice.player, ultimate.getHologramPos().toLocation(world), null));
        WeaponSlotState upgradedPistol = aliceSession.getGunSlot(0);
        assertEquals(1, upgradedPistol.getUpgradeTier());
        assertEquals(450, upgradedPistol.getTotalAmmo());
        assertEquals(14, upgradedPistol.getClipAmmo());

        // 12. Team Machine -> Ammo Supply (1,000g) + Dragon's Wrath (3,000g -> escalates to 4,000g)
        TeamMachineManager teamMgr = shopService.getTeamMachineManager();
        bobSession.getGunSlot(0).setClipAmmo(1);
        bobSession.getGunSlot(0).setReserveAmmo(5);
        assertTrue(teamMgr.handleGuiClick(alice.player, TeamMachineManager.SLOT_AMMO_SUPPLY));
        assertEquals(300, bobSession.getGunSlot(0).getTotalAmmo());

        LivingEntity wrathVictim = enemyService.spawnEnemy(
                EnemyType.NORMAL_ZOMBIE, alice.location.clone().add(2.0, 0.0, 0.0), 2, Difficulty.NORMAL, null);
        assertNotNull(wrathVictim);
        assertTrue(teamMgr.handleGuiClick(alice.player, TeamMachineManager.SLOT_DRAGONS_WRATH));
        assertEquals(4000, teamMgr.getCurrentDragonsWrathCost());
        for (int t = 0; t < TeamMachineManager.DRAGONS_WRATH_BUILDUP_TICKS; t++) {
            shopService.tickShops();
        }
        assertFalse(enemyService.isGameEnemy(wrathVictim), "Dragon's Wrath should eliminate nearby enemies after 2s");

        // 13. Downed & Revive (Fast Revive 0.3s = 6 ticks) + Regression check #2 (corpse spawned BEFORE invisibility)
        bob.setLocation(new Location(world, 18.0, 68.0, 20.0));
        alice.setLocation(new Location(world, 18.5, 68.0, 20.0));
        clearInvocations(nmsBridge, bob.player);

        mechanicsService.onPlayerFatalDamage(bob.player, EnemyType.NORMAL_ZOMBIE.getColoredName());
        assertEquals(PlayerLifeState.DOWNED, bobSession.getLifeState());
        assertEquals(GameState.IN_GAME, gameSession.getState(), "Match continues while Alice is alive");

        InOrder downedOrder = inOrder(nmsBridge, bob.player);
        downedOrder.verify(nmsBridge, atLeastOnce()).spawnDownedCorpse(any(Player.class), eq(bob.player), any(Location.class), anyInt());
        downedOrder.verify(bob.player).addPotionEffect(
                argThat(eff -> eff != null && eff.getType() == PotionEffectType.INVISIBILITY), eq(true));

        alice.sneaking = true;
        for (int t = 0; t < 6; t++) {
            mechanicsService.tickMechanics();
        }
        alice.sneaking = false;
        assertEquals(PlayerLifeState.ALIVE, bobSession.getLifeState(), "Fast Revive must revive teammate in 6 ticks (0.3s)");
        assertEquals(1, aliceSession.getRevives());

        // 14. Power-Up Drop & Pickup (Insta-Kill + Double Gold)
        PowerUpManagerImpl puMgr = mechanicsService.getPowerUpManager();
        puMgr.spawnPowerUpDrop(PowerUpType.INSTA_KILL, alice.location);
        puMgr.spawnPowerUpDrop(PowerUpType.DOUBLE_GOLD, alice.location);
        mechanicsService.tickMechanics();
        assertTrue(mechanicsService.isInstaKillActive());
        assertTrue(mechanicsService.isDoubleGoldActive());

        // Insta-Kill + Double Gold kills normal zombie in 1 hit and awards 50 * 2 = +100g
        LivingEntity instaVictim = enemyService.spawnEnemy(
                EnemyType.NORMAL_ZOMBIE, new Location(world, 25.0, 68.0, 25.0), 2, Difficulty.NORMAL, null);
        int goldBeforeInsta = economyService.getGold(alice.id);
        enemyService.damageEnemy(instaVictim.getUniqueId(), alice.player, 1.0, false, WeaponId.PISTOL, false);
        assertFalse(enemyService.isGameEnemy(instaVictim));
        assertEquals(goldBeforeInsta + 100, economyService.getGold(alice.id), "Insta-Kill + Double Gold = +100g");

        // 15. Jump to Round 30 via /zombies round 30 -> Broodmother Insta-Kill immune -> Clear R30 -> VICTORY
        assertTrue(zombiesCommand.onCommand(adminSender, mockCommand, "zombies", new String[]{"round", "30"}));
        assertEquals(30, gameSession.getCurrentRound());
        for (int t = 0; t < 910; t++) {
            waveService.tickWaves();
        }
        assertTrue(waveService.isRoundSpawningComplete());
        assertEquals(101, enemyService.getAliveEnemyCount(), "Normal R30 must spawn 70 Normal + 15 Guardian + 15 Ender + 1 Broodmother");

        // Locate Broodmother and verify Boss Insta-Kill immunity
        LivingEntity broodmother = null;
        for (LivingEntity e : enemyService.getAliveEnemies()) {
            if (enemyService.getEnemyType(e.getUniqueId()) == EnemyType.BROODMOTHER_BOSS) {
                broodmother = e;
                break;
            }
        }
        assertNotNull(broodmother, "Round 30 must spawn Broodmother boss");
        assertTrue(mechanicsService.isInstaKillActive());
        enemyService.damageEnemy(broodmother.getUniqueId(), alice.player, 10.0, false, WeaponId.PISTOL, false);
        assertTrue(enemyService.isGameEnemy(broodmother), "Broodmother must be immune to Insta-Kill");

        // Clear all R30 enemies (including splits from Ender Zombies!) -> VICTORY
        clearInvocations(nmsBridge);
        int safetyPasses = 0;
        while (enemyService.getAliveEnemyCount() > 0 && safetyPasses < 5) {
            safetyPasses++;
            List<LivingEntity> waveEntities = new ArrayList<LivingEntity>(enemyService.getAliveEnemies());
            for (LivingEntity e : waveEntities) {
                if (enemyService.isGameEnemy(e)) {
                    enemyService.damageEnemy(e.getUniqueId(), alice.player, 1000.0, false, WeaponId.SNIPER, false);
                }
            }
        }
        assertEquals(0, enemyService.getAliveEnemyCount());
        assertEquals(GameState.VICTORY, gameSession.getState());

        // Regression check #3: Victory title & dragon roar sent exactly ONCE per player (no duplication!)
        verify(nmsBridge, times(1)).sendTitle(eq(alice.player), eq("\u00a76\u00a7lVICTORY!"), eq(""), eq(20), eq(100), eq(20));
        verify(nmsBridge, times(1)).playNamedSound(eq(alice.player), any(Location.class), eq("mob.enderdragon.end"), eq(50.0f), eq(0.492f));

        // 16. Advance 15s post-game -> RESETTING -> LOBBY & verify full clean Arena Reset
        for (int t = 0; t < GameSessionImpl.POST_GAME_TICKS; t++) {
            gameSession.tick();
        }
        assertEquals(GameState.LOBBY, gameSession.getState());
        assertEquals(0, gameSession.getCurrentRound());
        assertFalse(gameSession.isPowerActive());
        assertEquals(1, gameSession.getUnlockedAreas().size());
        assertTrue(gameSession.isAreaUnlocked(AreaId.ALLEY));
        assertFalse(mechanicsService.isDoorOpen("door_alley_office"));
        assertEquals(powerSwitch.getLeverOffData(), worldBlocks.get(leverPos).data);
        assertTrue(uiService.getHologramManager().hasHologram(PracticeDummyManager.DUMMY_HOLOGRAM_ID));
        assertNull(alice.armor[3], "Armor must be cleared on reset to Lobby");
        assertEquals(0.2f, alice.walkSpeed, 0.001f);
        assertEquals(GameMode.SURVIVAL, alice.gameMode);
    }

    @Test
    void gameOverClearsEnemiesProtectsPostGameDamageAndRestoresDownedPlayersOnReset() {
        assertTrue(gameSession.joinPlayer(alice.player));
        assertTrue(gameSession.forceStart(Difficulty.HARD));
        assertEquals(GameState.IN_GAME, gameSession.getState());

        // Spawn an enemy and knock down solo Alice -> immediate GAME_OVER
        LivingEntity zombie = enemyService.spawnEnemy(
                EnemyType.NORMAL_ZOMBIE, new Location(world, 15.0, 68.0, 19.5), 1, Difficulty.HARD, null);
        assertNotNull(zombie);
        assertEquals(1, enemyService.getAliveEnemyCount());

        clearInvocations(nmsBridge);
        mechanicsService.onPlayerFatalDamage(alice.player, EnemyType.NORMAL_ZOMBIE.getColoredName());

        assertEquals(GameState.GAME_OVER, gameSession.getState());
        assertEquals(0, enemyService.getAliveEnemyCount(), "Game Over must immediately clear remaining enemies");
        verify(nmsBridge, times(1)).sendTitle(eq(alice.player), eq("\u00a7cGame Over!"), eq(""), eq(20), eq(100), eq(20));
        verify(nmsBridge, times(1)).playNamedSound(eq(alice.player), any(Location.class), eq("mob.enderdragon.end"), eq(50.0f), eq(0.492f));

        // Regression check #5: Damage during GAME_OVER must be cancelled (no vanilla death screen)
        EntityDamageEvent postGameHit = new EntityDamageEvent(alice.player, EntityDamageEvent.DamageCause.ENTITY_ATTACK, 10.0);
        mechanicsService.onEntityDamage(postGameHit);
        assertTrue(postGameHit.isCancelled(), "Players must be damage-immune during post-game");

        // Reset restores downed player walkSpeed, GameMode, and removes INVISIBILITY/SLOW
        gameSession.resetArena();
        assertEquals(GameState.LOBBY, gameSession.getState());
        assertEquals(0.2f, alice.walkSpeed, 0.001f, "Walk speed must reset to 0.2f after downed Game Over");
        assertEquals(GameMode.SURVIVAL, alice.gameMode);
        verify(alice.player, atLeastOnce()).removePotionEffect(PotionEffectType.INVISIBILITY);
        verify(alice.player, atLeastOnce()).removePotionEffect(PotionEffectType.SLOW);
    }

    // ==================== STATEFUL BUKKIT MOCK HELPERS ====================

    private static final class MockBlockState {
        int typeId;
        byte data;
        Block mock;
    }

    private static final class MockPlayerHandle {
        final UUID id;
        final String name;
        final Player player;
        final PlayerInventory inventory;
        final ItemStack[] hotbar = new ItemStack[9];
        final ItemStack[] armor = new ItemStack[4];
        Location location;
        double maxHealth = 20.0;
        double health = 20.0;
        float walkSpeed = 0.2f;
        GameMode gameMode = GameMode.SURVIVAL;
        boolean sneaking;
        int heldSlot = 1;

        MockPlayerHandle(UUID id, String name, Player player, PlayerInventory inventory, Location location) {
            this.id = id;
            this.name = name;
            this.player = player;
            this.inventory = inventory;
            this.location = location;
        }

        void setLocation(Location loc) {
            this.location = loc.clone();
        }
    }

    @SuppressWarnings("deprecation")
    private World createStatefulWorldMock() {
        World w = mock(World.class);
        when(w.getName()).thenReturn("zombies_dead_end");
        when(w.getEntities()).thenAnswer(inv -> new ArrayList<Entity>(worldEntities));

        when(w.getBlockAt(anyInt(), anyInt(), anyInt())).thenAnswer(inv -> {
            int x = inv.getArgument(0);
            int y = inv.getArgument(1);
            int z = inv.getArgument(2);
            BlockPos pos = new BlockPos(x, y, z);
            MockBlockState state = worldBlocks.get(pos);
            if (state == null) {
                state = new MockBlockState();
                Block b = mock(Block.class);
                state.mock = b;
                MockBlockState finalState = state;
                when(b.getX()).thenReturn(x);
                when(b.getY()).thenReturn(y);
                when(b.getZ()).thenReturn(z);
                when(b.getWorld()).thenReturn(w);
                when(b.getLocation()).thenReturn(new Location(w, x, y, z));
                when(b.getTypeId()).thenAnswer(i -> finalState.typeId);
                when(b.getData()).thenAnswer(i -> finalState.data);
                when(b.getType()).thenAnswer(i -> {
                    Material m = Material.getMaterial(finalState.typeId);
                    return m != null ? m : Material.AIR;
                });
                when(b.setTypeIdAndData(anyInt(), anyByte(), anyBoolean())).thenAnswer(i -> {
                    finalState.typeId = i.getArgument(0);
                    finalState.data = i.getArgument(1);
                    return true;
                });
                worldBlocks.put(pos, state);
            }
            return state.mock;
        });

        when(w.spawnEntity(any(Location.class), any(EntityType.class))).thenAnswer(inv -> {
            Location loc = inv.getArgument(0);
            EntityType type = inv.getArgument(1);
            Entity entity = createStatefulEntityMock(type, loc);
            worldEntities.add(entity);
            return entity;
        });

        when(w.dropItem(any(Location.class), any(ItemStack.class))).thenAnswer(inv -> {
            Location loc = inv.getArgument(0);
            Item item = mock(Item.class);
            UUID id = UUID.randomUUID();
            when(item.getUniqueId()).thenReturn(id);
            when(item.getLocation()).thenReturn(loc.clone());
            doAnswer(r -> {
                worldEntities.remove(item);
                return null;
            }).when(item).remove();
            worldEntities.add(item);
            return item;
        });

        return w;
    }

    private Entity createStatefulEntityMock(EntityType type, Location initialLoc) {
        Class<? extends Entity> clazz = resolveEntityClass(type);
        Entity entity = mock(clazz);
        UUID id = UUID.randomUUID();
        final Location[] locRef = new Location[]{initialLoc.clone()};
        final boolean[] deadRef = new boolean[]{false};
        final double[] maxHpRef = new double[]{20.0};
        final double[] hpRef = new double[]{20.0};

        when(entity.getUniqueId()).thenReturn(id);
        when(entity.getType()).thenReturn(type);
        when(entity.getWorld()).thenReturn(world);
        when(entity.getLocation()).thenAnswer(inv -> locRef[0].clone());
        when(entity.isDead()).thenAnswer(inv -> deadRef[0]);
        when(entity.teleport(any(Location.class))).thenAnswer(inv -> {
            Location dest = inv.getArgument(0);
            if (dest != null) {
                locRef[0] = dest.clone();
            }
            return true;
        });
        doAnswer(inv -> {
            deadRef[0] = true;
            worldEntities.remove(entity);
            return null;
        }).when(entity).remove();

        if (entity instanceof LivingEntity) {
            LivingEntity living = (LivingEntity) entity;
            EntityEquipment eq = mock(EntityEquipment.class);
            when(living.getEquipment()).thenReturn(eq);
            when(living.getMaxHealth()).thenAnswer(inv -> maxHpRef[0]);
            when(living.getHealth()).thenAnswer(inv -> hpRef[0]);
            doAnswer(inv -> {
                maxHpRef[0] = inv.getArgument(0);
                return null;
            }).when(living).setMaxHealth(anyDouble());
            doAnswer(inv -> {
                double hp = inv.getArgument(0);
                hpRef[0] = Math.max(0.0, hp);
                if (hpRef[0] <= 0.0) {
                    deadRef[0] = true;
                }
                return null;
            }).when(living).setHealth(anyDouble());
        }
        return entity;
    }

    private static Class<? extends Entity> resolveEntityClass(EntityType type) {
        switch (type) {
            case ZOMBIE:
                return Zombie.class;
            case PIG_ZOMBIE:
                return PigZombie.class;
            case WOLF:
                return Wolf.class;
            case SKELETON:
                return Skeleton.class;
            case BLAZE:
                return Blaze.class;
            case MAGMA_CUBE:
                return MagmaCube.class;
            case SILVERFISH:
                return Silverfish.class;
            case GUARDIAN:
                return Guardian.class;
            case ENDERMITE:
                return Endermite.class;
            case VILLAGER:
                return Villager.class;
            case ARMOR_STAND:
                return ArmorStand.class;
            case FIREWORK:
                return Firework.class;
            default:
                return LivingEntity.class;
        }
    }

    private MockPlayerHandle createMockPlayer(String name, Location startLoc) {
        UUID id = UUID.randomUUID();
        Player p = mock(Player.class);
        PlayerInventory inv = mock(PlayerInventory.class);
        MockPlayerHandle handle = new MockPlayerHandle(id, name, p, inv, startLoc.clone());

        when(p.getUniqueId()).thenReturn(id);
        when(p.getName()).thenReturn(name);
        when(p.isOnline()).thenReturn(true);
        when(p.hasPermission(ZombiesCommand.PERM_PLAY)).thenReturn(true);
        when(p.getWorld()).thenReturn(world);
        when(p.getInventory()).thenReturn(inv);
        when(p.getLocation()).thenAnswer(i -> handle.location.clone());
        when(p.getEyeLocation()).thenAnswer(i -> {
            Location eye = handle.location.clone().add(0.0, 1.62, 0.0);
            eye.setDirection(handle.location.getDirection());
            return eye;
        });
        when(p.teleport(any(Location.class))).thenAnswer(i -> {
            Location dest = i.getArgument(0);
            if (dest != null) {
                handle.location = dest.clone();
            }
            return true;
        });
        when(p.isSneaking()).thenAnswer(i -> handle.sneaking);
        when(p.getMaxHealth()).thenAnswer(i -> handle.maxHealth);
        when(p.getHealth()).thenAnswer(i -> handle.health);
        doAnswer(i -> {
            handle.maxHealth = i.getArgument(0);
            return null;
        }).when(p).setMaxHealth(anyDouble());
        doAnswer(i -> {
            handle.health = i.getArgument(0);
            return null;
        }).when(p).setHealth(anyDouble());
        doAnswer(i -> {
            handle.walkSpeed = i.getArgument(0);
            return null;
        }).when(p).setWalkSpeed(anyFloat());
        doAnswer(i -> {
            handle.gameMode = i.getArgument(0);
            return null;
        }).when(p).setGameMode(any(GameMode.class));

        when(inv.getHeldItemSlot()).thenAnswer(i -> handle.heldSlot);
        doAnswer(i -> {
            handle.heldSlot = i.getArgument(0);
            return null;
        }).when(inv).setHeldItemSlot(anyInt());
        doAnswer(i -> {
            int slot = i.getArgument(0);
            ItemStack item = i.getArgument(1);
            if (slot >= 0 && slot < handle.hotbar.length) {
                handle.hotbar[slot] = item;
            }
            return null;
        }).when(inv).setItem(anyInt(), any());
        doAnswer(i -> {
            for (int idx = 0; idx < handle.hotbar.length; idx++) {
                handle.hotbar[idx] = null;
            }
            return null;
        }).when(inv).clear();
        doAnswer(i -> {
            ItemStack[] contents = i.getArgument(0);
            for (int idx = 0; idx < 4; idx++) {
                handle.armor[idx] = (contents != null && idx < contents.length) ? contents[idx] : null;
            }
            return null;
        }).when(inv).setArmorContents(any());
        doAnswer(i -> {
            handle.armor[3] = i.getArgument(0);
            return null;
        }).when(inv).setHelmet(any());
        doAnswer(i -> {
            handle.armor[2] = i.getArgument(0);
            return null;
        }).when(inv).setChestplate(any());
        doAnswer(i -> {
            handle.armor[1] = i.getArgument(0);
            return null;
        }).when(inv).setLeggings(any());
        doAnswer(i -> {
            handle.armor[0] = i.getArgument(0);
            return null;
        }).when(inv).setBoots(any());

        return handle;
    }
}
