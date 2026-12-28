package com.zombies.shop;

import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.ShopService;
import com.zombies.model.AreaId;
import com.zombies.model.BlockPos;
import com.zombies.model.GameState;
import com.zombies.model.PlayerLifeState;
import com.zombies.model.PlayerSession;
import com.zombies.model.map.ArmorShopDef;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.LuckyChestConfig;
import com.zombies.model.map.LuckyChestSiteDef;
import com.zombies.model.map.PerkMachineDef;
import com.zombies.model.map.TeamMachineDef;
import com.zombies.model.map.UltimateMachineDef;
import com.zombies.model.map.WallBuyDef;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;
import java.util.Random;

/**
 * Core implementation of ShopService coordinating Wall-Buy shops, Armor shops,
 * Perk Machines, Lucky Chest, Ultimate Machine, and Team Machine.
 */
public class ShopServiceImpl implements ShopService {

    public static final double INTERACT_PROXIMITY_RADIUS = 2.5;
    private static final double INTERACT_PROXIMITY_SQ = INTERACT_PROXIMITY_RADIUS * INTERACT_PROXIMITY_RADIUS;

    private final GameContext context;
    private final WallBuyManager wallBuyManager;
    private final ArmorShopManager armorShopManager;
    private final PerkMachineManager perkMachineManager;
    private final LuckyChestManager luckyChestManager;
    private final UltimateMachineManager ultimateMachineManager;
    private final TeamMachineManager teamMachineManager;

    public ShopServiceImpl(GameContext context) {
        this(context, new Random());
    }

    public ShopServiceImpl(GameContext context, Random random) {
        this.context = Objects.requireNonNull(context, "context");
        this.wallBuyManager = new WallBuyManager(context);
        this.armorShopManager = new ArmorShopManager(context);
        this.perkMachineManager = new PerkMachineManager(context);
        this.luckyChestManager = new LuckyChestManager(context, random);
        this.ultimateMachineManager = new UltimateMachineManager(context);
        this.teamMachineManager = new TeamMachineManager(context);
    }

    public WallBuyManager getWallBuyManager() {
        return wallBuyManager;
    }

    public ArmorShopManager getArmorShopManager() {
        return armorShopManager;
    }

    public PerkMachineManager getPerkMachineManager() {
        return perkMachineManager;
    }

    public LuckyChestManager getLuckyChestManager() {
        return luckyChestManager;
    }

    public UltimateMachineManager getUltimateMachineManager() {
        return ultimateMachineManager;
    }

    public TeamMachineManager getTeamMachineManager() {
        return teamMachineManager;
    }

    @Override
    public void registerListeners(JavaPlugin plugin) {
        if (plugin != null && Bukkit.getPluginManager() != null) {
            Bukkit.getPluginManager().registerEvents(new ShopListener(context, this), plugin);
        }
    }

    @Override
    public void initArenaShops() {
        wallBuyManager.initHolograms();
        armorShopManager.initShops();
        perkMachineManager.initHolograms();
        luckyChestManager.initChests();
        ultimateMachineManager.initHologram();
        teamMachineManager.initHologram();
    }

    @Override
    public void resetArenaShops() {
        wallBuyManager.removeHolograms();
        armorShopManager.removeShops();
        perkMachineManager.removeHolograms();
        luckyChestManager.resetChests();
        ultimateMachineManager.removeHologram();
        teamMachineManager.reset();
    }

    @Override
    public void onPowerActivated() {
        perkMachineManager.onPowerActivated();
        ultimateMachineManager.onPowerActivated();
        teamMachineManager.onPowerActivated();
    }

    @Override
    public void tickShops() {
        GameSession gameSession = context.getSession();
        if (gameSession == null || gameSession.getState() != GameState.IN_GAME) {
            return;
        }
        luckyChestManager.tick();
        teamMachineManager.tick();
    }

    @Override
    public boolean handleInteract(Player player, Location clickLoc, Block clickedBlock) {
        if (player == null) {
            return false;
        }
        GameSession gameSession = context.getSession();
        DeadEndMapData mapData = context.getMapData();
        if (gameSession == null || mapData == null || gameSession.getState() != GameState.IN_GAME) {
            return false;
        }
        PlayerSession playerSession = gameSession.getPlayerSession(player.getUniqueId());
        if (playerSession == null || playerSession.getLifeState() != PlayerLifeState.ALIVE) {
            return false;
        }

        Location refLoc = clickLoc != null
                ? clickLoc
                : (clickedBlock != null ? clickedBlock.getLocation().add(0.5, 0.5, 0.5) : player.getLocation());
        if (refLoc == null) {
            return false;
        }

        BlockPos clickedPos = clickedBlock != null
                ? new BlockPos(clickedBlock.getX(), clickedBlock.getY(), clickedBlock.getZ())
                : null;

        // 1. Exact block matches first (Lucky Chest blocks, Perk buttons, Team Machine button)
        LuckyChestConfig chestConfig = mapData.getLuckyChestConfig();
        if (clickedPos != null && chestConfig != null) {
            for (LuckyChestSiteDef site : chestConfig.getLocations()) {
                if (site.getChestBlocks().contains(clickedPos)) {
                    return luckyChestManager.handleInteract(player, playerSession, site);
                }
            }
        }
        if (clickedPos != null) {
            for (PerkMachineDef perk : mapData.getPerkMachines()) {
                if (clickedPos.equals(perk.getButtonPos())) {
                    return perkMachineManager.handleInteract(player, playerSession, perk);
                }
            }
            TeamMachineDef teamMachine = mapData.getTeamMachine();
            if (teamMachine != null && clickedPos.equals(teamMachine.getButtonPos())) {
                return teamMachineManager.handleInteract(player);
            }
            UltimateMachineDef ultimateExact = mapData.getUltimateMachine();
            if (ultimateExact != null && clickedPos.equals(ultimateExact.getButtonPos())) {
                return ultimateMachineManager.handleInteract(player, playerSession, ultimateExact);
            }
        }

        // 2. Proximity search within 2.5 blocks — pick closest interactable
        double bestDistSq = INTERACT_PROXIMITY_SQ;
        Runnable bestAction = null;

        // Lucky Chest sites
        if (chestConfig != null) {
            for (final LuckyChestSiteDef site : chestConfig.getLocations()) {
                double dSq = minDistanceSq(refLoc, hologramDistanceSq(site.getHologramPos(), refLoc), site.getChestBlocks());
                if (dSq <= bestDistSq) {
                    bestDistSq = dSq;
                    bestAction = new Runnable() {
                        @Override
                        public void run() {
                            luckyChestManager.handleInteract(player, playerSession, site);
                        }
                    };
                }
            }
        }

        // Wall-Buy shops
        for (final WallBuyDef wall : mapData.getWallBuys()) {
            double dSq = hologramDistanceSq(wall.getHologramPos(), refLoc);
            if (dSq <= bestDistSq) {
                bestDistSq = dSq;
                bestAction = new Runnable() {
                    @Override
                    public void run() {
                        wallBuyManager.handleInteract(player, playerSession, wall);
                    }
                };
            }
        }

        // Armor shops (hologram or display stand)
        for (final ArmorShopDef armor : mapData.getArmorShops()) {
            double holoSq = hologramDistanceSq(armor.getHologramPos(), refLoc);
            double standSq = armor.getDisplayStandPos().distanceSquared(refLoc);
            double dSq = Math.min(holoSq, standSq);
            if (dSq <= bestDistSq) {
                bestDistSq = dSq;
                bestAction = new Runnable() {
                    @Override
                    public void run() {
                        armorShopManager.handleInteract(player, playerSession, armor);
                    }
                };
            }
        }

        // Perk machines (hologram or button)
        for (final PerkMachineDef perk : mapData.getPerkMachines()) {
            double dSq = hologramDistanceSq(perk.getHologramPos(), refLoc);
            if (perk.getButtonPos() != null) {
                dSq = Math.min(dSq, perk.getButtonPos().distanceSquared(refLoc));
            }
            if (dSq <= bestDistSq) {
                bestDistSq = dSq;
                bestAction = new Runnable() {
                    @Override
                    public void run() {
                        perkMachineManager.handleInteract(player, playerSession, perk);
                    }
                };
            }
        }

        // Ultimate Machine
        final UltimateMachineDef ultimate = mapData.getUltimateMachine();
        if (ultimate != null) {
            double dSq = hologramDistanceSq(ultimate.getHologramPos(), refLoc);
            if (ultimate.getButtonPos() != null) {
                dSq = Math.min(dSq, ultimate.getButtonPos().distanceSquared(refLoc));
            }
            if (dSq <= bestDistSq) {
                bestDistSq = dSq;
                bestAction = new Runnable() {
                    @Override
                    public void run() {
                        ultimateMachineManager.handleInteract(player, playerSession, ultimate);
                    }
                };
            }
        }

        // Team Machine
        TeamMachineDef teamMachine = mapData.getTeamMachine();
        if (teamMachine != null) {
            double dSq = hologramDistanceSq(teamMachine.getHologramPos(), refLoc);
            if (teamMachine.getButtonPos() != null) {
                dSq = Math.min(dSq, teamMachine.getButtonPos().distanceSquared(refLoc));
            }
            if (dSq <= bestDistSq) {
                bestDistSq = dSq;
                bestAction = new Runnable() {
                    @Override
                    public void run() {
                        teamMachineManager.handleInteract(player);
                    }
                };
            }
        }

        if (bestAction != null) {
            bestAction.run();
            return true;
        }
        return false;
    }

    @Override
    public void openTeamMachineGui(Player player) {
        teamMachineManager.openGui(player);
    }

    @Override
    public void updateShopHologramsForPlayer(Player player) {
        if (player == null) {
            return;
        }
        GameSession gameSession = context.getSession();
        DeadEndMapData mapData = context.getMapData();
        if (gameSession == null || mapData == null) {
            return;
        }
        PlayerSession session = gameSession.getPlayerSession(player.getUniqueId());
        if (session == null) {
            return;
        }
        for (WallBuyDef wall : mapData.getWallBuys()) {
            wallBuyManager.updateHologramForPlayer(player, session, wall);
        }
        armorShopManager.updateAllArmorHologramsForSession(session);
        perkMachineManager.updateHologramsForPlayer(session);
    }

    @Override
    public void applyArmorToPlayer(Player player) {
        if (player == null) {
            return;
        }
        GameSession gameSession = context.getSession();
        if (gameSession == null) {
            return;
        }
        PlayerSession session = gameSession.getPlayerSession(player.getUniqueId());
        if (session != null) {
            armorShopManager.applyArmorToPlayer(player, session);
        }
    }

    @Override
    public AreaId getActiveLuckyChestArea() {
        return luckyChestManager.getActiveArea();
    }

    private static double hologramDistanceSq(com.zombies.model.Vec3 holoPos, Location ref) {
        double raw = holoPos.distanceSquared(ref);
        com.zombies.model.Vec3 visual = new com.zombies.model.Vec3(
                holoPos.getX(),
                holoPos.getY() + com.zombies.ui.HologramManager.STATIC_HOLOGRAM_Y_OFFSET,
                holoPos.getZ());
        return Math.min(raw, visual.distanceSquared(ref));
    }

    private static double minDistanceSq(Location ref, double initialSq, java.util.List<BlockPos> blocks) {
        double min = initialSq;
        if (blocks != null) {
            for (BlockPos pos : blocks) {
                double d = pos.distanceSquared(ref);
                if (d < min) {
                    min = d;
                }
            }
        }
        return min;
    }
}
