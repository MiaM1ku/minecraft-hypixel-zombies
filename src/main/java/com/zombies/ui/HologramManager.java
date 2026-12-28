package com.zombies.ui;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Manages invisible marker ArmorStand holograms by string ID with 0.25-block vertical line spacing.
 */
public class HologramManager {

    public static final double LINE_SPACING = 0.25;
    /**
     * Exact MC 1.8 vertical offset between Hypixel's non-marker normal ArmorStand holograms
     * (flags 0x02, height 1.975) and Bukkit marker ArmorStands (height 0.0).
     */
    public static final double STATIC_HOLOGRAM_Y_OFFSET = 1.975;

    private static final class HologramEntry {
        final Location topPos;
        final List<ArmorStand> stands;

        HologramEntry(Location topPos, List<ArmorStand> stands) {
            this.topPos = topPos.clone();
            this.stands = stands;
        }
    }

    private final Map<String, HologramEntry> holograms = new HashMap<String, HologramEntry>();
    private final Set<UUID> hologramEntityIds = new HashSet<UUID>();

    public void createHologram(String id, Location topPos, List<String> lines) {
        if (id == null || topPos == null || topPos.getWorld() == null || lines == null) {
            return;
        }
        removeHologram(id);

        World world = topPos.getWorld();
        List<ArmorStand> stands = new ArrayList<ArmorStand>(lines.size());
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            Location lineLoc = topPos.clone().subtract(0.0, i * LINE_SPACING, 0.0);
            Entity spawned = world.spawnEntity(lineLoc, EntityType.ARMOR_STAND);
            if (spawned instanceof ArmorStand) {
                ArmorStand stand = (ArmorStand) spawned;
                stand.setVisible(false);
                stand.setGravity(false);
                stand.setMarker(true);
                stand.setBasePlate(false);
                stand.setArms(false);
                stand.setSmall(true);
                stand.setCanPickupItems(false);
                stand.setCustomName(line != null ? line : "");
                stand.setCustomNameVisible(true);
                stands.add(stand);
                if (stand.getUniqueId() != null) {
                    hologramEntityIds.add(stand.getUniqueId());
                }
            }
        }
        holograms.put(id, new HologramEntry(topPos, stands));
    }

    public void updateHologram(String id, List<String> lines) {
        if (id == null || lines == null) {
            return;
        }
        HologramEntry entry = holograms.get(id);
        if (entry == null) {
            return;
        }
        if (entry.stands.size() == lines.size()) {
            boolean allValid = true;
            for (int i = 0; i < lines.size(); i++) {
                ArmorStand stand = entry.stands.get(i);
                if (stand == null || stand.isDead()) {
                    allValid = false;
                    break;
                }
                String newLine = lines.get(i) != null ? lines.get(i) : "";
                if (!newLine.equals(stand.getCustomName())) {
                    stand.setCustomName(newLine);
                }
            }
            if (allValid) {
                return;
            }
        }
        createHologram(id, entry.topPos, lines);
    }

    public void removeHologram(String id) {
        if (id == null) {
            return;
        }
        HologramEntry entry = holograms.remove(id);
        if (entry == null) {
            return;
        }
        for (ArmorStand stand : entry.stands) {
            if (stand != null) {
                if (stand.getUniqueId() != null) {
                    hologramEntityIds.remove(stand.getUniqueId());
                }
                stand.remove();
            }
        }
    }

    public void clearAllHolograms() {
        List<String> ids = new ArrayList<String>(holograms.keySet());
        for (String id : ids) {
            removeHologram(id);
        }
        holograms.clear();
        hologramEntityIds.clear();
    }

    public boolean hasHologram(String id) {
        return id != null && holograms.containsKey(id);
    }

    public int getHologramCount() {
        return holograms.size();
    }

    public boolean isHologramEntity(Entity entity) {
        return entity != null && entity.getUniqueId() != null && hologramEntityIds.contains(entity.getUniqueId());
    }
}
