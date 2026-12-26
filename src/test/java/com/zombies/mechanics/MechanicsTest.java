package com.zombies.mechanics;

import com.zombies.api.EconomyService;
import com.zombies.api.EnemyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.ShopService;
import com.zombies.api.UiService;
import com.zombies.api.WaveService;
import com.zombies.api.WeaponService;
import com.zombies.model.AreaId;
import com.zombies.model.BlockPos;
import com.zombies.model.BlockStateData;
import com.zombies.model.Difficulty;
import com.zombies.model.EnemyType;
import com.zombies.model.GameState;
import com.zombies.model.GoldReason;
import com.zombies.model.PerkId;
import com.zombies.model.PlayerLifeState;
import com.zombies.model.PlayerSession;
import com.zombies.model.PowerUpType;
import com.zombies.model.SpawnPoint;
import com.zombies.model.Vec3;
import com.zombies.model.WeaponId;
import com.zombies.model.WeaponSlotState;
import com.zombies.model.map.ArmorShopDef;
import com.zombies.model.map.BlockEntityDef;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.DoorDef;
import com.zombies.model.map.HologramDef;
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
import com.zombies.ui.UiMessages;
import org.bukkit.Effect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Comprehensive unit tests for com.zombies.mechanics.* covering doors, windows,
 * Power Switch, Power-Ups, Downed/Revive/Bleedout, and Easter Eggs.
 */
public class MechanicsTest {

    private GameContext context;
    private GameSession session;
    private EconomyService economy;
    private WeaponService weapons;
    private ShopService shops;
    private EnemyService enemies;
    private WaveService waves;
    private UiService ui;
    private NmsBridge nms;
    private World world;
    private DeadEndMapData mapData;

    private MechanicsServiceImpl mechanics;

    private Player player1;
    private Player player2;
    private UUID p1Id;
    private UUID p2Id;
    private PlayerSession ps1;
    private PlayerSession ps2;

    private final Map<BlockPos, Block> worldBlocks = new HashMap<BlockPos, Block>();
    private final Set<AreaId> unlockedAreas = EnumSet.of(AreaId.ALLEY);
    private boolean powerActive;

    @BeforeEach
    @SuppressWarnings("deprecation")
    public void setUp() {
        context = mock(GameContext.class);
        session = mock(GameSession.class);
        economy = mock(EconomyService.class);
        weapons = mock(WeaponService.class);
        shops = mock(ShopService.class);
        enemies = mock(EnemyService.class);
        waves = mock(WaveService.class);
        ui = mock(UiService.class);
        nms = mock(NmsBridge.class);
        world = mock(World.class);

        worldBlocks.clear();
        unlockedAreas.clear();
        unlockedAreas.add(AreaId.ALLEY);
        powerActive = false;

        mapData = buildTestMapData();

        when(context.getSession()).thenReturn(session);
        when(context.getEconomy()).thenReturn(economy);
        when(context.getWeapons()).thenReturn(weapons);
        when(context.getShops()).thenReturn(shops);
        when(context.getEnemies()).thenReturn(enemies);
        when(context.getWaves()).thenReturn(waves);
        when(context.getUi()).thenReturn(ui);
        when(context.getNms()).thenReturn(nms);
        when(context.getArenaWorld()).thenReturn(world);
        when(context.getMapData()).thenReturn(mapData);

        when(world.getBlockAt(anyInt(), anyInt(), anyInt())).thenAnswer(inv -> {
            int x = inv.getArgument(0);
            int y = inv.getArgument(1);
            int z = inv.getArgument(2);
            BlockPos pos = new BlockPos(x, y, z);
            Block b = worldBlocks.get(pos);
            if (b == null) {
                b = mock(Block.class);
                when(b.getX()).thenReturn(x);
                when(b.getY()).thenReturn(y);
                when(b.getZ()).thenReturn(z);
                when(b.getLocation()).thenReturn(new Location(world, x, y, z));
                worldBlocks.put(pos, b);
            }
            return b;
        });

        when(world.spawnEntity(any(Location.class), eq(EntityType.VILLAGER))).thenAnswer(inv -> {
            Villager v = mock(Villager.class);
            when(v.getUniqueId()).thenReturn(UUID.randomUUID());
            return v;
        });

        when(world.dropItem(any(Location.class), any(ItemStack.class))).thenAnswer(inv -> {
            Item item = mock(Item.class);
            when(item.getUniqueId()).thenReturn(UUID.randomUUID());
            return item;
        });

        p1Id = UUID.randomUUID();
        p2Id = UUID.randomUUID();
        player1 = mockPlayer(p1Id, "Elpro2012", new Location(world, 13.5, 68.0, 19.5));
        player2 = mockPlayer(p2Id, "Teammate", new Location(world, 14.0, 68.0, 19.5));
        ps1 = new PlayerSession(p1Id, "Elpro2012");
        ps2 = new PlayerSession(p2Id, "Teammate");

        when(session.getState()).thenReturn(GameState.IN_GAME);
        when(session.getDifficulty()).thenReturn(Difficulty.NORMAL);
        when(session.getCurrentRound()).thenReturn(1);
        when(session.isPowerActive()).thenAnswer(inv -> powerActive);
        doAnswer(inv -> {
            powerActive = inv.getArgument(0);
            return null;
        }).when(session).setPowerActive(anyBoolean());

        when(session.isAreaUnlocked(any(AreaId.class))).thenAnswer(inv -> unlockedAreas.contains(inv.getArgument(0)));
        doAnswer(inv -> {
            unlockedAreas.add(inv.getArgument(0));
            return null;
        }).when(session).unlockArea(any(AreaId.class));
        when(session.getUnlockedAreas()).thenReturn(unlockedAreas);

        when(session.getPlayerSession(p1Id)).thenReturn(ps1);
        when(session.getPlayerSession(p2Id)).thenReturn(ps2);
        when(session.getPlayers()).thenReturn(Arrays.asList(ps1, ps2));
        when(session.getOnlinePlayers()).thenReturn(Arrays.asList(player1, player2));
        when(session.getAlivePlayers()).thenAnswer(inv -> {
            List<Player> alive = new ArrayList<Player>();
            if (ps1.getLifeState() == PlayerLifeState.ALIVE) alive.add(player1);
            if (ps2.getLifeState() == PlayerLifeState.ALIVE) alive.add(player2);
            return alive;
        });
        when(session.isInMatch(p1Id)).thenReturn(true);
        when(session.isInMatch(p2Id)).thenReturn(true);

        mechanics = new MechanicsServiceImpl(context);
        mechanics.initArenaMechanics();
    }

    // ==================== DOORS ====================

    @Test
    @SuppressWarnings("deprecation")
    public void testDoorUnlockAreaExpansionAndReset() {
        DoorDef officeDoor = mapData.getDoorById("door_alley_office");
        assertNotNull(officeDoor);
        assertFalse(mechanics.isDoorOpen("door_alley_office"));

        // Insufficient gold rejected
        when(economy.canAfford(p1Id, 500)).thenReturn(false);
        Block clickedDoorBlock = world.getBlockAt(26, 68, 42);
        assertTrue(mechanics.handleInteract(player1, clickedDoorBlock, clickedDoorBlock.getLocation()));
        assertFalse(mechanics.isDoorOpen("door_alley_office"));
        verify(ui).sendChat(player1, UiMessages.CHAT_NOT_ENOUGH_GOLD);

        // Sufficient gold unlocks door
        when(economy.canAfford(p1Id, 500)).thenReturn(true);
        when(economy.spendGold(p1Id, 500)).thenReturn(true);

        assertTrue(mechanics.handleInteract(player1, clickedDoorBlock, clickedDoorBlock.getLocation()));
        assertTrue(mechanics.isDoorOpen("door_alley_office"));
        assertTrue(unlockedAreas.contains(AreaId.OFFICE));
        assertEquals(1, ps1.getDoorsOpened());

        // Door blocks cleared to AIR, hologram removed, Speed I granted, sounds & title broadcast
        verify(clickedDoorBlock).setTypeIdAndData(0, (byte) 0, false);
        verify(ui).removeHologram(DoorManagerImpl.hologramId("door_alley_office", 0));
        verify(player1).addPotionEffect(any(PotionEffect.class), eq(true));
        verify(ui).playSound(any(Location.class), eq("random.door_open"), eq(0.75f), eq(3.0f));
        verify(ui).playSound(any(Location.class), eq("mob.enderdragon.growl"), eq(0.5f), eq(0.492f));
        verify(ui).broadcastTitle(eq(""), eq("\u00a77Elpro2012 \u00a77opened \u00a7a\u00a7lOffice\u00a77!"), eq(20), eq(60), eq(20));
        verify(ui).broadcastChat("\u00a77Elpro2012 \u00a77opened \u00a7a\u00a7lOffice\u00a77!");

        // Active windows expand to include Office window now
        List<WindowDef> activeAfterUnlock = mechanics.getActiveWindows();
        assertEquals(2, activeAfterUnlock.size());

        // Arena reset restores exact door block state and closes door
        mechanics.resetArenaMechanics();
        assertFalse(mechanics.isDoorOpen("door_alley_office"));
        verify(clickedDoorBlock, atLeast(2)).setTypeIdAndData(155, (byte) 4, false);
    }

    // ==================== WINDOWS ====================

    @Test
    @SuppressWarnings("deprecation")
    public void testWindow6SlabAnd4SlabBreakPassabilityAndFakeBarriers() {
        // W15 = 6 slabs (Alley), W01 = 4 slabs (Roof Top)
        assertEquals(6, mechanics.getIntactSlabCount("W15"));
        assertEquals(4, mechanics.getIntactSlabCount("W01"));

        assertFalse(mechanics.isWindowPassable("W15", true));
        assertFalse(mechanics.isWindowPassable("W15", false));

        // 1st break: bottom slab -> Wolf can pass, Zombie cannot
        assertTrue(mechanics.damageWindowSlab("W15"));
        assertEquals(5, mechanics.getIntactSlabCount("W15"));
        assertTrue(mechanics.isWindowPassable("W15", true));
        assertFalse(mechanics.isWindowPassable("W15", false));
        assertEquals(0, mechanics.getWindowManager().getBrokenTopRowPositions("W15").size());

        // 2nd break: matching top-row slab -> Zombie can now pass & fake BARRIER tracked + sent
        assertTrue(mechanics.damageWindowSlab("W15"));
        assertEquals(4, mechanics.getIntactSlabCount("W15"));
        assertTrue(mechanics.isWindowPassable("W15", false));
        assertEquals(1, mechanics.getWindowManager().getBrokenTopRowPositions("W15").size());
        verify(player1, atLeastOnce()).sendBlockChange(any(Location.class), eq(Material.BARRIER), eq((byte) 0));
        verify(world, times(2)).playEffect(any(Location.class), eq(Effect.STEP_SOUND), eq(126));

        // Every 10 ticks re-broadcasts fake BARRIER for broken topRow slabs
        clearInvocations(player1);
        for (int i = 0; i < 10; i++) {
            mechanics.tickMechanics();
        }
        verify(player1, atLeastOnce()).sendBlockChange(any(Location.class), eq(Material.BARRIER), eq((byte) 0));

        // 4-slab window (W01) can be broken 4 times then returns false
        for (int i = 0; i < 4; i++) {
            assertTrue(mechanics.damageWindowSlab("W01"));
        }
        assertFalse(mechanics.damageWindowSlab("W01"));
        assertEquals(0, mechanics.getIntactSlabCount("W01"));
        assertEquals(2, mechanics.getWindowManager().getBrokenTopRowPositions("W01").size());
    }

    @Test
    @SuppressWarnings("deprecation")
    public void testWindowSneakRepairGoldAndEnemyNearbyBlocking() {
        // Spawn anchors on game start
        mechanics.onGameStart();
        verify(world, times(3)).spawnEntity(any(Location.class), eq(EntityType.VILLAGER));
        verify(nms, times(3)).setEntityNoAiAndSilent(any(), eq(true), eq(true));

        // Break 2 slabs on W15 (center ~ 10.5, 71.0, 27.5; insideTarget 12.5, 68.0, 28.5)
        mechanics.damageWindowSlab("W15");
        mechanics.damageWindowSlab("W15");
        assertEquals(4, mechanics.getIntactSlabCount("W15"));

        // Move player1 within 2.5 blocks of W15 and hold sneak
        when(player1.getLocation()).thenReturn(new Location(world, 11.5, 70.0, 27.5));
        when(player1.isSneaking()).thenReturn(true);

        // Enemy nearby blocks repair with exact replay chat message
        when(enemies.hasEnemyNear(any(Location.class), eq(3.0))).thenReturn(true);
        mechanics.tickMechanics();
        assertEquals(4, mechanics.getIntactSlabCount("W15"));
        verify(ui).sendChat(player1, UiMessages.CHAT_REPAIR_BLOCKED_ENEMY);

        // Clear enemy -> 20 ticks repairs 1 slab (+10g with applyDoubleGold=true so Double Gold scales to +20g)
        when(enemies.hasEnemyNear(any(Location.class), eq(3.0))).thenReturn(false);
        for (int i = 0; i < 20; i++) {
            mechanics.tickMechanics();
        }
        assertEquals(5, mechanics.getIntactSlabCount("W15"));
        verify(ui).sendChat(player1, UiMessages.CHAT_REPAIR_START);
        verify(ui).playSound(any(Location.class), eq("mob.zombie.wood"), eq(1.0f), eq(1.492f));
        verify(economy).addGold(p1Id, 10, GoldReason.WINDOW_REPAIR, true);
        // Repaired top-row slab clears client fake BARRIER back to WOOD_STEP
        verify(player1, atLeastOnce()).sendBlockChange(any(Location.class), eq(Material.WOOD_STEP), eq((byte) 0));

        // Another 20 ticks finishes repairing all slabs
        for (int i = 0; i < 20; i++) {
            mechanics.tickMechanics();
        }
        assertEquals(6, mechanics.getIntactSlabCount("W15"));
        verify(ui).sendChat(player1, UiMessages.CHAT_REPAIR_COMPLETE);
        verify(economy, times(2)).addGold(p1Id, 10, GoldReason.WINDOW_REPAIR, true);
    }

    // ==================== POWER SWITCH ====================

    @Test
    @SuppressWarnings("deprecation")
    public void testPowerSwitchActivationAndReset() {
        Block leverBlock = world.getBlockAt(6, 83, 43);

        // Insufficient gold rejected
        when(economy.canAfford(p1Id, 1000)).thenReturn(false);
        assertTrue(mechanics.handleInteract(player1, leverBlock, leverBlock.getLocation()));
        assertFalse(powerActive);
        verify(ui).sendChat(player1, UiMessages.CHAT_NOT_ENOUGH_GOLD);

        // Activate for 1,000g
        when(economy.canAfford(p1Id, 1000)).thenReturn(true);
        when(economy.spendGold(p1Id, 1000)).thenReturn(true);
        assertTrue(mechanics.handleInteract(player1, leverBlock, leverBlock.getLocation()));
        assertTrue(powerActive);
        verify(leverBlock).setTypeIdAndData(69, (byte) 10, false);
        verify(shops).onPowerActivated();
        verify(ui).playSound(any(Location.class), eq("mob.blaze.death"), eq(1.0f), eq(0.492f));
        verify(ui).playSound(any(Location.class), eq("note.pling"), eq(5.0f), eq(4.0f));
        verify(ui).playSound(any(Location.class), eq("mob.endermen.portal"), eq(8.0f), eq(0.0f));
        verify(ui).broadcastTitle(
                eq("\u00a77Elpro2012 \u00a77activated the Power!"),
                eq("\u00a77You can now use machines!"),
                eq(20), eq(60), eq(20));

        // Clicking again informs power is already active
        assertTrue(mechanics.handleInteract(player1, leverBlock, leverBlock.getLocation()));
        verify(ui).sendChat(player1, UiMessages.CHAT_POWER_ALREADY_ACTIVE);

        // Reset puts lever back to 69:2
        mechanics.resetArenaMechanics();
        verify(leverBlock, atLeast(2)).setTypeIdAndData(69, (byte) 2, false);
    }

    // ==================== POWER-UPS ====================

    @Test
    public void testPowerUpPatternsBossSuppressionAnd60sDespawn() {
        PowerUpPatternScheduler scheduler = new PowerUpPatternScheduler(true, false);
        // Insta-Kill Pattern A: 2, 5, 8, 11, 14, 17, 23
        assertTrue(scheduler.isScheduledOnRound(PowerUpType.INSTA_KILL, 2, Difficulty.NORMAL));
        assertTrue(scheduler.isScheduledOnRound(PowerUpType.INSTA_KILL, 8, Difficulty.NORMAL));
        assertFalse(scheduler.isScheduledOnRound(PowerUpType.INSTA_KILL, 3, Difficulty.NORMAL));
        // Boss round suppression on RIP Round 5
        assertFalse(scheduler.isScheduledOnRound(PowerUpType.INSTA_KILL, 5, Difficulty.RIP));
        // Max Ammo Pattern B: 3, 6, 9, 13, 17, 22, 27
        assertTrue(scheduler.isScheduledOnRound(PowerUpType.MAX_AMMO, 3, Difficulty.NORMAL));
        assertFalse(scheduler.isScheduledOnRound(PowerUpType.MAX_AMMO, 2, Difficulty.NORMAL));
        assertFalse(scheduler.isScheduledOnRound(PowerUpType.MAX_AMMO, 10, Difficulty.NORMAL));

        // Spawn a ground drop far from players -> verify white flash in last 10s & despawn at 1200 ticks
        Location dropLoc = new Location(world, 40.0, 68.0, 40.0);
        PowerUpManagerImpl puMgr = mechanics.getPowerUpManager();
        PowerUpManagerImpl.ActiveDrop drop = puMgr.spawnPowerUpDrop(PowerUpType.INSTA_KILL, dropLoc);
        assertNotNull(drop);
        assertEquals(1, puMgr.getGroundDrops().size());

        // Tick 1005 ticks -> inside last 200 ticks -> white flash triggered
        for (int i = 0; i < 1005; i++) {
            mechanics.tickMechanics();
        }
        assertEquals(1, puMgr.getGroundDrops().size());
        verify(ui, atLeastOnce()).updateHologram(anyString(), eq(Collections.singletonList("\u00a7f\u00a7lINSTA KILL")));

        // Tick remaining 195 ticks -> total 1200 ticks -> despawns cleanly
        for (int i = 0; i < 195; i++) {
            mechanics.tickMechanics();
        }
        assertEquals(0, puMgr.getGroundDrops().size());

        // Boss round start immediately despawns uncollected drops and suppresses new drops
        puMgr.spawnPowerUpDrop(PowerUpType.DOUBLE_GOLD, dropLoc);
        assertEquals(1, puMgr.getGroundDrops().size());
        mechanics.onRoundStart(10, Difficulty.NORMAL);
        assertEquals(0, puMgr.getGroundDrops().size());
        mechanics.onEnemyKilled(EnemyType.NORMAL_ZOMBIE, dropLoc, player1);
        assertEquals(0, puMgr.getGroundDrops().size());
    }

    @Test
    public void testPowerUpTriggerTimersAndMaxAmmo() {
        mechanics.triggerPowerUp(PowerUpType.INSTA_KILL, player1);
        assertTrue(mechanics.isInstaKillActive());
        assertEquals(10.0, mechanics.getInstaKillRemaining(), 0.01);
        verify(ui).broadcastChat("\u00a77Elpro2012 \u00a7eactivated \u00a7c\u00a7lInsta Kill\u00a7e for \u00a7c10s\u00a7e!");
        verify(ui).broadcastTitle("", "\u00a7cInsta Kill", 20, 60, 20);

        mechanics.triggerPowerUp(PowerUpType.DOUBLE_GOLD, player1);
        assertTrue(mechanics.isDoubleGoldActive());
        assertEquals(30.0, mechanics.getDoubleGoldRemaining(), 0.01);
        verify(ui).broadcastChat("\u00a77Elpro2012 \u00a7eactivated \u00a76\u00a7lDouble Gold\u00a7e for \u00a7c30s\u00a7e!");

        mechanics.triggerPowerUp(PowerUpType.MAX_AMMO, player1);
        verify(weapons).refillAllPlayersAmmo();
        verify(ui).broadcastChat("\u00a77Elpro2012 \u00a7eactivated \u00a79\u00a7lMax Ammo\u00a7e!");

        // Tick 200 ticks -> Insta-Kill expires, Double Gold has 20s remaining
        for (int i = 0; i < 200; i++) {
            mechanics.tickMechanics();
        }
        assertFalse(mechanics.isInstaKillActive());
        assertTrue(mechanics.isDoubleGoldActive());
        assertEquals(20.0, mechanics.getDoubleGoldRemaining(), 0.01);
    }

    // ==================== DOWNED & REVIVE ====================

    @Test
    public void testDownedBaseReviveAndFastReviveTimings() {
        // Knock down player1
        mechanics.onPlayerFatalDamage(player1, EnemyType.NORMAL_ZOMBIE.getColoredName());
        assertEquals(PlayerLifeState.DOWNED, ps1.getLifeState());
        assertEquals(25.0, ps1.getBleedoutRemainingSeconds(), 0.01);
        verify(session).checkGameOver();
        verify(nms, atLeastOnce()).spawnDownedCorpse(any(Player.class), eq(player1), any(Location.class), anyInt());
        verify(ui).createHologram(eq(DownedReviveManagerImpl.hologramId(p1Id)), any(Location.class), anyList());

        // Player2 sneaks next to Player1 WITHOUT Fast Revive -> needs 1.5s (30 ticks)
        when(player2.isSneaking()).thenReturn(true);
        for (int i = 0; i < 29; i++) {
            mechanics.tickMechanics();
        }
        assertEquals(PlayerLifeState.DOWNED, ps1.getLifeState());
        verify(ui, atLeastOnce()).sendActionBar(eq(player2), argThat(msg -> msg.startsWith("\u00a7aReviving \u00a77Elpro2012 \u00a77- \u00a7c")));

        // 30th tick completes revive
        mechanics.tickMechanics();
        assertEquals(PlayerLifeState.ALIVE, ps1.getLifeState());
        assertEquals(1, ps2.getRevives());
        verify(ui).broadcastChat("\u00a77Teammate \u00a7erevived \u00a77Elpro2012\u00a7e!");

        // Now give Player2 FAST_REVIVE and knock down Player1 again -> revives in 0.3s (6 ticks)!
        ps2.addPerk(PerkId.FAST_REVIVE);
        mechanics.onPlayerFatalDamage(player1, EnemyType.PIG_ZOMBIE.getColoredName());
        assertEquals(PlayerLifeState.DOWNED, ps1.getLifeState());

        for (int i = 0; i < 5; i++) {
            mechanics.tickMechanics();
        }
        assertEquals(PlayerLifeState.DOWNED, ps1.getLifeState());
        mechanics.tickMechanics(); // 6th tick = 0.30s
        assertEquals(PlayerLifeState.ALIVE, ps1.getLifeState());
        assertEquals(2, ps2.getRevives());
    }

    @Test
    public void testDowned25sBleedoutClearsPerksAndThirdGunAndRespawns() {
        ps1.addPerk(PerkId.EXTRA_WEAPON);
        ps1.addPerk(PerkId.EXTRA_HEALTH);
        ps1.setGunSlot(2, new WeaponSlotState(WeaponId.SNIPER, 0, 4, 36));

        mechanics.onPlayerFatalDamage(player1, EnemyType.FIRE_ZOMBIE.getColoredName());
        assertEquals(PlayerLifeState.DOWNED, ps1.getLifeState());

        // No reviver sneaking -> 500 ticks = 25.0s bleedout
        when(player2.isSneaking()).thenReturn(false);
        for (int i = 0; i < 500; i++) {
            mechanics.tickMechanics();
        }

        assertEquals(PlayerLifeState.DEAD, ps1.getLifeState());
        assertEquals(1, ps1.getDeaths());
        assertTrue(ps1.getActivePerks().isEmpty());
        verify(weapons).clearThirdGunSlot(player1);
        verify(player1).setGameMode(GameMode.SPECTATOR);
        verify(ui).broadcastChat("\u00a77Elpro2012 \u00a77was killed by \u00a76Fire Zombie\u00a77!");
        verify(session, times(2)).checkGameOver();

        // Full Revive restores DEAD player to ALIVE
        int revived = mechanics.fullReviveAll(player2);
        assertEquals(1, revived);
        assertEquals(PlayerLifeState.ALIVE, ps1.getLifeState());
        verify(player1).setGameMode(GameMode.SURVIVAL);

        // Next-round respawn also restores DEAD players
        ps1.setLifeState(PlayerLifeState.DEAD);
        mechanics.respawnDeadPlayersForNextRound();
        assertEquals(PlayerLifeState.ALIVE, ps1.getLifeState());
    }

    // ==================== EASTER EGGS ====================

    @Test
    public void testDeadEndEasterEggs() {
        // 1. Alley brown mushroom
        Block mushroom = world.getBlockAt(13, 68, 17);
        assertTrue(mechanics.handleInteract(player1, mushroom, mushroom.getLocation()));
        verify(player1).addPotionEffect(any(PotionEffect.class), eq(true));

        // 2. Alley red car button -> full heal + exact chat
        Block carBtn = world.getBlockAt(24, 70, 37);
        assertTrue(mechanics.handleInteract(player1, carBtn, carBtn.getLocation()));
        verify(player1).setHealth(20.0);
        verify(ui).sendChat(player1, "\u00a7aThere you go, sir! Fully healed.");

        // 3. Apartments buttons -> wrong button says "Not this one!", winning button awards +100g
        Block wrongBtn = world.getBlockAt(-1, 76, 41);
        assertTrue(mechanics.handleInteract(player1, wrongBtn, wrongBtn.getLocation()));
        verify(ui).sendChat(player1, "\u00a7cNot this one!");

        Block winningBtn = world.getBlockAt(-5, 76, 41);
        assertTrue(mechanics.handleInteract(player1, winningBtn, winningBtn.getLocation()));
        verify(economy).addGold(p1Id, 100, GoldReason.OTHER, true);
    }

    // ==================== HELPERS ====================

    private Player mockPlayer(UUID id, String name, Location loc) {
        Player p = mock(Player.class);
        when(p.getUniqueId()).thenReturn(id);
        when(p.getName()).thenReturn(name);
        when(p.getLocation()).thenReturn(loc);
        when(p.getEyeLocation()).thenReturn(loc.clone().add(0, 1.62, 0));
        when(p.getMaxHealth()).thenReturn(20.0);
        when(p.getHealth()).thenReturn(20.0);
        return p;
    }

    private DeadEndMapData buildTestMapData() {
        List<BlockStateData> doorBlocks = Arrays.asList(
                new BlockStateData(new BlockPos(26, 68, 42), 155, (byte) 4),
                new BlockStateData(new BlockPos(26, 69, 42), 160, (byte) 0)
        );
        HologramDef doorHolo = new HologramDef(
                new Vec3(24.5, 70.0, 43.5), null,
                Arrays.asList("\u00a7aOffice", "\u00a76500 Gold"),
                Arrays.asList("Office", "500 Gold"));
        DoorDef officeDoor = new DoorDef(
                "door_alley_office", AreaId.ALLEY, AreaId.OFFICE,
                Collections.singletonList(AreaId.OFFICE), false, 500,
                new BlockPos(26, 68, 42), new BlockPos(26, 71, 44),
                Collections.singletonList(doorHolo), doorBlocks);

        // 6-slab Alley window W15
        List<BlockStateData> w15Slabs = Arrays.asList(
                new BlockStateData(new BlockPos(10, 70, 26), 126, (byte) 0, false),
                new BlockStateData(new BlockPos(10, 70, 27), 126, (byte) 0, false),
                new BlockStateData(new BlockPos(10, 70, 28), 126, (byte) 0, false),
                new BlockStateData(new BlockPos(10, 71, 26), 126, (byte) 0, true),
                new BlockStateData(new BlockPos(10, 71, 27), 126, (byte) 0, true),
                new BlockStateData(new BlockPos(10, 71, 28), 126, (byte) 0, true)
        );
        WindowDef w15 = new WindowDef(
                "W15", AreaId.ALLEY, 6,
                new BlockPos(10, 70, 26), new BlockPos(10, 71, 28),
                new Vec3(12.5, 68.0, 28.5), new Vec3(8.0, 69.0, 27.0),
                new int[]{-1, 0, 0}, w15Slabs);

        // 6-slab Office window W28
        List<BlockStateData> w28Slabs = Arrays.asList(
                new BlockStateData(new BlockPos(39, 77, 34), 126, (byte) 0, false),
                new BlockStateData(new BlockPos(40, 77, 34), 126, (byte) 0, false),
                new BlockStateData(new BlockPos(41, 77, 34), 126, (byte) 0, false),
                new BlockStateData(new BlockPos(39, 78, 34), 126, (byte) 0, true),
                new BlockStateData(new BlockPos(40, 78, 34), 126, (byte) 0, true),
                new BlockStateData(new BlockPos(41, 78, 34), 126, (byte) 0, true)
        );
        WindowDef w28 = new WindowDef(
                "W28", AreaId.OFFICE, 6,
                new BlockPos(39, 77, 34), new BlockPos(41, 78, 34),
                new Vec3(40.5, 75.0, 36.5), new Vec3(40.0, 76.0, 32.0),
                new int[]{0, 0, -1}, w28Slabs);

        // 4-slab Roof Top window W01
        List<BlockStateData> w01Slabs = Arrays.asList(
                new BlockStateData(new BlockPos(-46, 84, 32), 126, (byte) 0, false),
                new BlockStateData(new BlockPos(-46, 84, 33), 126, (byte) 0, false),
                new BlockStateData(new BlockPos(-46, 85, 32), 126, (byte) 0, true),
                new BlockStateData(new BlockPos(-46, 85, 33), 126, (byte) 0, true)
        );
        WindowDef w01 = new WindowDef(
                "W01", AreaId.ROOF_TOP, 4,
                new BlockPos(-46, 84, 32), new BlockPos(-46, 85, 33),
                new Vec3(-43.5, 82.0, 34.5), new Vec3(-48.0, 83.0, 32.5),
                new int[]{-1, 0, 0}, w01Slabs);

        PowerSwitchDef powerSwitch = new PowerSwitchDef(
                "Power Switch", AreaId.POWER_STATION, 1000,
                new Vec3(6.5, 82.75, 43.5), new BlockPos(6, 83, 43),
                69, (byte) 2, 69, (byte) 10,
                Arrays.asList("\u00a76\u00a7lPower Switch", "\u00a761,000 Gold"),
                "\u00a7aACTIVE");

        UltimateMachineDef ultimateMachine = new UltimateMachineDef(
                "Ultimate Machine", AreaId.GARDEN, 1500, true,
                new Vec3(17.5, 68.25, -31.5),
                Arrays.asList("\u00a7a\u00a7lUltimate Machine", "\u00a761,500 Gold"));

        TeamMachineDef teamMachine = new TeamMachineDef(
                "Team Machine", AreaId.ROOF_TOP, true,
                new Vec3(-39.5, 82.75, 51.5), new BlockPos(-40, 83, 51),
                Arrays.asList("\u00a7a\u00a7lTeam Machine", "\u00a7eRIGHT-CLICK TO OPEN!"),
                "Team Machine", 27, Collections.<TeamMachineItemDef>emptyList());

        LuckyChestConfig luckyChest = new LuckyChestConfig(
                1000, 10, 5,
                Arrays.asList("\u00a75Lucky Chest", "\u00a7e\u00a7l1,000 Gold"),
                "\u00a7e\u00a7l%s is rolling...",
                "\u00a7eRIGHT-CLICK TO CLAIM",
                Collections.<LuckyChestSiteDef>emptyList());

        return new DeadEndMapData(
                "Dead End", "ZOMBIES_DEAD_END",
                new SpawnPoint(13.5, 68.0, 19.5, -45.0f, 0.0f, AreaId.ALLEY),
                new Vec3(20.5, 68.0, 26.5),
                Arrays.asList("\u00a7e\u00a7lRIGHT-CLICK \u00a77to shoot!", "\u00a7cPractice Dummy"),
                new BlockPos(-54, 63, -37), new BlockPos(92, 121, 79),
                Collections.singletonList(officeDoor),
                Arrays.asList(w15, w28, w01),
                Collections.<WallBuyDef>emptyList(),
                Collections.<ArmorShopDef>emptyList(),
                Collections.<PerkMachineDef>emptyList(),
                powerSwitch, ultimateMachine, teamMachine, luckyChest,
                Collections.<SignDef>emptyList(),
                Collections.<BlockEntityDef>emptyList(),
                Collections.<PaintingDef>emptyList());
    }
}
