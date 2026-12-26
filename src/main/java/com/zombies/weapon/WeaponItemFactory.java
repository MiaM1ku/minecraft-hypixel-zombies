package com.zombies.weapon;

import com.zombies.model.PerkId;
import com.zombies.model.WeaponId;
import com.zombies.model.WeaponSlotState;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Constructs 1.8.8 Bukkit ItemStacks for Dead End weapons, perks, and hotbar placeholders.
 * Safely degrades metadata assignment when running in headless JUnit environments without a Bukkit Server.
 */
public final class WeaponItemFactory {

    private WeaponItemFactory() {
    }

    public static ItemStack createWeaponItem(WeaponSlotState state) {
        WeaponStats stats = WeaponRegistry.getStats(state.getWeaponId(), state.getUpgradeTier());
        int stackAmount = stats.getWeaponId().isMelee()
                ? 1
                : Math.max(1, Math.min(64, state.getClipAmmo()));
        short durability = computeReloadDurability(stats.getMaterial(), state);
        ItemStack stack = new ItemStack(stats.getMaterial(), stackAmount, durability);

        if (canUseItemMeta()) {
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(stats.getDisplayName());
                meta.setLore(buildWeaponLore(stats));
                meta.spigot().setUnbreakable(true);
                meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ATTRIBUTES);

                if (stats.getWeaponId() == WeaponId.KNIFE && stats.isUltimate()) {
                    meta.addEnchant(Enchantment.DAMAGE_UNDEAD, 2, true);
                } else if (stats.isUltimate()) {
                    meta.addEnchant(Enchantment.DURABILITY, 1, true);
                    meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
                }
                stack.setItemMeta(meta);
            }
        }
        return stack;
    }

    public static List<String> buildWeaponLore(WeaponStats stats) {
        List<String> lore = new ArrayList<String>();
        if (!stats.getDescription().isEmpty()) {
            lore.add("\u00a77" + stats.getDescription());
        }
        if (stats.getWeaponId().isMelee()) {
            lore.add("");
            lore.add("\u00a77Damage: \u00a7a" + formatOneDecimal(stats.getDamage()) + " HP");
            if (stats.getUndeadBonusDamage() > 0.0) {
                lore.add("\u00a77Smite II: \u00a7a+" + formatOneDecimal(stats.getUndeadBonusDamage()) + " HP vs Undead");
            }
            if (stats.getMeleeAoeMaxTargets() > 1) {
                lore.add("\u00a77AoE Targets: \u00a7a" + stats.getMeleeAoeMaxTargets());
                lore.add("\u00a77Knockback Cooldown: \u00a7a"
                        + formatOneDecimal(stats.getMeleeSpecialCooldownTicks() / 20.0) + "s");
            }
            return lore;
        }

        WeaponStats base = WeaponRegistry.getBaseStats(stats.getWeaponId());
        lore.add("");
        lore.add("\u00a77Damage: \u00a7a" + formatUpgradeStat(
                formatOneDecimal(base.getDamage()) + " HP",
                formatOneDecimal(stats.getDamage()) + " HP",
                stats.isUltimate()));
        lore.add("\u00a77Ammo: \u00a7a" + formatUpgradeStat(
                String.valueOf(base.getMaxAmmo()),
                String.valueOf(stats.getMaxAmmo()),
                stats.isUltimate()));
        lore.add("\u00a77Clip Ammo: \u00a7a" + formatUpgradeStat(
                String.valueOf(base.getClipSize()),
                String.valueOf(stats.getClipSize()),
                stats.isUltimate()));
        lore.add("\u00a77Fire Rate: \u00a7a" + formatUpgradeStat(
                formatTwoDecimals(base.getFireRateSeconds()) + "s",
                formatTwoDecimals(stats.getFireRateSeconds()) + "s",
                stats.isUltimate()));
        lore.add("\u00a77Reload: \u00a7a" + formatUpgradeStat(
                formatOneDecimal(base.getReloadSeconds()) + "s",
                formatOneDecimal(stats.getReloadSeconds()) + "s",
                stats.isUltimate()));
        if (stats.getBulletsPerBurst() > 1) {
            lore.add("\u00a77Bullets Per Burst: \u00a7a"
                    + base.getBulletsPerBurst() + " \u2192 " + stats.getBulletsPerBurst());
        }
        lore.add("");
        lore.add("\u00a7eLEFT-CLICK \u00a77to reload.");
        lore.add("\u00a7eRIGHT-CLICK \u00a77to shoot.");
        return lore;
    }

    public static short computeReloadDurability(Material material, WeaponSlotState state) {
        if (!state.isReloading() || state.getReloadTotalTicks() <= 0) {
            return 0;
        }
        int maxDurability = material.getMaxDurability();
        if (maxDurability <= 0) {
            return 0;
        }
        double fractionRemaining = state.getReloadRemainingTicks() / (double) state.getReloadTotalTicks();
        int dur = (int) Math.round(maxDurability * fractionRemaining);
        if (dur < 0) {
            dur = 0;
        } else if (dur > maxDurability) {
            dur = maxDurability;
        }
        return (short) dur;
    }

    public static ItemStack createPracticeGunItem() {
        ItemStack stack = new ItemStack(Material.WOOD_HOE, 1);
        if (canUseItemMeta()) {
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("\u00a76Practice Gun");
                meta.setLore(Arrays.asList(
                        "\u00a77Practice your aim on the Practice Dummy!",
                        "",
                        "\u00a7eRIGHT-CLICK \u00a77to shoot."
                ));
                meta.spigot().setUnbreakable(true);
                meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ATTRIBUTES);
                stack.setItemMeta(meta);
            }
        }
        return stack;
    }

    public static ItemStack createReturnLobbyBed() {
        ItemStack stack = new ItemStack(Material.BED, 1);
        if (canUseItemMeta()) {
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("\u00a7c\u00a7lReturn to Lobby \u00a77(Right Click)");
                stack.setItemMeta(meta);
            }
        }
        return stack;
    }

    public static ItemStack createEmptyGunSlotPlaceholder(int gunNumber) {
        ItemStack stack = new ItemStack(Material.INK_SACK, 1, (short) 7);
        if (canUseItemMeta()) {
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("\u00a76Gun #" + gunNumber);
                meta.setLore(Collections.singletonList("\u00a77Buy a weapon to fill this slot."));
                stack.setItemMeta(meta);
            }
        }
        return stack;
    }

    public static ItemStack createEmptyPerkSlotPlaceholder(int perkNumber) {
        ItemStack stack = new ItemStack(Material.INK_SACK, 1, (short) 8);
        if (canUseItemMeta()) {
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("\u00a7ePerk #" + perkNumber);
                meta.setLore(Collections.singletonList("\u00a77Purchase a perk machine to fill this slot."));
                stack.setItemMeta(meta);
            }
        }
        return stack;
    }

    public static ItemStack createPerkItem(PerkId perk) {
        Material material = getPerkMaterial(perk);
        ItemStack stack = new ItemStack(material, 1);
        if (canUseItemMeta()) {
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("\u00a79\u00a7l" + perk.getDisplayName());
                meta.setLore(Collections.singletonList("\u00a77" + getPerkDescription(perk)));
                stack.setItemMeta(meta);
            }
        }
        return stack;
    }

    public static Material getPerkMaterial(PerkId perk) {
        switch (perk) {
            case FAST_REVIVE:
                return Material.COOKIE;
            case EXTRA_WEAPON:
                return Material.IRON_INGOT;
            case SPEED:
                return Material.SUGAR;
            case QUICK_FIRE:
                return Material.REDSTONE;
            case FLAME_BULLETS:
                return Material.BLAZE_POWDER;
            case FROZEN_BULLETS:
                return Material.SNOW_BALL;
            case EXTRA_HEALTH:
                return Material.GOLD_NUGGET;
            default:
                return Material.PAPER;
        }
    }

    public static String getPerkDescription(PerkId perk) {
        switch (perk) {
            case FAST_REVIVE:
                return "Revive downed teammates in 0.3s instead of 1.5s.";
            case EXTRA_WEAPON:
                return "Unlocks a 3rd gun slot in your hotbar.";
            case SPEED:
                return "Grants permanent Speed I.";
            case QUICK_FIRE:
                return "Reduces firearm cooldown by 25%.";
            case FLAME_BULLETS:
                return "Bullets ignite non-fire-immune enemies.";
            case FROZEN_BULLETS:
                return "Bullets slow hit enemies by 25%.";
            case EXTRA_HEALTH:
                return "Increases max health by +5 hearts (+10 HP).";
            default:
                return "";
        }
    }

    private static String formatUpgradeStat(String baseVal, String curVal, boolean isUltimate) {
        if (!isUltimate || baseVal.equals(curVal)) {
            return curVal;
        }
        return baseVal + " \u2192 " + curVal;
    }

    private static String formatOneDecimal(double val) {
        return String.format(Locale.US, "%.1f", val);
    }

    private static String formatTwoDecimals(double val) {
        return String.format(Locale.US, "%.2f", val);
    }

    private static boolean canUseItemMeta() {
        return Bukkit.getServer() != null && Bukkit.getItemFactory() != null;
    }

    private static final class Collections {
        private static List<String> singletonList(String value) {
            return java.util.Collections.singletonList(value);
        }
    }
}
