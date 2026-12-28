package com.zombies.mechanics;

import com.zombies.api.EconomyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.UiService;
import com.zombies.model.AreaId;
import com.zombies.model.BlockPos;
import com.zombies.model.BlockStateData;
import com.zombies.model.PlayerSession;
import com.zombies.model.Vec3;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.DoorDef;
import com.zombies.model.map.HologramDef;
import com.zombies.ui.UiMessages;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Manages all 8 Dead End doors (99 blocks + 10 holograms), door unlocking, Speed I boost, and arena reset restoration.
 */
public class DoorManagerImpl {

    private static final double INTERACT_RADIUS_SQUARED = 2.5 * 2.5;
    private static final int SPEED_DURATION_TICKS = 100; // 5 seconds

    private final GameContext context;
    private final Set<String> openDoorIds = new HashSet<String>();

    public DoorManagerImpl(GameContext context) {
        this.context = context;
    }

    public void initDoors() {
        resetDoors();
    }

    @SuppressWarnings("deprecation")
    public void resetDoors() {
        openDoorIds.clear();
        DeadEndMapData mapData = context.getMapData();
        World world = context.getArenaWorld();
        UiService ui = context.getUi();
        if (mapData == null) {
            return;
        }

        for (DoorDef door : mapData.getDoors()) {
            if (world != null) {
                for (BlockStateData blockData : door.getBlocks()) {
                    BlockPos pos = blockData.getPos();
                    Block block = world.getBlockAt(pos.getX(), pos.getY(), pos.getZ());
                    if (block != null) {
                        block.setTypeIdAndData(blockData.getBlockId(), blockData.getData(), false);
                    }
                }
            }
            if (ui != null && world != null) {
                List<HologramDef> holograms = door.getHolograms();
                for (int i = 0; i < holograms.size(); i++) {
                    HologramDef holo = holograms.get(i);
                    ui.createHologram(
                            hologramId(door.getId(), i),
                            holo.getPos().toLocation(world).add(0.0, com.zombies.ui.HologramManager.STATIC_HOLOGRAM_Y_OFFSET, 0.0),
                            holo.getLinesRaw());
                }
            }
        }
    }

    public boolean isDoorOpen(String doorId) {
        return doorId != null && openDoorIds.contains(doorId);
    }

    public DoorDef findClosedDoor(Block clickedBlock, Location clickLoc) {
        DeadEndMapData mapData = context.getMapData();
        if (mapData == null) {
            return null;
        }

        for (DoorDef door : mapData.getDoors()) {
            if (openDoorIds.contains(door.getId())) {
                continue;
            }
            if (clickedBlock != null && door.containsBlock(clickedBlock.getX(), clickedBlock.getY(), clickedBlock.getZ())) {
                return door;
            }
            if (clickLoc != null && isNearDoor(door, clickLoc)) {
                return door;
            }
        }
        return null;
    }

    public boolean handleInteract(Player player, Block clickedBlock, Location clickLoc) {
        if (player == null) {
            return false;
        }
        DoorDef door = findClosedDoor(clickedBlock, clickLoc);
        if (door == null) {
            return false;
        }
        return tryOpenDoor(player, door);
    }

    @SuppressWarnings("deprecation")
    public boolean tryOpenDoor(Player player, DoorDef door) {
        if (player == null || door == null || openDoorIds.contains(door.getId())) {
            return false;
        }

        EconomyService economy = context.getEconomy();
        UiService ui = context.getUi();
        GameSession session = context.getSession();

        if (economy != null && !economy.canAfford(player.getUniqueId(), door.getCost())) {
            if (ui != null) {
                ui.sendChat(player, UiMessages.CHAT_NOT_ENOUGH_GOLD);
                ui.playSoundForPlayer(player, "mob.villager.no", 1.0f, 1.0f);
            }
            return true;
        }

        if (economy != null && !economy.spendGold(player.getUniqueId(), door.getCost())) {
            if (ui != null) {
                ui.sendChat(player, UiMessages.CHAT_NOT_ENOUGH_GOLD);
            }
            return true;
        }

        openDoorIds.add(door.getId());

        // Determine announced area BEFORE unlocking so bidirectional doors announce the newly opened destination
        AreaId announcedArea = resolveAnnouncedArea(door, session, player);

        // Set all door blocks to AIR
        World world = context.getArenaWorld();
        if (world != null) {
            for (BlockStateData blockData : door.getBlocks()) {
                BlockPos pos = blockData.getPos();
                Block block = world.getBlockAt(pos.getX(), pos.getY(), pos.getZ());
                if (block != null) {
                    block.setTypeIdAndData(0, (byte) 0, false);
                }
            }
        }

        // Remove all side holograms for this door
        if (ui != null) {
            for (int i = 0; i < door.getHolograms().size(); i++) {
                ui.removeHologram(hologramId(door.getId(), i));
            }
        }

        // Unlock connected areas
        PlayerSession buyerSession = null;
        if (session != null) {
            for (AreaId area : door.getUnlocksAreas()) {
                session.unlockArea(area);
            }
            buyerSession = session.getPlayerSession(player.getUniqueId());
            if (buyerSession != null) {
                buyerSession.incrementDoorsOpened();
            }
        }

        // Grant Speed I for 5 seconds to buyer unless they already have permanent Speed perk
        if (buyerSession == null || !buyerSession.hasPerk(com.zombies.model.PerkId.SPEED)) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, SPEED_DURATION_TICKS, 0, false, false), true);
        }

        // Broadcast audio, title, and chat
        if (ui != null) {
            Location center = doorCenter(door, world, player.getLocation());
            ui.playSound(center, "random.door_open", 0.75f, 3.0f);
            ui.playSound(center, "mob.enderdragon.growl", 0.5f, 0.492f);
            String message = UiMessages.formatDoorOpened(player.getName(), announcedArea);
            ui.broadcastTitle("", message, 20, 60, 20);
            ui.broadcastChat(message);
            ui.updateAllScoreboards();
        }

        return true;
    }

    public boolean isPlayerNearClosedDoor(Player player) {
        if (player == null || player.getLocation() == null) {
            return false;
        }
        return findClosedDoor(null, player.getLocation()) != null;
    }

    private AreaId resolveAnnouncedArea(DoorDef door, GameSession session, Player player) {
        if (session != null) {
            for (AreaId area : door.getUnlocksAreas()) {
                if (!session.isAreaUnlocked(area)) {
                    return area;
                }
            }
            PlayerSession ps = session.getPlayerSession(player.getUniqueId());
            if (ps != null && door.isBidirectional()) {
                if (ps.getCurrentArea() == door.getToArea()) {
                    return door.getFromArea();
                }
            }
        }
        return door.getToArea();
    }

    private boolean isNearDoor(DoorDef door, Location loc) {
        for (HologramDef holo : door.getHolograms()) {
            Vec3 pos = holo.getPos();
            if (pos.distanceSquared(loc) <= INTERACT_RADIUS_SQUARED) {
                return true;
            }
            Vec3 visualPos = new Vec3(pos.getX(), pos.getY() + com.zombies.ui.HologramManager.STATIC_HOLOGRAM_Y_OFFSET, pos.getZ());
            if (visualPos.distanceSquared(loc) <= INTERACT_RADIUS_SQUARED) {
                return true;
            }
        }
        BlockPos min = door.getBoxMin();
        BlockPos max = door.getBoxMax();
        double cx = (min.getX() + max.getX() + 1) * 0.5;
        double cy = (min.getY() + max.getY() + 1) * 0.5;
        double cz = (min.getZ() + max.getZ() + 1) * 0.5;
        Vec3 center = new Vec3(cx, cy, cz);
        return center.distanceSquared(loc) <= INTERACT_RADIUS_SQUARED;
    }

    private Location doorCenter(DoorDef door, World world, Location fallback) {
        if (world == null) {
            return fallback;
        }
        BlockPos min = door.getBoxMin();
        BlockPos max = door.getBoxMax();
        return new Location(
                world,
                (min.getX() + max.getX() + 1) * 0.5,
                (min.getY() + max.getY() + 1) * 0.5,
                (min.getZ() + max.getZ() + 1) * 0.5);
    }

    public static String hologramId(String doorId, int index) {
        return "door_" + doorId + "_" + index;
    }
}
