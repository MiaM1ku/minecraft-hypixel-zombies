package com.zombies.ui;

import com.zombies.api.EconomyService;
import com.zombies.api.EnemyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.MechanicsService;
import com.zombies.api.WaveService;
import com.zombies.command.ZombiesCommand;
import com.zombies.model.AreaId;
import com.zombies.model.Difficulty;
import com.zombies.model.GameState;
import com.zombies.model.GoldReason;
import com.zombies.model.PlayerLifeState;
import com.zombies.model.PlayerSession;
import com.zombies.model.PowerUpType;
import com.zombies.nms.NmsBridge;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Comprehensive unit tests for com.zombies.ui.* (Scoreboard 16+16 split, Holograms,
 * BossBar, FxManager, Practice Dummy) and com.zombies.command.ZombiesCommand.
 */
public class UiAndCommandTest {

    private GameContext context;
    private GameSession session;
    private EconomyService economy;
    private EnemyService enemies;
    private WaveService waves;
    private MechanicsService mechanics;
    private NmsBridge nms;
    private World world;

    private UiServiceImpl ui;
    private ZombiesCommand commandExecutor;
    private Command mockCommand;

    private Player player1;
    private UUID p1Id;
    private PlayerSession ps1;

    @BeforeEach
    public void setUp() {
        context = mock(GameContext.class);
        session = mock(GameSession.class);
        economy = mock(EconomyService.class);
        enemies = mock(EnemyService.class);
        waves = mock(WaveService.class);
        mechanics = mock(MechanicsService.class);
        nms = mock(NmsBridge.class);
        world = mock(World.class);
        mockCommand = mock(Command.class);

        when(context.getSession()).thenReturn(session);
        when(context.getEconomy()).thenReturn(economy);
        when(context.getEnemies()).thenReturn(enemies);
        when(context.getWaves()).thenReturn(waves);
        when(context.getMechanics()).thenReturn(mechanics);
        when(context.getNms()).thenReturn(nms);
        when(context.getArenaWorld()).thenReturn(world);
        when(context.getServerDomain()).thenReturn("play.zombies.local");
        when(context.getShopDomain()).thenReturn("store.zombies.local");

        p1Id = UUID.randomUUID();
        player1 = mock(Player.class);
        when(player1.getUniqueId()).thenReturn(p1Id);
        when(player1.getName()).thenReturn("Elpro2012");
        Location p1Loc = new Location(world, 13.5, 68.0, 19.5);
        p1Loc.setDirection(new Vector(1.0, 0.0, 0.0));
        when(player1.getLocation()).thenReturn(p1Loc);
        when(player1.getEyeLocation()).thenReturn(p1Loc.clone().add(0.0, 1.62, 0.0));

        ps1 = new PlayerSession(p1Id, "Elpro2012");
        ps1.setGold(1250);
        ps1.setCurrentArea(AreaId.POWER_STATION);
        for (int i = 0; i < 15; i++) ps1.incrementKills();
        for (int i = 0; i < 20; i++) ps1.incrementShotsFired();
        for (int i = 0; i < 15; i++) ps1.incrementShotsHit();
        for (int i = 0; i < 6; i++) ps1.incrementHeadshots();
        ps1.incrementRevives();
        ps1.incrementDoorsOpened();

        when(session.getState()).thenReturn(GameState.IN_GAME);
        when(session.getDifficulty()).thenReturn(Difficulty.HARD);
        when(session.getCurrentRound()).thenReturn(12);
        when(session.getElapsedSeconds()).thenReturn(505); // 8:25
        when(session.getMaxPlayers()).thenReturn(4);
        when(session.getPlayers()).thenReturn(Collections.singletonList(ps1));
        when(session.getPlayerSession(p1Id)).thenReturn(ps1);
        when(session.getOnlinePlayers()).thenReturn(Collections.singletonList(player1));
        when(session.getUnlockedAreas()).thenReturn(EnumSet.of(AreaId.ALLEY, AreaId.OFFICE));
        when(enemies.getAliveEnemyCount()).thenReturn(14);
        when(waves.getRemainingToSpawn()).thenReturn(6);

        when(world.spawnEntity(any(Location.class), eq(EntityType.ARMOR_STAND))).thenAnswer(inv -> {
            ArmorStand stand = mock(ArmorStand.class);
            when(stand.getUniqueId()).thenReturn(UUID.randomUUID());
            return stand;
        });

        ui = new UiServiceImpl(context);
        when(context.getUi()).thenReturn(ui);
        commandExecutor = new ZombiesCommand(context);
    }

    // ==================== SCOREBOARD 16+16 SPLIT ====================

    @Test
    public void testScoreboardSplitNeverOverflows16CharsOrDanglesSectionSign() {
        String[] edgeCases = new String[]{
                "",
                "Map: \u00a7aDead End",
                "0123456789ABCDEF", // exact 16
                "0123456789ABCDE\u00a7aGreenTextHere!", // section sign at index 15!
                "\u00a77VeryLongPlayerName123456\u00a7f: \u00a76999,999",
                "Time: \u00a7a32:37 \u00a7fKills: \u00a7a1059",
                "\u00a7eplay.hypixel-zombies-very-long-domain.example.com",
                "\u00a7a\u00a7l123456789012\u00a7c\u00a7lABCDEFGHIJKLMNOP"
        };

        for (String line : edgeCases) {
            String[] split = ScoreboardManager.splitLine(line);
            assertEquals(2, split.length);
            assertTrue(split[0].length() <= 16, "Prefix exceeded 16 chars for: " + line + " -> " + split[0]);
            assertTrue(split[1].length() <= 16, "Suffix exceeded 16 chars for: " + line + " -> " + split[1]);
            assertFalse(split[0].endsWith("\u00a7"), "Dangling section sign in prefix: " + split[0]);
            assertFalse(split[1].endsWith("\u00a7"), "Dangling section sign in suffix: " + split[1]);
        }

        // Verify color carry-over when splitting across colored text
        String[] splitColored = ScoreboardManager.splitLine("0123456789ABCDE\u00a7aGreenText");
        assertEquals("0123456789ABCDE", splitColored[0]);
        assertTrue(splitColored[1].startsWith("\u00a7aGreenText"));
    }

    @Test
    public void testPreScoreboardAndZScoreboardLines() {
        // PreScoreboard (8 lines) in COUNTDOWN
        when(session.getState()).thenReturn(GameState.COUNTDOWN);
        when(session.getCountdownSecondsRemaining()).thenReturn(17);
        List<String> preLines = ui.getScoreboardManager().buildLinesForPlayer(player1);
        assertEquals(8, preLines.size());
        assertEquals("Map: \u00a7aDead End", preLines.get(2));
        assertEquals("Players: \u00a7a1/4", preLines.get(3));
        assertEquals("Starting in \u00a7a17s", preLines.get(5));
        assertEquals("\u00a7eplay.zombies.local", preLines.get(7));

        // ZScoreboard (15 lines) in IN_GAME
        when(session.getState()).thenReturn(GameState.IN_GAME);
        List<String> gameLines = ui.getScoreboardManager().buildLinesForPlayer(player1);
        assertEquals(15, gameLines.size());
        assertEquals("\u00a7c\u00a7lRound 12", gameLines.get(2));
        assertEquals("Zombies Left: \u00a7a20", gameLines.get(3));
        assertEquals("\u00a77Elpro2012\u00a7f: \u00a761,250", gameLines.get(5));
        assertEquals("Difficulty: \u00a7cHard", gameLines.get(10));
        assertEquals("Time: \u00a7a8:25 \u00a7fKills: \u00a7a15", gameLines.get(11));
        assertEquals("Area: \u00a7aPower Station", gameLines.get(12));
        assertEquals("\u00a7eplay.zombies.local", gameLines.get(14));

        // Every line splits cleanly within 16+16
        for (String line : gameLines) {
            String[] split = ScoreboardManager.splitLine(line);
            assertTrue(split[0].length() <= 16 && split[1].length() <= 16);
        }

        // Player row switches to REVIVE / DEAD states
        ps1.setLifeState(PlayerLifeState.DOWNED);
        assertEquals("\u00a77Elpro2012\u00a7f: \u00a7cREVIVE", ui.getScoreboardManager().buildLinesForPlayer(player1).get(5));
        ps1.setLifeState(PlayerLifeState.DEAD);
        assertEquals("\u00a77Elpro2012\u00a7f: \u00a7cDEAD", ui.getScoreboardManager().buildLinesForPlayer(player1).get(5));
    }

    // ==================== FX, HOLOGRAMS, BOSSBAR, DUMMY ====================

    @Test
    public void testExactTemplatesTitlesBossBarHologramsAndPracticeDummy() {
        // Exact templates
        assertEquals("\u00a77Elpro2012 \u00a77opened \u00a7a\u00a7lOffice\u00a77!", UiMessages.formatDoorOpened("Elpro2012", AreaId.OFFICE));
        assertEquals("\u00a7aReviving \u00a77Elpro2012 \u00a77- \u00a7c1.2s", UiMessages.formatRevivingActionBar("Elpro2012", 1.2));
        assertEquals("\u00a77Elpro2012 \u00a7eactivated \u00a7c\u00a7lInsta Kill\u00a7e for \u00a7c10s\u00a7e!",
                UiMessages.formatPowerUpChat("Elpro2012", PowerUpType.INSTA_KILL));

        // Lobby join sends exact tablist & title timings
        ui.onPlayerJoinLobby(player1);
        verify(nms).sendTablistHeaderFooter(
                player1,
                "\u00a7bYou are playing on \u00a7e\u00a7lplay.zombies.local",
                "\u00a7aRanks, Boosters & MORE! \u00a7c\u00a7lstore.zombies.local");
        verify(nms).sendTitle(player1, "\u00a7cZombies", "\u00a77Be afraid.", 20, 100, 20);

        // Named sound preserves pitch > 2.0F
        ui.playSound(player1.getLocation(), "note.pling", 5.0f, 4.0f);
        verify(nms).playNamedSound(player1, player1.getLocation(), "note.pling", 5.0f, 4.0f);

        // BossBar updates every 2 ticks for Insta-Kill, then Double Gold, then Idle
        when(mechanics.isInstaKillActive()).thenReturn(true);
        when(mechanics.getInstaKillRemaining()).thenReturn(7.5);
        ui.tickUi();
        ui.tickUi(); // tick 2 -> spawn
        verify(nms).spawnBossBarWither(eq(player1), anyInt(), eq("\u00a7c\u00a7lInsta Kill\u00a77 - \u00a7a\u00a7l7.5s"), eq(0.75f), any(Location.class));

        when(mechanics.isInstaKillActive()).thenReturn(false);
        when(mechanics.isDoubleGoldActive()).thenReturn(true);
        when(mechanics.getDoubleGoldRemaining()).thenReturn(15.0);
        ui.tickUi();
        ui.tickUi(); // tick 4 -> update
        verify(nms).updateBossBarWither(eq(player1), anyInt(), eq("\u00a76\u00a7lDouble Gold\u00a77 - \u00a7a\u00a7l15.0s"), eq(0.5f), any(Location.class));

        // Hologram creation, update, removal
        ui.createHologram("test_holo", new Location(world, 10, 70, 10), Arrays.asList("Line 1", "Line 2"));
        assertTrue(ui.getHologramManager().hasHologram("test_holo"));
        ui.updateHologram("test_holo", Arrays.asList("Line 1 Updated", "Line 2 Updated"));
        ui.removeHologram("test_holo");
        assertFalse(ui.getHologramManager().hasHologram("test_holo"));

        // Practice Dummy spawn & remove
        ui.spawnPracticeDummy();
        assertTrue(ui.getHologramManager().hasHologram(PracticeDummyManager.DUMMY_HOLOGRAM_ID));
        ui.removePracticeDummy();
        assertFalse(ui.getHologramManager().hasHologram(PracticeDummyManager.DUMMY_HOLOGRAM_ID));

        // Game Over & Victory summary
        ui.sendGameOverSummary(false);
        verify(nms).sendTitle(player1, "\u00a7cGame Over!", "", 20, 100, 20);
        verify(nms).playNamedSound(player1, player1.getLocation(), "mob.enderdragon.end", 50.0f, 0.492f);
        verify(player1, atLeastOnce()).sendMessage(contains("Zombie Kills"));
        verify(player1, atLeastOnce()).sendMessage(contains("Gun Accuracy"));
    }

    // ==================== COMMANDS ====================

    @Test
    public void testZombiesCommandPermissionsAndValidation() {
        CommandSender console = mock(CommandSender.class);
        when(console.hasPermission(ZombiesCommand.PERM_PLAY)).thenReturn(true);
        when(console.hasPermission(ZombiesCommand.PERM_ADMIN)).thenReturn(false);

        // Non-player cannot join
        commandExecutor.onCommand(console, mockCommand, "zombies", new String[]{"join"});
        verify(console).sendMessage("\u00a7cOnly players can use this subcommand.");

        // Non-admin denied admin subcommands
        commandExecutor.onCommand(console, mockCommand, "zombies", new String[]{"start", "hard"});
        verify(console).sendMessage("\u00a7cYou don't have permission to use this command.");
        verify(session, never()).forceStart(any());

        // Player with play permission joins and leaves
        when(player1.hasPermission(ZombiesCommand.PERM_PLAY)).thenReturn(true);
        when(session.joinPlayer(player1)).thenReturn(true);
        when(session.leavePlayer(player1)).thenReturn(true);
        commandExecutor.onCommand(player1, mockCommand, "zombies", new String[]{"join"});
        commandExecutor.onCommand(player1, mockCommand, "zombies", new String[]{"leave"});
        verify(session).joinPlayer(player1);
        verify(session).leavePlayer(player1);

        // Admin subcommands & argument validation
        CommandSender admin = mock(CommandSender.class);
        when(admin.hasPermission(ZombiesCommand.PERM_PLAY)).thenReturn(true);
        when(admin.hasPermission(ZombiesCommand.PERM_ADMIN)).thenReturn(true);

        // Invalid difficulty
        commandExecutor.onCommand(admin, mockCommand, "zombies", new String[]{"start", "impossible"});
        verify(session, never()).forceStart(any());
        verify(admin).sendMessage(contains("Invalid difficulty"));

        // Valid start RIP
        when(session.forceStart(Difficulty.RIP)).thenReturn(true);
        commandExecutor.onCommand(admin, mockCommand, "zombies", new String[]{"start", "rip"});
        verify(session).forceStart(Difficulty.RIP);

        // Round validation: 0 and 31 rejected, 15 accepted
        commandExecutor.onCommand(admin, mockCommand, "zombies", new String[]{"round", "0"});
        commandExecutor.onCommand(admin, mockCommand, "zombies", new String[]{"round", "31"});
        commandExecutor.onCommand(admin, mockCommand, "zombies", new String[]{"round", "abc"});
        verify(session, never()).jumpToRound(anyInt());

        commandExecutor.onCommand(admin, mockCommand, "zombies", new String[]{"round", "15"});
        verify(session).jumpToRound(15);

        // Gold validation & execution
        commandExecutor.onCommand(admin, mockCommand, "zombies", new String[]{"gold", "Elpro2012", "-50"});
        verify(economy, never()).addGold(any(), anyInt(), any(), anyBoolean());

        when(economy.addGold(p1Id, 5000, GoldReason.ADMIN, false)).thenReturn(5000);
        when(economy.getGold(p1Id)).thenReturn(6250);
        commandExecutor.onCommand(admin, mockCommand, "zombies", new String[]{"gold", "Elpro2012", "5000"});
        verify(economy).addGold(p1Id, 5000, GoldReason.ADMIN, false);

        // Guns command validation & execution
        commandExecutor.onCommand(admin, mockCommand, "zombies", new String[]{"guns", "0"});
        commandExecutor.onCommand(admin, mockCommand, "zombies", new String[]{"guns", "6"});
        verify(session, never()).setBaseGunSlots(anyInt());

        commandExecutor.onCommand(admin, mockCommand, "zombies", new String[]{"guns", "4"});
        verify(session).setBaseGunSlots(4);

        // Stop, reset, setup, status
        commandExecutor.onCommand(admin, mockCommand, "zombies", new String[]{"stop"});
        commandExecutor.onCommand(admin, mockCommand, "zombies", new String[]{"reset"});
        commandExecutor.onCommand(admin, mockCommand, "zombies", new String[]{"setup"});
        commandExecutor.onCommand(admin, mockCommand, "zombies", new String[]{"status"});
        verify(session).stopMatch();
        verify(session).resetArena();
        verify(session).regenerateArenaWorld();
        verify(admin).sendMessage(contains("Dead End Status"));

        // Tab completion filters by permission and prefix
        List<String> playOnlyTabs = commandExecutor.onTabComplete(console, mockCommand, "zombies", new String[]{""});
        assertEquals(Arrays.asList("join", "leave"), playOnlyTabs);

        List<String> startDiffTabs = commandExecutor.onTabComplete(admin, mockCommand, "zombies", new String[]{"start", "h"});
        assertEquals(Collections.singletonList("hard"), startDiffTabs);

        List<String> goldPlayerTabs = commandExecutor.onTabComplete(admin, mockCommand, "zombies", new String[]{"gold", "el"});
        assertEquals(Collections.singletonList("Elpro2012"), goldPlayerTabs);
    }
}
