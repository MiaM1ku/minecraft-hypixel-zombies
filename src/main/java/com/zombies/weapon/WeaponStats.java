package com.zombies.weapon;

import com.zombies.model.WeaponId;
import org.bukkit.Material;

import java.util.Objects;

/**
 * Immutable stats definition for a single weapon at a specific upgrade tier.
 */
public final class WeaponStats {
    private final WeaponId weaponId;
    private final int upgradeTier;
    private final Material material;
    private final String displayName;
    private final String description;
    private final double damage;
    private final int bulletsPerBurst;
    private final int pelletsPerShot;
    private final double spreadAngle;
    private final int maxAmmo;
    private final int clipSize;
    private final int fireCooldownTicks;
    private final int reloadTicks;
    private final double fireRateSeconds;
    private final double reloadSeconds;
    private final int bodyGold;
    private final int critGold;
    private final double range;
    private final int pierceCount;
    private final double splashRadius;
    private final int chainTargets;
    private final double chainRadius;
    private final double fireMobMultiplier;
    private final boolean ignitesTarget;
    private final boolean stunsTarget;
    private final boolean poisonsTarget;
    private final int meleeAoeMaxTargets;
    private final int meleeSpecialCooldownTicks;
    private final double undeadBonusDamage;
    private final String fireSound;
    private final float fireSoundVolume;
    private final float fireSoundPitch;
    private final String trailParticle;

    private WeaponStats(Builder builder) {
        this.weaponId = Objects.requireNonNull(builder.weaponId, "weaponId");
        this.upgradeTier = builder.upgradeTier;
        this.material = Objects.requireNonNull(builder.material, "material");
        this.displayName = Objects.requireNonNull(builder.displayName, "displayName");
        this.description = builder.description != null ? builder.description : "";
        this.damage = builder.damage;
        this.bulletsPerBurst = builder.bulletsPerBurst;
        this.pelletsPerShot = builder.pelletsPerShot;
        this.spreadAngle = builder.spreadAngle;
        this.maxAmmo = builder.maxAmmo;
        this.clipSize = builder.clipSize;
        this.fireCooldownTicks = builder.fireCooldownTicks;
        this.reloadTicks = builder.reloadTicks;
        this.fireRateSeconds = builder.fireRateSeconds;
        this.reloadSeconds = builder.reloadSeconds;
        this.bodyGold = builder.bodyGold;
        this.critGold = builder.critGold;
        this.range = builder.range;
        this.pierceCount = builder.pierceCount;
        this.splashRadius = builder.splashRadius;
        this.chainTargets = builder.chainTargets;
        this.chainRadius = builder.chainRadius;
        this.fireMobMultiplier = builder.fireMobMultiplier;
        this.ignitesTarget = builder.ignitesTarget;
        this.stunsTarget = builder.stunsTarget;
        this.poisonsTarget = builder.poisonsTarget;
        this.meleeAoeMaxTargets = builder.meleeAoeMaxTargets;
        this.meleeSpecialCooldownTicks = builder.meleeSpecialCooldownTicks;
        this.undeadBonusDamage = builder.undeadBonusDamage;
        this.fireSound = builder.fireSound;
        this.fireSoundVolume = builder.fireSoundVolume;
        this.fireSoundPitch = builder.fireSoundPitch;
        this.trailParticle = builder.trailParticle;
    }

    public WeaponId getWeaponId() {
        return weaponId;
    }

    public int getUpgradeTier() {
        return upgradeTier;
    }

    public boolean isUltimate() {
        return upgradeTier > 0;
    }

    public Material getMaterial() {
        return material;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public double getDamage() {
        return damage;
    }

    public int getBulletsPerBurst() {
        return bulletsPerBurst;
    }

    public int getPelletsPerShot() {
        return pelletsPerShot;
    }

    public double getSpreadAngle() {
        return spreadAngle;
    }

    public int getMaxAmmo() {
        return maxAmmo;
    }

    public int getClipSize() {
        return clipSize;
    }

    public int getFireCooldownTicks() {
        return fireCooldownTicks;
    }

    public int getReloadTicks() {
        return reloadTicks;
    }

    public double getFireRateSeconds() {
        return fireRateSeconds;
    }

    public double getReloadSeconds() {
        return reloadSeconds;
    }

    public int getBodyGold() {
        return bodyGold;
    }

    public int getCritGold() {
        return critGold;
    }

    public double getRange() {
        return range;
    }

    public int getPierceCount() {
        return pierceCount;
    }

    public double getSplashRadius() {
        return splashRadius;
    }

    public int getChainTargets() {
        return chainTargets;
    }

    public double getChainRadius() {
        return chainRadius;
    }

    public double getFireMobMultiplier() {
        return fireMobMultiplier;
    }

    public boolean isIgnitesTarget() {
        return ignitesTarget;
    }

    public boolean isStunsTarget() {
        return stunsTarget;
    }

    public boolean isPoisonsTarget() {
        return poisonsTarget;
    }

    public int getMeleeAoeMaxTargets() {
        return meleeAoeMaxTargets;
    }

    public int getMeleeSpecialCooldownTicks() {
        return meleeSpecialCooldownTicks;
    }

    public double getUndeadBonusDamage() {
        return undeadBonusDamage;
    }

    public String getFireSound() {
        return fireSound;
    }

    public float getFireSoundVolume() {
        return fireSoundVolume;
    }

    public float getFireSoundPitch() {
        return fireSoundPitch;
    }

    public String getTrailParticle() {
        return trailParticle;
    }

    public static Builder builder(WeaponId weaponId, int upgradeTier, Material material, String displayName) {
        return new Builder(weaponId, upgradeTier, material, displayName);
    }

    public static final class Builder {
        private final WeaponId weaponId;
        private final int upgradeTier;
        private final Material material;
        private final String displayName;
        private String description = "";
        private double damage = 6.0;
        private int bulletsPerBurst = 1;
        private int pelletsPerShot = 1;
        private double spreadAngle = 0.0;
        private int maxAmmo = 0;
        private int clipSize = 0;
        private int fireCooldownTicks = 10;
        private int reloadTicks = 30;
        private double fireRateSeconds = 0.50;
        private double reloadSeconds = 1.5;
        private int bodyGold = 10;
        private int critGold = 15;
        private double range = 64.0;
        private int pierceCount = 1;
        private double splashRadius = 0.0;
        private int chainTargets = 0;
        private double chainRadius = 5.0;
        private double fireMobMultiplier = 1.0;
        private boolean ignitesTarget = false;
        private boolean stunsTarget = false;
        private boolean poisonsTarget = false;
        private int meleeAoeMaxTargets = 1;
        private int meleeSpecialCooldownTicks = 0;
        private double undeadBonusDamage = 0.0;
        private String fireSound = "mob.irongolem.hit";
        private float fireSoundVolume = 1.0F;
        private float fireSoundPitch = 2.492F;
        private String trailParticle = "CRIT";

        private Builder(WeaponId weaponId, int upgradeTier, Material material, String displayName) {
            this.weaponId = weaponId;
            this.upgradeTier = upgradeTier;
            this.material = material;
            this.displayName = displayName;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder damage(double damage) {
            this.damage = damage;
            return this;
        }

        public Builder bulletsPerBurst(int bulletsPerBurst) {
            this.bulletsPerBurst = bulletsPerBurst;
            return this;
        }

        public Builder pelletsPerShot(int pelletsPerShot, double spreadAngle) {
            this.pelletsPerShot = pelletsPerShot;
            this.spreadAngle = spreadAngle;
            return this;
        }

        public Builder ammo(int maxAmmo, int clipSize) {
            this.maxAmmo = maxAmmo;
            this.clipSize = clipSize;
            return this;
        }

        public Builder timing(double fireRateSeconds, double reloadSeconds) {
            this.fireRateSeconds = fireRateSeconds;
            this.reloadSeconds = reloadSeconds;
            this.fireCooldownTicks = Math.max(1, (int) Math.round(fireRateSeconds * 20.0));
            this.reloadTicks = Math.max(0, (int) Math.round(reloadSeconds * 20.0));
            return this;
        }

        public Builder gold(int bodyGold, int critGold) {
            this.bodyGold = bodyGold;
            this.critGold = critGold;
            return this;
        }

        public Builder range(double range) {
            this.range = range;
            return this;
        }

        public Builder pierceCount(int pierceCount) {
            this.pierceCount = pierceCount;
            return this;
        }

        public Builder splashRadius(double splashRadius) {
            this.splashRadius = splashRadius;
            return this;
        }

        public Builder chain(int chainTargets, double chainRadius) {
            this.chainTargets = chainTargets;
            this.chainRadius = chainRadius;
            return this;
        }

        public Builder fireMobMultiplier(double fireMobMultiplier) {
            this.fireMobMultiplier = fireMobMultiplier;
            return this;
        }

        public Builder ignitesTarget(boolean ignitesTarget) {
            this.ignitesTarget = ignitesTarget;
            return this;
        }

        public Builder stunsTarget(boolean stunsTarget) {
            this.stunsTarget = stunsTarget;
            return this;
        }

        public Builder poisonsTarget(boolean poisonsTarget) {
            this.poisonsTarget = poisonsTarget;
            return this;
        }

        public Builder melee(int aoeMaxTargets, int specialCooldownTicks, double undeadBonusDamage) {
            this.meleeAoeMaxTargets = aoeMaxTargets;
            this.meleeSpecialCooldownTicks = specialCooldownTicks;
            this.undeadBonusDamage = undeadBonusDamage;
            return this;
        }

        public Builder fx(String fireSound, float volume, float pitch, String trailParticle) {
            this.fireSound = fireSound;
            this.fireSoundVolume = volume;
            this.fireSoundPitch = pitch;
            this.trailParticle = trailParticle;
            return this;
        }

        public WeaponStats build() {
            return new WeaponStats(this);
        }
    }
}
