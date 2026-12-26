package com.zombies.api;

import com.zombies.model.WeaponId;
import org.bukkit.entity.Player;

/**
 * Weapon loadout, hitscan raycasting, firing, reload, melee, and gun HUD service.
 */
public interface WeaponService extends ZombiesModule {

    void giveStarterLoadout(Player player);

    void givePracticeLoadout(Player player);

    /**
     * Grants a weapon to the player.
     *
     * @param preferredSlot hotbar slot (0 for melee, 1..3 for guns), or -1 to auto-select
     * @return true if granted or refilled
     */
    boolean grantWeapon(Player player, WeaponId weaponId, int preferredSlot);

    boolean refillWeaponAmmo(Player player, WeaponId weaponId);

    void refillAllAmmo(Player player);

    void refillAllPlayersAmmo();

    boolean upgradeHeldWeapon(Player player);

    boolean canUpgradeHeldWeapon(Player player);

    void clearThirdGunSlot(Player player);

    void applyPerkLoadoutChange(Player player);

    void tickWeapons();

    void onPlayerShoot(Player player);

    void onPlayerReload(Player player);

    void onPlayerSlotChange(Player player, int newSlot);

    void refreshPlayerHud(Player player);

    void resetWeapons();
}
