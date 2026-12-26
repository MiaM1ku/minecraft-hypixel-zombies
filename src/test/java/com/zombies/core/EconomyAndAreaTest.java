package com.zombies.core;

import com.zombies.api.MechanicsService;
import com.zombies.api.UiService;
import com.zombies.model.AreaId;
import com.zombies.model.Difficulty;
import com.zombies.model.GoldReason;
import com.zombies.model.map.ArmorShopDef;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.LuckyChestSiteDef;
import com.zombies.model.map.PerkMachineDef;
import com.zombies.model.map.WallBuyDef;
import com.zombies.model.map.WindowDef;
import com.zombies.nms.NoOpNmsBridge;
import com.zombies.world.ArenaResetter;
import com.zombies.world.MapDataLoader;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.EnumSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EconomyAndAreaTest {

    private DeadEndMapData mapData;
    private AreaTracker areaTracker;
    private MechanicsService mechanics;
    private UiService ui;
    private EconomyServiceImpl economy;
    private GameSessionImpl session;
    private Player player;
    private UUID playerId;

    @BeforeEach
    void setUp() throws IOException {
        mapData = MapDataLoader.loadFromResource();
        areaTracker = new AreaTracker(mapData);

        World world = mock(World.class);
        mechanics = mock(MechanicsService.class);
        ui = mock(UiService.class);

        GameContextImpl context = new GameContextImpl(null, new NoOpNmsBridge(), mapData, world);
        context.setMechanics(mechanics);
        context.setUi(ui);

        economy = new EconomyServiceImpl(context);
        session = new GameSessionImpl(context, areaTracker, new ArenaResetter(), null, 4, 4, 20, Difficulty.NORMAL);
        context.setEconomy(economy);
        context.setSession(session);

        player = mock(Player.class);
        playerId = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(playerId);
        when(player.getName()).thenReturn("Elpro2012");
        when(player.isOnline()).thenReturn(true);
        when(player.getLocation()).thenReturn(new Location(world, 13.5, 68.0, 19.5));
        session.joinPlayer(player);
    }

    @Test
    void awardsGoldWithExactReasonsAndDoubleGoldScaling() {
        when(mechanics.isDoubleGoldActive()).thenReturn(false);

        assertEquals(10, economy.addGold(playerId, 10, GoldReason.BODY_HIT, true));
        assertEquals(15, economy.addGold(playerId, 15, GoldReason.CRITICAL_HIT, true));
        assertEquals(10, economy.addGold(playerId, 10, GoldReason.MELEE_HIT, true));
        assertEquals(10, economy.addGold(playerId, 10, GoldReason.WINDOW_REPAIR, true));
        assertEquals(50, economy.addGold(playerId, 50, GoldReason.INSTA_KILL, true));
        assertEquals(95, economy.getGold(playerId));

        verify(ui).sendChat(player, "\u00a76+15 Gold (Critical Hit)");
        verify(ui).sendChat(player, "\u00a76+50 Gold");

        // Double Gold active -> 2x when applyDoubleGold is true
        when(mechanics.isDoubleGoldActive()).thenReturn(true);
        assertEquals(20, economy.addGold(playerId, 10, GoldReason.WINDOW_REPAIR, true));
        assertEquals(30, economy.addGold(playerId, 15, GoldReason.CRITICAL_HIT, true));
        // Double Gold ignored when applyDoubleGold is false
        assertEquals(100, economy.addGold(playerId, 100, GoldReason.ADMIN, false));
        assertEquals(245, economy.getGold(playerId));
        verify(ui).sendChat(player, "\u00a76+30 Gold (Critical Hit)");
    }

    @Test
    void enforcesSufficientGoldOnSpend() {
        economy.setGold(playerId, 500);
        assertTrue(economy.canAfford(playerId, 500));
        assertFalse(economy.canAfford(playerId, 501));

        assertFalse(economy.spendGold(playerId, 501));
        assertEquals(500, economy.getGold(playerId));

        assertFalse(economy.spendGold(playerId, -10));
        assertEquals(500, economy.getGold(playerId));

        assertTrue(economy.spendGold(playerId, 500));
        assertEquals(0, economy.getGold(playerId));
    }

    @Test
    void resolvesEverySingleLandmarkAcrossAll8RoomsAccurately() {
        assertEquals(AreaId.ALLEY, areaTracker.resolveArea(
                mapData.getPlayerSpawn().getX(),
                mapData.getPlayerSpawn().getY(),
                mapData.getPlayerSpawn().getZ()));

        for (WindowDef w : mapData.getWindows()) {
            assertEquals(w.getArea(),
                    areaTracker.resolveArea(w.getInsideTarget().getX(), w.getInsideTarget().getY(), w.getInsideTarget().getZ()),
                    "Window " + w.getId() + " inside target should resolve to " + w.getArea());
        }
        for (WallBuyDef wb : mapData.getWallBuys()) {
            assertEquals(wb.getArea(),
                    areaTracker.resolveArea(wb.getHologramPos().getX(), wb.getHologramPos().getY(), wb.getHologramPos().getZ()),
                    "Wall-buy " + wb.getId() + " should resolve to " + wb.getArea());
        }
        for (ArmorShopDef as : mapData.getArmorShops()) {
            assertEquals(as.getArea(),
                    areaTracker.resolveArea(as.getHologramPos().getX(), as.getHologramPos().getY(), as.getHologramPos().getZ()),
                    "Armor shop " + as.getId() + " should resolve to " + as.getArea());
        }
        for (PerkMachineDef pm : mapData.getPerkMachines()) {
            assertEquals(pm.getArea(),
                    areaTracker.resolveArea(pm.getHologramPos().getX(), pm.getHologramPos().getY(), pm.getHologramPos().getZ()),
                    "Perk " + pm.getId() + " should resolve to " + pm.getArea());
        }
        assertEquals(AreaId.POWER_STATION, areaTracker.resolveArea(
                mapData.getPowerSwitch().getHologramPos().getX(),
                mapData.getPowerSwitch().getHologramPos().getY(),
                mapData.getPowerSwitch().getHologramPos().getZ()));
        assertEquals(AreaId.GARDEN, areaTracker.resolveArea(
                mapData.getUltimateMachine().getHologramPos().getX(),
                mapData.getUltimateMachine().getHologramPos().getY(),
                mapData.getUltimateMachine().getHologramPos().getZ()));
        assertEquals(AreaId.ROOF_TOP, areaTracker.resolveArea(
                mapData.getTeamMachine().getHologramPos().getX(),
                mapData.getTeamMachine().getHologramPos().getY(),
                mapData.getTeamMachine().getHologramPos().getZ()));
        for (LuckyChestSiteDef site : mapData.getLuckyChestConfig().getLocations()) {
            assertEquals(site.getArea(),
                    areaTracker.resolveArea(site.getHologramPos().getX(), site.getHologramPos().getY(), site.getHologramPos().getZ()),
                    "Lucky chest " + site.getId() + " should resolve to " + site.getArea());
        }

        // Out-of-box fallback never returns null and prefers unlocked rooms
        AreaId fallback = areaTracker.resolveArea(80.0, 90.0, 70.0, EnumSet.of(AreaId.ALLEY, AreaId.OFFICE));
        assertNotNull(fallback);
        assertEquals(AreaId.OFFICE, fallback);
    }
}
