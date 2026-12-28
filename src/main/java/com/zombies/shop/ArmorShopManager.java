package com.zombies.shop;

import com.zombies.api.EconomyService;
import com.zombies.api.GameContext;
import com.zombies.api.UiService;
import com.zombies.model.ArmorSlotGroup;
import com.zombies.model.ArmorTier;
import com.zombies.model.PlayerSession;
import com.zombies.model.map.ArmorShopDef;
import com.zombies.model.map.DeadEndMapData;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Handles the 5 Dead End Armor shops, display ArmorStands, non-sequential upgrades,
 * UNLOCKED hologram state, and equipping unbreakable armor sets on players.
 */
public class ArmorShopManager {

    public static final String UNLOCKED_LINE = "\u00a76UNLOCKED";

    private final GameContext context;
    private final List<ArmorStand> displayStands = new ArrayList<ArmorStand>();

    public ArmorShopManager(GameContext context) {
        this.context = context;
    }

    public void initShops() {
        removeShops();
        DeadEndMapData mapData = context.getMapData();
        UiService ui = context.getUi();
        World world = context.getArenaWorld();
        if (mapData == null) {
            return;
        }
        for (ArmorShopDef def : mapData.getArmorShops()) {
            if (ui != null) {
                ui.createHologram(
                        hologramId(def),
                        def.getHologramPos().toLocation(world).add(0.0, com.zombies.ui.HologramManager.STATIC_HOLOGRAM_Y_OFFSET, 0.0),
                        def.getLinesRaw());
            }
            spawnDisplayStand(world, def);
        }
    }

    public void removeShops() {
        for (ArmorStand stand : displayStands) {
            if (stand != null && !stand.isDead()) {
                stand.remove();
            }
        }
        displayStands.clear();

        DeadEndMapData mapData = context.getMapData();
        UiService ui = context.getUi();
        if (mapData != null && ui != null) {
            for (ArmorShopDef def : mapData.getArmorShops()) {
                ui.removeHologram(hologramId(def));
            }
        }
    }

    public boolean isDisplayStand(Entity entity) {
        if (entity == null) {
            return false;
        }
        for (ArmorStand stand : displayStands) {
            if (stand == entity || (stand != null && stand.getUniqueId() != null
                    && stand.getUniqueId().equals(entity.getUniqueId()))) {
                return true;
            }
        }
        return false;
    }

    public boolean handleInteract(Player player, PlayerSession session, ArmorShopDef def) {
        EconomyService economy = context.getEconomy();
        UiService ui = context.getUi();
        if (economy == null) {
            return false;
        }

        ArmorTier currentTier = def.getSlotGroup() == ArmorSlotGroup.UPPER
                ? session.getUpperArmor()
                : session.getLowerArmor();

        // Already owned or surpassed by a higher tier
        if (currentTier.isAtLeast(def.getTier())) {
            if (ui != null) {
                ui.sendChat(player, "\u00a7cYou have already unlocked this armor!");
            }
            return true;
        }

        if (!economy.canAfford(player.getUniqueId(), def.getCost())) {
            if (ui != null) {
                ui.sendChat(player, "\u00a7cYou don't have enough Gold!");
            }
            return true;
        }

        if (economy.spendGold(player.getUniqueId(), def.getCost())) {
            if (def.getSlotGroup() == ArmorSlotGroup.UPPER) {
                session.setUpperArmor(def.getTier());
            } else {
                session.setLowerArmor(def.getTier());
            }

            applyArmorToPlayer(player, session);

            if (ui != null) {
                ui.playSoundForPlayer(player, "mob.horse.armor", 1.0F, 0.492F);
                ui.sendChat(player, "\u00a7aYou purchased \u00a79" + def.getName() + "\u00a7a!");
                ui.updateAllScoreboards();
            }
            updateAllArmorHologramsForSession(session);
        }
        return true;
    }

    public void applyArmorToPlayer(Player player, PlayerSession session) {
        if (player == null || session == null || player.getInventory() == null) {
            return;
        }
        PlayerInventory inv = player.getInventory();

        ArmorTier upper = session.getUpperArmor();
        if (upper == ArmorTier.LEATHER) {
            inv.setHelmet(createUnbreakableArmor(Material.LEATHER_HELMET));
            inv.setChestplate(createUnbreakableArmor(Material.LEATHER_CHESTPLATE));
        } else if (upper == ArmorTier.GOLD) {
            inv.setHelmet(createUnbreakableArmor(Material.GOLD_HELMET));
            inv.setChestplate(createUnbreakableArmor(Material.GOLD_CHESTPLATE));
        } else if (upper == ArmorTier.IRON) {
            inv.setHelmet(createUnbreakableArmor(Material.IRON_HELMET));
            inv.setChestplate(createUnbreakableArmor(Material.IRON_CHESTPLATE));
        } else {
            inv.setHelmet(null);
            inv.setChestplate(null);
        }

        ArmorTier lower = session.getLowerArmor();
        if (lower == ArmorTier.LEATHER) {
            inv.setLeggings(createUnbreakableArmor(Material.LEATHER_LEGGINGS));
            inv.setBoots(createUnbreakableArmor(Material.LEATHER_BOOTS));
        } else if (lower == ArmorTier.GOLD) {
            inv.setLeggings(createUnbreakableArmor(Material.GOLD_LEGGINGS));
            inv.setBoots(createUnbreakableArmor(Material.GOLD_BOOTS));
        } else if (lower == ArmorTier.IRON) {
            inv.setLeggings(createUnbreakableArmor(Material.IRON_LEGGINGS));
            inv.setBoots(createUnbreakableArmor(Material.IRON_BOOTS));
        } else {
            inv.setLeggings(null);
            inv.setBoots(null);
        }
    }

    public void updateAllArmorHologramsForSession(PlayerSession session) {
        DeadEndMapData mapData = context.getMapData();
        UiService ui = context.getUi();
        if (mapData == null || ui == null || session == null) {
            return;
        }
        for (ArmorShopDef def : mapData.getArmorShops()) {
            ArmorTier owned = def.getSlotGroup() == ArmorSlotGroup.UPPER
                    ? session.getUpperArmor()
                    : session.getLowerArmor();
            if (owned.isAtLeast(def.getTier())) {
                String titleLine = def.getLinesRaw().isEmpty()
                        ? "\u00a7a" + def.getName()
                        : def.getLinesRaw().get(0);
                ui.updateHologram(hologramId(def), Arrays.asList(titleLine, UNLOCKED_LINE));
            } else {
                ui.updateHologram(hologramId(def), def.getLinesRaw());
            }
        }
    }

    private void spawnDisplayStand(World world, ArmorShopDef def) {
        if (world == null || def.getDisplayStandPos() == null) {
            return;
        }
        Location loc = def.getDisplayStandPos().toLocation(world, def.getDisplayStandYaw(), 0.0F);
        org.bukkit.entity.Entity spawned = world.spawnEntity(loc, EntityType.ARMOR_STAND);
        if (!(spawned instanceof ArmorStand)) {
            return;
        }
        ArmorStand stand = (ArmorStand) spawned;
        stand.setGravity(false);
        stand.setBasePlate(false);
        stand.setArms(false);
        stand.setVisible(false);
        stand.setSmall(true);
        stand.setCanPickupItems(false);

        if (def.getSlotGroup() == ArmorSlotGroup.UPPER) {
            if (def.getTier() == ArmorTier.LEATHER) {
                stand.setHelmet(createUnbreakableArmor(Material.LEATHER_HELMET));
                stand.setChestplate(createUnbreakableArmor(Material.LEATHER_CHESTPLATE));
            } else if (def.getTier() == ArmorTier.GOLD) {
                stand.setHelmet(createUnbreakableArmor(Material.GOLD_HELMET));
                stand.setChestplate(createUnbreakableArmor(Material.GOLD_CHESTPLATE));
            } else if (def.getTier() == ArmorTier.IRON) {
                stand.setHelmet(createUnbreakableArmor(Material.IRON_HELMET));
                stand.setChestplate(createUnbreakableArmor(Material.IRON_CHESTPLATE));
            }
        } else {
            if (def.getTier() == ArmorTier.LEATHER) {
                stand.setLeggings(createUnbreakableArmor(Material.LEATHER_LEGGINGS));
                stand.setBoots(createUnbreakableArmor(Material.LEATHER_BOOTS));
            } else if (def.getTier() == ArmorTier.GOLD) {
                stand.setLeggings(createUnbreakableArmor(Material.GOLD_LEGGINGS));
                stand.setBoots(createUnbreakableArmor(Material.GOLD_BOOTS));
            } else if (def.getTier() == ArmorTier.IRON) {
                stand.setLeggings(createUnbreakableArmor(Material.IRON_LEGGINGS));
                stand.setBoots(createUnbreakableArmor(Material.IRON_BOOTS));
            }
        }
        displayStands.add(stand);
    }

    private static ItemStack createUnbreakableArmor(Material material) {
        ItemStack stack = new ItemStack(material, 1);
        if (Bukkit.getServer() != null && Bukkit.getItemFactory() != null) {
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                meta.spigot().setUnbreakable(true);
                meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
                stack.setItemMeta(meta);
            }
        }
        return stack;
    }

    public static String hologramId(ArmorShopDef def) {
        return "shop_armor_" + def.getId();
    }
}
