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
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.text.NumberFormat;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Handles the 4 Dead End weapon Wall-Buy shops (Shotgun, Rifle, Sniper, Rocket Launcher).
 */
public class WallBuyManager {

    private final GameContext context;

    public WallBuyManager(GameContext context) {
        this.context = context;
    }

    public void initHolograms() {
        DeadEndMapData mapData = context.getMapData();
        UiService ui = context.getUi();
        World world = context.getArenaWorld();
        if (mapData == null || ui == null) {
            return;
        }
        for (WallBuyDef def : mapData.getWallBuys()) {
            ui.createHologram(hologramId(def), def.getHologramPos().toLocation(world), def.getLinesRaw());
        }
    }

    public void removeHolograms() {
        DeadEndMapData mapData = context.getMapData();
        UiService ui = context.getUi();
        if (mapData == null || ui == null) {
            return;
        }
        for (WallBuyDef def : mapData.getWallBuys()) {
            ui.removeHologram(hologramId(def));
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
