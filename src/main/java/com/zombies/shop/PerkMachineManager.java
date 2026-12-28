package com.zombies.shop;

import com.zombies.api.EconomyService;
import com.zombies.api.GameContext;
import com.zombies.api.GameSession;
import com.zombies.api.UiService;
import com.zombies.api.WeaponService;
import com.zombies.model.PlayerSession;
import com.zombies.model.map.DeadEndMapData;
import com.zombies.model.map.PerkMachineDef;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;

/**
 * Handles the 7 Dead End Perk Machines with power-gating, 3-perk limit,
 * duplicate prevention, hotbar Slots 6-8 sync, and passive effect activation.
 */
public class PerkMachineManager {

    public static final String REQUIRES_POWER_LINE = "\u00a77\u00a7oRequires Power!";
    public static final String ACTIVE_LINE = "\u00a7aACTIVE";

    private final GameContext context;

    public PerkMachineManager(GameContext context) {
        this.context = context;
    }

    public void initHolograms() {
        DeadEndMapData mapData = context.getMapData();
        UiService ui = context.getUi();
        World world = context.getArenaWorld();
        GameSession gameSession = context.getSession();
        if (mapData == null || ui == null) {
            return;
        }
        boolean powerActive = gameSession != null && gameSession.isPowerActive();
        for (PerkMachineDef def : mapData.getPerkMachines()) {
            ui.createHologram(
                    hologramId(def),
                    def.getHologramPos().toLocation(world).add(0.0, com.zombies.ui.HologramManager.STATIC_HOLOGRAM_Y_OFFSET, 0.0),
                    buildLines(def, powerActive, false));
        }
    }

    public void removeHolograms() {
        DeadEndMapData mapData = context.getMapData();
        UiService ui = context.getUi();
        if (mapData == null || ui == null) {
            return;
        }
        for (PerkMachineDef def : mapData.getPerkMachines()) {
            ui.removeHologram(hologramId(def));
        }
    }

    public void onPowerActivated() {
        DeadEndMapData mapData = context.getMapData();
        UiService ui = context.getUi();
        if (mapData == null || ui == null) {
            return;
        }
        for (PerkMachineDef def : mapData.getPerkMachines()) {
            ui.updateHologram(hologramId(def), buildLines(def, true, false));
        }
    }

    public boolean handleInteract(Player player, PlayerSession playerSession, PerkMachineDef def) {
        GameSession gameSession = context.getSession();
        EconomyService economy = context.getEconomy();
        WeaponService weapons = context.getWeapons();
        UiService ui = context.getUi();
        if (gameSession == null || economy == null) {
            return false;
        }

        if (def.isRequiresPower() && !gameSession.isPowerActive()) {
            if (ui != null) {
                ui.sendChat(player, def.getUnpoweredLineRaw() != null
                        ? def.getUnpoweredLineRaw()
                        : REQUIRES_POWER_LINE);
            }
            return true;
        }

        if (playerSession.hasPerk(def.getPerk())) {
            if (ui != null) {
                ui.sendChat(player, "\u00a7cYou already have the \u00a79" + def.getName() + " Perk\u00a7c!");
            }
            return true;
        }

        if (playerSession.getActivePerks().size() >= PlayerSession.MAX_PERKS) {
            if (ui != null) {
                ui.sendChat(player, "\u00a7cYou can only hold up to 3 perks at a time!");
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
            playerSession.addPerk(def.getPerk());
            if (weapons != null) {
                weapons.applyPerkLoadoutChange(player);
            }
            if (ui != null) {
                ui.playSoundForPlayer(player, "random.levelup", 1.0F, 1.492F);
                ui.sendChat(player, "\u00a7eYou activated \u00a79" + def.getName() + " Perk\u00a7e!");
                ui.updateAllScoreboards();
            }
        }
        return true;
    }

    public void updateHologramsForPlayer(PlayerSession playerSession) {
        DeadEndMapData mapData = context.getMapData();
        GameSession gameSession = context.getSession();
        UiService ui = context.getUi();
        if (mapData == null || ui == null) {
            return;
        }
        boolean powerActive = gameSession != null && gameSession.isPowerActive();
        for (PerkMachineDef def : mapData.getPerkMachines()) {
            boolean active = playerSession != null && playerSession.hasPerk(def.getPerk());
            ui.updateHologram(hologramId(def), buildLines(def, powerActive, active));
        }
    }

    private List<String> buildLines(PerkMachineDef def, boolean powerActive, boolean owned) {
        String title = def.getLinesRaw().isEmpty()
                ? "\u00a79\u00a7l" + def.getName()
                : def.getLinesRaw().get(0);
        if (def.isRequiresPower() && !powerActive) {
            String unpowered = def.getUnpoweredLineRaw() != null ? def.getUnpoweredLineRaw() : REQUIRES_POWER_LINE;
            return Arrays.asList(title, unpowered);
        }
        if (owned) {
            return Arrays.asList(title, ACTIVE_LINE);
        }
        return def.getLinesRaw();
    }

    public static String hologramId(PerkMachineDef def) {
        return "shop_perk_" + def.getId();
    }
}
