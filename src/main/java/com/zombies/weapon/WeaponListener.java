package com.zombies.weapon;

import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.model.GameState;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;

/**
 * Bukkit listener handling right-click shooting, left-click reload/melee,
 * drop-to-reload, hotbar slot change (cancels reload & updates HUD), and inventory lock.
 */
public class WeaponListener implements Listener {

    private final GameContext context;
    private final WeaponServiceImpl weaponService;

    public WeaponListener(GameContext context, WeaponServiceImpl weaponService) {
        this.context = context;
        this.weaponService = weaponService;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!isMatchPlayer(player)) {
            return;
        }
        Action action = event.getAction();
        int heldSlot = player.getInventory().getHeldItemSlot();

        if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
            // Only skip shooting if an earlier listener (shop/door/machine) cancelled a block click.
            // Note: CraftBukkit 1.8.8 marks RIGHT_CLICK_AIR useInteractedBlock=DENY (isCancelled=true) by default!
            if (action == Action.RIGHT_CLICK_BLOCK
                    && (event.isCancelled() || event.useItemInHand() == Event.Result.DENY)) {
                return;
            }

            // Lobby return bed
            GameSession session = context.getSession();
            if (session != null
                    && (session.getState() == GameState.LOBBY || session.getState() == GameState.COUNTDOWN)
                    && heldSlot == 8) {
                event.setCancelled(true);
                session.leavePlayer(player);
                return;
            }

            if (isGunHotbarSlot(heldSlot)) {
                event.setCancelled(true);
                weaponService.onPlayerShoot(player);
            }
            return;
        }

        if (action == Action.LEFT_CLICK_AIR || action == Action.LEFT_CLICK_BLOCK) {
            if (isGunHotbarSlot(heldSlot)) {
                event.setCancelled(true);
                weaponService.onPlayerReload(player);
            } else if (heldSlot == WeaponServiceImpl.MELEE_HOTBAR_SLOT) {
                event.setCancelled(true);
                weaponService.onPlayerMelee(player, null);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteractAtEntity(PlayerInteractAtEntityEvent event) {
        if (event.isCancelled()) {
            return;
        }
        Player player = event.getPlayer();
        if (!isMatchPlayer(player)) {
            return;
        }
        int heldSlot = player.getInventory().getHeldItemSlot();
        if (isGunHotbarSlot(heldSlot)) {
            event.setCancelled(true);
            weaponService.onPlayerShoot(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        if (event.isCancelled() || event instanceof PlayerInteractAtEntityEvent) {
            return;
        }
        Player player = event.getPlayer();
        if (!isMatchPlayer(player)) {
            return;
        }
        int heldSlot = player.getInventory().getHeldItemSlot();
        if (isGunHotbarSlot(heldSlot)) {
            event.setCancelled(true);
            weaponService.onPlayerShoot(player);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();
        if (!(damager instanceof Player)) {
            return;
        }
        Player player = (Player) damager;
        if (!isMatchPlayer(player)) {
            return;
        }
        event.setCancelled(true);

        int heldSlot = player.getInventory().getHeldItemSlot();
        if (heldSlot == WeaponServiceImpl.MELEE_HOTBAR_SLOT) {
            LivingEntity target = event.getEntity() instanceof LivingEntity
                    ? (LivingEntity) event.getEntity()
                    : null;
            weaponService.onPlayerMelee(player, target);
        } else if (isGunHotbarSlot(heldSlot)) {
            weaponService.onPlayerReload(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        if (!isMatchPlayer(player)) {
            return;
        }
        event.setCancelled(true);
        int heldSlot = player.getInventory().getHeldItemSlot();
        if (isGunHotbarSlot(heldSlot)) {
            weaponService.onPlayerReload(player);
        }
    }

    private boolean isGunHotbarSlot(int slot) {
        return slot >= WeaponServiceImpl.GUN_1_HOTBAR_SLOT && slot <= WeaponServiceImpl.GUN_MAX_HOTBAR_SLOT;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemHeldChange(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        if (!isMatchPlayer(player)) {
            return;
        }
        weaponService.onPlayerSlotChange(player, event.getNewSlot());
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        if (!isMatchPlayer(player)) {
            return;
        }
        // Lock player inventory slots during match (Team Machine GUI clicks are handled by ShopListener)
        event.setCancelled(true);
    }

    private boolean isMatchPlayer(Player player) {
        GameSession session = context.getSession();
        return player != null && session != null && session.isInMatch(player.getUniqueId());
    }
}
