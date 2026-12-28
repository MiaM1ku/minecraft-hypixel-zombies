package com.zombies.shop;

import com.zombies.api.EconomyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.UiService;
import com.zombies.api.WeaponService;
import com.zombies.model.AreaId;
import com.zombies.model.BlockPos;
import com.zombies.model.PlayerSession;
import com.zombies.model.WeaponId;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.LuckyChestConfig;
import com.zombies.model.map.LuckyChestSiteDef;
import com.zombies.nms.NmsBridge;
import com.zombies.weapon.WeaponRegistry;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Handles the Dead End Lucky Chest across all 6 preset sites:
 * - Only 1 active chest at a time marked by overhead Beacon (138:0) + Purple Stained Glass (95:10).
 * - Single-roller lock (1,000g), chest lid packet (0x24), 3.0s weapon cycling with note.pling,
 *   10.0s claim window, and automatic relocation after 5 uses.
 */
public class LuckyChestManager {

    public static final int ROLL_DURATION_TICKS = 60; // 3.0s
    public static final int CYCLE_INTERVAL_TICKS = 4;
    public static final int PARTICLE_INTERVAL_TICKS = 10;

    public enum ChestState {
        IDLE,
        ROLLING,
        CLAIMABLE
    }

    private final GameContext context;
    private final Random random;

    private LuckyChestSiteDef activeSite;
    private ChestState state = ChestState.IDLE;
    private UUID rollerId;
    private String rollerName;
    private WeaponId rolledWeapon;
    private int rollingTicksRemaining;
    private int claimTicksRemaining;
    private int cycleIndex;
    private int usesAtCurrentSite;
    private int ambientTickCounter;

    public LuckyChestManager(GameContext context) {
        this(context, new Random());
    }

    public LuckyChestManager(GameContext context, Random random) {
        this.context = context;
        this.random = random != null ? random : new Random();
    }

    public void initChests() {
        resetChests();
        LuckyChestConfig config = getConfig();
        if (config == null || config.getLocations().isEmpty()) {
            return;
        }

        World world = context.getArenaWorld();
        for (LuckyChestSiteDef site : config.getLocations()) {
            placeChestAndGlass(world, site);
            setBeaconActive(world, site, false);
        }

        List<LuckyChestSiteDef> sites = config.getLocations();
        activeSite = sites.get(random.nextInt(sites.size()));
        activateSite(activeSite);
    }

    public void resetChests() {
        LuckyChestConfig config = getConfig();
        World world = context.getArenaWorld();
        UiService ui = context.getUi();
        if (config != null) {
            for (LuckyChestSiteDef site : config.getLocations()) {
                setBeaconActive(world, site, false);
                if (ui != null) {
                    ui.removeHologram(hologramId(site));
                }
            }
        }
        if (activeSite != null) {
            sendLidPacketToAll(activeSite, false);
        }
        activeSite = null;
        state = ChestState.IDLE;
        rollerId = null;
        rollerName = null;
        rolledWeapon = null;
        rollingTicksRemaining = 0;
        claimTicksRemaining = 0;
        cycleIndex = 0;
        usesAtCurrentSite = 0;
        ambientTickCounter = 0;
    }

    public AreaId getActiveArea() {
        return activeSite != null ? activeSite.getArea() : null;
    }

    public LuckyChestSiteDef getActiveSite() {
        return activeSite;
    }

    public ChestState getState() {
        return state;
    }

    public UUID getRollerId() {
        return rollerId;
    }

    public WeaponId getRolledWeapon() {
        return rolledWeapon;
    }

    public int getUsesAtCurrentSite() {
        return usesAtCurrentSite;
    }

    public boolean handleInteract(Player player, PlayerSession playerSession, LuckyChestSiteDef clickedSite) {
        LuckyChestConfig config = getConfig();
        UiService ui = context.getUi();
        if (config == null || clickedSite == null) {
            return false;
        }

        // Inactive site feedback
        if (activeSite == null || !activeSite.getId().equals(clickedSite.getId())) {
            String activeAreaName = activeSite != null ? activeSite.getArea().getDisplayName() : "unknown area";
            if (ui != null) {
                ui.sendChat(player, "\u00a7cThis Lucky Chest is not active right now! Find the active Lucky Chest in the "
                        + activeAreaName + "!");
            }
            return true;
        }

        // Rolling state: single-roller lock
        if (state == ChestState.ROLLING) {
            if (ui != null) {
                ui.sendChat(player, "\u00a7cSomeone is already rolling the Lucky Chest!");
            }
            return true;
        }

        // Claimable state: only roller can claim
        if (state == ChestState.CLAIMABLE) {
            if (rollerId == null || !rollerId.equals(player.getUniqueId())) {
                if (ui != null) {
                    ui.sendChat(player, "\u00a7cOnly " + rollerName + " can claim this weapon!");
                }
                return true;
            }
            claimRolledWeapon(player);
            return true;
        }

        // Idle state: start roll
        EconomyService economy = context.getEconomy();
        if (economy == null) {
            return false;
        }
        int cost = config.getCost();
        if (!economy.canAfford(player.getUniqueId(), cost)) {
            if (ui != null) {
                ui.sendChat(player, "\u00a7cYou don't have enough Gold!");
            }
            return true;
        }

        if (economy.spendGold(player.getUniqueId(), cost)) {
            startRoll(player, playerSession, config);
        }
        return true;
    }

    public void tick() {
        if (activeSite == null) {
            return;
        }
        LuckyChestConfig config = getConfig();
        UiService ui = context.getUi();
        World world = context.getArenaWorld();

        // Ambient NOTE particles on active chest
        ambientTickCounter++;
        if (ambientTickCounter >= PARTICLE_INTERVAL_TICKS) {
            ambientTickCounter = 0;
            if (ui != null) {
                Location particleLoc = activeSite.getHologramPos().toLocation(world).add(0.0, 1.2, 0.0);
                ui.spawnParticle(particleLoc, "NOTE", 0.4F, 0.3F, 0.4F, 1.0F, 2);
            }
        }

        if (state == ChestState.ROLLING) {
            rollingTicksRemaining--;
            List<WeaponId> pool = WeaponRegistry.getLuckyChestPool();

            if (rollingTicksRemaining > 0 && rollingTicksRemaining % CYCLE_INTERVAL_TICKS == 0) {
                cycleIndex = (cycleIndex + 1) % pool.size();
                WeaponId displayWeapon = pool.get(cycleIndex);
                updateRollingHologram(config, displayWeapon);
                if (ui != null) {
                    float progress = 1.0F - (rollingTicksRemaining / (float) ROLL_DURATION_TICKS);
                    float pitch = 0.635F + 0.365F * progress;
                    ui.playSound(activeSite.getHologramPos().toLocation(world), "note.pling", 2.0F, pitch);
                }
            }

            if (rollingTicksRemaining <= 0) {
                enterClaimableState(config);
            }
        } else if (state == ChestState.CLAIMABLE) {
            claimTicksRemaining--;
            if (claimTicksRemaining <= 0) {
                expireUnclaimedWeapon(config);
            }
        }
    }

    private void startRoll(Player player, PlayerSession playerSession, LuckyChestConfig config) {
        state = ChestState.ROLLING;
        rollerId = player.getUniqueId();
        rollerName = player.getName();
        rolledWeapon = pickRandomWeapon(playerSession);
        rollingTicksRemaining = ROLL_DURATION_TICKS;
        cycleIndex = 0;
        usesAtCurrentSite++;

        sendLidPacketToAll(activeSite, true);

        UiService ui = context.getUi();
        World world = context.getArenaWorld();
        if (ui != null) {
            Location loc = activeSite.getHologramPos().toLocation(world);
            ui.playSound(loc, "random.chestopen", 1.0F, 1.0F);
            ui.updateAllScoreboards();
        }

        List<WeaponId> pool = WeaponRegistry.getLuckyChestPool();
        updateRollingHologram(config, pool.get(0));
    }

    private void enterClaimableState(LuckyChestConfig config) {
        state = ChestState.CLAIMABLE;
        claimTicksRemaining = Math.max(1, config.getClaimTimeoutSeconds()) * 20;

        UiService ui = context.getUi();
        World world = context.getArenaWorld();
        if (ui != null) {
            ui.updateHologram(hologramId(activeSite), Arrays.asList(
                    "\u00a75Lucky Chest",
                    config.getClaimLineRaw(),
                    "\u00a76" + rolledWeapon.getDisplayName()
            ));
            ui.playSound(activeSite.getHologramPos().toLocation(world), "random.levelup", 1.0F, 1.0F);

            Player roller = findOnlinePlayer(rollerId);
            if (roller != null) {
                ui.sendChat(roller, "\u00a77You found \u00a76" + rolledWeapon.getDisplayName()
                        + " \u00a77in the \u00a75Lucky Chest\u00a77! You have \u00a7c"
                        + config.getClaimTimeoutSeconds() + "s \u00a77to claim it before it disappears!");
            }
        }
    }

    private void claimRolledWeapon(Player player) {
        WeaponId won = rolledWeapon;
        WeaponService weapons = context.getWeapons();
        UiService ui = context.getUi();
        World world = context.getArenaWorld();

        if (weapons != null && won != null) {
            weapons.grantWeapon(player, won, -1);
        }
        if (ui != null && won != null) {
            ui.sendChat(player, "\u00a77You claimed \u00a76" + won.getDisplayName()
                    + " \u00a77in the \u00a75Lucky Chest\u00a77!");
            ui.playSoundForPlayer(player, "random.levelup", 1.0F, 1.492F);
            ui.playSound(activeSite.getHologramPos().toLocation(world), "random.chestclosed", 1.0F, 1.0F);
        }

        finishRollCycle();
    }

    private void expireUnclaimedWeapon(LuckyChestConfig config) {
        UiService ui = context.getUi();
        World world = context.getArenaWorld();
        if (ui != null) {
            ui.playSound(activeSite.getHologramPos().toLocation(world), "random.chestclosed", 1.0F, 1.0F);
        }
        finishRollCycle();
    }

    private void finishRollCycle() {
        LuckyChestSiteDef finishedSite = activeSite;
        sendLidPacketToAll(finishedSite, false);
        state = ChestState.IDLE;
        rollerId = null;
        rollerName = null;
        rolledWeapon = null;
        rollingTicksRemaining = 0;
        claimTicksRemaining = 0;

        LuckyChestConfig config = getConfig();
        if (config != null && usesAtCurrentSite >= config.getUsesBeforeRelocate()) {
            relocateChest(config);
        } else if (config != null && finishedSite != null) {
            UiService ui = context.getUi();
            if (ui != null) {
                ui.updateHologram(hologramId(finishedSite), config.getHologramLinesRaw());
            }
        }
    }

    private void relocateChest(LuckyChestConfig config) {
        List<LuckyChestSiteDef> locations = config.getLocations();
        if (locations.isEmpty()) {
            return;
        }
        World world = context.getArenaWorld();
        UiService ui = context.getUi();
        LuckyChestSiteDef oldSite = activeSite;

        if (oldSite != null) {
            setBeaconActive(world, oldSite, false);
            if (ui != null) {
                ui.removeHologram(hologramId(oldSite));
            }
        }

        List<LuckyChestSiteDef> candidates = new ArrayList<LuckyChestSiteDef>();
        for (LuckyChestSiteDef site : locations) {
            if (oldSite == null || !site.getId().equals(oldSite.getId())) {
                candidates.add(site);
            }
        }
        LuckyChestSiteDef nextSite = candidates.isEmpty()
                ? locations.get(0)
                : candidates.get(random.nextInt(candidates.size()));

        usesAtCurrentSite = 0;
        activeSite = nextSite;
        activateSite(nextSite);

        if (ui != null) {
            ui.broadcastChat("\u00a75The Lucky Chest has moved to the \u00a7e"
                    + nextSite.getArea().getDisplayName() + "\u00a75!");
        }
    }

    private void activateSite(LuckyChestSiteDef site) {
        World world = context.getArenaWorld();
        UiService ui = context.getUi();
        LuckyChestConfig config = getConfig();
        if (site == null || config == null) {
            return;
        }
        setBeaconActive(world, site, true);
        if (ui != null) {
            ui.createHologram(
                    hologramId(site),
                    site.getHologramPos().toLocation(world).add(0.0, com.zombies.ui.HologramManager.STATIC_HOLOGRAM_Y_OFFSET, 0.0),
                    config.getHologramLinesRaw());
        }
    }

    private void updateRollingHologram(LuckyChestConfig config, WeaponId displayWeapon) {
        UiService ui = context.getUi();
        if (ui == null || activeSite == null) {
            return;
        }
        String rollingLine = config.getRollingLineTemplate().replace("<Player>", rollerName != null ? rollerName : "");
        ui.updateHologram(hologramId(activeSite), Arrays.asList(
                "\u00a75Lucky Chest",
                rollingLine,
                "\u00a76" + displayWeapon.getDisplayName()
        ));
    }

    private WeaponId pickRandomWeapon(PlayerSession session) {
        List<WeaponId> pool = WeaponRegistry.getLuckyChestPool();
        List<WeaponId> unowned = new ArrayList<WeaponId>();
        if (session != null) {
            for (WeaponId id : pool) {
                boolean owned = id.isMelee()
                        ? (session.getMeleeSlot() != null && session.getMeleeSlot().getWeaponId() == id)
                        : (session.findGunSlotIndex(id) >= 0);
                if (!owned) {
                    unowned.add(id);
                }
            }
        }
        List<WeaponId> candidates = unowned.isEmpty() ? pool : unowned;
        return candidates.get(random.nextInt(candidates.size()));
    }

    @SuppressWarnings("deprecation")
    private void placeChestAndGlass(World world, LuckyChestSiteDef site) {
        if (world == null) {
            return;
        }
        for (BlockPos pos : site.getChestBlocks()) {
            Block block = world.getBlockAt(pos.getX(), pos.getY(), pos.getZ());
            if (block != null) {
                block.setTypeIdAndData(Material.CHEST.getId(), site.getChestData(), false);
            }
        }
        BlockPos glassPos = site.getStainedGlassPos();
        Block glassBlock = world.getBlockAt(glassPos.getX(), glassPos.getY(), glassPos.getZ());
        if (glassBlock != null) {
            glassBlock.setTypeIdAndData(Material.STAINED_GLASS.getId(), site.getStainedGlassData(), false);
        }
    }

    @SuppressWarnings("deprecation")
    private void setBeaconActive(World world, LuckyChestSiteDef site, boolean active) {
        if (world == null || site == null || site.getBeaconPos() == null) {
            return;
        }
        BlockPos pos = site.getBeaconPos();
        Block block = world.getBlockAt(pos.getX(), pos.getY(), pos.getZ());
        if (block != null) {
            if (active) {
                block.setTypeIdAndData(Material.BEACON.getId(), (byte) 0, false);
            } else {
                block.setTypeIdAndData(Material.AIR.getId(), (byte) 0, false);
            }
        }
    }

    private void sendLidPacketToAll(LuckyChestSiteDef site, boolean open) {
        NmsBridge nms = context.getNms();
        GameSession gameSession = context.getSession();
        if (nms == null || gameSession == null || site == null || site.getChestBlocks().isEmpty()) {
            return;
        }
        BlockPos primaryChest = site.getChestBlocks().get(0);
        for (Player viewer : gameSession.getOnlinePlayers()) {
            if (viewer != null) {
                nms.sendChestLidAnimation(viewer, primaryChest, open);
            }
        }
    }

    private Player findOnlinePlayer(UUID uuid) {
        GameSession gameSession = context.getSession();
        if (gameSession == null || uuid == null) {
            return null;
        }
        for (Player p : gameSession.getOnlinePlayers()) {
            if (p != null && uuid.equals(p.getUniqueId())) {
                return p;
            }
        }
        return null;
    }

    private LuckyChestConfig getConfig() {
        DeadEndMapData mapData = context.getMapData();
        return mapData != null ? mapData.getLuckyChestConfig() : null;
    }

    public static String hologramId(LuckyChestSiteDef site) {
        return "shop_lucky_" + site.getId();
    }
}
