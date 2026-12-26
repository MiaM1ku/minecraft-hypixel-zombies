package com.zombies.shop;

import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;

/**
 * Bukkit listener routing shop/machine proximity right-clicks, display ArmorStand
 * interactions, and Team Machine 27-slot Chest GUI clicks.
 */
public class ShopListener implements Listener {

    private final GameContext context;
    private final ShopServiceImpl shopService;

    public ShopListener(GameContext context, ShopServiceImpl shopService) {
        this.context = context;
        this.shopService = shopService;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPlayerInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Player player = event.getPlayer();
        if (!isMatchPlayer(player)) {
            return;
        }

        Block clickedBlock = event.getClickedBlock();
        Location clickLoc = clickedBlock != null
                ? clickedBlock.getLocation().add(0.5, 0.5, 0.5)
                : player.getLocation();

        if (shopService.handleInteract(player, clickLoc, clickedBlock)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onArmorStandManipulate(PlayerArmorStandManipulateEvent event) {
        if (shopService.getArmorShopManager().isDisplayStand(event.getRightClicked())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDisplayStandDamage(EntityDamageEvent event) {
        if (shopService.getArmorShopManager().isDisplayStand(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPlayerInteractAtEntity(PlayerInteractAtEntityEvent event) {
        Player player = event.getPlayer();
        if (!isMatchPlayer(player)) {
            return;
        }
        Entity clicked = event.getRightClicked();
        if (clicked instanceof ArmorStand) {
            if (shopService.handleInteract(player, clicked.getLocation(), null)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        if (!isMatchPlayer(player)) {
            return;
        }
        Inventory top = event.getView() != null ? event.getView().getTopInventory() : event.getInventory();
        if (top == null) {
            return;
        }
        String expectedTitle = shopService.getTeamMachineManager().getGuiTitle();
        if (expectedTitle != null && expectedTitle.equals(top.getTitle())) {
            event.setCancelled(true);
            int rawSlot = event.getRawSlot();
            if (rawSlot >= 0 && rawSlot < top.getSize()) {
                shopService.getTeamMachineManager().handleGuiClick(player, rawSlot);
            }
        }
    }

    private boolean isMatchPlayer(Player player) {
        GameSession session = context.getSession();
        return player != null && session != null && session.isInMatch(player.getUniqueId());
    }
}
