package com.zombies.shop;

import com.zombies.api.EconomyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.UiService;
import com.zombies.api.WeaponService;
import com.zombies.model.PlayerSession;
import com.zombies.model.WeaponSlotState;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.UltimateMachineDef;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;

/**
 * Handles the Garden Ultimate Machine (1,500g, power-gated, upgrades held weapon by 1 tier
 * up to Tier V for Gold Digger, and refills its ammo).
 */
public class UltimateMachineManager {

    public static final String HOLOGRAM_ID = "shop_ultimate_machine";
    public static final String REQUIRES_POWER_LINE = "\u00a77\u00a7oRequires Power!";

    private final GameContext context;

    public UltimateMachineManager(GameContext context) {
        this.context = context;
    }

    public void initHologram() {
        DeadEndMapData mapData = context.getMapData();
        UiService ui = context.getUi();
        World world = context.getArenaWorld();
        GameSession gameSession = context.getSession();
        if (mapData == null || mapData.getUltimateMachine() == null || ui == null) {
            return;
        }
        UltimateMachineDef def = mapData.getUltimateMachine();
        boolean powerActive = gameSession != null && gameSession.isPowerActive();
        ui.createHologram(
                HOLOGRAM_ID,
                def.getHologramPos().toLocation(world).add(0.0, com.zombies.ui.HologramManager.STATIC_HOLOGRAM_Y_OFFSET, 0.0),
                buildLines(def, powerActive));
    }

    public void removeHologram() {
        UiService ui = context.getUi();
        if (ui != null) {
            ui.removeHologram(HOLOGRAM_ID);
        }
    }

    public void onPowerActivated() {
        DeadEndMapData mapData = context.getMapData();
        UiService ui = context.getUi();
        if (mapData == null || mapData.getUltimateMachine() == null || ui == null) {
            return;
        }
        ui.updateHologram(HOLOGRAM_ID, buildLines(mapData.getUltimateMachine(), true));
    }

    public boolean handleInteract(Player player, PlayerSession playerSession, UltimateMachineDef def) {
        GameSession gameSession = context.getSession();
        EconomyService economy = context.getEconomy();
        WeaponService weapons = context.getWeapons();
        UiService ui = context.getUi();
        if (gameSession == null || economy == null || weapons == null) {
            return false;
        }

        if (def.isRequiresPower() && !gameSession.isPowerActive()) {
            if (ui != null) {
                ui.sendChat(player, REQUIRES_POWER_LINE);
            }
            return true;
        }

        if (!weapons.canUpgradeHeldWeapon(player)) {
            if (ui != null) {
                ui.sendChat(player, "\u00a7cThis weapon cannot be upgraded any further!");
            }
            return true;
        }

        if (!economy.canAfford(player.getUniqueId(), def.getCost())) {
            if (ui != null) {
                ui.sendChat(player, "\u00a7cYou don't have enough Gold!");
            }
            return true;
        }

        int heldSlot = player.getInventory() != null ? player.getInventory().getHeldItemSlot() : -1;
        WeaponSlotState heldBefore = playerSession.getWeaponAtHotbarSlot(heldSlot);
        String weaponName = heldBefore != null ? heldBefore.getWeaponId().getDisplayName() : "Weapon";

        if (economy.spendGold(player.getUniqueId(), def.getCost())) {
            if (weapons.upgradeHeldWeapon(player)) {
                if (ui != null) {
                    ui.playSoundForPlayer(player, "random.levelup", 1.0F, 1.492F);
                    ui.sendChat(player,
                            "\u00a7eYou have upgraded your \u00a79" + weaponName + " \u00a7eto \u00a79Ultimate\u00a7e!");
                    ui.updateAllScoreboards();
                }
            }
        }
        return true;
    }

    private List<String> buildLines(UltimateMachineDef def, boolean powerActive) {
        String title = def.getLinesRaw().isEmpty()
                ? "\u00a7a\u00a7l" + def.getName()
                : def.getLinesRaw().get(0);
        if (def.isRequiresPower() && !powerActive) {
            return Arrays.asList(title, REQUIRES_POWER_LINE);
        }
        return def.getLinesRaw();
    }
}
