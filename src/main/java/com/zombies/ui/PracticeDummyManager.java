package com.zombies.ui;

import com.zombies.api.GameContext;
import com.zombies.model.Vec3;
import com.zombies.model.map.DeadEndMapData;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Manages the pre-game lobby Practice Dummy ArmorStand at (20.5, 68.0, 26.5) and its two-line hologram.
 */
public class PracticeDummyManager {

    public static final String DUMMY_HOLOGRAM_ID = "practice_dummy_holo";
    private static final List<String> DEFAULT_LINES = Arrays.asList(
            "\u00a7e\u00a7lRIGHT-CLICK \u00a77to shoot!",
            "\u00a7cPractice Dummy"
    );

    private final GameContext context;
    private final HologramManager hologramManager;
    private ArmorStand dummyStand;
    private UUID dummyEntityId;

    public PracticeDummyManager(GameContext context, HologramManager hologramManager) {
        this.context = context;
        this.hologramManager = hologramManager;
    }

    public void spawnPracticeDummy() {
        removePracticeDummy();

        World world = context.getArenaWorld();
        if (world == null) {
            return;
        }

        DeadEndMapData mapData = context.getMapData();
        Vec3 pos = (mapData != null && mapData.getPracticeDummyPos() != null)
                ? mapData.getPracticeDummyPos()
                : new Vec3(20.5, 68.0, 26.5);
        List<String> lines = (mapData != null && mapData.getPracticeDummyLines() != null && !mapData.getPracticeDummyLines().isEmpty())
                ? mapData.getPracticeDummyLines()
                : DEFAULT_LINES;

        Location spawnLoc = pos.toLocation(world, 135.0f, 0.0f);
        Entity spawned = world.spawnEntity(spawnLoc, EntityType.ARMOR_STAND);
        if (spawned instanceof ArmorStand) {
            ArmorStand stand = (ArmorStand) spawned;
            stand.setVisible(true);
            stand.setGravity(false);
            stand.setBasePlate(false);
            stand.setArms(true);
            stand.setCanPickupItems(false);
            stand.setHelmet(new ItemStack(Material.SKULL_ITEM, 1, (short) 2));
            stand.setChestplate(dyedArmor(Material.LEATHER_CHESTPLATE, Color.fromRGB(0x000000)));
            stand.setLeggings(dyedArmor(Material.LEATHER_LEGGINGS, Color.fromRGB(0x000000)));
            stand.setBoots(dyedArmor(Material.LEATHER_BOOTS, Color.fromRGB(0x000000)));
            stand.setItemInHand(new ItemStack(Material.WOOD_AXE));
            this.dummyStand = stand;
            this.dummyEntityId = stand.getUniqueId();
        }

        Location holoTop = spawnLoc.clone().add(0.0, 2.35, 0.0);
        hologramManager.createHologram(DUMMY_HOLOGRAM_ID, holoTop, lines);
    }

    public void removePracticeDummy() {
        if (dummyStand != null) {
            dummyStand.remove();
            dummyStand = null;
        }
        dummyEntityId = null;
        hologramManager.removeHologram(DUMMY_HOLOGRAM_ID);
    }

    public boolean isPracticeDummy(Entity entity) {
        if (entity == null) {
            return false;
        }
        if (dummyStand != null && dummyStand.equals(entity)) {
            return true;
        }
        return dummyEntityId != null && dummyEntityId.equals(entity.getUniqueId());
    }

    private ItemStack dyedArmor(Material material, Color color) {
        ItemStack stack = new ItemStack(material);
        if (org.bukkit.Bukkit.getServer() != null && stack.getItemMeta() instanceof LeatherArmorMeta) {
            LeatherArmorMeta meta = (LeatherArmorMeta) stack.getItemMeta();
            meta.setColor(color);
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
