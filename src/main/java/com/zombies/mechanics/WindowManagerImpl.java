package com.zombies.mechanics;

import com.zombies.api.EconomyService;
import com.zombies.api.EnemyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.UiService;
import com.zombies.model.BlockPos;
import com.zombies.model.BlockStateData;
import com.zombies.model.GoldReason;
import com.zombies.model.PlayerLifeState;
import com.zombies.model.PlayerSession;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.WindowDef;
import com.zombies.nms.NmsBridge;
import com.zombies.ui.UiMessages;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Manages all 30 Dead End windows (174 Oak Slabs 126:0), invisible baby Villager anchors,
 * anti-escape client-side top-row Barrier packets, zombie slab breaking, and player sneak repair.
 */
public class WindowManagerImpl {

    public static final double REPAIR_RANGE = 2.5;
    public static final double ENEMY_BLOCK_RADIUS = 3.0;
    public static final int REPAIR_TICKS_PER_SLAB = 20;
    public static final int REPAIR_GOLD_BASE = 10;
    private static final int BARRIER_REFRESH_INTERVAL = 10;
    private static final int ENEMY_WARN_COOLDOWN_TICKS = 20;

    private static final class WindowState {
        final WindowDef def;
        final List<BlockStateData> breakOrder;
        final List<BlockStateData> bottomSlabs;
        final List<BlockStateData> topSlabs;
        final Set<BlockPos> brokenPositions = new HashSet<BlockPos>();
        Villager anchorVillager;

        WindowState(WindowDef def) {
            this.def = def;
            this.bottomSlabs = new ArrayList<BlockStateData>();
            this.topSlabs = new ArrayList<BlockStateData>();
            for (BlockStateData b : def.getBlocks()) {
                if (b.isTopRow()) {
                    topSlabs.add(b);
                } else {
                    bottomSlabs.add(b);
                }
            }
            // Interleave column-by-column: bottom slab, then matching top slab above it.
            // Break 1 opens a bottom slab (Wolf can pass); Break 2 opens matching top slab (Zombie can pass + topRow Barrier active).
            this.breakOrder = new ArrayList<BlockStateData>(def.getBlocks().size());
            Set<BlockPos> added = new HashSet<BlockPos>();
            for (BlockStateData bottom : bottomSlabs) {
                breakOrder.add(bottom);
                added.add(bottom.getPos());
                for (BlockStateData top : topSlabs) {
                    if (!added.contains(top.getPos())
                            && top.getPos().getX() == bottom.getPos().getX()
                            && top.getPos().getZ() == bottom.getPos().getZ()) {
                        breakOrder.add(top);
                        added.add(top.getPos());
                        break;
                    }
                }
            }
            for (BlockStateData top : topSlabs) {
                if (!added.contains(top.getPos())) {
                    breakOrder.add(top);
                    added.add(top.getPos());
                }
            }
        }

        int getIntactCount() {
            return breakOrder.size() - brokenPositions.size();
        }

        boolean isDamaged() {
            return !brokenPositions.isEmpty();
        }

        boolean hasOpenColumn() {
            for (BlockStateData bottom : bottomSlabs) {
                if (!brokenPositions.contains(bottom.getPos())) {
                    continue;
                }
                for (BlockStateData top : topSlabs) {
                    if (top.getPos().getX() == bottom.getPos().getX()
                            && top.getPos().getZ() == bottom.getPos().getZ()
                            && brokenPositions.contains(top.getPos())) {
                        return true;
                    }
                }
            }
            return brokenPositions.size() >= breakOrder.size() && !breakOrder.isEmpty();
        }

        boolean hasOpenBottomSlab() {
            for (BlockStateData bottom : bottomSlabs) {
                if (brokenPositions.contains(bottom.getPos())) {
                    return true;
                }
            }
            return !brokenPositions.isEmpty();
        }
    }

    private static final class RepairSession {
        final String windowId;
        int ticks;

        RepairSession(String windowId) {
            this.windowId = windowId;
        }
    }

    private final GameContext context;
    private final Map<String, WindowState> windows = new LinkedHashMap<String, WindowState>();
    private final Set<UUID> anchorVillagerIds = new HashSet<UUID>();
    private final Map<UUID, RepairSession> activeRepairs = new HashMap<UUID, RepairSession>();
    private final Map<UUID, Long> lastEnemyWarnTick = new HashMap<UUID, Long>();
    private long tickCounter;

    public WindowManagerImpl(GameContext context) {
        this.context = context;
        loadWindowStates();
    }

    private void loadWindowStates() {
        windows.clear();
        DeadEndMapData mapData = context.getMapData();
        if (mapData == null) {
            return;
        }
        for (WindowDef def : mapData.getWindows()) {
            windows.put(def.getId(), new WindowState(def));
        }
    }

    public void initWindows() {
        if (windows.isEmpty()) {
            loadWindowStates();
        }
        resetWindows();
    }

    @SuppressWarnings("deprecation")
    public void resetWindows() {
        tickCounter = 0;
        activeRepairs.clear();
        lastEnemyWarnTick.clear();
        despawnWindowAnchors();

        World world = context.getArenaWorld();
        List<Player> players = getOnlinePlayers();

        for (WindowState state : windows.values()) {
            state.brokenPositions.clear();
            if (world != null) {
                for (BlockStateData slab : state.def.getBlocks()) {
                    BlockPos pos = slab.getPos();
                    Block block = world.getBlockAt(pos.getX(), pos.getY(), pos.getZ());
                    if (block != null) {
                        block.setTypeIdAndData(slab.getBlockId(), slab.getData(), false);
                    }
                    if (slab.isTopRow()) {
                        Location loc = pos.toLocation(world);
                        for (Player p : players) {
                            p.sendBlockChange(loc, Material.WOOD_STEP, slab.getData());
                        }
                    }
                }
            }
        }
    }

    public void spawnWindowAnchors() {
        despawnWindowAnchors();
        World world = context.getArenaWorld();
        if (world == null) {
            return;
        }
        NmsBridge nms = context.getNms();
        for (WindowState state : windows.values()) {
            Location anchorLoc = state.def.getInsideTarget().toLocation(world);
            Entity entity = world.spawnEntity(anchorLoc, EntityType.VILLAGER);
            if (entity instanceof Villager) {
                Villager villager = (Villager) entity;
                villager.setBaby();
                villager.setAgeLock(true);
                villager.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, Integer.MAX_VALUE, 0, false, false), true);
                if (nms != null) {
                    nms.setEntityNoAiAndSilent(villager, true, true);
                }
                state.anchorVillager = villager;
                if (villager.getUniqueId() != null) {
                    anchorVillagerIds.add(villager.getUniqueId());
                }
            }
        }
    }

    public void despawnWindowAnchors() {
        for (WindowState state : windows.values()) {
            if (state.anchorVillager != null) {
                state.anchorVillager.remove();
                state.anchorVillager = null;
            }
        }
        anchorVillagerIds.clear();
    }

    public boolean isAnchorVillager(Entity entity) {
        return entity != null && entity.getUniqueId() != null && anchorVillagerIds.contains(entity.getUniqueId());
    }

    public List<WindowDef> getActiveWindows() {
        GameSession session = context.getSession();
        List<WindowDef> active = new ArrayList<WindowDef>();
        for (WindowState state : windows.values()) {
            if (session == null || session.isAreaUnlocked(state.def.getArea())) {
                active.add(state.def);
            }
        }
        return active;
    }

    @SuppressWarnings("deprecation")
    public boolean damageWindowSlab(String windowId) {
        WindowState state = windows.get(windowId);
        if (state == null) {
            return false;
        }

        BlockStateData target = null;
        for (BlockStateData candidate : state.breakOrder) {
            if (!state.brokenPositions.contains(candidate.getPos())) {
                target = candidate;
                break;
            }
        }
        if (target == null) {
            return false;
        }

        state.brokenPositions.add(target.getPos());
        World world = context.getArenaWorld();
        if (world != null) {
            BlockPos pos = target.getPos();
            Block block = world.getBlockAt(pos.getX(), pos.getY(), pos.getZ());
            if (block != null) {
                block.setTypeIdAndData(0, (byte) 0, false);
            }
            Location loc = pos.toCenterLocation(world);
            world.playEffect(loc, Effect.STEP_SOUND, 126);
            UiService ui = context.getUi();
            if (ui != null) {
                ui.playSound(loc, "mob.zombie.woodbreak", 0.5f, 1.0f);
            }
            if (target.isTopRow()) {
                Location blockLoc = pos.toLocation(world);
                for (Player player : getOnlinePlayers()) {
                    player.sendBlockChange(blockLoc, Material.BARRIER, (byte) 0);
                }
            }
        }
        return true;
    }

    public boolean isWindowPassable(String windowId, boolean isWolf) {
        WindowState state = windows.get(windowId);
        if (state == null) {
            return false;
        }
        if (isWolf) {
            return state.hasOpenBottomSlab();
        }
        return state.hasOpenColumn();
    }

    public int getIntactSlabCount(String windowId) {
        WindowState state = windows.get(windowId);
        return state != null ? state.getIntactCount() : 0;
    }

    public Set<BlockPos> getBrokenTopRowPositions(String windowId) {
        WindowState state = windows.get(windowId);
        if (state == null) {
            return Collections.emptySet();
        }
        Set<BlockPos> result = new HashSet<BlockPos>();
        for (BlockStateData slab : state.topSlabs) {
            if (state.brokenPositions.contains(slab.getPos())) {
                result.add(slab.getPos());
            }
        }
        return result;
    }

    public void tickWindows() {
        tickCounter++;
        if (tickCounter % BARRIER_REFRESH_INTERVAL == 0) {
            broadcastFakeBarriers();
        }
        tickPlayerRepairs();
    }

    public void onPlayerQuit(UUID playerId) {
        activeRepairs.remove(playerId);
        lastEnemyWarnTick.remove(playerId);
    }

    public boolean isPlayerRepairing(UUID playerId) {
        return activeRepairs.containsKey(playerId);
    }

    @SuppressWarnings("deprecation")
    private void broadcastFakeBarriers() {
        World world = context.getArenaWorld();
        if (world == null) {
            return;
        }
        List<Player> players = getOnlinePlayers();
        if (players.isEmpty()) {
            return;
        }
        for (WindowState state : windows.values()) {
            if (state.brokenPositions.isEmpty()) {
                continue;
            }
            for (BlockStateData slab : state.topSlabs) {
                if (state.brokenPositions.contains(slab.getPos())) {
                    Location loc = slab.getPos().toLocation(world);
                    for (Player player : players) {
                        player.sendBlockChange(loc, Material.BARRIER, (byte) 0);
                    }
                }
            }
        }
    }

    @SuppressWarnings("deprecation")
    private void tickPlayerRepairs() {
        GameSession session = context.getSession();
        if (session == null) {
            return;
        }
        UiService ui = context.getUi();
        EnemyService enemies = context.getEnemies();
        EconomyService economy = context.getEconomy();
        World world = context.getArenaWorld();

        for (Player player : session.getAlivePlayers()) {
            if (player == null || player.getLocation() == null) {
                continue;
            }
            UUID playerId = player.getUniqueId();
            PlayerSession ps = session.getPlayerSession(playerId);
            if (ps != null && ps.getLifeState() != PlayerLifeState.ALIVE) {
                activeRepairs.remove(playerId);
                continue;
            }

            WindowState nearest = findNearestDamagedWindow(player.getLocation());
            RepairSession currentRepair = activeRepairs.get(playerId);

            if (nearest == null) {
                if (currentRepair != null) {
                    WindowState prev = windows.get(currentRepair.windowId);
                    activeRepairs.remove(playerId);
                    if (prev != null && prev.isDamaged() && ui != null) {
                        ui.sendChat(player, UiMessages.CHAT_REPAIR_STOPPED);
                    }
                }
                continue;
            }

            if (!player.isSneaking()) {
                if (currentRepair != null) {
                    activeRepairs.remove(playerId);
                    if (ui != null) {
                        ui.sendChat(player, UiMessages.CHAT_REPAIR_STOPPED);
                    }
                } else if (tickCounter % 10 == 0 && ui != null) {
                    ui.sendActionBar(player, UiMessages.ACTIONBAR_HOLD_SNEAK_REPAIR);
                }
                continue;
            }

            // Player is sneaking within 2.5 blocks of a damaged window
            Location windowCenter = nearest.def.getCenter().toLocation(world);
            if (enemies != null && enemies.hasEnemyNear(windowCenter, ENEMY_BLOCK_RADIUS)) {
                if (currentRepair != null) {
                    activeRepairs.remove(playerId);
                    if (ui != null) {
                        ui.sendChat(player, UiMessages.CHAT_REPAIR_INTERRUPTED_ENEMY);
                    }
                    lastEnemyWarnTick.put(playerId, tickCounter);
                } else {
                    Long lastWarn = lastEnemyWarnTick.get(playerId);
                    if (lastWarn == null || (tickCounter - lastWarn.longValue()) >= ENEMY_WARN_COOLDOWN_TICKS) {
                        lastEnemyWarnTick.put(playerId, tickCounter);
                        if (ui != null) {
                            ui.sendChat(player, UiMessages.CHAT_REPAIR_BLOCKED_ENEMY);
                        }
                    }
                }
                continue;
            }

            if (currentRepair == null || !currentRepair.windowId.equals(nearest.def.getId())) {
                currentRepair = new RepairSession(nearest.def.getId());
                activeRepairs.put(playerId, currentRepair);
                if (ui != null) {
                    ui.sendChat(player, UiMessages.CHAT_REPAIR_START);
                }
            }

            currentRepair.ticks++;
            if (currentRepair.ticks >= REPAIR_TICKS_PER_SLAB) {
                currentRepair.ticks = 0;
                BlockStateData repaired = repairOneSlab(nearest);
                if (repaired != null) {
                    if (ui != null) {
                        ui.playSound(windowCenter, "mob.zombie.wood", 1.0f, 1.492f);
                    }
                    if (economy != null) {
                        economy.addGold(playerId, REPAIR_GOLD_BASE, GoldReason.WINDOW_REPAIR, true);
                    }
                    if (ui != null) {
                        ui.updateAllScoreboards();
                    }
                    if (!nearest.isDamaged()) {
                        activeRepairs.remove(playerId);
                        if (ui != null) {
                            ui.sendChat(player, UiMessages.CHAT_REPAIR_COMPLETE);
                        }
                    }
                }
            }
        }
    }

    @SuppressWarnings("deprecation")
    private BlockStateData repairOneSlab(WindowState state) {
        // Restore most recently broken slab (LIFO) so top-row barriers clear cleanly first
        BlockStateData toRestore = null;
        for (int i = state.breakOrder.size() - 1; i >= 0; i--) {
            BlockStateData candidate = state.breakOrder.get(i);
            if (state.brokenPositions.contains(candidate.getPos())) {
                toRestore = candidate;
                break;
            }
        }
        if (toRestore == null) {
            return null;
        }

        state.brokenPositions.remove(toRestore.getPos());
        World world = context.getArenaWorld();
        if (world != null) {
            BlockPos pos = toRestore.getPos();
            Block block = world.getBlockAt(pos.getX(), pos.getY(), pos.getZ());
            if (block != null) {
                block.setTypeIdAndData(toRestore.getBlockId(), toRestore.getData(), false);
            }
            if (toRestore.isTopRow()) {
                Location loc = pos.toLocation(world);
                for (Player player : getOnlinePlayers()) {
                    player.sendBlockChange(loc, Material.WOOD_STEP, toRestore.getData());
                }
            }
        }
        return toRestore;
    }

    private WindowState findNearestDamagedWindow(Location playerLoc) {
        double maxDistSq = REPAIR_RANGE * REPAIR_RANGE;
        WindowState best = null;
        double bestDistSq = maxDistSq;
        for (WindowState state : windows.values()) {
            if (!state.isDamaged()) {
                continue;
            }
            double distCenterSq = state.def.getCenter().distanceSquared(playerLoc);
            double distInsideSq = state.def.getInsideTarget().distanceSquared(playerLoc);
            double distSq = Math.min(distCenterSq, distInsideSq);
            if (distSq <= bestDistSq) {
                bestDistSq = distSq;
                best = state;
            }
        }
        return best;
    }

    private List<Player> getOnlinePlayers() {
        GameSession session = context.getSession();
        if (session == null || session.getOnlinePlayers() == null) {
            return Collections.emptyList();
        }
        return session.getOnlinePlayers();
    }
}
