package com.zombies.shop;

import com.zombies.api.EconomyService;
import com.zombies.api.GameContext;
import com.zombies.api.UiService;
import com.zombies.api.WeaponService;
import com.zombies.model.PlayerSession;
import com.zombies.model.WeaponSlotState;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.WallBuyDef;
import com.zombies.weapon.WeaponRegistry;
import com.zombies.weapon.WeaponStats;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Handles the 4 Dead End weapon Wall-Buy shops (Shotgun, Rifle, Sniper, Rocket Launcher),
 * including their holograms and floating weapon display items.
 */
public class WallBuyManager {

    private final GameContext context;
    private final List<Entity> displayEntities = new ArrayList<Entity>();

    public WallBuyManager(GameContext context) {
        this.context = context;
    }

    public void initHolograms() {
        removeHolograms();
        DeadEndMapData mapData = context.getMapData();
        UiService ui = context.getUi();
        World world = context.getArenaWorld();
        if (mapData == null || ui == null) {
            return;
        }
        for (WallBuyDef def : mapData.getWallBuys()) {
            ui.createHologram(
                    hologramId(def),
                    def.getHologramPos().toLocation(world).add(0.0, com.zombies.ui.HologramManager.STATIC_HOLOGRAM_Y_OFFSET, 0.0),
                    def.getLinesRaw());
            spawnDisplayWeapon(world, def);
        }
    }

    public void removeHolograms() {
        for (Entity entity : displayEntities) {
            if (entity != null && !entity.isDead()) {
                entity.remove();
            }
        }
        displayEntities.clear();
        DeadEndMapData mapData = context.getMapData();
        UiService ui = context.getUi();
        if (mapData == null || ui == null) {
            return;
        }
        for (WallBuyDef def : mapData.getWallBuys()) {
            ui.removeHologram(hologramId(def));
        }
    }

    @SuppressWarnings("deprecation")
    private void spawnDisplayWeapon(World world, WallBuyDef def) {
        if (world == null || def == null || def.getItemId() <= 0) {
            return;
        }
        Material mat = Material.getMaterial(def.getItemId());
        if (mat == null || mat == Material.AIR) {
            return;
        }
        // Matches Hypixel replay: invisible non-marker ArmorStand at holo.y + 1.0 with Item passenger (~holo.y + 2.97)
        Location standLoc = def.getHologramPos().toLocation(world).add(0.0, 1.0, 0.0);
        Entity spawned = world.spawnEntity(standLoc, EntityType.ARMOR_STAND);
        if (!(spawned instanceof ArmorStand)) {
            return;
        }
        ArmorStand vehicle = (ArmorStand) spawned;
        vehicle.setVisible(false);
        vehicle.setGravity(false);
        vehicle.setBasePlate(false);
        vehicle.setSmall(false);
        vehicle.setMarker(false);
        vehicle.setCanPickupItems(false);
        displayEntities.add(vehicle);

        Item item = world.dropItem(standLoc.clone().add(0.0, 1.97, 0.0), new ItemStack(mat, 1));
        if (item != null) {
            item.setPickupDelay(Integer.MAX_VALUE);
            item.setVelocity(new Vector(0.0, 0.0, 0.0));
            vehicle.setPassenger(item);
            displayEntities.add(item);
        }
    }

    public boolean handleInteract(Player player, PlayerSession session, WallBuyDef def) {
        EconomyService economy = context.getEconomy();
        WeaponService weapons = context.getWeapons();
        UiService ui = context.getUi();
        if (economy == null || weapons == null) {
            return false;
        }

        int existingSlotIdx = session.findGunSlotIndex(def.getWeapon());
        if (existingSlotIdx >= 0) {
            WeaponSlotState existing = session.getGunSlot(existingSlotIdx);
            if (existing != null) {
                WeaponStats stats = WeaponRegistry.getStats(existing.getWeaponId(), existing.getUpgradeTier());
                if (existing.getTotalAmmo() >= stats.getMaxAmmo()) {
                    if (ui != null) {
                        ui.sendChat(player, "\u00a7cYour ammo is already full!");
                    }
                    return true;
                }
            }
            int refillCost = def.getAmmoRefillCost();
            if (!economy.canAfford(player.getUniqueId(), refillCost)) {
                if (ui != null) {
                    ui.sendChat(player, "\u00a7cYou don't have enough Gold!");
                }
                return true;
            }
            if (economy.spendGold(player.getUniqueId(), refillCost)) {
                weapons.refillWeaponAmmo(player, def.getWeapon());
                if (ui != null) {
                    ui.playSoundForPlayer(player, "random.levelup", 1.0F, 1.492F);
                    ui.sendChat(player, "\u00a7aYou refilled your \u00a79" + def.getWeaponName() + "\u00a7a!");
                    ui.updateAllScoreboards();
                }
            }
            return true;
        }

        int buyCost = def.getCost();
        if (!economy.canAfford(player.getUniqueId(), buyCost)) {
            if (ui != null) {
                ui.sendChat(player, "\u00a7cYou don't have enough Gold!");
            }
            return true;
        }

        if (economy.spendGold(player.getUniqueId(), buyCost)) {
            weapons.grantWeapon(player, def.getWeapon(), -1);
            if (ui != null) {
                ui.playSoundForPlayer(player, "random.levelup", 1.0F, 1.492F);
                ui.sendChat(player, "\u00a7aYou purchased \u00a79" + def.getWeaponName() + "\u00a7a!");
                ui.updateAllScoreboards();
            }
            updateHologramForPlayer(player, session, def);
        }
        return true;
    }

    public void updateHologramForPlayer(Player player, PlayerSession session, WallBuyDef def) {
        UiService ui = context.getUi();
        if (ui == null || session == null) {
            return;
        }
        boolean owned = session.findGunSlotIndex(def.getWeapon()) >= 0;
        List<String> lines;
        if (owned) {
            if (!def.getAmmoLinesRaw().isEmpty()) {
                lines = def.getAmmoLinesRaw();
            } else {
                lines = Arrays.asList(
                        "\u00a7a" + def.getWeaponName() + " Ammo",
                        "\u00a76" + formatGold(def.getAmmoRefillCost()) + " Gold"
                );
            }
        } else {
            lines = def.getLinesRaw();
        }
        ui.updateHologram(hologramId(def), lines);
    }

    public static String hologramId(WallBuyDef def) {
        return "shop_wall_" + def.getId();
    }

    private static String formatGold(int amount) {
        return NumberFormat.getIntegerInstance(Locale.US).format(amount);
    }
}
