package com.zombies.model;

import java.util.Objects;

/**
 * Mutable runtime state for a single weapon held in a player's hotbar slot.
 */
public class WeaponSlotState {
    private final WeaponId weaponId;
    private int upgradeTier;
    private int clipAmmo;
    private int reserveAmmo;
    private int fireCooldownTicks;
    private int maxFireCooldownTicks;
    private boolean reloading;
    private int reloadRemainingTicks;
    private int reloadTotalTicks;
    private int specialCooldownTicks;

    public WeaponSlotState(WeaponId weaponId, int upgradeTier, int clipAmmo, int reserveAmmo) {
        this.weaponId = Objects.requireNonNull(weaponId, "weaponId");
        this.upgradeTier = upgradeTier;
        this.clipAmmo = clipAmmo;
        this.reserveAmmo = reserveAmmo;
    }

    public WeaponId getWeaponId() {
        return weaponId;
    }

    public int getUpgradeTier() {
        return upgradeTier;
    }

    public void setUpgradeTier(int upgradeTier) {
        this.upgradeTier = Math.max(0, Math.min(weaponId.getMaxUpgradeTier(), upgradeTier));
    }

    public boolean isUltimate() {
        return upgradeTier > 0;
    }

    public boolean canUpgrade() {
        return upgradeTier < weaponId.getMaxUpgradeTier();
    }

    public int getClipAmmo() {
        return clipAmmo;
    }

    public void setClipAmmo(int clipAmmo) {
        this.clipAmmo = Math.max(0, clipAmmo);
    }

    public int getReserveAmmo() {
        return reserveAmmo;
    }

    public void setReserveAmmo(int reserveAmmo) {
        this.reserveAmmo = Math.max(0, reserveAmmo);
    }

    public int getTotalAmmo() {
        return clipAmmo + reserveAmmo;
    }

    public int getFireCooldownTicks() {
        return fireCooldownTicks;
    }

    public void setFireCooldownTicks(int fireCooldownTicks) {
        this.fireCooldownTicks = Math.max(0, fireCooldownTicks);
    }

    public int getMaxFireCooldownTicks() {
        return maxFireCooldownTicks;
    }

    public void setMaxFireCooldownTicks(int maxFireCooldownTicks) {
        this.maxFireCooldownTicks = Math.max(0, maxFireCooldownTicks);
    }

    public boolean isReloading() {
        return reloading;
    }

    public void setReloading(boolean reloading) {
        this.reloading = reloading;
    }

    public int getReloadRemainingTicks() {
        return reloadRemainingTicks;
    }

    public void setReloadRemainingTicks(int reloadRemainingTicks) {
        this.reloadRemainingTicks = Math.max(0, reloadRemainingTicks);
    }

    public int getReloadTotalTicks() {
        return reloadTotalTicks;
    }

    public void setReloadTotalTicks(int reloadTotalTicks) {
        this.reloadTotalTicks = Math.max(0, reloadTotalTicks);
    }

    public int getSpecialCooldownTicks() {
        return specialCooldownTicks;
    }

    public void setSpecialCooldownTicks(int specialCooldownTicks) {
        this.specialCooldownTicks = Math.max(0, specialCooldownTicks);
    }

    public void cancelReload() {
        this.reloading = false;
        this.reloadRemainingTicks = 0;
        this.reloadTotalTicks = 0;
    }
}
