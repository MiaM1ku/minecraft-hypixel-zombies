package com.zombies.core;

import com.zombies.api.EnemyService;
import com.zombies.api.MechanicsService;
import com.zombies.api.ShopService;
import com.zombies.api.UiService;
import com.zombies.api.WaveService;
import com.zombies.api.WeaponService;
import com.zombies.model.AreaId;
import com.zombies.model.Difficulty;
import com.zombies.model.GameState;
import com.zombies.model.PlayerLifeState;
import com.zombies.model.PlayerSession;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.nms.NoOpNmsBridge;
import com.zombies.world.ArenaResetter;
import com.zombies.world.MapDataLoader;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GameStateMachineTest {

    private DeadEndMapData mapData;
    private World world;
    private WeaponService weapons;
    private ShopService shops;
    private EnemyService enemies;
    private WaveService waves;
    private MechanicsService mechanics;
    private UiService ui;
    private GameContextImpl context;
    private GameSessionImpl session;

    @BeforeEach
    void setUp() throws IOException {
        mapData = MapDataLoader.loadFromResource();
        world = mock(World.class);
        Block mockBlock = mock(Block.class);
        when(world.getBlockAt(anyInt(), anyInt(), anyInt())).thenReturn(mockBlock);
        when(world.getEntities()).thenReturn(Collections.emptyList());

        weapons = mock(WeaponService.class);
        shops = mock(ShopService.class);
        enemies = mock(EnemyService.class);
        waves = mock(WaveService.class);
        mechanics = mock(MechanicsService.class);
        ui = mock(UiService.class);

        context = new GameContextImpl(null, new NoOpNmsBridge(), mapData, world);
        context.setWeapons(weapons);
        context.setShops(shops);
        context.setEnemies(enemies);
        context.setWaves(waves);
        context.setMechanics(mechanics);
        context.setUi(ui);
        context.setEconomy(new EconomyServiceImpl(context));

        session = new GameSessionImpl(
                context,
                new AreaTracker(mapData),
                new ArenaResetter(),
                null,
                2,
                4,
                5,
                Difficulty.NORMAL);
        context.setSession(session);
    }

    private Player mockPlayer(String name) {
        Player p = mock(Player.class);
        UUID id = UUID.randomUUID();
        when(p.getUniqueId()).thenReturn(id);
        when(p.getName()).thenReturn(name);
        when(p.isOnline()).thenReturn(true);
        when(p.getLocation()).thenReturn(new Location(world, 13.5, 68.0, 19.5));
        return p;
    }

    @Test
    void transitionsLobbyCountdownInGameVictoryResettingLobby() {
        assertEquals(GameState.LOBBY, session.getState());

        Player p1 = mockPlayer("Alice");
        Player p2 = mockPlayer("Bob");
        assertTrue(session.joinPlayer(p1));
        assertEquals(GameState.LOBBY, session.getState());

        assertTrue(session.joinPlayer(p2));
        assertEquals(GameState.COUNTDOWN, session.getState());

        // Advance 5 seconds (100 ticks) -> transitions to IN_GAME Round 1
        for (int i = 0; i < 100; i++) {
            session.tick();
        }
        assertEquals(GameState.IN_GAME, session.getState());
        assertEquals(1, session.getCurrentRound());
        assertTrue(session.isAreaUnlocked(AreaId.ALLEY));
        verify(waves).startRound(1, Difficulty.NORMAL);
        verify(ui).removePracticeDummy();

        // Simulate clearing Round 1 -> 5s intermission -> Round 2 + respawn hook
        when(waves.isRoundSpawningComplete()).thenReturn(true);
        when(enemies.getAliveEnemyCount()).thenReturn(0);
        session.onAllEnemiesCleared();

        for (int i = 0; i < GameSessionImpl.INTERMISSION_TICKS; i++) {
            session.tick();
        }
        assertEquals(2, session.getCurrentRound());
        verify(mechanics).respawnDeadPlayersForNextRound();
        verify(waves).startRound(2, Difficulty.NORMAL);

        // Jump to Round 10 and clear -> milestone broadcast
        session.jumpToRound(10);
        assertEquals(10, session.getCurrentRound());
        session.onAllEnemiesCleared();
        verify(ui).broadcastChat(contains("Round 10"));

        // Jump to Round 30 and clear -> VICTORY
        session.jumpToRound(30);
        assertEquals(30, session.getCurrentRound());
        session.onAllEnemiesCleared();
        assertEquals(GameState.VICTORY, session.getState());
        verify(ui).sendGameOverSummary(true);

        // Advance 15s post-game delay -> RESETTING -> LOBBY
        for (int i = 0; i < GameSessionImpl.POST_GAME_TICKS; i++) {
            session.tick();
        }
        assertEquals(GameState.LOBBY, session.getState());
        assertEquals(0, session.getCurrentRound());
        verify(mechanics, atLeastOnce()).resetArenaMechanics();
        verify(shops, atLeastOnce()).resetArenaShops();
    }

    @Test
    void supportsSoloForceStartAndGameOverOnlyWhenNoPlayersAlive() {
        Player p1 = mockPlayer("Solo");
        Player p2 = mockPlayer("Buddy");
        assertTrue(session.joinPlayer(p1));
        assertTrue(session.joinPlayer(p2));

        // Force start with HARD difficulty
        assertTrue(session.forceStart(Difficulty.HARD));
        assertEquals(GameState.IN_GAME, session.getState());
        assertEquals(Difficulty.HARD, session.getDifficulty());

        PlayerSession ps1 = session.getPlayerSession(p1.getUniqueId());
        PlayerSession ps2 = session.getPlayerSession(p2.getUniqueId());

        // Down p1 while p2 is still alive -> NOT game over
        ps1.setLifeState(PlayerLifeState.DOWNED);
        session.checkGameOver();
        assertEquals(GameState.IN_GAME, session.getState());
        verify(ui, never()).sendGameOverSummary(false);

        // Kill p2 as well -> GAME OVER
        ps2.setLifeState(PlayerLifeState.DEAD);
        session.checkGameOver();
        assertEquals(GameState.GAME_OVER, session.getState());
        verify(ui).sendGameOverSummary(false);
    }

    @Test
    void cancelsCountdownWhenPlayerLeavesBelowMinimum() {
        Player p1 = mockPlayer("P1");
        Player p2 = mockPlayer("P2");
        assertTrue(session.joinPlayer(p1));
        assertTrue(session.joinPlayer(p2));
        assertEquals(GameState.COUNTDOWN, session.getState());

        assertTrue(session.leavePlayer(p2));
        assertEquals(GameState.LOBBY, session.getState());
        assertFalse(session.isInMatch(p2.getUniqueId()));
    }

    @Test
    void soloForceStartWithOnePlayerWorks() {
        Player solo = mockPlayer("SoloTester");
        assertTrue(session.joinPlayer(solo));
        assertEquals(GameState.LOBBY, session.getState());

        assertTrue(session.forceStart(Difficulty.RIP));
        assertEquals(GameState.IN_GAME, session.getState());
        assertEquals(Difficulty.RIP, session.getDifficulty());
        verify(waves).startRound(eq(1), eq(Difficulty.RIP));
    }

    @Test
    @SuppressWarnings("deprecation")
    void arenaResetterRestoresDoorsWindowsLeverAndClearsLuckyChestBlocks() {
        World resetWorld = mock(World.class);
        Block block = mock(Block.class);
        when(resetWorld.getBlockAt(anyInt(), anyInt(), anyInt())).thenReturn(block);

        ArenaResetter resetter = new ArenaResetter();
        resetter.resetArenaTerrain(resetWorld, mapData);

        // 99 door blocks + 174 window slabs + 1 lever + 6*(beacon + glass + 2 chest blocks = 4) = 298 block writes
        verify(block, org.mockito.Mockito.times(298)).setTypeIdAndData(anyInt(), org.mockito.ArgumentMatchers.anyByte(), eq(false));
        verify(block, org.mockito.Mockito.times(174)).setTypeIdAndData(eq(126), eq((byte) 0), eq(false));
        verify(block, org.mockito.Mockito.times(1)).setTypeIdAndData(eq(69), eq((byte) 2), eq(false));
    }
}
